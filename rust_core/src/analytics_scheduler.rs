//! Engine 5: Deterministic Weekly Analytics & Schedule Alarm Boundary Engine
//!
//! Offloads 7-day Shield telemetry aggregation, 14-day Gaming comparison math,
//! and exact next-boundary schedule alarm offset calculation into pure,
//! zero-GC-overhead Rust arithmetic.

const MS_PER_MINUTE: i64 = 60_000;
const MS_PER_DAY: i64 = 86_400_000;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct WeeklyShieldMetricsOutcome {
    pub total_silenced_notifications: u32,
    pub total_declined_calls: u32,
    /// Index in `0..7` of the peak day (or `-1` if all days are zero).
    pub peak_day_index: i32,
    pub peak_day_total: u32,
    /// Average silenced alerts/day scaled by 100 (e.g. `1250` = `12.50`).
    pub avg_silenced_x100: u32,
    /// Average declined calls/day scaled by 100.
    pub avg_calls_x100: u32,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct GamingWeeklyComparisonOutcome {
    pub this_week_total_minutes: u32,
    pub last_week_total_minutes: u32,
    pub delta_minutes: i32,
    /// Percentage delta scaled by 100 (e.g. `-1425` = `-14.25%`).
    pub delta_percentage_x100: i32,
    /// Index in `0..7` of peak gaming day this week (or `-1` if zero).
    pub peak_day_index: i32,
    pub peak_day_minutes: u32,
    /// Average daily gaming minutes this week scaled by 100.
    pub avg_daily_this_week_x100: u32,
}

/// Aggregates 7 daily buckets of silenced notifications and declined calls.
pub fn aggregate_weekly_shield_metrics(
    silenced_by_day: &[u32; 7],
    calls_by_day: &[u32; 7],
) -> WeeklyShieldMetricsOutcome {
    let mut sum_notifs: u32 = 0;
    let mut sum_calls: u32 = 0;
    let mut max_total: u32 = 0;
    let mut peak_idx: i32 = -1;

    for i in 0..7 {
        let n = silenced_by_day[i];
        let c = calls_by_day[i];
        sum_notifs = sum_notifs.saturating_add(n);
        sum_calls = sum_calls.saturating_add(c);
        let day_total = n.saturating_add(c);
        if day_total > max_total {
            max_total = day_total;
            peak_idx = i as i32;
        }
    }

    let avg_silenced_x100 = ((sum_notifs as u64) * 100 / 7) as u32;
    let avg_calls_x100 = ((sum_calls as u64) * 100 / 7) as u32;

    WeeklyShieldMetricsOutcome {
        total_silenced_notifications: sum_notifs,
        total_declined_calls: sum_calls,
        peak_day_index: peak_idx,
        peak_day_total: max_total,
        avg_silenced_x100,
        avg_calls_x100,
    }
}

/// Aggregates 7 paired daily buckets comparing This Week vs Last Week gaming minutes.
pub fn aggregate_gaming_comparison_metrics(
    this_week_mins: &[u32; 7],
    last_week_mins: &[u32; 7],
) -> GamingWeeklyComparisonOutcome {
    let mut sum_this: u32 = 0;
    let mut sum_last: u32 = 0;
    let mut peak_mins: u32 = 0;
    let mut peak_idx: i32 = -1;

    for i in 0..7 {
        let cur = this_week_mins[i];
        let prev = last_week_mins[i];
        sum_this = sum_this.saturating_add(cur);
        sum_last = sum_last.saturating_add(prev);
        if cur > peak_mins {
            peak_mins = cur;
            peak_idx = i as i32;
        }
    }

    let delta_minutes: i32 = (sum_this as i64 - sum_last as i64) as i32;
    let delta_percentage_x100: i32 = if sum_last > 0 {
        ((delta_minutes as i64) * 10_000 / (sum_last as i64)) as i32
    } else if sum_this > 0 {
        10_000
    } else {
        0
    };
    let avg_daily_this_week_x100 = ((sum_this as u64) * 100 / 7) as u32;

    GamingWeeklyComparisonOutcome {
        this_week_total_minutes: sum_this,
        last_week_total_minutes: sum_last,
        delta_minutes,
        delta_percentage_x100,
        peak_day_index: peak_idx,
        peak_day_minutes: peak_mins,
        avg_daily_this_week_x100,
    }
}

/// Computes the exact millisecond offset from `now` until the next schedule
/// boundary (either end of the currently active window, or the earliest
/// upcoming start boundary over the next 8 days).
///
/// `current_day_of_week` follows `java.util.Calendar.DAY_OF_WEEK` (`1 = Sunday .. 7 = Saturday`).
/// `active_days_mask` encodes active days via `1 << (day_of_week - 1)`.
/// Returns `None` if `active_days_mask == 0` or `start == end`.
pub fn compute_next_schedule_alarm_offset_ms(
    start_hour: u8,
    start_minute: u8,
    end_hour: u8,
    end_minute: u8,
    active_days_mask: u8,
    current_day_of_week: u8,
    current_hour: u8,
    current_minute: u8,
    current_second: u8,
    current_millis: u16,
    is_currently_in_window: bool,
) -> Option<i64> {
    if active_days_mask == 0 || !(1..=7).contains(&current_day_of_week) {
        return None;
    }

    let start_mins = (start_hour.min(23) as i64) * 60 + (start_minute.min(59) as i64);
    let end_mins = (end_hour.min(23) as i64) * 60 + (end_minute.min(59) as i64);
    if start_mins == end_mins {
        return None;
    }

    let now_of_day_ms = (current_hour.min(23) as i64) * 3_600_000
        + (current_minute.min(59) as i64) * MS_PER_MINUTE
        + (current_second.min(59) as i64) * 1_000
        + (current_millis.min(999) as i64);

    if is_currently_in_window {
        let end_of_day_ms = end_mins * MS_PER_MINUTE;
        let offset = if end_of_day_ms > now_of_day_ms {
            end_of_day_ms - now_of_day_ms
        } else {
            (MS_PER_DAY - now_of_day_ms) + end_of_day_ms
        };
        return Some(offset.max(1_000));
    }

    let start_of_day_ms = start_mins * MS_PER_MINUTE;
    for day_offset in 0..=7i64 {
        let candidate_dow = (((current_day_of_week as i64 - 1) + day_offset) % 7) as u8;
        let day_bit = 1u8 << candidate_dow;
        if (active_days_mask & day_bit) == 0 {
            continue;
        }
        let offset_ms = day_offset * MS_PER_DAY + (start_of_day_ms - now_of_day_ms);
        if offset_ms > 1_000 {
            return Some(offset_ms);
        }
    }

    None
}
