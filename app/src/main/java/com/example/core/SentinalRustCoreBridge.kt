package com.example.core

import java.util.Locale

/**
 * SentinalRustCoreBridge
 *
 * 1:1 Kotlin algebraic mirror of the `sentinal_rust_core` crate (`/rust_core/src/`):
 * 1. `focus_fsm.rs`: Deterministic Focus State Machine & Schedule Evaluation Engine
 * 2. `notif_classifier.rs`: Notification Priority Classifier & Global Focus Rules Engine
 * 3. `call_bouncer.rs`: Call Bouncer Cooldown & Repeat-Caller Matcher
 * 4. `battery_saver.rs`: Low-Battery (<20%) Battery Saver & Background Cadence Governor
 * 5. `analytics_scheduler.rs`: Weekly Analytics & Schedule Alarm Boundary Engine
 * 6. `usage_stats.rs`: App Usage Statistics & Active Focus Hours Tracker
 */
object SentinalRustCoreBridge {

    const val CRATE_NAME = "sentinal_rust_core"
    const val CRATE_VERSION = "1.3.0"
    const val REPEAT_CALLER_WINDOW_MS = 180_000L
    const val AUTO_REPLY_COOLDOWN_MS = 180_000L
    const val OUTGOING_CALL_EXEMPTION_MS = 600_000L

    const val BATTERY_SAVER_THRESHOLD_PERCENT = 20
    const val NORMAL_GAME_DETECTOR_POLL_MS = 1_000L
    const val BATTERY_SAVER_GAME_DETECTOR_POLL_MS = 5_000L
    const val NORMAL_SCHEDULE_WATCHER_POLL_MS = 15_000L
    const val BATTERY_SAVER_SCHEDULE_WATCHER_POLL_MS = 60_000L
    const val NORMAL_FOREGROUND_TICK_MS = 1_000L
    const val BATTERY_SAVER_FOREGROUND_TICK_MS = 5_000L
    const val NORMAL_FREQUENCY_SCALE_PERCENT = 100
    const val BATTERY_SAVER_FREQUENCY_SCALE_PERCENT = 20

    // =========================================================================
    // ENGINE 1: FOCUS STATE MACHINE & SCHEDULE EVALUATION ENGINE (focus_fsm.rs)
    // =========================================================================

    data class RustFocusEngineState(
        val activeMode: FocusProfile = FocusProfile.OFF,
        val previousModeBeforeGame: FocusProfile = FocusProfile.OFF,
        val sessionStartMs: Long? = null,
        val expiresAtMs: Long? = null,
        val autoGameDetectionEnabled: Boolean = true,
        val askBeforeGameActivation: Boolean = true,
        val isAutoTriggeredByGame: Boolean = false,
        val isAutoTriggeredByWork: Boolean = false,
        val isAutoTriggeredBySleep: Boolean = false,
        val activeGamePackage: String? = null,
        val pendingGamePackage: String? = null,
        val pendingGameCountdownSec: Int? = null,
        val declinedGamePackageForSession: String? = null,
        val manuallyDismissedGamingWhilstInGame: Boolean = false,
        val powerState: RustEnginePowerState = RustEnginePowerState.NORMAL,
        val batteryPercent: Int = 100
    ) {
        companion object {
            fun fromSessionState(state: FocusSessionState): RustFocusEngineState {
                return RustFocusEngineState(
                    activeMode = state.activeProfile,
                    previousModeBeforeGame = state.previousProfileBeforeGame,
                    sessionStartMs = state.sessionStartTimeMillis,
                    expiresAtMs = state.expiresAtMillis,
                    autoGameDetectionEnabled = state.autoGameDetectionEnabled,
                    askBeforeGameActivation = state.askBeforeGameActivation,
                    isAutoTriggeredByGame = state.isAutoTriggeredByGame,
                    isAutoTriggeredByWork = state.isAutoTriggeredByWorkSchedule,
                    isAutoTriggeredBySleep = state.isAutoTriggeredBySleepSchedule,
                    activeGamePackage = state.activeGamePackage,
                    pendingGamePackage = state.pendingGameActivationPackage,
                    pendingGameCountdownSec = state.pendingGameCountdownSeconds,
                    declinedGamePackageForSession = state.declinedGamePackageForSession,
                    manuallyDismissedGamingWhilstInGame = state.manuallyDismissedGamingWhilstInGame,
                    powerState = if (state.isRustBatterySaverActive) {
                        RustEnginePowerState.BATTERY_SAVER
                    } else {
                        RustEnginePowerState.NORMAL
                    },
                    batteryPercent = state.batteryLevelPercent
                )
            }
        }
    }

    sealed interface RustFocusEvent {
        data class ManualSetMode(
            val targetMode: FocusProfile,
            val durationMinutes: Int? = null,
            val nowMs: Long = System.currentTimeMillis()
        ) : RustFocusEvent

        data class QuickTileToggle(
            val tileMode: FocusProfile,
            val nowMs: Long = System.currentTimeMillis()
        ) : RustFocusEvent

        data class ForegroundAppObserved(
            val packageName: String,
            val isGame: Boolean,
            val nowMs: Long = System.currentTimeMillis()
        ) : RustFocusEvent

        data class ConfirmPendingGamePrompt(
            val nowMs: Long = System.currentTimeMillis()
        ) : RustFocusEvent

        data object DeclinePendingGamePrompt : RustFocusEvent

        data class EvaluateScheduleBoundary(
            val scheduleMode: FocusProfile,
            val inActiveWindow: Boolean,
            val windowStartMs: Long,
            val windowEndMs: Long,
            val dismissedWindowStartMs: Long? = null,
            val nowMs: Long = System.currentTimeMillis()
        ) : RustFocusEvent

        data class BatteryLevelObserved(
            val batteryPercent: Int,
            val isCharging: Boolean = false,
            val autoBatterySaverEnabled: Boolean = true
        ) : RustFocusEvent
    }

    sealed interface RustEngineCommand {
        data class SyncInterruptionFilter(val mode: FocusProfile) : RustEngineCommand
        data class StartForegroundShield(val mode: FocusProfile) : RustEngineCommand
        data object StopForegroundShield : RustEngineCommand
        data class ShowGameConfirmPrompt(val packageName: String, val countdownSeconds: Int) : RustEngineCommand
        data object DismissGameConfirmPrompt : RustEngineCommand
        data class ShowGamingActivatedHud(val packageName: String) : RustEngineCommand
        data object SyncQuickSettingsTiles : RustEngineCommand
        data class LogCompletedSessionToRoom(
            val mode: FocusProfile,
            val durationMinutes: Int,
            val triggerSource: String
        ) : RustEngineCommand
        data class SetBackgroundProcessingCadence(
            val powerState: RustEnginePowerState,
            val gameDetectorPollMs: Long,
            val scheduleWatcherPollMs: Long,
            val foregroundTickerMs: Long
        ) : RustEngineCommand
    }

    data class RustTransitionOutcome(
        val state: RustFocusEngineState,
        val commands: List<RustEngineCommand>,
        val summary: String,
        val executionMicros: Long = 1L
    )

    fun isTimeWithinScheduleWindow(
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        currentDayOfWeek: Int,
        yesterdayDayOfWeek: Int,
        activeDays: Set<Int>,
        currentHour: Int,
        currentMinute: Int
    ): Boolean {
        val startTotal = startHour * 60 + startMinute
        val endTotal = endHour * 60 + endMinute
        if (startTotal == endTotal || activeDays.isEmpty()) return false
        val currentTotal = currentHour * 60 + currentMinute

        return if (startTotal < endTotal) {
            activeDays.contains(currentDayOfWeek) && currentTotal in startTotal until endTotal
        } else {
            when {
                currentTotal >= startTotal -> activeDays.contains(currentDayOfWeek)
                currentTotal < endTotal -> activeDays.contains(yesterdayDayOfWeek)
                else -> false
            }
        }
    }

    fun stepFocusStateMachine(
        current: RustFocusEngineState,
        event: RustFocusEvent
    ): RustTransitionOutcome {
        val startNs = System.nanoTime()
        val commands = mutableListOf<RustEngineCommand>()

        val outcomeStateAndSummary: Pair<RustFocusEngineState, String> = when (event) {
            is RustFocusEvent.ManualSetMode -> {
                val target = event.targetMode
                val now = event.nowMs
                val wasGaming = current.activeMode == FocusProfile.GAMING && target != FocusProfile.GAMING
                val hadPending = current.pendingGamePackage != null && target != FocusProfile.GAMING

                if (current.activeMode != FocusProfile.OFF && current.activeMode != target) {
                    val started = current.sessionStartMs ?: (now - 60_000L)
                    val elapsedMins = (((now - started) / 60_000L).toInt()).coerceAtLeast(1)
                    val source = when {
                        current.isAutoTriggeredByGame -> "Auto Game Detector"
                        current.isAutoTriggeredByWork || current.isAutoTriggeredBySleep -> "Scheduled"
                        else -> "Manual"
                    }
                    commands += RustEngineCommand.LogCompletedSessionToRoom(
                        mode = current.activeMode,
                        durationMinutes = elapsedMins,
                        triggerSource = source
                    )
                }

                val suppressedPkg = when {
                    wasGaming || hadPending -> current.activeGamePackage
                        ?: current.pendingGamePackage
                        ?: current.declinedGamePackageForSession
                    target == FocusProfile.GAMING -> null
                    else -> current.declinedGamePackageForSession
                }

                val suppressInGame = when {
                    wasGaming || hadPending -> true
                    target == FocusProfile.GAMING -> false
                    else -> current.manuallyDismissedGamingWhilstInGame
                }

                val next = current.copy(
                    activeMode = target,
                    pendingGamePackage = null,
                    pendingGameCountdownSec = null,
                    isAutoTriggeredByGame = false,
                    isAutoTriggeredByWork = false,
                    isAutoTriggeredBySleep = false,
                    sessionStartMs = if (target != FocusProfile.OFF) now else null,
                    expiresAtMs = if (target != FocusProfile.OFF) {
                        event.durationMinutes?.let { now + it * 60_000L }
                    } else null,
                    declinedGamePackageForSession = suppressedPkg,
                    manuallyDismissedGamingWhilstInGame = suppressInGame
                )

                commands += RustEngineCommand.DismissGameConfirmPrompt
                commands += RustEngineCommand.SyncInterruptionFilter(target)
                if (target != FocusProfile.OFF) {
                    commands += RustEngineCommand.StartForegroundShield(target)
                } else {
                    commands += RustEngineCommand.StopForegroundShield
                }
                commands += RustEngineCommand.SyncQuickSettingsTiles

                next to "ManualSetMode -> ${target.id} (suppress_in_game=$suppressInGame)"
            }

            is RustFocusEvent.QuickTileToggle -> {
                val target = if (current.activeMode == event.tileMode) FocusProfile.OFF else event.tileMode
                return stepFocusStateMachine(
                    current,
                    RustFocusEvent.ManualSetMode(
                        targetMode = target,
                        durationMinutes = null,
                        nowMs = event.nowMs
                    )
                )
            }

            is RustFocusEvent.ForegroundAppObserved -> {
                if (event.isGame) {
                    val suppressed = current.manuallyDismissedGamingWhilstInGame ||
                        current.declinedGamePackageForSession == event.packageName
                    val withGameObserved = current.copy(activeGamePackage = event.packageName)

                    if (!current.autoGameDetectionEnabled ||
                        current.activeMode == FocusProfile.GAMING ||
                        suppressed
                    ) {
                        withGameObserved to "GameObserved(${event.packageName}) -> Suppressed (in_game_dismissed=$suppressed)"
                    } else if (current.askBeforeGameActivation) {
                        commands += RustEngineCommand.ShowGameConfirmPrompt(
                            packageName = event.packageName,
                            countdownSeconds = 5
                        )
                        withGameObserved.copy(
                            pendingGamePackage = event.packageName,
                            pendingGameCountdownSec = 5
                        ) to "GameObserved(${event.packageName}) -> Prompting 5s Confirmation"
                    } else {
                        commands += RustEngineCommand.SyncInterruptionFilter(FocusProfile.GAMING)
                        commands += RustEngineCommand.StartForegroundShield(FocusProfile.GAMING)
                        commands += RustEngineCommand.ShowGamingActivatedHud(event.packageName)
                        commands += RustEngineCommand.SyncQuickSettingsTiles
                        withGameObserved.copy(
                            previousModeBeforeGame = current.activeMode,
                            activeMode = FocusProfile.GAMING,
                            isAutoTriggeredByGame = true,
                            sessionStartMs = event.nowMs
                        ) to "GameObserved(${event.packageName}) -> Auto-Activated Gaming Mode"
                    }
                } else {
                    val isSystemUi = event.packageName == "com.android.systemui" || event.packageName == "android"
                    val next = if (!isSystemUi) {
                        current.copy(
                            declinedGamePackageForSession = null,
                            manuallyDismissedGamingWhilstInGame = false,
                            activeGamePackage = null
                        )
                    } else current
                    next to "ForegroundNonGame(${event.packageName}) -> Session suppression reset=${!isSystemUi}"
                }
            }

            is RustFocusEvent.ConfirmPendingGamePrompt -> {
                val pkg = current.pendingGamePackage ?: current.activeGamePackage ?: "GameSession"
                commands += RustEngineCommand.DismissGameConfirmPrompt
                commands += RustEngineCommand.SyncInterruptionFilter(FocusProfile.GAMING)
                commands += RustEngineCommand.StartForegroundShield(FocusProfile.GAMING)
                commands += RustEngineCommand.ShowGamingActivatedHud(pkg)
                commands += RustEngineCommand.SyncQuickSettingsTiles

                current.copy(
                    previousModeBeforeGame = current.activeMode,
                    activeMode = FocusProfile.GAMING,
                    isAutoTriggeredByGame = true,
                    sessionStartMs = event.nowMs,
                    pendingGamePackage = null,
                    pendingGameCountdownSec = null,
                    activeGamePackage = pkg,
                    declinedGamePackageForSession = null,
                    manuallyDismissedGamingWhilstInGame = false
                ) to "ConfirmPendingGamePrompt($pkg) -> Gaming Active"
            }

            RustFocusEvent.DeclinePendingGamePrompt -> {
                val declinedPkg = current.pendingGamePackage ?: current.activeGamePackage
                commands += RustEngineCommand.DismissGameConfirmPrompt
                current.copy(
                    declinedGamePackageForSession = declinedPkg,
                    manuallyDismissedGamingWhilstInGame = true,
                    pendingGamePackage = null,
                    pendingGameCountdownSec = null
                ) to "DeclinePendingGamePrompt($declinedPkg) -> Suppressed until game exit"
            }

            is RustFocusEvent.EvaluateScheduleBoundary -> {
                if (event.inActiveWindow) {
                    if (event.dismissedWindowStartMs == event.windowStartMs) {
                        current to "Schedule window manually snoozed by user"
                    } else if (current.activeMode == FocusProfile.OFF) {
                        commands += RustEngineCommand.SyncInterruptionFilter(event.scheduleMode)
                        commands += RustEngineCommand.StartForegroundShield(event.scheduleMode)
                        commands += RustEngineCommand.SyncQuickSettingsTiles
                        current.copy(
                            activeMode = event.scheduleMode,
                            sessionStartMs = event.nowMs,
                            expiresAtMs = event.windowEndMs,
                            isAutoTriggeredByWork = event.scheduleMode == FocusProfile.WORK,
                            isAutoTriggeredBySleep = event.scheduleMode == FocusProfile.SLEEP
                        ) to "Schedule engaged ${event.scheduleMode.id}"
                    } else {
                        current to "Schedule evaluated -> Already in ${current.activeMode.id}"
                    }
                } else {
                    val isMatchingAuto = (event.scheduleMode == FocusProfile.WORK &&
                        current.activeMode == FocusProfile.WORK &&
                        current.isAutoTriggeredByWork) ||
                        (event.scheduleMode == FocusProfile.SLEEP &&
                            current.activeMode == FocusProfile.SLEEP &&
                            current.isAutoTriggeredBySleep)
                    if (isMatchingAuto) {
                        return stepFocusStateMachine(
                            current,
                            RustFocusEvent.ManualSetMode(
                                targetMode = FocusProfile.OFF,
                                durationMinutes = null,
                                nowMs = event.nowMs
                            )
                        )
                    }
                    current to "Schedule evaluated -> Outside window, no transition"
                }
            }

            is RustFocusEvent.BatteryLevelObserved -> {
                val decision = evaluateBatterySaverState(
                    batteryPercent = event.batteryPercent,
                    isCharging = event.isCharging,
                    config = RustBatterySaverConfig(
                        autoBatterySaverEnabled = event.autoBatterySaverEnabled
                    )
                )
                commands += RustEngineCommand.SetBackgroundProcessingCadence(
                    powerState = decision.powerState,
                    gameDetectorPollMs = decision.cadence.gameDetectorPollMs,
                    scheduleWatcherPollMs = decision.cadence.scheduleWatcherPollMs,
                    foregroundTickerMs = decision.cadence.foregroundTickerMs
                )
                current.copy(
                    powerState = decision.powerState,
                    batteryPercent = decision.batteryPercent
                ) to "BatteryLevelObserved(${decision.batteryPercent}%, charging=${decision.isCharging}) -> ${decision.powerState.displayName} (game_poll=${decision.cadence.gameDetectorPollMs}ms, sched_poll=${decision.cadence.scheduleWatcherPollMs}ms)"
            }
        }

        val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        return RustTransitionOutcome(
            state = outcomeStateAndSummary.first,
            commands = commands,
            summary = outcomeStateAndSummary.second,
            executionMicros = elapsedMicros
        )
    }

    // =========================================================================
    // ENGINE 2: NOTIFICATION PRIORITY CLASSIFIER & FOCUS RULES (notif_classifier.rs)
    // =========================================================================

    data class RustClassificationOutcome(
        val category: NotificationCategory,
        val priority: NotificationPriorityLevel,
        val action: GlobalFocusRuleAction,
        val matchedUrgentBreakthrough: Boolean,
        val reason: String,
        val executionMicros: Long = 1L
    )

    fun classifyAndEvaluateNotification(
        packageName: String,
        title: String,
        body: String,
        priorityRules: Map<NotificationPriorityLevel, GlobalFocusRuleAction> = FocusSessionState.DEFAULT_PRIORITY_LEVEL_RULES,
        categoryOverrides: Map<NotificationCategory, NotificationPriorityLevel> = FocusSessionState.DEFAULT_CATEGORY_PRIORITIES,
        smartUrgentBreakthroughEnabled: Boolean = true
    ): RustClassificationOutcome {
        val startNs = System.nanoTime()
        val pkgLower = packageName.lowercase(Locale.ROOT)
        val combinedLower = "$title $body".lowercase(Locale.ROOT)

        val hasUrgentKeyword = combinedLower.contains("urgent") ||
            combinedLower.contains("emergency") ||
            combinedLower.contains("verification code") ||
            combinedLower.contains("security code") ||
            combinedLower.contains("one-time") ||
            combinedLower.contains("otp") ||
            combinedLower.contains("2fa") ||
            combinedLower.contains("your driver") ||
            combinedLower.contains("arriving now")

        val isAuthenticatorPkg = pkgLower.contains("authenticator") ||
            pkgLower.contains("authy") ||
            pkgLower.contains("bank") ||
            pkgLower.contains("uber") ||
            pkgLower.contains("lyft")

        if (hasUrgentKeyword || isAuthenticatorPkg) {
            val category = NotificationCategory.SECURITY_AND_URGENT
            val priority = categoryOverrides[category] ?: NotificationPriorityLevel.CRITICAL
            val action = if (smartUrgentBreakthroughEnabled) {
                GlobalFocusRuleAction.ALLOW_ALL
            } else {
                priorityRules[priority] ?: GlobalFocusRuleAction.ALLOW_ALL
            }
            val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
            return RustClassificationOutcome(
                category = category,
                priority = priority,
                action = action,
                matchedUrgentBreakthrough = smartUrgentBreakthroughEnabled,
                reason = "Matched OTP/2FA/Urgent breakthrough signature",
                executionMicros = elapsedMicros
            )
        }

        val isPromo = combinedLower.contains("% off") ||
            combinedLower.contains("flash sale") ||
            combinedLower.contains("coupon") ||
            combinedLower.contains("promo code") ||
            combinedLower.contains("limited-time deal") ||
            pkgLower.contains("shopping") ||
            pkgLower.contains("amazon")

        val isWork = pkgLower.contains("slack") ||
            pkgLower.contains("teams") ||
            pkgLower.contains("calendar") ||
            pkgLower.contains("outlook") ||
            pkgLower.contains("gm") ||
            pkgLower.contains("jira") ||
            combinedLower.contains("meeting") ||
            combinedLower.contains("deployment")

        val isDm = pkgLower.contains("whatsapp") ||
            pkgLower.contains("telegram") ||
            pkgLower.contains("signal") ||
            pkgLower.contains("mms") ||
            pkgLower.contains("messaging") ||
            pkgLower.contains("discord")

        val isNews = pkgLower.contains("news") ||
            pkgLower.contains("nytimes") ||
            pkgLower.contains("bbc") ||
            pkgLower.contains("podcast") ||
            combinedLower.contains("breaking news") ||
            combinedLower.contains("daily digest")

        val (category, reason) = when {
            isPromo -> NotificationCategory.PROMOTIONS_AND_DEALS to "Matched promotional/shopping keyword or package"
            isWork -> NotificationCategory.WORK_AND_CALENDAR to "Matched enterprise workspace or calendar package"
            isDm -> NotificationCategory.DIRECT_MESSAGES to "Matched direct messaging or chat package"
            isNews -> NotificationCategory.NEWS_AND_MEDIA to "Matched news or digest signature"
            else -> NotificationCategory.SOCIAL_AND_COMMUNITY to "Classified under Social & Community notifications"
        }

        val priority = categoryOverrides[category] ?: category.defaultPriority
        val action = priorityRules[priority] ?: GlobalFocusRuleAction.MUTE_SILENT
        val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)

        return RustClassificationOutcome(
            category = category,
            priority = priority,
            action = action,
            matchedUrgentBreakthrough = false,
            reason = reason,
            executionMicros = elapsedMicros
        )
    }

    // =========================================================================
    // ENGINE 3: CALL BOUNCER COOLDOWN & REPEAT-CALLER MATCHER (call_bouncer.rs)
    // =========================================================================

    enum class RustCallFilterAction {
        ALLOW_RING_BREAKTHROUGH,
        BOUNCE_AND_DECLINE_CALL
    }

    data class RustCallPolicyConfig(
        val callBouncerEnabled: Boolean = true,
        val repeatCallerWindowMs: Long = REPEAT_CALLER_WINDOW_MS,
        val declineAllCallsRegardless: Boolean = false,
        val strictGamingLockdown: Boolean = true,
        val isGamingModeActive: Boolean = false,
        val allowStarredContacts: Boolean = true,
        val allowRepeatCallersWithin3m: Boolean = true,
        val autoReplyEnabled: Boolean = true
    )

    data class RustCallBounceDecision(
        val normalizedCallerKey: String,
        val filterAction: RustCallFilterAction,
        val dispatchAutoReply: Boolean,
        val updatedLastCallTimestampMs: Long?,
        val updatedLastAutoReplyTimestampMs: Long?,
        val reason: String,
        val executionMicros: Long = 1L
    )

    fun normalizeCallerLookupKey(raw: String): String {
        val trimmed = raw.trim().lowercase(Locale.ROOT)
        val digits = trimmed.filter { it.isDigit() }
        if (digits.length >= 7) {
            return digits.takeLast(9)
        }
        return trimmed
    }

    fun evaluateIncomingCall(
        rawCaller: String,
        isStarredContact: Boolean,
        lastIncomingCallMs: Long?,
        lastOutgoingCallToCallerMs: Long?,
        lastAutoReplyToCallerMs: Long?,
        nowMs: Long = System.currentTimeMillis(),
        policy: RustCallPolicyConfig = RustCallPolicyConfig()
    ): RustCallBounceDecision {
        val startNs = System.nanoTime()
        val key = normalizeCallerLookupKey(rawCaller)

        if (!policy.callBouncerEnabled && !policy.declineAllCallsRegardless) {
            val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
            return RustCallBounceDecision(
                normalizedCallerKey = key,
                filterAction = RustCallFilterAction.ALLOW_RING_BREAKTHROUGH,
                dispatchAutoReply = false,
                updatedLastCallTimestampMs = lastIncomingCallMs,
                updatedLastAutoReplyTimestampMs = lastAutoReplyToCallerMs,
                reason = "Call Bouncer engine disabled — incoming call allowed through",
                executionMicros = elapsedMicros
            )
        }

        if (policy.declineAllCallsRegardless) {
            val sendReply = shouldDispatchAutoReply(
                normalizedKey = key,
                lastOutgoingCallMs = lastOutgoingCallToCallerMs,
                lastAutoReplyMs = lastAutoReplyToCallerMs,
                nowMs = nowMs,
                autoReplyEnabled = policy.autoReplyEnabled
            )
            val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
            return RustCallBounceDecision(
                normalizedCallerKey = key,
                filterAction = RustCallFilterAction.BOUNCE_AND_DECLINE_CALL,
                dispatchAutoReply = sendReply,
                updatedLastCallTimestampMs = nowMs,
                updatedLastAutoReplyTimestampMs = if (sendReply) nowMs else lastAutoReplyToCallerMs,
                reason = "Decline All Calls Regardless lockdown active",
                executionMicros = elapsedMicros
            )
        }

        val gamingOverridesStarred = policy.isGamingModeActive && policy.strictGamingLockdown
        if (isStarredContact && policy.allowStarredContacts && !gamingOverridesStarred) {
            val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
            return RustCallBounceDecision(
                normalizedCallerKey = key,
                filterAction = RustCallFilterAction.ALLOW_RING_BREAKTHROUGH,
                dispatchAutoReply = false,
                updatedLastCallTimestampMs = null,
                updatedLastAutoReplyTimestampMs = lastAutoReplyToCallerMs,
                reason = "Starred priority contact allowed through shield",
                executionMicros = elapsedMicros
            )
        }

        val effectiveRepeatWindowMs = policy.repeatCallerWindowMs.coerceIn(30_000L, 900_000L)
        if (policy.allowRepeatCallersWithin3m && key.isNotEmpty() && key != "unknown") {
            if (lastIncomingCallMs != null && lastIncomingCallMs > 0L &&
                (nowMs - lastIncomingCallMs) <= effectiveRepeatWindowMs
            ) {
                val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
                val windowSec = effectiveRepeatWindowMs / 1_000L
                return RustCallBounceDecision(
                    normalizedCallerKey = key,
                    filterAction = RustCallFilterAction.ALLOW_RING_BREAKTHROUGH,
                    dispatchAutoReply = false,
                    updatedLastCallTimestampMs = null,
                    updatedLastAutoReplyTimestampMs = lastAutoReplyToCallerMs,
                    reason = "Second call within ${windowSec}s repeat-caller emergency window",
                    executionMicros = elapsedMicros
                )
            }
        }

        val sendReply = shouldDispatchAutoReply(
            normalizedKey = key,
            lastOutgoingCallMs = lastOutgoingCallToCallerMs,
            lastAutoReplyMs = lastAutoReplyToCallerMs,
            nowMs = nowMs,
            autoReplyEnabled = policy.autoReplyEnabled
        )
        val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        val windowMins = (effectiveRepeatWindowMs / 60_000L).coerceAtLeast(1L)

        return RustCallBounceDecision(
            normalizedCallerKey = key,
            filterAction = RustCallFilterAction.BOUNCE_AND_DECLINE_CALL,
            dispatchAutoReply = sendReply,
            updatedLastCallTimestampMs = nowMs,
            updatedLastAutoReplyTimestampMs = if (sendReply) nowMs else lastAutoReplyToCallerMs,
            reason = if (sendReply) {
                "Call bounced • Auto-reply dispatched (${windowMins}m cooldown started)"
            } else {
                "Call bounced silently (auto-reply suppressed by cooldown or outgoing guard)"
            },
            executionMicros = elapsedMicros
        )
    }

    fun shouldDispatchAutoReply(
        normalizedKey: String,
        lastOutgoingCallMs: Long?,
        lastAutoReplyMs: Long?,
        nowMs: Long,
        autoReplyEnabled: Boolean
    ): Boolean {
        if (!autoReplyEnabled || normalizedKey.isEmpty() || normalizedKey == "unknown") {
            return false
        }
        if (lastOutgoingCallMs != null && lastOutgoingCallMs > 0L &&
            (nowMs - lastOutgoingCallMs) <= OUTGOING_CALL_EXEMPTION_MS
        ) {
            return false
        }
        if (lastAutoReplyMs != null && lastAutoReplyMs > 0L &&
            (nowMs - lastAutoReplyMs) <= AUTO_REPLY_COOLDOWN_MS
        ) {
            return false
        }
        return true
    }

    // =========================================================================
    // ENGINE 4: BATTERY SAVER & BACKGROUND CADENCE GOVERNOR (battery_saver.rs)
    // =========================================================================

    enum class RustEnginePowerState(val ordinalValue: Int, val displayName: String) {
        NORMAL(0, "Normal"),
        BATTERY_SAVER(1, "Battery Saver");

        companion object {
            fun fromOrdinal(ordinal: Int): RustEnginePowerState = when (ordinal) {
                1 -> BATTERY_SAVER
                else -> NORMAL
            }
        }
    }

    data class RustBatterySaverConfig(
        val autoBatterySaverEnabled: Boolean = true,
        val thresholdPercent: Int = BATTERY_SAVER_THRESHOLD_PERCENT,
        val forceBatterySaver: Boolean = false
    )

    data class RustBackgroundProcessingCadence(
        val gameDetectorPollMs: Long,
        val scheduleWatcherPollMs: Long,
        val foregroundTickerMs: Long,
        val frequencyScalePercent: Int
    ) {
        companion object {
            fun normal() = RustBackgroundProcessingCadence(
                gameDetectorPollMs = NORMAL_GAME_DETECTOR_POLL_MS,
                scheduleWatcherPollMs = NORMAL_SCHEDULE_WATCHER_POLL_MS,
                foregroundTickerMs = NORMAL_FOREGROUND_TICK_MS,
                frequencyScalePercent = NORMAL_FREQUENCY_SCALE_PERCENT
            )

            fun batterySaver() = RustBackgroundProcessingCadence(
                gameDetectorPollMs = BATTERY_SAVER_GAME_DETECTOR_POLL_MS,
                scheduleWatcherPollMs = BATTERY_SAVER_SCHEDULE_WATCHER_POLL_MS,
                foregroundTickerMs = BATTERY_SAVER_FOREGROUND_TICK_MS,
                frequencyScalePercent = BATTERY_SAVER_FREQUENCY_SCALE_PERCENT
            )
        }
    }

    data class RustBatterySaverOutcome(
        val powerState: RustEnginePowerState,
        val batteryPercent: Int,
        val isCharging: Boolean,
        val thresholdPercent: Int,
        val cadence: RustBackgroundProcessingCadence,
        val reason: String,
        val executionMicros: Long = 1L
    )

    fun evaluateBatterySaverState(
        batteryPercent: Int,
        isCharging: Boolean,
        config: RustBatterySaverConfig = RustBatterySaverConfig()
    ): RustBatterySaverOutcome {
        val startNs = System.nanoTime()
        val clampedBattery = batteryPercent.coerceIn(0, 100)
        val clampedThreshold = config.thresholdPercent.coerceIn(1, 100)

        if (config.forceBatterySaver) {
            val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
            return RustBatterySaverOutcome(
                powerState = RustEnginePowerState.BATTERY_SAVER,
                batteryPercent = clampedBattery,
                isCharging = isCharging,
                thresholdPercent = clampedThreshold,
                cadence = RustBackgroundProcessingCadence.batterySaver(),
                reason = "Battery Saver manually forced — background polling reduced to 20% frequency",
                executionMicros = elapsedMicros
            )
        }

        if (!config.autoBatterySaverEnabled) {
            val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
            return RustBatterySaverOutcome(
                powerState = RustEnginePowerState.NORMAL,
                batteryPercent = clampedBattery,
                isCharging = isCharging,
                thresholdPercent = clampedThreshold,
                cadence = RustBackgroundProcessingCadence.normal(),
                reason = "Auto Battery Saver disabled — running full background cadence",
                executionMicros = elapsedMicros
            )
        }

        if (isCharging) {
            val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
            return RustBatterySaverOutcome(
                powerState = RustEnginePowerState.NORMAL,
                batteryPercent = clampedBattery,
                isCharging = true,
                thresholdPercent = clampedThreshold,
                cadence = RustBackgroundProcessingCadence.normal(),
                reason = "Device charging — full background processing cadence active",
                executionMicros = elapsedMicros
            )
        }

        if (clampedBattery < clampedThreshold) {
            val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
            return RustBatterySaverOutcome(
                powerState = RustEnginePowerState.BATTERY_SAVER,
                batteryPercent = clampedBattery,
                isCharging = false,
                thresholdPercent = clampedThreshold,
                cadence = RustBackgroundProcessingCadence.batterySaver(),
                reason = "Battery below ${clampedThreshold}% threshold — Battery Saver active (background frequency reduced by 80%)",
                executionMicros = elapsedMicros
            )
        }

        val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        return RustBatterySaverOutcome(
            powerState = RustEnginePowerState.NORMAL,
            batteryPercent = clampedBattery,
            isCharging = false,
            thresholdPercent = clampedThreshold,
            cadence = RustBackgroundProcessingCadence.normal(),
            reason = "Battery at or above ${clampedThreshold}% — normal background processing cadence",
            executionMicros = elapsedMicros
        )
    }

    // =========================================================================
    // EMBEDDED PORTABLE RUST CRATE SOURCE PREVIEWS FOR IN-APP INSPECTOR
    // =========================================================================

    val FOCUS_FSM_RS_SNIPPET = """
// /rust_core/src/focus_fsm.rs
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
#[repr(u8)]
pub enum FocusMode {
    Off = 0, DoNotDisturb = 1, Gaming = 2,
    Work = 3, Sleep = 4, Cinema = 5,
}

pub fn step_focus_state_machine(
    current: &FocusEngineState,
    event: FocusEvent,
) -> TransitionOutcome {
    // Pure algebraic transition:
    // ManualSetMode | QuickTileToggle | ForegroundAppObserved
    // ConfirmPendingGamePrompt | DeclinePendingGamePrompt
    // EvaluateScheduleBoundary | BatteryLevelObserved
    // -> TransitionOutcome { state, commands, summary }
}
""".trimIndent()

    val NOTIF_CLASSIFIER_RS_SNIPPET = """
// /rust_core/src/notif_classifier.rs
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
#[repr(u8)]
pub enum NotificationCategory {
    SecurityAndUrgent = 0, DirectMessages = 1, WorkAndCalendar = 2,
    SocialAndCommunity = 3, NewsAndMedia = 4, PromotionsAndDeals = 5,
}

pub fn classify_and_evaluate_notification(
    package_name: &str, title: &str, body: &str,
    rules: &PriorityRuleTable,
    category_priority_override: Option<PriorityLevel>,
) -> ClassificationOutcome { /* P1..P4 -> AllowAll | MuteSilent | HideCompletely */ }
""".trimIndent()

    val CALL_BOUNCER_RS_SNIPPET = """
// /rust_core/src/call_bouncer.rs
pub const REPEAT_CALLER_WINDOW_MS: i64 = 180_000;    // 3m breakthrough
pub const AUTO_REPLY_COOLDOWN_MS: i64 = 180_000;     // 3m reply cooldown
pub const OUTGOING_CALL_EXEMPTION_MS: i64 = 600_000; // 10m dial guard

pub fn evaluate_incoming_call(
    raw_caller: &str, is_starred_contact: bool,
    last_incoming_call_ms: Option<i64>,
    last_outgoing_call_to_caller_ms: Option<i64>,
    last_auto_reply_to_caller_ms: Option<i64>,
    now_ms: i64, policy: &CallPolicyConfig,
) -> CallBounceDecision { /* E.164 trailing-9 key + breakthrough + cooldown */ }
""".trimIndent()

    // =========================================================================
    // ENGINE 5: WEEKLY ANALYTICS & SCHEDULE ALARM ENGINE (analytics_scheduler.rs)
    // =========================================================================

    private const val MS_PER_MINUTE = 60_000L
    private const val MS_PER_DAY = 86_400_000L

    data class RustWeeklyShieldMetricsOutcome(
        val totalSilencedNotifications: Int,
        val totalDeclinedCalls: Int,
        val peakDayIndex: Int,
        val peakDayTotal: Int,
        val averageSilencedPerDay: Float,
        val averageCallsPerDay: Float,
        val executionMicros: Long = 1L
    )

    data class RustGamingComparisonOutcome(
        val thisWeekTotalMinutes: Int,
        val lastWeekTotalMinutes: Int,
        val deltaMinutes: Int,
        val deltaPercentage: Float,
        val peakDayIndex: Int,
        val peakDayMinutes: Int,
        val averageDailyMinutesThisWeek: Float,
        val executionMicros: Long = 1L
    )

    fun aggregateWeeklyShieldMetrics(
        silencedByDay: IntArray,
        callsByDay: IntArray
    ): RustWeeklyShieldMetricsOutcome {
        val startNs = System.nanoTime()
        var sumNotifs = 0
        var sumCalls = 0
        var maxTotal = 0
        var peakIdx = -1

        val count = minOf(7, silencedByDay.size, callsByDay.size)
        for (i in 0 until count) {
            val n = silencedByDay[i].coerceAtLeast(0)
            val c = callsByDay[i].coerceAtLeast(0)
            sumNotifs += n
            sumCalls += c
            val dayTotal = n + c
            if (dayTotal > maxTotal) {
                maxTotal = dayTotal
                peakIdx = i
            }
        }

        val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        return RustWeeklyShieldMetricsOutcome(
            totalSilencedNotifications = sumNotifs,
            totalDeclinedCalls = sumCalls,
            peakDayIndex = peakIdx,
            peakDayTotal = maxTotal,
            averageSilencedPerDay = sumNotifs / 7f,
            averageCallsPerDay = sumCalls / 7f,
            executionMicros = elapsedMicros
        )
    }

    fun aggregateGamingComparisonMetrics(
        thisWeekMins: IntArray,
        lastWeekMins: IntArray
    ): RustGamingComparisonOutcome {
        val startNs = System.nanoTime()
        var sumThis = 0
        var sumLast = 0
        var peakMins = 0
        var peakIdx = -1

        val count = minOf(7, thisWeekMins.size, lastWeekMins.size)
        for (i in 0 until count) {
            val cur = thisWeekMins[i].coerceAtLeast(0)
            val prev = lastWeekMins[i].coerceAtLeast(0)
            sumThis += cur
            sumLast += prev
            if (cur > peakMins) {
                peakMins = cur
                peakIdx = i
            }
        }

        val deltaMins = sumThis - sumLast
        val deltaPct = when {
            sumLast > 0 -> (deltaMins.toFloat() / sumLast.toFloat()) * 100f
            sumThis > 0 -> 100f
            else -> 0f
        }

        val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        return RustGamingComparisonOutcome(
            thisWeekTotalMinutes = sumThis,
            lastWeekTotalMinutes = sumLast,
            deltaMinutes = deltaMins,
            deltaPercentage = deltaPct,
            peakDayIndex = peakIdx,
            peakDayMinutes = peakMins,
            averageDailyMinutesThisWeek = sumThis / 7f,
            executionMicros = elapsedMicros
        )
    }

    fun computeNextScheduleAlarmOffsetMs(
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        activeDaysMask: Int,
        currentDayOfWeek: Int,
        currentHour: Int,
        currentMinute: Int,
        currentSecond: Int,
        currentMillis: Int,
        isCurrentlyInWindow: Boolean
    ): Long? {
        if (activeDaysMask == 0 || currentDayOfWeek !in 1..7) return null
        val startMins = startHour.coerceIn(0, 23).toLong() * 60L + startMinute.coerceIn(0, 59).toLong()
        val endMins = endHour.coerceIn(0, 23).toLong() * 60L + endMinute.coerceIn(0, 59).toLong()
        if (startMins == endMins) return null

        val nowOfDayMs = currentHour.coerceIn(0, 23).toLong() * 3_600_000L +
            currentMinute.coerceIn(0, 59).toLong() * MS_PER_MINUTE +
            currentSecond.coerceIn(0, 59).toLong() * 1_000L +
            currentMillis.coerceIn(0, 999).toLong()

        if (isCurrentlyInWindow) {
            val endOfDayMs = endMins * MS_PER_MINUTE
            val offset = if (endOfDayMs > nowOfDayMs) {
                endOfDayMs - nowOfDayMs
            } else {
                (MS_PER_DAY - nowOfDayMs) + endOfDayMs
            }
            return offset.coerceAtLeast(1_000L)
        }

        val startOfDayMs = startMins * MS_PER_MINUTE
        for (dayOffset in 0..7L) {
            val candidateDowIdx = (((currentDayOfWeek - 1) + dayOffset.toInt()) % 7)
            val dayBit = 1 shl candidateDowIdx
            if ((activeDaysMask and dayBit) == 0) continue
            val offsetMs = dayOffset * MS_PER_DAY + (startOfDayMs - nowOfDayMs)
            if (offsetMs > 1_000L) {
                return offsetMs
            }
        }
        return null
    }

    val BATTERY_SAVER_RS_SNIPPET = """
// /rust_core/src/battery_saver.rs
pub const BATTERY_SAVER_THRESHOLD_PERCENT: u8 = 20;
pub const NORMAL_GAME_DETECTOR_POLL_MS: u64 = 1_000;       // -> 5_000ms (<20%)
pub const NORMAL_SCHEDULE_WATCHER_POLL_MS: u64 = 15_000;   // -> 60_000ms (<20%)
pub const NORMAL_FOREGROUND_TICK_MS: u64 = 1_000;          // -> 5_000ms (<20%)

#[repr(u8)]
pub enum EnginePowerState { Normal = 0, BatterySaver = 1 }

pub fn evaluate_battery_saver_state(
    battery_percent: u8,
    is_charging: bool,
    config: &BatterySaverConfig,
) -> BatterySaverOutcome {
    // battery_percent < 20 && !is_charging -> EnginePowerState::BatterySaver
    // Reduces background polling frequency by 80% (20% cadence scale)
}
""".trimIndent()

    // =========================================================================
    // ENGINE 6: APP USAGE STATISTICS & ACTIVE FOCUS HOURS (usage_stats.rs)
    // =========================================================================

    data class RustUsageSessionRecord(
        val mode: FocusProfile,
        val durationMinutes: Int,
        val timestampMs: Long,
        val alertsSilenced: Int = 0,
        val callsDeclined: Int = 0
    )

    data class RustModeUsageBreakdown(
        val dndMinutes: Int = 0,
        val gamingMinutes: Int = 0,
        val workMinutes: Int = 0,
        val sleepMinutes: Int = 0,
        val cinemaMinutes: Int = 0
    ) {
        fun minutesFor(profile: FocusProfile): Int = when (profile) {
            FocusProfile.DO_NOT_DISTURB -> dndMinutes
            FocusProfile.GAMING -> gamingMinutes
            FocusProfile.WORK -> workMinutes
            FocusProfile.SLEEP -> sleepMinutes
            FocusProfile.CINEMA -> cinemaMinutes
            FocusProfile.OFF -> 0
        }

        fun topProfile(): FocusProfile {
            val entries = listOf(
                FocusProfile.DO_NOT_DISTURB to dndMinutes,
                FocusProfile.GAMING to gamingMinutes,
                FocusProfile.WORK to workMinutes,
                FocusProfile.SLEEP to sleepMinutes,
                FocusProfile.CINEMA to cinemaMinutes
            )
            val best = entries.maxByOrNull { it.second }
            return if (best != null && best.second > 0) best.first else FocusProfile.OFF
        }
    }

    data class RustAppUsageStatsSnapshot(
        val totalActiveFocusMinutes: Long = 0L,
        val activeFocusHours: Double = 0.0,
        val todayFocusMinutes: Int = 0,
        val totalSessions: Int = 0,
        val averageSessionMinutes: Int = 0,
        val longestSessionMinutes: Int = 0,
        val currentStreakDays: Int = 0,
        val activeDaysCount: Int = 0,
        val topFocusMode: FocusProfile = FocusProfile.OFF,
        val totalDistractionsBlocked: Long = 0L,
        val modeBreakdown: RustModeUsageBreakdown = RustModeUsageBreakdown(),
        val executionMicros: Long = 1L,
        val isNativeJniSource: Boolean = false
    )

    private val usageSessionsLock = Any()
    private val usageSessionsStore = mutableListOf<RustUsageSessionRecord>()

    fun syncUsageSessions(records: List<RustUsageSessionRecord>): Int {
        synchronized(usageSessionsLock) {
            usageSessionsStore.clear()
            for (rec in records) {
                if (rec.mode != FocusProfile.OFF && rec.durationMinutes > 0) {
                    usageSessionsStore.add(rec)
                }
            }
            return usageSessionsStore.size
        }
    }

    fun recordUsageSession(record: RustUsageSessionRecord): Int {
        synchronized(usageSessionsLock) {
            if (record.mode != FocusProfile.OFF && record.durationMinutes > 0) {
                usageSessionsStore.add(record)
            }
            return usageSessionsStore.size
        }
    }

    fun resetUsageStatistics() {
        synchronized(usageSessionsLock) {
            usageSessionsStore.clear()
        }
    }

    fun getUsageStatisticsSnapshot(
        nowMs: Long = System.currentTimeMillis(),
        liveActiveMinutes: Int = 0,
        liveActiveMode: FocusProfile = FocusProfile.OFF
    ): RustAppUsageStatsSnapshot {
        val snapshotCopy = synchronized(usageSessionsLock) { usageSessionsStore.toList() }
        return computeUsageStatistics(
            records = snapshotCopy,
            nowMs = nowMs,
            liveActiveMinutes = liveActiveMinutes,
            liveActiveMode = liveActiveMode
        )
    }

    fun computeUsageStatistics(
        records: List<RustUsageSessionRecord>,
        nowMs: Long = System.currentTimeMillis(),
        liveActiveMinutes: Int = 0,
        liveActiveMode: FocusProfile = FocusProfile.OFF
    ): RustAppUsageStatsSnapshot {
        val startNs = System.nanoTime()
        val todayDay = Math.floorDiv(nowMs, MS_PER_DAY)

        var totalMins = 0L
        var todayMins = 0
        var totalSessions = 0
        var longestMins = 0
        var totalBlocked = 0L
        var dndMins = 0
        var gamingMins = 0
        var workMins = 0
        var sleepMins = 0
        var cinemaMins = 0
        val activeDays = HashSet<Long>()

        for (rec in records) {
            if (rec.mode == FocusProfile.OFF || rec.durationMinutes <= 0) continue
            totalSessions++
            totalMins += rec.durationMinutes.toLong()
            if (rec.durationMinutes > longestMins) longestMins = rec.durationMinutes
            val recDay = Math.floorDiv(rec.timestampMs, MS_PER_DAY)
            activeDays.add(recDay)
            if (recDay == todayDay) {
                todayMins += rec.durationMinutes
            }
            when (rec.mode) {
                FocusProfile.DO_NOT_DISTURB -> dndMins += rec.durationMinutes
                FocusProfile.GAMING -> gamingMins += rec.durationMinutes
                FocusProfile.WORK -> workMins += rec.durationMinutes
                FocusProfile.SLEEP -> sleepMins += rec.durationMinutes
                FocusProfile.CINEMA -> cinemaMins += rec.durationMinutes
                FocusProfile.OFF -> {}
            }
            totalBlocked += rec.alertsSilenced.coerceAtLeast(0).toLong() +
                rec.callsDeclined.coerceAtLeast(0).toLong()
        }

        val safeLiveMins = liveActiveMinutes.coerceAtLeast(0)
        if (safeLiveMins > 0 && liveActiveMode != FocusProfile.OFF) {
            totalMins += safeLiveMins.toLong()
            todayMins += safeLiveMins
            if (safeLiveMins > longestMins) longestMins = safeLiveMins
            activeDays.add(todayDay)
            when (liveActiveMode) {
                FocusProfile.DO_NOT_DISTURB -> dndMins += safeLiveMins
                FocusProfile.GAMING -> gamingMins += safeLiveMins
                FocusProfile.WORK -> workMins += safeLiveMins
                FocusProfile.SLEEP -> sleepMins += safeLiveMins
                FocusProfile.CINEMA -> cinemaMins += safeLiveMins
                FocusProfile.OFF -> {}
            }
        }

        var streak = 0
        var cursor: Long? = when {
            activeDays.contains(todayDay) -> todayDay
            activeDays.contains(todayDay - 1L) -> todayDay - 1L
            else -> null
        }
        while (cursor != null && activeDays.contains(cursor)) {
            streak++
            cursor -= 1L
        }

        val completedMins = (totalMins - if (liveActiveMode != FocusProfile.OFF) safeLiveMins.toLong() else 0L)
            .coerceAtLeast(0L)
        val avgSessionMins = when {
            totalSessions > 0 -> (completedMins / totalSessions.toLong()).toInt()
            safeLiveMins > 0 -> safeLiveMins
            else -> 0
        }

        val breakdown = RustModeUsageBreakdown(
            dndMinutes = dndMins,
            gamingMinutes = gamingMins,
            workMinutes = workMins,
            sleepMinutes = sleepMins,
            cinemaMinutes = cinemaMins
        )
        val hoursX100 = (totalMins * 100L) / 60L
        val elapsedMicros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)

        return RustAppUsageStatsSnapshot(
            totalActiveFocusMinutes = totalMins,
            activeFocusHours = hoursX100 / 100.0,
            todayFocusMinutes = todayMins,
            totalSessions = totalSessions,
            averageSessionMinutes = avgSessionMins,
            longestSessionMinutes = longestMins,
            currentStreakDays = streak,
            activeDaysCount = activeDays.size,
            topFocusMode = breakdown.topProfile(),
            totalDistractionsBlocked = totalBlocked,
            modeBreakdown = breakdown,
            executionMicros = elapsedMicros,
            isNativeJniSource = false
        )
    }

    val ANALYTICS_SCHEDULER_RS_SNIPPET = """
// /rust_core/src/analytics_scheduler.rs
pub fn aggregate_weekly_shield_metrics(
    silenced_by_day: &[u32; 7], calls_by_day: &[u32; 7],
) -> WeeklyShieldMetricsOutcome { /* Zero-GC 7-day peak & avg aggregation */ }

pub fn aggregate_gaming_comparison_metrics(
    this_week_mins: &[u32; 7], last_week_mins: &[u32; 7],
) -> GamingWeeklyComparisonOutcome { /* 14-day delta % & peak day math */ }

pub fn compute_next_schedule_alarm_offset_ms(
    start_hour: u8, start_minute: u8, end_hour: u8, end_minute: u8,
    active_days_mask: u8, current_day_of_week: u8, ...
) -> Option<i64> { /* Exact next Doze-safe AlarmManager boundary offset */ }
""".trimIndent()

    val USAGE_STATS_RS_SNIPPET = """
// /rust_core/src/usage_stats.rs
pub struct UsageStatsTracker { sessions: Vec<UsageSessionRecord> }

pub fn compute_usage_statistics(
    records: &[UsageSessionRecord],
    now_ms: i64,
    live_active_minutes: u32,
    live_active_mode_ordinal: u8,
) -> AppUsageStatsSnapshot {
    // Computes active_focus_hours_x100, today_focus_minutes,
    // current_streak_days, longest/avg session, per-mode breakdown,
    // and total_distractions_blocked -> JNI wire payload for Compose UI
}
""".trimIndent()
}
