//! Engine 6: App Usage Statistics & Active Focus Hours Tracker
//!
//! Tracks completed and in-progress Focus sessions inside a thread-safe Rust
//! store (`UsageStatsTracker`), computing active focus hours, daily totals,
//! consecutive-day streaks, longest/average session durations, per-mode hours,
//! and total distractions blocked with zero JVM GC overhead.

use std::collections::BTreeSet;
use std::sync::{Mutex, OnceLock};

const MS_PER_DAY: i64 = 86_400_000;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct UsageSessionRecord {
    /// 1 = DoNotDisturb, 2 = Gaming, 3 = Work, 4 = Sleep, 5 = Cinema
    pub mode_ordinal: u8,
    pub duration_minutes: u32,
    pub timestamp_ms: i64,
    pub alerts_silenced: u32,
    pub calls_declined: u32,
}

#[derive(Debug, Clone, Copy, Default, PartialEq, Eq)]
pub struct ModeUsageBreakdown {
    pub dnd_minutes: u32,
    pub gaming_minutes: u32,
    pub work_minutes: u32,
    pub sleep_minutes: u32,
    pub cinema_minutes: u32,
}

impl ModeUsageBreakdown {
    pub fn add(&mut self, mode_ordinal: u8, minutes: u32) {
        match mode_ordinal {
            1 => self.dnd_minutes = self.dnd_minutes.saturating_add(minutes),
            2 => self.gaming_minutes = self.gaming_minutes.saturating_add(minutes),
            3 => self.work_minutes = self.work_minutes.saturating_add(minutes),
            4 => self.sleep_minutes = self.sleep_minutes.saturating_add(minutes),
            5 => self.cinema_minutes = self.cinema_minutes.saturating_add(minutes),
            _ => {}
        }
    }

    pub fn top_mode_ordinal(&self) -> u8 {
        let pairs = [
            (1u8, self.dnd_minutes),
            (2u8, self.gaming_minutes),
            (3u8, self.work_minutes),
            (4u8, self.sleep_minutes),
            (5u8, self.cinema_minutes),
        ];
        let mut best_ord = 0u8;
        let mut best_mins = 0u32;
        for (ord, mins) in pairs {
            if mins > best_mins {
                best_mins = mins;
                best_ord = ord;
            }
        }
        best_ord
    }
}

#[derive(Debug, Clone, Copy, Default, PartialEq, Eq)]
pub struct AppUsageStatsSnapshot {
    pub total_active_focus_minutes: u64,
    /// Active focus hours scaled by 100 (e.g. `1425` = `14.25` hours).
    pub active_focus_hours_x100: u64,
    pub today_focus_minutes: u32,
    pub total_sessions: u32,
    pub average_session_minutes: u32,
    pub longest_session_minutes: u32,
    pub current_streak_days: u32,
    pub active_days_count: u32,
    /// 0 = None, 1 = DND, 2 = Gaming, 3 = Work, 4 = Sleep, 5 = Cinema
    pub top_focus_mode_ordinal: u8,
    pub total_distractions_blocked: u64,
    pub mode_breakdown: ModeUsageBreakdown,
}

#[derive(Debug, Default)]
pub struct UsageStatsTracker {
    sessions: Vec<UsageSessionRecord>,
}

impl UsageStatsTracker {
    pub fn new() -> Self {
        Self {
            sessions: Vec::new(),
        }
    }

    pub fn replace_all_sessions(&mut self, records: Vec<UsageSessionRecord>) -> usize {
        self.sessions = records;
        self.sessions.len()
    }

    pub fn record_session(&mut self, record: UsageSessionRecord) -> usize {
        if record.duration_minutes > 0 && record.mode_ordinal > 0 {
            self.sessions.push(record);
        }
        self.sessions.len()
    }

    pub fn clear(&mut self) {
        self.sessions.clear();
    }

    pub fn snapshot(
        &self,
        now_ms: i64,
        live_active_minutes: u32,
        live_active_mode_ordinal: u8,
    ) -> AppUsageStatsSnapshot {
        compute_usage_statistics(
            &self.sessions,
            now_ms,
            live_active_minutes,
            live_active_mode_ordinal,
        )
    }
}

static GLOBAL_USAGE_TRACKER: OnceLock<Mutex<UsageStatsTracker>> = OnceLock::new();

pub fn global_usage_tracker() -> &'static Mutex<UsageStatsTracker> {
    GLOBAL_USAGE_TRACKER.get_or_init(|| Mutex::new(UsageStatsTracker::new()))
}

fn day_index_from_ms(ts_ms: i64) -> i64 {
    ts_ms.div_euclid(MS_PER_DAY)
}

/// Pure deterministic computation of app usage statistics (active focus hours,
/// streaks, session metrics, and per-mode totals).
pub fn compute_usage_statistics(
    records: &[UsageSessionRecord],
    now_ms: i64,
    live_active_minutes: u32,
    live_active_mode_ordinal: u8,
) -> AppUsageStatsSnapshot {
    let today_day = day_index_from_ms(now_ms);
    let mut total_mins: u64 = 0;
    let mut today_mins: u32 = 0;
    let mut total_sessions: u32 = 0;
    let mut longest_mins: u32 = 0;
    let mut total_blocked: u64 = 0;
    let mut breakdown = ModeUsageBreakdown::default();
    let mut active_days = BTreeSet::<i64>::new();

    for rec in records {
        if rec.mode_ordinal == 0 || rec.duration_minutes == 0 {
            continue;
        }
        total_sessions = total_sessions.saturating_add(1);
        total_mins = total_mins.saturating_add(rec.duration_minutes as u64);
        if rec.duration_minutes > longest_mins {
            longest_mins = rec.duration_minutes;
        }
        let rec_day = day_index_from_ms(rec.timestamp_ms);
        active_days.insert(rec_day);
        if rec_day == today_day {
            today_mins = today_mins.saturating_add(rec.duration_minutes);
        }
        breakdown.add(rec.mode_ordinal, rec.duration_minutes);
        total_blocked = total_blocked
            .saturating_add(rec.alerts_silenced as u64)
            .saturating_add(rec.calls_declined as u64);
    }

    // Include ongoing active focus session minutes if a Focus profile is currently running
    if live_active_minutes > 0 && live_active_mode_ordinal > 0 {
        total_mins = total_mins.saturating_add(live_active_minutes as u64);
        today_mins = today_mins.saturating_add(live_active_minutes);
        if live_active_minutes > longest_mins {
            longest_mins = live_active_minutes;
        }
        breakdown.add(live_active_mode_ordinal, live_active_minutes);
        active_days.insert(today_day);
    }

    // Calculate consecutive-day focus streak ending today (or yesterday if not focused yet today)
    let mut streak: u32 = 0;
    let mut cursor = if active_days.contains(&today_day) {
        today_day
    } else if active_days.contains(&(today_day - 1)) {
        today_day - 1
    } else {
        i64::MIN
    };
    if cursor != i64::MIN {
        while active_days.contains(&cursor) {
            streak = streak.saturating_add(1);
            cursor -= 1;
        }
    }

    let avg_session_mins = if total_sessions > 0 {
        // Compute average across completed sessions (excluding partial live session)
        let completed_mins = total_mins.saturating_sub(if live_active_mode_ordinal > 0 {
            live_active_minutes as u64
        } else {
            0
        });
        (completed_mins / total_sessions as u64) as u32
    } else if live_active_minutes > 0 {
        live_active_minutes
    } else {
        0
    };

    let active_focus_hours_x100 = (total_mins * 100) / 60;

    AppUsageStatsSnapshot {
        total_active_focus_minutes: total_mins,
        active_focus_hours_x100,
        today_focus_minutes: today_mins,
        total_sessions,
        average_session_minutes: avg_session_mins,
        longest_session_minutes: longest_mins,
        current_streak_days: streak,
        active_days_count: active_days.len() as u32,
        top_focus_mode_ordinal: breakdown.top_mode_ordinal(),
        total_distractions_blocked: total_blocked,
        mode_breakdown: breakdown,
    }
}

/// Parses semicolon-delimited session rows:
/// `"modeOrd,durationMins,timestampMs,alertsSilenced,callsDeclined;..."`
pub fn parse_sessions_wire(wire: &str) -> Vec<UsageSessionRecord> {
    let mut out = Vec::new();
    for entry in wire.split(';') {
        let trimmed = entry.trim();
        if trimmed.is_empty() {
            continue;
        }
        let mut parts = trimmed.split(',');
        let mode_ordinal = parts.next().and_then(|s| s.parse::<u8>().ok()).unwrap_or(0);
        let duration_minutes = parts.next().and_then(|s| s.parse::<u32>().ok()).unwrap_or(0);
        let timestamp_ms = parts.next().and_then(|s| s.parse::<i64>().ok()).unwrap_or(0);
        let alerts_silenced = parts.next().and_then(|s| s.parse::<u32>().ok()).unwrap_or(0);
        let calls_declined = parts.next().and_then(|s| s.parse::<u32>().ok()).unwrap_or(0);
        if mode_ordinal > 0 && duration_minutes > 0 {
            out.push(UsageSessionRecord {
                mode_ordinal,
                duration_minutes,
                timestamp_ms,
                alerts_silenced,
                calls_declined,
            });
        }
    }
    out
}

/// Serializes an `AppUsageStatsSnapshot` into a pipe-delimited JNI wire string:
/// `"totalMins|hoursX100|todayMins|sessions|avgMins|longestMins|streak|activeDays|topModeOrd|blocked|dndMins|gamingMins|workMins|sleepMins|cinemaMins"`
pub fn format_snapshot_wire(s: &AppUsageStatsSnapshot) -> String {
    format!(
        "{}|{}|{}|{}|{}|{}|{}|{}|{}|{}|{}|{}|{}|{}|{}",
        s.total_active_focus_minutes,
        s.active_focus_hours_x100,
        s.today_focus_minutes,
        s.total_sessions,
        s.average_session_minutes,
        s.longest_session_minutes,
        s.current_streak_days,
        s.active_days_count,
        s.top_focus_mode_ordinal,
        s.total_distractions_blocked,
        s.mode_breakdown.dnd_minutes,
        s.mode_breakdown.gaming_minutes,
        s.mode_breakdown.work_minutes,
        s.mode_breakdown.sleep_minutes,
        s.mode_breakdown.cinema_minutes
    )
}
