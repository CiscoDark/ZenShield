package com.example.services

import android.app.Notification
import android.content.Context
import android.os.Bundle
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.core.FocusProfile
import com.example.core.FocusStateManager
import com.example.core.GlobalFocusRuleAction
import com.example.core.NotificationCategory
import com.example.core.NotificationPriorityLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Structured representation of an incoming Android notification intercepted by
 * [ZenShieldNotificationListenerService] / [NotificationGuardService] for processing
 * by the ZenShield AI Notification Digest engine.
 */
data class ZenShieldInterceptedNotification(
    val notificationKey: String,
    val packageName: String,
    val appName: String,
    val senderOrTitle: String,
    val messageBody: String,
    val subText: String = "",
    val androidCategory: String? = null,
    val postTimeMillis: Long = System.currentTimeMillis(),
    val isOngoing: Boolean = false,
    val isClearable: Boolean = true,
    val isCallBounce: Boolean = false,
    val isVoipCall: Boolean = false,
    val activeFocusProfile: FocusProfile = FocusProfile.OFF,
    val classifiedCategory: NotificationCategory = NotificationCategory.NEWS_AND_MEDIA,
    val priorityLevel: NotificationPriorityLevel = NotificationPriorityLevel.LOW,
    val appliedAction: GlobalFocusRuleAction = GlobalFocusRuleAction.MUTE_SILENT
) {
    /**
     * Formatted single-line summary suitable for feeding into the ZenShield AI prompt builder.
     */
    fun toAiEnginePromptLine(): String {
        val kind = when {
            isCallBounce && isVoipCall -> "VOIP_CALL_BOUNCED"
            isCallBounce -> "CELLULAR_CALL_BOUNCED"
            else -> "NOTIFICATION_INTERCEPTED"
        }
        val cleanSub = if (subText.isNotBlank()) " ($subText)" else ""
        return "[$kind] [Mode=${activeFocusProfile.displayName}] [Priority=${priorityLevel.name}] " +
            "[Category=${classifiedCategory.name}] App=\"$appName$cleanSub\" ($packageName) | " +
            "Sender/Title=\"$senderOrTitle\" | Message=\"$messageBody\""
    }
}

/**
 * ZenShieldNotificationListenerService
 *
 * Dedicated Android [android.service.notification.NotificationListenerService] subclass that
 * intercepts incoming status bar notifications, extracts structured sender/title and rich
 * multi-line message payloads (`EXTRA_TEXT`, `EXTRA_BIG_TEXT`, `EXTRA_TEXT_LINES`, and
 * `Notification.MessagingStyle` `EXTRA_MESSAGES`), classifies priority/urgency via the
 * ZenShield engine, and feeds intercepted notifications into the ZenShield AI Notification
 * Digest pipeline ([com.example.core.AiNotificationDigestRepository]).
 */
open class ZenShieldNotificationListenerService : NotificationGuardService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        super.onNotificationPosted(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        super.onNotificationRemoved(sbn)
    }

    /**
     * Synchronously intercepts and processes a [StatusBarNotification] for the ZenShield AI engine,
     * returning the structured [ZenShieldInterceptedNotification] payload.
     */
    fun interceptNotificationForAiEngine(
        sbn: StatusBarNotification,
        context: Context = applicationContext
    ): ZenShieldInterceptedNotification? {
        if (sbn.packageName == context.packageName) return null
        val stateManager = FocusStateManager.getInstance(context)
        handleNotificationPostedInternal(sbn)
        return _lastInterceptedNotificationFlow.value?.takeIf {
            it.notificationKey == sbn.key || it.packageName == sbn.packageName
        } ?: extractNotificationForAiEngine(
            context = context,
            sbn = sbn,
            stateManager = stateManager,
            isCallBounce = isIncomingVoipCall(sbn) || isIncomingCellularCall(sbn),
            isVoipCall = isIncomingVoipCall(sbn)
        )
    }

    companion object {
        private const val TAG = "ZenShieldNLS"
        private const val MAX_RECENT_AI_INTERCEPTS = 50

        private val _interceptedNotificationsFlow =
            MutableStateFlow<List<ZenShieldInterceptedNotification>>(emptyList())

        /**
         * Reactive stream of recent notifications intercepted for the ZenShield AI engine.
         */
        val interceptedNotificationsFlow: StateFlow<List<ZenShieldInterceptedNotification>> =
            _interceptedNotificationsFlow.asStateFlow()

        private val _lastInterceptedNotificationFlow =
            MutableStateFlow<ZenShieldInterceptedNotification?>(null)

        /**
         * Most recent notification intercepted for processing by the ZenShield AI engine.
         */
        val lastInterceptedNotificationFlow: StateFlow<ZenShieldInterceptedNotification?> =
            _lastInterceptedNotificationFlow.asStateFlow()

        private val KNOWN_PACKAGE_LABELS = mapOf(
            "com.whatsapp" to "WhatsApp",
            "com.whatsapp.w4b" to "WhatsApp Business",
            "org.telegram.messenger" to "Telegram",
            "org.telegram.messenger.web" to "Telegram",
            "org.thunderdog.challegram" to "Telegram X",
            "com.slack" to "Slack",
            "com.Slack" to "Slack",
            "com.discord" to "Discord",
            "com.instagram.android" to "Instagram",
            "com.facebook.orca" to "Messenger",
            "com.google.android.gm" to "Gmail",
            "com.google.android.apps.messaging" to "Google Messages",
            "com.google.android.dialer" to "Phone",
            "com.android.server.telecom" to "Phone Call",
            "com.android.dialer" to "Phone",
            "com.samsung.android.incallui" to "Phone",
            "com.microsoft.teams" to "Microsoft Teams",
            "org.thoughtcrime.securesms" to "Signal",
            "com.google.android.calendar" to "Google Calendar",
            "com.google.android.apps.authenticator2" to "Google Authenticator"
        )

        /**
         * Resolves a human-readable application label for [packageName] using [Context.getPackageManager]
         * with fallback to known app labels or formatted package suffix.
         */
        fun resolveReadableAppName(context: Context, packageName: String): String {
            if (packageName.isBlank()) return "Unknown App"
            KNOWN_PACKAGE_LABELS[packageName]?.let { return it }
            KNOWN_PACKAGE_LABELS.entries.firstOrNull { (k, _) ->
                packageName.equals(k, ignoreCase = true)
            }?.value?.let { return it }

            return try {
                val pm = context.packageManager
                val appInfo = pm.getApplicationInfo(packageName, 0)
                val label = pm.getApplicationLabel(appInfo).toString().trim()
                if (label.isNotBlank() && !label.contains(".")) {
                    label
                } else {
                    formatFallbackPackageName(packageName)
                }
            } catch (_: Exception) {
                formatFallbackPackageName(packageName)
            }
        }

        private fun formatFallbackPackageName(packageName: String): String {
            val token = packageName.substringAfterLast('.').trim()
            if (token.isBlank()) return packageName
            return token.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString()
            }
        }

        /**
         * Extracts the sender or conversation title from a [Notification]'s extras bundle,
         * prioritizing conversation titles (`EXTRA_CONVERSATION_TITLE`), `EXTRA_TITLE`, and
         * `EXTRA_TITLE_BIG`.
         */
        fun extractSenderOrTitle(notification: Notification?, fallbackAppName: String): String {
            val extras = notification?.extras ?: return fallbackAppName
            val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
            val bigTitle = extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()?.trim()

            return when {
                !conversationTitle.isNullOrBlank() && !title.isNullOrBlank() && conversationTitle != title ->
                    "$title ($conversationTitle)"
                !title.isNullOrBlank() -> title
                !bigTitle.isNullOrBlank() -> bigTitle
                !conversationTitle.isNullOrBlank() -> conversationTitle
                else -> fallbackAppName
            }
        }

        /**
         * Extracts the rich text payload from a [Notification] for the ZenShield AI engine,
         * supporting `MessagingStyle` (`EXTRA_MESSAGES`), `BigTextStyle` (`EXTRA_BIG_TEXT`),
         * `InboxStyle` (`EXTRA_TEXT_LINES`), and standard `EXTRA_TEXT` / `EXTRA_SUMMARY_TEXT`.
         */
        fun extractRichMessageBody(notification: Notification?): String {
            val extras = notification?.extras ?: return ""

            // 1. Check MessagingStyle messages array if present
            val messagingLines = extractMessagingStyleLines(extras)
            if (messagingLines.isNotBlank()) {
                return messagingLines
            }

            // 2. Check BigTextStyle
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
            if (bigText.isNotBlank()) {
                return bigText
            }

            // 3. Check InboxStyle lines
            val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf { line -> line.isNotBlank() } }
                .orEmpty()
            if (textLines.isNotEmpty()) {
                return textLines.joinToString(" • ")
            }

            // 4. Standard EXTRA_TEXT / EXTRA_SUMMARY_TEXT / EXTRA_SUB_TEXT
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            if (text.isNotBlank()) {
                return text
            }

            val summaryText = extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()?.trim().orEmpty()
            if (summaryText.isNotBlank()) {
                return summaryText
            }

            return extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        }

        private fun extractMessagingStyleLines(extras: Bundle): String {
            return try {
                @Suppress("DEPRECATION")
                val parcelables = extras.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return ""
                val extracted = mutableListOf<String>()
                for (item in parcelables) {
                    val bundle = item as? Bundle ?: continue
                    val msgText = bundle.getCharSequence("text")?.toString()?.trim().orEmpty()
                    val sender = bundle.getCharSequence("sender")?.toString()?.trim().orEmpty()
                    if (msgText.isNotBlank()) {
                        if (sender.isNotBlank()) {
                            extracted.add("$sender: $msgText")
                        } else {
                            extracted.add(msgText)
                        }
                    }
                }
                extracted.joinToString(" | ")
            } catch (_: Exception) {
                ""
            }
        }

        /**
         * Builds a structured [ZenShieldInterceptedNotification] from a [StatusBarNotification]
         * and classifies it using [FocusStateManager]'s ZenShield rules engine.
         */
        fun extractNotificationForAiEngine(
            context: Context,
            sbn: StatusBarNotification,
            stateManager: FocusStateManager = FocusStateManager.getInstance(context),
            isCallBounce: Boolean = false,
            isVoipCall: Boolean = false
        ): ZenShieldInterceptedNotification {
            val pkg = sbn.packageName.orEmpty()
            val readableAppName = resolveReadableAppName(context, pkg)
            val notification = sbn.notification
            val extras = notification?.extras ?: Bundle.EMPTY
            val senderOrTitle = extractSenderOrTitle(notification, readableAppName)
            val richBody = extractRichMessageBody(notification).ifBlank {
                if (isCallBounce) {
                    if (isVoipCall) "Incoming VoIP call bounced by ZenShield" else "Incoming cellular call bounced by ZenShield"
                } else {
                    "Notification intercepted during ${stateManager.getActiveProfile().displayName}"
                }
            }
            val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

            val category = if (isCallBounce) {
                NotificationCategory.DIRECT_MESSAGES
            } else {
                stateManager.classifyIncomingNotification(
                    packageName = pkg,
                    androidCategory = notification?.category,
                    title = senderOrTitle,
                    text = richBody
                )
            }
            val priority = if (isCallBounce) {
                NotificationPriorityLevel.HIGH
            } else {
                stateManager.getPriorityForCategory(category)
            }
            val ruleAction = if (isCallBounce) {
                GlobalFocusRuleAction.HIDE_COMPLETELY
            } else {
                stateManager.getRuleActionForPriority(priority)
            }

            return ZenShieldInterceptedNotification(
                notificationKey = sbn.key ?: "$pkg|${sbn.id}",
                packageName = pkg,
                appName = readableAppName,
                senderOrTitle = senderOrTitle,
                messageBody = richBody,
                subText = subText,
                androidCategory = notification?.category,
                postTimeMillis = if (sbn.postTime > 0L) sbn.postTime else System.currentTimeMillis(),
                isOngoing = sbn.isOngoing,
                isClearable = sbn.isClearable,
                isCallBounce = isCallBounce,
                isVoipCall = isVoipCall,
                activeFocusProfile = stateManager.getActiveProfile(),
                classifiedCategory = category,
                priorityLevel = priority,
                appliedAction = ruleAction
            )
        }

        /**
         * Records a [ZenShieldInterceptedNotification] into the in-memory reactive stream for
         * real-time ZenShield AI engine inspection.
         */
        fun recordInterceptedForAiEngine(intercepted: ZenShieldInterceptedNotification) {
            _lastInterceptedNotificationFlow.value = intercepted
            _interceptedNotificationsFlow.value =
                (listOf(intercepted) + _interceptedNotificationsFlow.value).take(MAX_RECENT_AI_INTERCEPTS)
            Log.d(
                TAG,
                "Recorded intercepted notification for ZenShield AI engine: " +
                    "app=${intercepted.appName}, sender=${intercepted.senderOrTitle}, " +
                    "category=${intercepted.classifiedCategory}, priority=${intercepted.priorityLevel}"
            )
        }

        fun clearRecordedAiIntercepts() {
            _lastInterceptedNotificationFlow.value = null
            _interceptedNotificationsFlow.value = emptyList()
        }
    }
}
