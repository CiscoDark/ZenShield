package com.example

import com.example.core.DurationOption
import com.example.core.FocusProfile
import com.example.core.FocusStateManager
import com.example.ui.CINEMA_DURATION_PRESETS
import org.junit.Assert.*
import org.junit.Test

/**
 * Local unit tests verifying core Sentinel & Cinema Mode configuration logic.
 */
class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun cinemaMode_presetsAndProfileConfigurationAreValid() {
        assertEquals("Cinema", FocusProfile.CINEMA.displayName)
        assertEquals(120L, DurationOption.FOR_TWO_HOURS.durationMinutes)
        assertEquals(150L, DurationOption.FOR_TWO_AND_HALF_HOURS.durationMinutes)
        assertEquals(180L, DurationOption.FOR_THREE_HOURS.durationMinutes)

        val labels = CINEMA_DURATION_PRESETS.map { it.label }
        assertTrue(labels.contains("2h"))
        assertTrue(labels.contains("2.5h"))
        assertTrue(labels.contains("3h"))
        assertTrue(FocusStateManager.DEFAULT_CINEMA_AUTO_REPLY.contains("movie theater", ignoreCase = true))
    }

    @Test
    fun gamingActivationPrompt_defaultCountdownAndStateAreValid() {
        assertEquals(5, FocusStateManager.GAME_CONFIRMATION_COUNTDOWN_SECONDS)
        val prompt = com.example.ui.GamingActivationPromptState(
            packageName = "com.activision.callofduty.shooter",
            gameLabel = "Call of Duty Mobile"
        )
        assertEquals(5, prompt.remainingSeconds)
        assertEquals(5, prompt.totalSeconds)
    }

    @Test
    fun gamingWeeklyComparison_durationFormattingAndSummaryAreValid() {
        assertEquals("45m", com.example.ui.formatGamingDurationMinutes(45))
        assertEquals("2h 0m", com.example.ui.formatGamingDurationMinutes(120))
        assertEquals("2h 30m", com.example.ui.formatGamingDurationMinutes(150))
    }

    @Test
    fun sleepSchedule_defaultsAndOvernightConfigurationAreValid() {
        val defaultState = com.example.core.FocusSessionState()
        assertFalse(defaultState.sleepScheduleEnabled)
        assertEquals(22, defaultState.sleepScheduleStartHour)
        assertEquals(30, defaultState.sleepScheduleStartMinute)
        assertEquals(7, defaultState.sleepScheduleEndHour)
        assertEquals(0, defaultState.sleepScheduleEndMinute)
        assertEquals(7, defaultState.sleepScheduleDays.size)
        assertEquals(
            com.example.core.FocusSessionState.DEFAULT_SLEEP_DAYS,
            defaultState.sleepScheduleDays
        )
    }

    @Test
    fun notificationCategorization_andPriorityLevelRulesAreValid() {
        val defaultState = com.example.core.FocusSessionState()
        assertTrue(defaultState.globalFocusRulesEnabled)
        assertEquals(
            com.example.core.GlobalFocusRuleAction.ALLOW_ALL,
            defaultState.priorityLevelRules[com.example.core.NotificationPriorityLevel.CRITICAL]
        )
        assertEquals(
            com.example.core.GlobalFocusRuleAction.MUTE_SILENT,
            defaultState.priorityLevelRules[com.example.core.NotificationPriorityLevel.HIGH]
        )
        assertEquals(
            com.example.core.GlobalFocusRuleAction.HIDE_COMPLETELY,
            defaultState.priorityLevelRules[com.example.core.NotificationPriorityLevel.MEDIUM]
        )
        assertEquals(
            com.example.core.GlobalFocusRuleAction.HIDE_COMPLETELY,
            defaultState.priorityLevelRules[com.example.core.NotificationPriorityLevel.LOW]
        )
        assertEquals(
            com.example.core.NotificationPriorityLevel.CRITICAL,
            defaultState.categoryPriorityOverrides[com.example.core.NotificationCategory.SECURITY_AND_URGENT]
        )
        assertEquals(
            com.example.core.NotificationPriorityLevel.LOW,
            defaultState.categoryPriorityOverrides[com.example.core.NotificationCategory.PROMOTIONS_AND_DEALS]
        )
    }

    @Test
    fun gamingModeSessionSuppression_andHeadsUpPromptActionsAreValid() {
        val initialState = com.example.core.FocusSessionState()
        assertNull(initialState.activeGamePackage)
        assertNull(initialState.declinedGamePackageForSession)
        assertFalse(initialState.manuallyDismissedGamingWhilstInGame)
        assertFalse(initialState.isPendingGamePreview)

        val suppressedState = initialState.copy(
            activeGamePackage = "com.supercell.clashofclans",
            declinedGamePackageForSession = "com.supercell.clashofclans",
            manuallyDismissedGamingWhilstInGame = true
        )
        assertEquals("com.supercell.clashofclans", suppressedState.declinedGamePackageForSession)
        assertTrue(suppressedState.manuallyDismissedGamingWhilstInGame)

        assertEquals(9002, com.example.ui.GamingModePopupManager.PROMPT_NOTIFICATION_ID)
        assertEquals(
            "com.example.zenshield.ACTION_CONFIRM_GAME_PROMPT",
            com.example.services.ZenShieldForegroundService.ACTION_CONFIRM_GAME_PROMPT
        )
        assertEquals(
            "com.example.zenshield.ACTION_DECLINE_GAME_PROMPT",
            com.example.services.ZenShieldForegroundService.ACTION_DECLINE_GAME_PROMPT
        )

        val m3Banner = com.example.ui.GamingPopupBannerState()
        assertEquals("Gaming Mode Active", m3Banner.title)
        assertEquals(0xFFA8C7FA, m3Banner.accentColorHex)
    }

    @Test
    fun quickSettingsTiles_gamingAndSleepDirectToggleLogicIsValid() {
        // Gaming Mode Quick Settings Tile toggles GAMING on from OFF or any other profile, and OFF when already GAMING
        assertEquals(
            FocusProfile.GAMING,
            com.example.services.GamingModeTileService.computeToggledGamingProfile(FocusProfile.OFF)
        )
        assertEquals(
            FocusProfile.GAMING,
            com.example.services.GamingModeTileService.computeToggledGamingProfile(FocusProfile.SLEEP)
        )
        assertEquals(
            FocusProfile.OFF,
            com.example.services.GamingModeTileService.computeToggledGamingProfile(FocusProfile.GAMING)
        )

        // Sleep Mode Quick Settings Tile toggles SLEEP on from OFF or any other profile, and OFF when already SLEEP
        assertEquals(
            FocusProfile.SLEEP,
            com.example.services.SleepModeTileService.computeToggledSleepProfile(FocusProfile.OFF)
        )
        assertEquals(
            FocusProfile.SLEEP,
            com.example.services.SleepModeTileService.computeToggledSleepProfile(FocusProfile.GAMING)
        )
        assertEquals(
            FocusProfile.OFF,
            com.example.services.SleepModeTileService.computeToggledSleepProfile(FocusProfile.SLEEP)
        )
    }

    @Test
    fun focusSessionHistory_roomSeedAndRechartsAggregationAreValid() {
        val seedSessions = com.example.core.FocusSessionHistoryRepository.buildRealisticSeedSessions()
        assertTrue(seedSessions.isNotEmpty())

        val modeAllocations = com.example.core.FocusSessionHistoryRepository.aggregateByMode(seedSessions)
        assertEquals(5, modeAllocations.size)
        assertTrue(modeAllocations.all { it.totalMinutes > 0 && it.sessionCount > 0 })

        val dailyBreakdown = com.example.core.FocusSessionHistoryRepository.aggregateDailyBreakdown(seedSessions)
        assertEquals(7, dailyBreakdown.size)
        assertTrue(dailyBreakdown.last().isToday)
        assertEquals(
            seedSessions.sumOf { it.durationMinutes },
            modeAllocations.sumOf { it.totalMinutes }
        )
    }

    @Test
    fun rustCoreEngine_fsmClassifierAndCallBouncerAreValid() {
        // 1. Engine 1: Focus FSM manual turn-off while in game suppresses re-activation until exit
        val initialFsm = com.example.core.SentinalRustCoreBridge.RustFocusEngineState(
            activeMode = FocusProfile.GAMING,
            activeGamePackage = "com.supercell.clashofclans",
            sessionStartMs = 1_000_000L
        )
        val afterManualOff = com.example.core.SentinalRustCoreBridge.stepFocusStateMachine(
            current = initialFsm,
            event = com.example.core.SentinalRustCoreBridge.RustFocusEvent.ManualSetMode(
                targetMode = FocusProfile.OFF,
                nowMs = 2_200_000L
            )
        )
        assertEquals(FocusProfile.OFF, afterManualOff.state.activeMode)
        assertTrue(afterManualOff.state.manuallyDismissedGamingWhilstInGame)
        assertEquals("com.supercell.clashofclans", afterManualOff.state.declinedGamePackageForSession)

        // Same game still in foreground -> suppressed
        val sameGamePoll = com.example.core.SentinalRustCoreBridge.stepFocusStateMachine(
            current = afterManualOff.state,
            event = com.example.core.SentinalRustCoreBridge.RustFocusEvent.ForegroundAppObserved(
                packageName = "com.supercell.clashofclans",
                isGame = true,
                nowMs = 2_205_000L
            )
        )
        assertEquals(FocusProfile.OFF, sameGamePoll.state.activeMode)
        assertTrue(sameGamePoll.commands.isEmpty())

        // 2. Engine 2: Notification Priority Classifier (2FA OTP vs Promo)
        val otpOutcome = com.example.core.SentinalRustCoreBridge.classifyAndEvaluateNotification(
            packageName = "com.google.android.apps.authenticator2",
            title = "Security Verification Code",
            body = "Your one-time OTP code is 491-820"
        )
        assertEquals(com.example.core.NotificationCategory.SECURITY_AND_URGENT, otpOutcome.category)
        assertEquals(com.example.core.NotificationPriorityLevel.CRITICAL, otpOutcome.priority)
        assertEquals(com.example.core.GlobalFocusRuleAction.ALLOW_ALL, otpOutcome.action)

        val promoOutcome = com.example.core.SentinalRustCoreBridge.classifyAndEvaluateNotification(
            packageName = "com.amazon.mShop.android.shopping",
            title = "50% OFF Flash Sale",
            body = "Use coupon code SAVE50 tonight"
        )
        assertEquals(com.example.core.NotificationCategory.PROMOTIONS_AND_DEALS, promoOutcome.category)
        assertEquals(com.example.core.NotificationPriorityLevel.LOW, promoOutcome.priority)
        assertEquals(com.example.core.GlobalFocusRuleAction.HIDE_COMPLETELY, promoOutcome.action)

        // 3. Engine 3: Call Bouncer E.164 normalization, 180s repeat breakthrough, and 600s outgoing guard
        val firstCall = com.example.core.SentinalRustCoreBridge.evaluateIncomingCall(
            rawCaller = "+1 (415) 555-0199",
            isStarredContact = false,
            lastIncomingCallMs = null,
            lastOutgoingCallToCallerMs = null,
            lastAutoReplyToCallerMs = null,
            nowMs = 1_000_000L
        )
        assertEquals("155550199", firstCall.normalizedCallerKey)
        assertEquals(
            com.example.core.SentinalRustCoreBridge.RustCallFilterAction.BOUNCE_AND_DECLINE_CALL,
            firstCall.filterAction
        )
        assertTrue(firstCall.dispatchAutoReply)

        val secondCallWithin3m = com.example.core.SentinalRustCoreBridge.evaluateIncomingCall(
            rawCaller = "415-555-0199",
            isStarredContact = false,
            lastIncomingCallMs = firstCall.updatedLastCallTimestampMs,
            lastOutgoingCallToCallerMs = null,
            lastAutoReplyToCallerMs = firstCall.updatedLastAutoReplyTimestampMs,
            nowMs = 1_090_000L
        )
        assertEquals(
            com.example.core.SentinalRustCoreBridge.RustCallFilterAction.ALLOW_RING_BREAKTHROUGH,
            secondCallWithin3m.filterAction
        )
        assertFalse(secondCallWithin3m.dispatchAutoReply)
    }

    @Test
    fun rustJniBridge_interfacesAndWireCodecAreValid() {
        val client = com.example.core.jni.SentinalRustEngineClient.getInstance()
        val fsmInterface: com.example.core.jni.RustFocusStateMachineInterface = client
        val notifInterface: com.example.core.jni.RustNotificationClassifierInterface = client
        val callInterface: com.example.core.jni.RustCallBouncerInterface = client

        // 1. Focus State Machine interface & JNI wire codec round-trip
        val baseState = com.example.core.SentinalRustCoreBridge.RustFocusEngineState(
            activeMode = FocusProfile.GAMING,
            activeGamePackage = "com.miHoYo.GenshinImpact",
            sessionStartMs = 5_000_000L
        )
        val transition = fsmInterface.stepStateMachine(
            current = baseState,
            event = com.example.core.SentinalRustCoreBridge.RustFocusEvent.ManualSetMode(
                targetMode = FocusProfile.OFF,
                nowMs = 6_800_000L
            )
        )
        val encodedFsmWire = com.example.core.jni.SentinalRustJniWireCodec.encodeTransitionOutcomeToWire(transition)
        val decodedFsm = com.example.core.jni.SentinalRustJniWireCodec.decodeTransitionOutcomeFromWire(
            baseState = baseState,
            wirePayload = encodedFsmWire
        )
        assertEquals(FocusProfile.OFF, decodedFsm.state.activeMode)
        assertTrue(decodedFsm.state.manuallyDismissedGamingWhilstInGame)
        assertEquals("com.miHoYo.GenshinImpact", decodedFsm.state.declinedGamePackageForSession)
        assertEquals(transition.commands.size, decodedFsm.commands.size)

        // 2. Notification Classifier interface & JNI wire codec round-trip
        val classification = notifInterface.classifyAndEvaluateNotification(
            packageName = "com.Slack",
            title = "#prod-incidents",
            body = "URGENT: PagerDuty deployment alert"
        )
        val encodedNotifWire = com.example.core.jni.SentinalRustJniWireCodec.encodeClassificationOutcomeToWire(classification)
        val decodedNotif = com.example.core.jni.SentinalRustJniWireCodec.decodeClassificationOutcomeFromWire(encodedNotifWire)
        assertEquals(com.example.core.NotificationCategory.SECURITY_AND_URGENT, decodedNotif.category)
        assertEquals(com.example.core.NotificationPriorityLevel.CRITICAL, decodedNotif.priority)
        assertEquals(com.example.core.GlobalFocusRuleAction.ALLOW_ALL, decodedNotif.action)
        assertTrue(decodedNotif.matchedUrgentBreakthrough)

        // 3. Call Bouncer interface & JNI wire codec round-trip
        val callDecision = callInterface.evaluateIncomingCall(
            rawCaller = "+1 (415) 555-0199",
            isStarredContact = false,
            lastIncomingCallMs = null,
            lastOutgoingCallToCallerMs = null,
            lastAutoReplyToCallerMs = null,
            nowMs = 9_000_000L
        )
        val encodedCallWire = com.example.core.jni.SentinalRustJniWireCodec.encodeCallBounceDecisionToWire(callDecision)
        val decodedCall = com.example.core.jni.SentinalRustJniWireCodec.decodeCallBounceDecisionFromWire(encodedCallWire)
        assertEquals("155550199", decodedCall.normalizedCallerKey)
        assertEquals(callDecision.filterAction, decodedCall.filterAction)
        assertTrue(decodedCall.dispatchAutoReply)
    }

    @Test
    fun reactiveRoomDaoFlow_automaticallyRecomputesBarAndLineChartSeriesOnInsert() = kotlinx.coroutines.runBlocking {
        val backingFlow = kotlinx.coroutines.flow.MutableStateFlow<List<com.example.core.FocusSessionHistoryEntity>>(emptyList())
        val fakeDao = object : com.example.core.FocusSessionHistoryDao {
            private var nextId = 1L
            override fun getAllSessionsFlow(): kotlinx.coroutines.flow.Flow<List<com.example.core.FocusSessionHistoryEntity>> = backingFlow
            override fun getSessionsByProfileFlow(profileId: String) = backingFlow
            override fun getSessionsSinceFlow(sinceMillis: Long) = backingFlow
            override suspend fun getSessionCount(): Int = backingFlow.value.size
            override suspend fun insertSession(session: com.example.core.FocusSessionHistoryEntity): Long {
                val id = nextId++
                backingFlow.value = listOf(session.copy(id = id)) + backingFlow.value
                return id
            }
            override suspend fun insertSessions(sessions: List<com.example.core.FocusSessionHistoryEntity>) {
                backingFlow.value = sessions + backingFlow.value
            }
            override suspend fun deleteSessionById(id: Long) {
                backingFlow.value = backingFlow.value.filterNot { it.id == id }
            }
            override suspend fun clearAllSessions() {
                backingFlow.value = emptyList()
            }
        }

        val repository = com.example.core.FocusSessionHistoryRepository(fakeDao)
        val nowMs = System.currentTimeMillis()

        // Initially empty -> 0 minutes across all charts
        val initialSessions = backingFlow.value
        assertEquals(0, com.example.core.FocusSessionHistoryRepository.aggregateByMode(initialSessions).sumOf { it.totalMinutes })
        assertEquals(0, com.example.core.FocusSessionHistoryRepository.aggregateGamingWeeklyComparison(initialSessions, nowMs).thisWeekTotalMinutes)
        assertEquals(0, com.example.core.FocusSessionHistoryRepository.aggregateWeeklyShieldSummary(initialSessions, nowMs).totalDeclinedCalls)

        // Insert a new 45-minute Gaming session with 3 declined calls and 9 silenced alerts
        repository.logSession(
            profile = FocusProfile.GAMING,
            startTimeMillis = nowMs - 45 * 60_000L,
            endTimeMillis = nowMs,
            durationMinutesOverride = 45,
            triggerSource = "Manual",
            callsDeclined = 3,
            alertsSilenced = 9
        )

        val updatedSessions = backingFlow.value
        assertEquals(1, updatedSessions.size)

        val modeAllocations = com.example.core.FocusSessionHistoryRepository.aggregateByMode(updatedSessions)
        val gamingAlloc = modeAllocations.first { it.profile == FocusProfile.GAMING }
        assertEquals(45, gamingAlloc.totalMinutes)
        assertEquals(3, gamingAlloc.totalCallsDeclined)
        assertEquals(9, gamingAlloc.totalAlertsSilenced)

        val dailyBreakdown = com.example.core.FocusSessionHistoryRepository.aggregateDailyBreakdown(updatedSessions, nowMs)
        assertEquals(45, dailyBreakdown.last().totalMinutes)

        val gamingComparison = com.example.core.FocusSessionHistoryRepository.aggregateGamingWeeklyComparison(updatedSessions, nowMs)
        assertEquals(45, gamingComparison.thisWeekTotalMinutes)

        val shieldSummary = com.example.core.FocusSessionHistoryRepository.aggregateWeeklyShieldSummary(updatedSessions, nowMs)
        assertEquals(3, shieldSummary.totalDeclinedCalls)
        assertEquals(9, shieldSummary.totalSilencedNotifications)
    }

    @Test
    fun callBouncerEngine_toggleAndRepeatCallerCooldownSliderAreValid() {
        val defaultState = com.example.core.FocusSessionState()
        assertTrue(defaultState.callBouncerEnabled)
        assertEquals(3, defaultState.repeatCallerCooldownMinutes)
        assertEquals("3m (180s)", com.example.ui.formatRepeatCallerCooldownLabel(3))
        assertEquals("10m (600s)", com.example.ui.formatRepeatCallerCooldownLabel(10))

        // 1. When Call Bouncer engine is toggled OFF, incoming calls are allowed through
        val disabledPolicy = com.example.core.SentinalRustCoreBridge.RustCallPolicyConfig(
            callBouncerEnabled = false,
            repeatCallerWindowMs = 300_000L
        )
        val allowedWhenDisabled = com.example.core.SentinalRustCoreBridge.evaluateIncomingCall(
            rawCaller = "+1 (415) 555-0199",
            isStarredContact = false,
            lastIncomingCallMs = null,
            lastOutgoingCallToCallerMs = null,
            lastAutoReplyToCallerMs = null,
            nowMs = 1_000_000L,
            policy = disabledPolicy
        )
        assertEquals(
            com.example.core.SentinalRustCoreBridge.RustCallFilterAction.ALLOW_RING_BREAKTHROUGH,
            allowedWhenDisabled.filterAction
        )
        assertFalse(allowedWhenDisabled.dispatchAutoReply)

        // 2. When Cooldown Slider is adjusted to 10 minutes (600,000 ms), a 2nd call 6 minutes later breaks through
        val tenMinPolicy = com.example.core.SentinalRustCoreBridge.RustCallPolicyConfig(
            callBouncerEnabled = true,
            repeatCallerWindowMs = 10 * 60_000L,
            allowRepeatCallersWithin3m = true
        )
        val secondCallAt6Min = com.example.core.SentinalRustCoreBridge.evaluateIncomingCall(
            rawCaller = "+1 (415) 555-0199",
            isStarredContact = false,
            lastIncomingCallMs = 1_000_000L,
            lastOutgoingCallToCallerMs = null,
            lastAutoReplyToCallerMs = 1_000_000L,
            nowMs = 1_000_000L + (6 * 60_000L),
            policy = tenMinPolicy
        )
        assertEquals(
            com.example.core.SentinalRustCoreBridge.RustCallFilterAction.ALLOW_RING_BREAKTHROUGH,
            secondCallAt6Min.filterAction
        )
        assertTrue(secondCallAt6Min.reason.contains("600s"))
    }

    @Test
    fun rustEngineBatterySaver_reducesBackgroundProcessingFrequencyBelow20Percent() {
        val rustClient = com.example.core.jni.SentinalRustEngineClient.getInstance()
        val batteryInterface: com.example.core.jni.RustBatterySaverInterface = rustClient
        val fsmInterface: com.example.core.jni.RustFocusStateMachineInterface = rustClient

        // 1. Exactly 20% unplugged stays in NORMAL power state (full background frequency)
        val at20 = batteryInterface.evaluateBatterySaver(
            batteryPercent = 20,
            isCharging = false
        )
        assertEquals(com.example.core.SentinalRustCoreBridge.RustEnginePowerState.NORMAL, at20.powerState)
        assertEquals(com.example.core.SentinalRustCoreBridge.NORMAL_GAME_DETECTOR_POLL_MS, at20.cadence.gameDetectorPollMs)
        assertEquals(com.example.core.SentinalRustCoreBridge.NORMAL_SCHEDULE_WATCHER_POLL_MS, at20.cadence.scheduleWatcherPollMs)
        assertEquals(com.example.core.SentinalRustCoreBridge.NORMAL_FOREGROUND_TICK_MS, at20.cadence.foregroundTickerMs)
        assertEquals(100, at20.cadence.frequencyScalePercent)

        // 2. Dropping strictly below 20% (19% unplugged) enters BATTERY_SAVER and reduces frequency by 80%
        val at19 = batteryInterface.evaluateBatterySaver(
            batteryPercent = 19,
            isCharging = false
        )
        assertEquals(com.example.core.SentinalRustCoreBridge.RustEnginePowerState.BATTERY_SAVER, at19.powerState)
        assertEquals(com.example.core.SentinalRustCoreBridge.BATTERY_SAVER_GAME_DETECTOR_POLL_MS, at19.cadence.gameDetectorPollMs)
        assertEquals(com.example.core.SentinalRustCoreBridge.BATTERY_SAVER_SCHEDULE_WATCHER_POLL_MS, at19.cadence.scheduleWatcherPollMs)
        assertEquals(com.example.core.SentinalRustCoreBridge.BATTERY_SAVER_FOREGROUND_TICK_MS, at19.cadence.foregroundTickerMs)
        assertEquals(20, at19.cadence.frequencyScalePercent)
        assertTrue(at19.cadence.gameDetectorPollMs > at20.cadence.gameDetectorPollMs)
        assertTrue(at19.cadence.scheduleWatcherPollMs > at20.cadence.scheduleWatcherPollMs)

        // 3. Plugged in / charging at 12% restores NORMAL cadence
        val chargingAt12 = batteryInterface.evaluateBatterySaver(
            batteryPercent = 12,
            isCharging = true
        )
        assertEquals(com.example.core.SentinalRustCoreBridge.RustEnginePowerState.NORMAL, chargingAt12.powerState)
        assertEquals(100, chargingAt12.cadence.frequencyScalePercent)

        // 4. JNI wire codec round-trip for nativeEvaluateBatterySaver
        val encodedWire = com.example.core.jni.SentinalRustJniWireCodec.encodeBatterySaverOutcomeToWire(at19)
        val decodedOutcome = com.example.core.jni.SentinalRustJniWireCodec.decodeBatterySaverOutcomeFromWire(encodedWire)
        assertEquals(com.example.core.SentinalRustCoreBridge.RustEnginePowerState.BATTERY_SAVER, decodedOutcome.powerState)
        assertEquals(19, decodedOutcome.batteryPercent)
        assertEquals(5_000L, decodedOutcome.cadence.gameDetectorPollMs)
        assertEquals(60_000L, decodedOutcome.cadence.scheduleWatcherPollMs)
        assertEquals(20, decodedOutcome.cadence.frequencyScalePercent)

        // 5. Rust Focus FSM transitions to BATTERY_SAVER and emits SetBackgroundProcessingCadence on BatteryLevelObserved(14%)
        val initialFsm = com.example.core.SentinalRustCoreBridge.RustFocusEngineState(
            activeMode = FocusProfile.WORK
        )
        val fsmOutcome = fsmInterface.stepStateMachine(
            current = initialFsm,
            event = com.example.core.SentinalRustCoreBridge.RustFocusEvent.BatteryLevelObserved(
                batteryPercent = 14,
                isCharging = false,
                autoBatterySaverEnabled = true
            )
        )
        assertEquals(com.example.core.SentinalRustCoreBridge.RustEnginePowerState.BATTERY_SAVER, fsmOutcome.state.powerState)
        assertEquals(14, fsmOutcome.state.batteryPercent)
        val cadenceCmd = fsmOutcome.commands
            .filterIsInstance<com.example.core.SentinalRustCoreBridge.RustEngineCommand.SetBackgroundProcessingCadence>()
            .single()
        assertEquals(com.example.core.SentinalRustCoreBridge.RustEnginePowerState.BATTERY_SAVER, cadenceCmd.powerState)
        assertEquals(5_000L, cadenceCmd.gameDetectorPollMs)
        assertEquals(60_000L, cadenceCmd.scheduleWatcherPollMs)
        assertEquals(5_000L, cadenceCmd.foregroundTickerMs)
    }

    @Test
    fun rustEngineAnalyticsAndScheduler_computesWeeklyRollupsAndNextAlarmOffset() {
        val rustClient: com.example.core.jni.RustAnalyticsAndSchedulerInterface =
            com.example.core.jni.SentinalRustEngineClient.getInstance()

        val shield = rustClient.aggregateWeeklyShieldMetrics(
            silencedByDay = intArrayOf(10, 14, 22, 8, 12, 18, 25),
            callsByDay = intArrayOf(1, 2, 3, 0, 1, 2, 4)
        )
        assertEquals(109, shield.totalSilencedNotifications)
        assertEquals(13, shield.totalDeclinedCalls)
        assertEquals(6, shield.peakDayIndex)
        assertEquals(29, shield.peakDayTotal)

        val gaming = rustClient.aggregateGamingComparison(
            thisWeekMins = intArrayOf(60, 45, 90, 30, 50, 80, 95),
            lastWeekMins = intArrayOf(40, 40, 60, 30, 50, 70, 70)
        )
        assertEquals(450, gaming.thisWeekTotalMinutes)
        assertEquals(360, gaming.lastWeekTotalMinutes)
        assertEquals(90, gaming.deltaMinutes)
        assertEquals(25f, gaming.deltaPercentage, 0.01f)
        assertEquals(6, gaming.peakDayIndex)

        // Monday (2) at 08:30 with Mon-Fri 09:00..17:00 -> next start boundary is exactly 30m (1,800,000ms)
        val offsetMs = rustClient.computeNextScheduleAlarmOffsetMs(
            startHour = 9,
            startMinute = 0,
            endHour = 17,
            endMinute = 0,
            activeDays = com.example.core.FocusSessionState.DEFAULT_WORK_DAYS,
            currentDayOfWeek = java.util.Calendar.MONDAY,
            currentHour = 8,
            currentMinute = 30,
            currentSecond = 0,
            currentMillis = 0,
            isCurrentlyInWindow = false
        )
        assertEquals(1_800_000L, offsetMs)

        // Overnight sleep window (22:30..07:00), currently active at 23:00 -> 8h (28,800,000ms) until 07:00 wake-up
        val overnightEndOffsetMs = rustClient.computeNextScheduleAlarmOffsetMs(
            startHour = 22,
            startMinute = 30,
            endHour = 7,
            endMinute = 0,
            activeDays = com.example.core.FocusSessionState.DEFAULT_SLEEP_DAYS,
            currentDayOfWeek = java.util.Calendar.MONDAY,
            currentHour = 23,
            currentMinute = 0,
            currentSecond = 0,
            currentMillis = 0,
            isCurrentlyInWindow = true
        )
        assertEquals(28_800_000L, overnightEndOffsetMs)
    }

    @Test
    fun rustEngineUsageStats_tracksActiveFocusHoursStreakAndJniWireCodec() {
        val rustClient: com.example.core.jni.RustAppUsageStatsInterface =
            com.example.core.jni.SentinalRustEngineClient.getInstance()

        rustClient.resetUsageStatistics()

        val dayMs = 86_400_000L
        val nowMs = 20_000L * dayMs + 3_600_000L

        val initialRecords = listOf(
            com.example.core.SentinalRustCoreBridge.RustUsageSessionRecord(
                mode = FocusProfile.WORK,
                durationMinutes = 90,
                timestampMs = nowMs - 2 * dayMs,
                alertsSilenced = 12,
                callsDeclined = 1
            ),
            com.example.core.SentinalRustCoreBridge.RustUsageSessionRecord(
                mode = FocusProfile.GAMING,
                durationMinutes = 60,
                timestampMs = nowMs - dayMs,
                alertsSilenced = 8,
                callsDeclined = 2
            ),
            com.example.core.SentinalRustCoreBridge.RustUsageSessionRecord(
                mode = FocusProfile.WORK,
                durationMinutes = 45,
                timestampMs = nowMs,
                alertsSilenced = 5,
                callsDeclined = 0
            )
        )

        val syncedCount = rustClient.syncUsageSessions(initialRecords)
        assertEquals(3, syncedCount)

        // Record one additional Cinema session today
        val afterRecordCount = rustClient.recordUsageSession(
            com.example.core.SentinalRustCoreBridge.RustUsageSessionRecord(
                mode = FocusProfile.CINEMA,
                durationMinutes = 120,
                timestampMs = nowMs,
                alertsSilenced = 4,
                callsDeclined = 1
            )
        )
        assertEquals(4, afterRecordCount)

        // Query snapshot including 15 live minutes in WORK mode -> total 330 mins = 5.50 hrs
        val snapshot = rustClient.getUsageStatisticsSnapshot(
            nowMs = nowMs,
            liveActiveMinutes = 15,
            liveActiveMode = FocusProfile.WORK
        )
        assertEquals(330L, snapshot.totalActiveFocusMinutes)
        assertEquals(5.50, snapshot.activeFocusHours, 0.001)
        assertEquals(180, snapshot.todayFocusMinutes)
        assertEquals(4, snapshot.totalSessions)
        assertEquals(78, snapshot.averageSessionMinutes) // 315 completed / 4
        assertEquals(120, snapshot.longestSessionMinutes)
        assertEquals(3, snapshot.currentStreakDays)
        assertEquals(3, snapshot.activeDaysCount)
        assertEquals(FocusProfile.WORK, snapshot.topFocusMode) // 90 + 45 + 15 = 150m
        assertEquals(33L, snapshot.totalDistractionsBlocked) // (12+1)+(8+2)+(5+0)+(4+1)
        assertEquals(150, snapshot.modeBreakdown.workMinutes)
        assertEquals(60, snapshot.modeBreakdown.gamingMinutes)
        assertEquals(120, snapshot.modeBreakdown.cinemaMinutes)

        // Verify JNI wire codec round-trip for session sync & snapshot decoding
        val sessionsWire = com.example.core.jni.SentinalRustJniWireCodec.encodeUsageSessionsToWire(initialRecords)
        assertTrue(sessionsWire.contains(";"))
        val snapshotWire = com.example.core.jni.SentinalRustJniWireCodec.encodeUsageStatsSnapshotToWire(snapshot)
        val decoded = com.example.core.jni.SentinalRustJniWireCodec.decodeUsageStatsSnapshotFromWire(
            wirePayload = snapshotWire,
            executionMicros = snapshot.executionMicros,
            isNativeJniSource = true
        )
        assertEquals(snapshot.totalActiveFocusMinutes, decoded.totalActiveFocusMinutes)
        assertEquals(snapshot.activeFocusHours, decoded.activeFocusHours, 0.001)
        assertEquals(snapshot.todayFocusMinutes, decoded.todayFocusMinutes)
        assertEquals(snapshot.currentStreakDays, decoded.currentStreakDays)
        assertEquals(snapshot.topFocusMode, decoded.topFocusMode)
        assertEquals(snapshot.totalDistractionsBlocked, decoded.totalDistractionsBlocked)
        assertEquals(snapshot.modeBreakdown, decoded.modeBreakdown)
        assertTrue(decoded.isNativeJniSource)

        rustClient.resetUsageStatistics()
        val emptySnap = rustClient.getUsageStatisticsSnapshot(nowMs = nowMs)
        assertEquals(0L, emptySnap.totalActiveFocusMinutes)
        assertEquals(0.0, emptySnap.activeFocusHours, 0.001)
    }

    @Test
    fun adaptiveLayoutAndFluidMotion_scaleAcrossPhoneFoldableTabletAndLargeFonts() {
        val narrowLargeFont = com.example.ui.SentinalAdaptiveLayout.fromConstraints(
            maxWidth = androidx.compose.ui.unit.Dp(340f),
            fontScale = 1.45f
        )
        assertEquals(com.example.ui.SentinalWindowWidthClass.COMPACT, narrowLargeFont.widthClass)
        assertTrue(narrowLargeFont.isNarrowPhone)
        assertTrue(narrowLargeFont.isLargeFontScale)
        assertTrue(narrowLargeFont.shouldStackCompactRows)
        assertFalse(narrowLargeFont.useNavigationRail)
        assertEquals(1, narrowLargeFont.bentoColumns)
        assertEquals(1, narrowLargeFont.quickRulesColumns)

        val standardPhone = com.example.ui.SentinalAdaptiveLayout.fromConstraints(
            maxWidth = androidx.compose.ui.unit.Dp(411f),
            fontScale = 1.0f
        )
        assertEquals(com.example.ui.SentinalWindowWidthClass.COMPACT, standardPhone.widthClass)
        assertFalse(standardPhone.shouldStackCompactRows)
        assertFalse(standardPhone.useNavigationRail)
        assertFalse(standardPhone.useTwoPaneLayout)
        assertEquals(2, standardPhone.bentoColumns)

        val phoneLargeFont = com.example.ui.SentinalAdaptiveLayout.fromConstraints(
            maxWidth = androidx.compose.ui.unit.Dp(411f),
            fontScale = 1.35f
        )
        assertTrue(phoneLargeFont.isLargeFontScale)
        assertTrue(phoneLargeFont.shouldStackCompactRows)

        val foldableMedium = com.example.ui.SentinalAdaptiveLayout.fromConstraints(
            maxWidth = androidx.compose.ui.unit.Dp(680f),
            fontScale = 1.0f
        )
        assertEquals(com.example.ui.SentinalWindowWidthClass.MEDIUM, foldableMedium.widthClass)
        assertTrue(foldableMedium.useNavigationRail)
        assertFalse(foldableMedium.useTwoPaneLayout)
        assertEquals(3, foldableMedium.bentoColumns)

        val tabletExpanded = com.example.ui.SentinalAdaptiveLayout.fromConstraints(
            maxWidth = androidx.compose.ui.unit.Dp(1024f),
            fontScale = 1.0f
        )
        assertEquals(com.example.ui.SentinalWindowWidthClass.EXPANDED, tabletExpanded.widthClass)
        assertTrue(tabletExpanded.useNavigationRail)
        assertTrue(tabletExpanded.useTwoPaneLayout)

        // Verify fluidSpatialSpring respects ExpressiveMotion configuration
        val fluidSpring = com.example.ui.theme.ExpressiveMotion.fluidSpatialSpring<Float>()
        assertTrue(fluidSpring.dampingRatio in 0.68f..1.0f)
        assertTrue(fluidSpring.stiffness > 0f)
    }

    @Test
    fun entranceTransitionSpring_usesMediumBouncyLowStiffnessAndRespectsScale() {
        val originalConfig = com.example.ui.theme.ExpressiveMotion.currentConfig
        try {
            com.example.ui.theme.ExpressiveMotion.updateConfig(
                com.example.ui.theme.AnimationDebugConfig(animationScaleFactor = 1.0f)
            )
            val defaultSpec = com.example.ui.theme.ExpressiveMotion.entranceTransitionSpring<Float>()
            assertEquals(
                androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                defaultSpec.dampingRatio,
                0.0001f
            )
            assertEquals(
                androidx.compose.animation.core.Spring.StiffnessLow,
                defaultSpec.stiffness,
                0.0001f
            )

            // Verify 2.0x debug slow-motion scales stiffness inversely with scale^2 while keeping medium bounce
            com.example.ui.theme.ExpressiveMotion.updateConfig(
                com.example.ui.theme.AnimationDebugConfig(animationScaleFactor = 2.0f)
            )
            val slowSpec = com.example.ui.theme.ExpressiveMotion.entranceTransitionSpring<Float>()
            assertEquals(
                androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                slowSpec.dampingRatio,
                0.0001f
            )
            assertEquals(
                androidx.compose.animation.core.Spring.StiffnessLow / 4.0f,
                slowSpec.stiffness,
                0.01f
            )

            // Verify 0.0x reduced-motion snaps immediately without bounce
            com.example.ui.theme.ExpressiveMotion.updateConfig(
                com.example.ui.theme.AnimationDebugConfig(animationScaleFactor = 0.0f)
            )
            val instantSpec = com.example.ui.theme.ExpressiveMotion.entranceTransitionSpring<Float>()
            assertEquals(
                androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
                instantSpec.dampingRatio,
                0.0001f
            )
            assertTrue(instantSpec.stiffness >= 50_000f)
        } finally {
            com.example.ui.theme.ExpressiveMotion.updateConfig(originalConfig)
        }
    }

    @OptIn(androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi::class)
    @Test
    fun windowSizeClassConfigProvider_resolvesSingleMultiPaneBookTabletopAndOverrides() {
        // 1. Compact Phone (Flat) -> Single-Pane + Bottom Pill Bar
        val compactSizeClass = androidx.compose.material3.windowsizeclass.WindowSizeClass.calculateFromSize(
            androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(411f), androidx.compose.ui.unit.Dp(891f))
        )
        val phoneConfig = com.example.ui.AdaptiveWindowConfig.resolve(
            windowSizeClass = compactSizeClass,
            maxWidthDp = androidx.compose.ui.unit.Dp(411f),
            maxHeightDp = androidx.compose.ui.unit.Dp(891f),
            fontScale = 1.0f
        )
        assertEquals(
            androidx.compose.material3.windowsizeclass.WindowWidthSizeClass.Compact,
            phoneConfig.widthSizeClass
        )
        assertEquals(com.example.ui.FoldPosture.FLAT, phoneConfig.foldPosture)
        assertEquals(com.example.ui.AdaptivePaneMode.SINGLE_PANE, phoneConfig.paneMode)
        assertFalse(phoneConfig.isMultiPane)
        assertFalse(phoneConfig.adaptiveLayout.useNavigationRail)

        // 2. Foldable Book Posture (Half-Opened Vertical Hinge) -> Book Two-Pane + Nav Rail + Hinge Clearance
        val foldableSizeClass = androidx.compose.material3.windowsizeclass.WindowSizeClass.calculateFromSize(
            androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(720f), androidx.compose.ui.unit.Dp(840f))
        )
        val bookConfig = com.example.ui.AdaptiveWindowConfig.resolve(
            windowSizeClass = foldableSizeClass,
            maxWidthDp = androidx.compose.ui.unit.Dp(720f),
            maxHeightDp = androidx.compose.ui.unit.Dp(840f),
            foldingFeature = com.example.ui.FoldingFeatureSnapshot(
                isSeparating = true,
                isHalfOpened = true,
                isVertical = true,
                isOccluding = false,
                hingeThicknessDp = androidx.compose.ui.unit.Dp(16f),
                hingeCenterFraction = 0.50f
            )
        )
        assertEquals(com.example.ui.FoldPosture.BOOK_POSTURE, bookConfig.foldPosture)
        assertEquals(com.example.ui.AdaptivePaneMode.TWO_PANE_BOOK, bookConfig.paneMode)
        assertTrue(bookConfig.isMultiPane)
        assertTrue(bookConfig.isBookPosture)
        assertTrue(bookConfig.hinge.isSeparating)
        assertEquals(16f, bookConfig.hinge.thicknessDp.value, 0.01f)
        assertTrue(bookConfig.adaptiveLayout.useNavigationRail)

        // 3. Foldable Tabletop Posture (Even on Compact Flip Phone width!) -> Top/Bottom Tabletop Split
        val tabletopConfig = com.example.ui.AdaptiveWindowConfig.resolve(
            windowSizeClass = compactSizeClass,
            maxWidthDp = androidx.compose.ui.unit.Dp(411f),
            maxHeightDp = androidx.compose.ui.unit.Dp(891f),
            foldingFeature = com.example.ui.FoldingFeatureSnapshot(
                isSeparating = true,
                isHalfOpened = true,
                isVertical = false,
                isOccluding = false,
                hingeThicknessDp = androidx.compose.ui.unit.Dp(10f),
                hingeCenterFraction = 0.45f
            )
        )
        assertEquals(com.example.ui.FoldPosture.TABLETOP_POSTURE, tabletopConfig.foldPosture)
        assertEquals(com.example.ui.AdaptivePaneMode.TWO_PANE_TABLETOP, tabletopConfig.paneMode)
        assertTrue(tabletopConfig.isTabletopPosture)
        assertEquals(0.45f, tabletopConfig.primaryPaneWeight, 0.001f)

        // 4. Expanded Tablet (Landscape 1024dp x 768dp) -> Two-Pane Horizontal + Nav Rail
        val tabletSizeClass = androidx.compose.material3.windowsizeclass.WindowSizeClass.calculateFromSize(
            androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(1024f), androidx.compose.ui.unit.Dp(768f))
        )
        val tabletConfig = com.example.ui.AdaptiveWindowConfig.resolve(
            windowSizeClass = tabletSizeClass,
            maxWidthDp = androidx.compose.ui.unit.Dp(1024f),
            maxHeightDp = androidx.compose.ui.unit.Dp(768f)
        )
        assertEquals(
            androidx.compose.material3.windowsizeclass.WindowWidthSizeClass.Expanded,
            tabletConfig.widthSizeClass
        )
        assertEquals(com.example.ui.AdaptivePaneMode.TWO_PANE_HORIZONTAL, tabletConfig.paneMode)
        assertTrue(tabletConfig.isMultiPane)
        assertTrue(tabletConfig.adaptiveLayout.useNavigationRail)

        // 5. Live Layout Override Switcher Presets override physical Compact Phone dimensions
        val overrideBook = com.example.ui.AdaptiveWindowConfig.resolve(
            windowSizeClass = compactSizeClass,
            maxWidthDp = androidx.compose.ui.unit.Dp(411f),
            maxHeightDp = androidx.compose.ui.unit.Dp(891f),
            overrideMode = com.example.ui.AdaptiveLayoutOverride.FOLDABLE_BOOK
        )
        assertTrue(overrideBook.isOverridden)
        assertEquals(com.example.ui.AdaptivePaneMode.TWO_PANE_BOOK, overrideBook.paneMode)
        assertTrue(overrideBook.adaptiveLayout.useNavigationRail)

        val overrideTabletop = com.example.ui.AdaptiveWindowConfig.resolve(
            windowSizeClass = compactSizeClass,
            maxWidthDp = androidx.compose.ui.unit.Dp(411f),
            maxHeightDp = androidx.compose.ui.unit.Dp(891f),
            overrideMode = com.example.ui.AdaptiveLayoutOverride.FOLDABLE_TABLETOP
        )
        assertTrue(overrideTabletop.isOverridden)
        assertEquals(com.example.ui.AdaptivePaneMode.TWO_PANE_TABLETOP, overrideTabletop.paneMode)

        val overrideTablet = com.example.ui.AdaptiveWindowConfig.resolve(
            windowSizeClass = compactSizeClass,
            maxWidthDp = androidx.compose.ui.unit.Dp(411f),
            maxHeightDp = androidx.compose.ui.unit.Dp(891f),
            overrideMode = com.example.ui.AdaptiveLayoutOverride.EXPANDED_TABLET
        )
        assertTrue(overrideTablet.isOverridden)
        assertEquals(com.example.ui.AdaptivePaneMode.TWO_PANE_HORIZONTAL, overrideTablet.paneMode)
        assertTrue(overrideTablet.adaptiveLayout.useNavigationRail)

        val overridePhone = com.example.ui.AdaptiveWindowConfig.resolve(
            windowSizeClass = tabletSizeClass,
            maxWidthDp = androidx.compose.ui.unit.Dp(1024f),
            maxHeightDp = androidx.compose.ui.unit.Dp(768f),
            overrideMode = com.example.ui.AdaptiveLayoutOverride.COMPACT_PHONE
        )
        assertTrue(overridePhone.isOverridden)
        assertEquals(com.example.ui.AdaptivePaneMode.SINGLE_PANE, overridePhone.paneMode)
        assertFalse(overridePhone.adaptiveLayout.useNavigationRail)
    }

    @Test
    fun firstLaunchSetupWizard_stepsAndDefaultsAreValid() {
        val defaultState = com.example.core.FocusSessionState()
        assertFalse(defaultState.hasCompletedOnboarding)
        assertEquals(FocusProfile.DO_NOT_DISTURB, defaultState.preferredFocusProfile)

        val steps = com.example.ui.OnboardingStep.entries
        assertEquals(4, steps.size)
        assertEquals(com.example.ui.OnboardingStep.WELCOME, steps[0])
        assertEquals(com.example.ui.OnboardingStep.SHIELD_PREVIEW, steps[1])
        assertEquals(com.example.ui.OnboardingStep.PROFILE_AND_TIMER, steps[2])
        assertEquals(com.example.ui.OnboardingStep.PERMISSIONS, steps[3])

        steps.forEachIndexed { idx, step ->
            assertEquals(idx + 1, step.stepNumber)
            assertTrue(step.title.isNotBlank())
            assertTrue(step.subtitle.isNotBlank())
            assertTrue(step.primaryActionLabel.isNotBlank())
            assertTrue(step.heroDrawableRes != 0)
        }
    }

    @OptIn(androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi::class)
    @Test
    fun autoLayoutTriFold_detectsDualHingesExtraWideWeightsAndOverrides() {
        // 1. Hardware Tri-Fold with 2 asymmetric vertical hinges -> THREE_PANE_TRIFOLD + exact clamped weights
        val triFoldSizeClass = androidx.compose.material3.windowsizeclass.WindowSizeClass.calculateFromSize(
            androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(1160f), androidx.compose.ui.unit.Dp(820f))
        )
        val hardwareTriFold = com.example.ui.AdaptiveWindowConfig.resolve(
            windowSizeClass = triFoldSizeClass,
            maxWidthDp = androidx.compose.ui.unit.Dp(1160f),
            maxHeightDp = androidx.compose.ui.unit.Dp(820f),
            foldingFeatures = listOf(
                com.example.ui.FoldingFeatureSnapshot(
                    isSeparating = true,
                    isHalfOpened = false,
                    isVertical = true,
                    isOccluding = false,
                    hingeThicknessDp = androidx.compose.ui.unit.Dp(10f),
                    hingeCenterFraction = 0.66f // Deliberately unsorted to verify deterministic sorting
                ),
                com.example.ui.FoldingFeatureSnapshot(
                    isSeparating = true,
                    isHalfOpened = false,
                    isVertical = true,
                    isOccluding = false,
                    hingeThicknessDp = androidx.compose.ui.unit.Dp(12f),
                    hingeCenterFraction = 0.31f
                )
            )
        )
        assertEquals(com.example.ui.FoldPosture.TRIFOLD_POSTURE, hardwareTriFold.foldPosture)
        assertEquals(com.example.ui.AdaptivePaneMode.THREE_PANE_TRIFOLD, hardwareTriFold.paneMode)
        assertTrue(hardwareTriFold.isTriFold)
        assertEquals(2, hardwareTriFold.hingeCount)
        assertEquals(0.31f, hardwareTriFold.hinges[0].centerFraction, 0.001f)
        assertEquals(0.66f, hardwareTriFold.hinges[1].centerFraction, 0.001f)
        val w = hardwareTriFold.triFoldWeights
        assertEquals(1.0f, w.primary + w.supporting + w.telemetry, 0.001f)
        assertTrue(w.primary >= 0.26f && w.supporting >= 0.26f && w.telemetry >= 0.26f)
        assertTrue(hardwareTriFold.adaptiveLayout.useNavigationRail)

        // 2. Flat Extra-Wide canvas (>= 1100dp) auto-promotes to 3-pane workspace at normal font scale
        val extraWideSizeClass = androidx.compose.material3.windowsizeclass.WindowSizeClass.calculateFromSize(
            androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(1220f), androidx.compose.ui.unit.Dp(800f))
        )
        val extraWideAuto = com.example.ui.AdaptiveWindowConfig.resolve(
            windowSizeClass = extraWideSizeClass,
            maxWidthDp = androidx.compose.ui.unit.Dp(1220f),
            maxHeightDp = androidx.compose.ui.unit.Dp(800f),
            fontScale = 1.0f
        )
        assertEquals(com.example.ui.AdaptivePaneMode.THREE_PANE_TRIFOLD, extraWideAuto.paneMode)
        assertTrue(extraWideAuto.isExtraWideCanvas)
        assertEquals(0, extraWideAuto.hingeCount)

        // 3. Large accessibility font scale (>= 1.35x) on flat extra-wide screen gracefully steps down to 2-pane
        val extraWideLargeFont = com.example.ui.AdaptiveWindowConfig.resolve(
            windowSizeClass = extraWideSizeClass,
            maxWidthDp = androidx.compose.ui.unit.Dp(1220f),
            maxHeightDp = androidx.compose.ui.unit.Dp(800f),
            fontScale = 1.45f
        )
        assertEquals(com.example.ui.AdaptivePaneMode.TWO_PANE_HORIZONTAL, extraWideLargeFont.paneMode)

        // 4. Live TRIFOLD preview override from a compact phone synthesizes 2 vertical hinges & 3-pane layout
        val compactSizeClass = androidx.compose.material3.windowsizeclass.WindowSizeClass.calculateFromSize(
            androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(411f), androidx.compose.ui.unit.Dp(891f))
        )
        val overrideTriFold = com.example.ui.AdaptiveWindowConfig.resolve(
            windowSizeClass = compactSizeClass,
            maxWidthDp = androidx.compose.ui.unit.Dp(411f),
            maxHeightDp = androidx.compose.ui.unit.Dp(891f),
            overrideMode = com.example.ui.AdaptiveLayoutOverride.TRIFOLD
        )
        assertTrue(overrideTriFold.isOverridden)
        assertTrue(overrideTriFold.isTriFold)
        assertEquals(com.example.ui.FoldPosture.TRIFOLD_POSTURE, overrideTriFold.foldPosture)
        assertEquals(2, overrideTriFold.hingeCount)
        assertTrue(overrideTriFold.adaptiveLayout.useNavigationRail)
    }
}




