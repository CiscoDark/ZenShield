//! Sentinal Rust Core Library (`sentinal_rust_core`)
//!
//! Exposes the 6 core deterministic engines:
//! 1. `focus_fsm`: Focus State Machine & Schedule Evaluation Engine
//! 2. `notif_classifier`: Notification Priority Classifier & Focus Rules Engine
//! 3. `call_bouncer`: Call Bouncer Cooldown & Repeat-Caller Matcher
//! 4. `battery_saver`: Low-Battery (<20%) Battery Saver & Background Cadence Governor
//! 5. `analytics_scheduler`: Weekly Analytics & Schedule Alarm Boundary Engine
//! 6. `usage_stats`: App Usage Statistics & Active Focus Hours Tracker

pub mod analytics_scheduler;
pub mod battery_saver;
pub mod call_bouncer;
pub mod focus_fsm;
pub mod jni_bridge;
pub mod notif_classifier;
pub mod usage_stats;

#[cfg(test)]
mod tests {
    use super::analytics_scheduler::*;
    use super::battery_saver::*;
    use super::call_bouncer::*;
    use super::focus_fsm::*;
    use super::notif_classifier::*;
    use super::usage_stats::*;

    #[test]
    fn test_manual_turn_off_suppresses_game_until_exit() {
        let initial = FocusEngineState {
            active_mode: FocusMode::Gaming,
            active_game_package: Some("com.supercell.clashofclans".to_string()),
            session_start_ms: Some(1_000_000),
            ..Default::default()
        };

        // User turns off Gaming Mode from notification bar while game is running
        let outcome = step_focus_state_machine(
            &initial,
            FocusEvent::ManualSetMode {
                target_mode: FocusMode::Off,
                duration_minutes: None,
                now_ms: 2_500_000,
            },
        );
        assert_eq!(outcome.state.active_mode, FocusMode::Off);
        assert!(outcome.state.manually_dismissed_gaming_whilst_in_game);
        assert_eq!(
            outcome.state.declined_game_package_for_session.as_deref(),
            Some("com.supercell.clashofclans")
        );

        // Game remains in foreground -> must NOT re-prompt or auto-activate
        let poll_same_game = step_focus_state_machine(
            &outcome.state,
            FocusEvent::ForegroundAppObserved {
                package_name: "com.supercell.clashofclans".to_string(),
                is_game: true,
                now_ms: 2_505_000,
            },
        );
        assert_eq!(poll_same_game.state.active_mode, FocusMode::Off);
        assert!(poll_same_game.commands.is_empty());

        // User exits game to launcher -> resets suppression
        let exited = step_focus_state_machine(
            &poll_same_game.state,
            FocusEvent::ForegroundAppObserved {
                package_name: "com.google.android.apps.nexuslauncher".to_string(),
                is_game: false,
                now_ms: 2_510_000,
            },
        );
        assert!(!exited.state.manually_dismissed_gaming_whilst_in_game);
        assert!(exited.state.declined_game_package_for_session.is_none());
    }

    #[test]
    fn test_notification_classifier_otp_vs_promo() {
        let rules = PriorityRuleTable::default();
        let otp = classify_and_evaluate_notification(
            "com.google.android.apps.authenticator2",
            "Security Verification Code",
            "Your one-time OTP code is 491-820",
            &rules,
            None,
        );
        assert_eq!(otp.category, NotificationCategory::SecurityAndUrgent);
        assert_eq!(otp.priority, PriorityLevel::Critical);
        assert_eq!(otp.action, FocusRuleAction::AllowAll);

        let promo = classify_and_evaluate_notification(
            "com.amazon.mShop.android.shopping",
            "50% OFF Flash Sale",
            "Use coupon code SAVE50 tonight",
            &rules,
            None,
        );
        assert_eq!(promo.category, NotificationCategory::PromotionsAndDeals);
        assert_eq!(promo.priority, PriorityLevel::Low);
        assert_eq!(promo.action, FocusRuleAction::HideCompletely);
    }

    #[test]
    fn test_call_bouncer_repeat_breakthrough_and_outgoing_guard() {
        let policy = CallPolicyConfig {
            decline_all_calls_regardless: false,
            strict_gaming_lockdown: false,
            is_gaming_mode_active: false,
            allow_starred_contacts: true,
            allow_repeat_callers_within_3m: true,
            auto_reply_enabled: true,
        };

        // 1st call from +1 (415) 555-0199 -> bounced + auto-reply sent
        let first = evaluate_incoming_call(
            "+1 (415) 555-0199",
            false,
            None,
            None,
            None,
            1_000_000,
            &policy,
        );
        assert_eq!(first.normalized_caller_key, "155550199");
        assert_eq!(first.filter_action, CallFilterAction::BounceAndDeclineCall);
        assert!(first.dispatch_auto_reply);

        // 2nd call 90s later from 415-555-0199 -> breaks through!
        let second = evaluate_incoming_call(
            "415-555-0199",
            false,
            first.updated_last_call_timestamp_ms,
            None,
            first.updated_last_auto_reply_timestamp_ms,
            1_090_000,
            &policy,
        );
        assert_eq!(second.filter_action, CallFilterAction::AllowRingBreakthrough);
        assert!(!second.dispatch_auto_reply);
    }

    #[test]
    fn test_battery_saver_reduces_background_frequency_below_20_percent() {
        let cfg = BatterySaverConfig::default();

        // Exactly 20% unplugged stays Normal
        let at_20 = evaluate_battery_saver_state(20, false, &cfg);
        assert_eq!(at_20.power_state, EnginePowerState::Normal);
        assert_eq!(at_20.cadence.game_detector_poll_ms, NORMAL_GAME_DETECTOR_POLL_MS);
        assert_eq!(at_20.cadence.schedule_watcher_poll_ms, NORMAL_SCHEDULE_WATCHER_POLL_MS);
        assert_eq!(at_20.cadence.frequency_scale_percent, 100);

        // 19% unplugged enters BatterySaver and throttles background polling
        let at_19 = evaluate_battery_saver_state(19, false, &cfg);
        assert_eq!(at_19.power_state, EnginePowerState::BatterySaver);
        assert_eq!(
            at_19.cadence.game_detector_poll_ms,
            BATTERY_SAVER_GAME_DETECTOR_POLL_MS
        );
        assert_eq!(
            at_19.cadence.schedule_watcher_poll_ms,
            BATTERY_SAVER_SCHEDULE_WATCHER_POLL_MS
        );
        assert_eq!(at_19.cadence.foreground_ticker_ms, BATTERY_SAVER_FOREGROUND_TICK_MS);
        assert_eq!(at_19.cadence.frequency_scale_percent, 20);

        // 15% while charging restores Normal cadence
        let charging_15 = evaluate_battery_saver_state(15, true, &cfg);
        assert_eq!(charging_15.power_state, EnginePowerState::Normal);
        assert_eq!(charging_15.cadence.frequency_scale_percent, 100);

        // Focus FSM transition via BatteryLevelObserved
        let initial = FocusEngineState::default();
        let outcome = step_focus_state_machine(
            &initial,
            FocusEvent::BatteryLevelObserved {
                battery_percent: 14,
                is_charging: false,
                auto_battery_saver_enabled: true,
            },
        );
        assert_eq!(outcome.state.power_state, EnginePowerState::BatterySaver);
        assert_eq!(outcome.state.battery_percent, 14);
        assert!(outcome.commands.iter().any(|cmd| matches!(
            cmd,
            EngineCommand::SetBackgroundProcessingCadence {
                power_state: EnginePowerState::BatterySaver,
                game_detector_poll_ms: BATTERY_SAVER_GAME_DETECTOR_POLL_MS,
                schedule_watcher_poll_ms: BATTERY_SAVER_SCHEDULE_WATCHER_POLL_MS,
                foreground_ticker_ms: BATTERY_SAVER_FOREGROUND_TICK_MS,
            }
        )));
    }

    #[test]
    fn test_analytics_and_schedule_alarm_offset() {
        let shield = aggregate_weekly_shield_metrics(
            &[10, 14, 22, 8, 12, 18, 25],
            &[1, 2, 3, 0, 1, 2, 4],
        );
        assert_eq!(shield.total_silenced_notifications, 109);
        assert_eq!(shield.total_declined_calls, 13);
        assert_eq!(shield.peak_day_index, 6);

        let gaming = aggregate_gaming_comparison_metrics(
            &[60, 45, 90, 30, 50, 80, 95],
            &[40, 40, 60, 30, 50, 70, 70],
        );
        assert_eq!(gaming.this_week_total_minutes, 450);
        assert_eq!(gaming.last_week_total_minutes, 360);
        assert_eq!(gaming.delta_minutes, 90);
        assert_eq!(gaming.delta_percentage_x100, 2500);
        assert_eq!(gaming.peak_day_index, 6);

        // Monday (2) at 08:30 -> Work starts at 09:00 on Mon-Fri (mask 0b0111110 = 62) -> 30m = 1_800_000ms
        let offset = compute_next_schedule_alarm_offset_ms(
            9, 0, 17, 0, 0b0111110, 2, 8, 30, 0, 0, false,
        );
        assert_eq!(offset, Some(1_800_000));
    }

    #[test]
    fn test_usage_stats_active_focus_hours_and_streak() {
        let day_ms: i64 = 86_400_000;
        let now_ms: i64 = 20_000 * day_ms + 36_000_000;
        let mut tracker = UsageStatsTracker::new();
        tracker.record_session(UsageSessionRecord {
            mode_ordinal: 3, // Work
            duration_minutes: 90,
            timestamp_ms: now_ms,
            alerts_silenced: 18,
            calls_declined: 2,
        });
        tracker.record_session(UsageSessionRecord {
            mode_ordinal: 2, // Gaming
            duration_minutes: 60,
            timestamp_ms: now_ms - day_ms,
            alerts_silenced: 12,
            calls_declined: 1,
        });
        tracker.record_session(UsageSessionRecord {
            mode_ordinal: 3, // Work
            duration_minutes: 30,
            timestamp_ms: now_ms - 2 * day_ms,
            alerts_silenced: 6,
            calls_declined: 0,
        });

        let snap = tracker.snapshot(now_ms, 30, 3);
        assert_eq!(snap.total_active_focus_minutes, 210); // 180 completed + 30 live
        assert_eq!(snap.active_focus_hours_x100, 350); // 3.50 hours
        assert_eq!(snap.today_focus_minutes, 120); // 90 + 30 live
        assert_eq!(snap.total_sessions, 3);
        assert_eq!(snap.current_streak_days, 3);
        assert_eq!(snap.top_focus_mode_ordinal, 3); // Work (150m vs Gaming 60m)
        assert_eq!(snap.total_distractions_blocked, 39);
    }
}
