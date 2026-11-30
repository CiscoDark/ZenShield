//! Engine 4: Deterministic Battery Saver & Background Cadence Governor
//!
//! Transitions the Sentinal Rust engine into `EnginePowerState::BatterySaver`
//! whenever the device's battery drops strictly below 20% (and is not charging),
//! reducing background processing frequency by 75%-80% across foreground game
//! polling, schedule boundary evaluation, and live notification ticking.

pub const BATTERY_SAVER_THRESHOLD_PERCENT: u8 = 20;

pub const NORMAL_GAME_DETECTOR_POLL_MS: u64 = 1_000;
pub const BATTERY_SAVER_GAME_DETECTOR_POLL_MS: u64 = 5_000;

pub const NORMAL_SCHEDULE_WATCHER_POLL_MS: u64 = 15_000;
pub const BATTERY_SAVER_SCHEDULE_WATCHER_POLL_MS: u64 = 60_000;

pub const NORMAL_FOREGROUND_TICK_MS: u64 = 1_000;
pub const BATTERY_SAVER_FOREGROUND_TICK_MS: u64 = 5_000;

pub const NORMAL_FREQUENCY_SCALE_PERCENT: u8 = 100;
pub const BATTERY_SAVER_FREQUENCY_SCALE_PERCENT: u8 = 20;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
#[repr(u8)]
pub enum EnginePowerState {
    Normal = 0,
    BatterySaver = 1,
}

impl EnginePowerState {
    pub fn from_ordinal(ordinal: i32) -> Self {
        match ordinal {
            1 => EnginePowerState::BatterySaver,
            _ => EnginePowerState::Normal,
        }
    }

    pub fn to_ordinal(self) -> i32 {
        match self {
            EnginePowerState::Normal => 0,
            EnginePowerState::BatterySaver => 1,
        }
    }

    pub fn display_name(self) -> &'static str {
        match self {
            EnginePowerState::Normal => "Normal",
            EnginePowerState::BatterySaver => "Battery Saver",
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct BatterySaverConfig {
    pub auto_battery_saver_enabled: bool,
    pub threshold_percent: u8,
    pub force_battery_saver: bool,
}

impl Default for BatterySaverConfig {
    fn default() -> Self {
        Self {
            auto_battery_saver_enabled: true,
            threshold_percent: BATTERY_SAVER_THRESHOLD_PERCENT,
            force_battery_saver: false,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct BackgroundProcessingCadence {
    pub game_detector_poll_ms: u64,
    pub schedule_watcher_poll_ms: u64,
    pub foreground_ticker_ms: u64,
    pub frequency_scale_percent: u8,
}

impl BackgroundProcessingCadence {
    pub const fn normal() -> Self {
        Self {
            game_detector_poll_ms: NORMAL_GAME_DETECTOR_POLL_MS,
            schedule_watcher_poll_ms: NORMAL_SCHEDULE_WATCHER_POLL_MS,
            foreground_ticker_ms: NORMAL_FOREGROUND_TICK_MS,
            frequency_scale_percent: NORMAL_FREQUENCY_SCALE_PERCENT,
        }
    }

    pub const fn battery_saver() -> Self {
        Self {
            game_detector_poll_ms: BATTERY_SAVER_GAME_DETECTOR_POLL_MS,
            schedule_watcher_poll_ms: BATTERY_SAVER_SCHEDULE_WATCHER_POLL_MS,
            foreground_ticker_ms: BATTERY_SAVER_FOREGROUND_TICK_MS,
            frequency_scale_percent: BATTERY_SAVER_FREQUENCY_SCALE_PERCENT,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct BatterySaverOutcome {
    pub power_state: EnginePowerState,
    pub battery_percent: u8,
    pub is_charging: bool,
    pub threshold_percent: u8,
    pub cadence: BackgroundProcessingCadence,
    pub reason: &'static str,
}

/// Evaluates the current device battery telemetry and determines whether the
/// Rust engine should operate in `Normal` or `BatterySaver` state.
///
/// Enters `EnginePowerState::BatterySaver` when:
/// - `config.force_battery_saver` is true, OR
/// - `config.auto_battery_saver_enabled` is true, the device is not charging,
///   and `battery_percent < config.threshold_percent` (default `< 20%`).
pub fn evaluate_battery_saver_state(
    battery_percent: u8,
    is_charging: bool,
    config: &BatterySaverConfig,
) -> BatterySaverOutcome {
    let clamped_battery = battery_percent.min(100);
    let clamped_threshold = config.threshold_percent.clamp(1, 100);

    if config.force_battery_saver {
        return BatterySaverOutcome {
            power_state: EnginePowerState::BatterySaver,
            battery_percent: clamped_battery,
            is_charging,
            threshold_percent: clamped_threshold,
            cadence: BackgroundProcessingCadence::battery_saver(),
            reason: "Battery Saver manually forced — background polling reduced to 20% frequency",
        };
    }

    if !config.auto_battery_saver_enabled {
        return BatterySaverOutcome {
            power_state: EnginePowerState::Normal,
            battery_percent: clamped_battery,
            is_charging,
            threshold_percent: clamped_threshold,
            cadence: BackgroundProcessingCadence::normal(),
            reason: "Auto Battery Saver disabled — running full background cadence",
        };
    }

    if is_charging {
        return BatterySaverOutcome {
            power_state: EnginePowerState::Normal,
            battery_percent: clamped_battery,
            is_charging: true,
            threshold_percent: clamped_threshold,
            cadence: BackgroundProcessingCadence::normal(),
            reason: "Device charging — full background processing cadence active",
        };
    }

    if clamped_battery < clamped_threshold {
        return BatterySaverOutcome {
            power_state: EnginePowerState::BatterySaver,
            battery_percent: clamped_battery,
            is_charging: false,
            threshold_percent: clamped_threshold,
            cadence: BackgroundProcessingCadence::battery_saver(),
            reason: "Battery below 20% threshold — Battery Saver active (background frequency reduced by 80%)",
        };
    }

    BatterySaverOutcome {
        power_state: EnginePowerState::Normal,
        battery_percent: clamped_battery,
        is_charging: false,
        threshold_percent: clamped_threshold,
        cadence: BackgroundProcessingCadence::normal(),
        reason: "Battery at or above 20% — normal background processing cadence",
    }
}
