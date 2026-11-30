package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PhoneCallback
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.FocusProfile
import com.example.core.FocusSessionState
import com.example.core.FocusStateManager
import com.example.core.NotificationPriorityLevel
import com.example.ui.theme.ExpressiveHaptics
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
private fun TriFoldTelemetrySectionCard(
    eyebrow: String,
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = eyebrow,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun TriFoldMetricRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

/**
 * Third-column Live Telemetry cockpit for the Shield tab in Tri-Fold 3-Pane mode.
 */
@Composable
fun TriFoldShieldTelemetryPanel(
    state: FocusSessionState,
    activeProfile: FocusProfile,
    weeklySilencedTotal: Int,
    weeklyCallsTotal: Int,
    grantedPermissionsCount: Int,
    onOpenAnalyticsTab: () -> Unit,
    onOpenSystemTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val readinessProgress by animateFloatAsState(
        targetValue = (grantedPermissionsCount.coerceIn(0, 6) / 6f),
        animationSpec = ExpressiveMotion.entranceTransitionSpring(),
        label = "trifold_shield_readiness_progress"
    )
    val preferred = state.preferredFocusProfile.takeIf { it != FocusProfile.OFF }
        ?: FocusProfile.DO_NOT_DISTURB

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("trifold_shield_telemetry_column"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TriFoldTelemetrySectionCard(
            eyebrow = "LIVE TELEMETRY • SHIELD",
            title = if (activeProfile == FocusProfile.OFF) "Standby Monitor" else "${activeProfile.displayName} Active",
            icon = Icons.Rounded.Shield,
            accentColor = if (activeProfile == FocusProfile.OFF) MaterialTheme.colorScheme.primary else activeProfile.accentColor
        ) {
            TriFoldMetricRow(
                label = "Preferred Default",
                value = preferred.displayName,
                highlight = true
            )
            TriFoldMetricRow(
                label = "Timer Preset",
                value = state.durationOption.label
            )
            TriFoldMetricRow(
                label = "Call Auto-Reply",
                value = if (state.autoReplyEnabled) "ARMED" else "PAUSED",
                highlight = state.autoReplyEnabled
            )
            TriFoldMetricRow(
                label = "Game Auto-Detect",
                value = if (state.autoGameDetectionEnabled) "ACTIVE" else "OFF"
            )
        }

        TriFoldTelemetrySectionCard(
            eyebrow = "7-DAY IMPACT",
            title = "Shield Interceptions",
            icon = Icons.Rounded.NotificationsOff
        ) {
            TriFoldMetricRow(
                label = "Alerts Silenced",
                value = weeklySilencedTotal.toString(),
                highlight = true
            )
            TriFoldMetricRow(
                label = "Calls Declined",
                value = weeklyCallsTotal.toString(),
                highlight = true
            )
            TriFoldMetricRow(
                label = "Recent Events",
                value = "${state.recentIntercepts.size} logged"
            )
            FilledTonalButton(
                onClick = {
                    ExpressiveHaptics.playSpringTap(context)
                    onOpenAnalyticsTab()
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("trifold_open_analytics_btn")
            ) {
                Text(text = "Open Full Analytics", fontWeight = FontWeight.Bold)
            }
        }

        TriFoldTelemetrySectionCard(
            eyebrow = "SYSTEM GUARDS",
            title = "$grantedPermissionsCount / 6 Active",
            icon = Icons.Rounded.Security
        ) {
            LinearProgressIndicator(
                progress = { readinessProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
            Text(
                text = if (grantedPermissionsCount >= 6) {
                    "All Android system permissions verified."
                } else {
                    "Grant remaining guards in System to unlock full automation."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (grantedPermissionsCount < 6) {
                FilledTonalButton(
                    onClick = {
                        ExpressiveHaptics.playSpringTap(context)
                        onOpenSystemTab()
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("trifold_manage_guards_btn")
                ) {
                    Text(text = "Manage Permissions", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Third-column Live Rust & Battery Telemetry cockpit for the Analytics tab in Tri-Fold mode.
 */
@Composable
fun TriFoldAnalyticsTelemetryPanel(
    state: FocusSessionState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("trifold_analytics_telemetry_column"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TriFoldTelemetrySectionCard(
            eyebrow = "RUST ENGINE CADENCE",
            title = if (state.isRustBatterySaverActive) "Battery Saver Throttled" else "Full Precision Polling",
            icon = Icons.Rounded.Memory
        ) {
            TriFoldMetricRow(
                label = "Frequency Scale",
                value = "${state.backgroundFrequencyScalePercent}%",
                highlight = true
            )
            TriFoldMetricRow(
                label = "Game Poll Interval",
                value = "${state.gameDetectorPollIntervalMs}ms"
            )
            TriFoldMetricRow(
                label = "Schedule Poll",
                value = "${state.scheduleWatcherPollIntervalMs / 1000L}s"
            )
            TriFoldMetricRow(
                label = "Battery Level",
                value = "${state.batteryLevelPercent}%${if (state.isDeviceCharging) " ⚡" else ""}"
            )
        }

        TriFoldTelemetrySectionCard(
            eyebrow = "SESSION COUNTERS",
            title = "Cumulative Totals",
            icon = Icons.Rounded.BatterySaver
        ) {
            TriFoldMetricRow(
                label = "Shielded Alerts",
                value = state.totalShieldedNotifications.toString(),
                highlight = true
            )
            TriFoldMetricRow(
                label = "Bounced Calls",
                value = state.totalShieldedCalls.toString(),
                highlight = true
            )
            TriFoldMetricRow(
                label = "AI Session Digest",
                value = if (state.autoSummarizeMissedOnSessionEnd) "AUTO" else "MANUAL"
            )
        }
    }
}

/**
 * Third-column Live Policy & Auto-Reply Preview column for the Rules tab in Tri-Fold mode.
 */
@Composable
fun TriFoldRulesTelemetryPanel(
    state: FocusSessionState,
    stateManager: FocusStateManager,
    modifier: Modifier = Modifier
) {
    val previewProfile = state.activeProfile.takeIf { it != FocusProfile.OFF }
        ?: state.preferredFocusProfile.takeIf { it != FocusProfile.OFF }
        ?: FocusProfile.DO_NOT_DISTURB
    val replyPreview = stateManager.getAutoReplyMessage(previewProfile)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("trifold_rules_telemetry_column"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TriFoldTelemetrySectionCard(
            eyebrow = "LIVE AUTO-REPLY",
            title = "${previewProfile.displayName} Preview",
            icon = Icons.Rounded.PhoneCallback
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = replyPreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
            TriFoldMetricRow(
                label = "Call Bouncer",
                value = if (state.callBouncerEnabled) "ON" else "OFF",
                highlight = state.callBouncerEnabled
            )
            TriFoldMetricRow(
                label = "Repeat Cooldown",
                value = "${state.repeatCallerCooldownMinutes}m"
            )
        }

        TriFoldTelemetrySectionCard(
            eyebrow = "PRIORITY & SCHEDULES",
            title = "Live Rule Matrix",
            icon = Icons.Rounded.Schedule
        ) {
            NotificationPriorityLevel.entries.forEach { level ->
                val action = state.priorityLevelRules[level]
                TriFoldMetricRow(
                    label = level.label,
                    value = action?.badgeText ?: "MUTED",
                    highlight = level == NotificationPriorityLevel.CRITICAL
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            TriFoldMetricRow(
                label = "Work Schedule",
                value = if (state.workScheduleEnabled) "ENABLED" else "OFF",
                highlight = state.workScheduleEnabled
            )
            TriFoldMetricRow(
                label = "Sleep Schedule",
                value = if (state.sleepScheduleEnabled) "ENABLED" else "OFF",
                highlight = state.sleepScheduleEnabled
            )
        }
    }
}

/**
 * Third-column Live Multi-Hinge Geometry & Theme Telemetry column for the System tab in Tri-Fold mode.
 */
@Composable
fun TriFoldSystemTelemetryPanel(
    state: FocusSessionState,
    grantedPermissionsCount: Int,
    modifier: Modifier = Modifier
) {
    val config = LocalAdaptiveWindowConfig.current
    val weights = config.triFoldWeights

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("trifold_system_telemetry_column"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TriFoldTelemetrySectionCard(
            eyebrow = "AUTO LAYOUT GEOMETRY",
            title = config.formFactorLabel,
            icon = Icons.Rounded.ViewWeek
        ) {
            TriFoldMetricRow(
                label = "Active Hinges",
                value = "${config.hingeCount} vertical",
                highlight = config.hingeCount >= 2
            )
            TriFoldMetricRow(
                label = "Panel Split",
                value = "${(weights.primary * 100).toInt()} / ${(weights.supporting * 100).toInt()} / ${(weights.telemetry * 100).toInt()}%",
                highlight = true
            )
            TriFoldMetricRow(
                label = "Window Width",
                value = config.widthClassLabel
            )
            TriFoldMetricRow(
                label = "Font Scale",
                value = String.format("%.2fx", config.adaptiveLayout.fontScale)
            )
            TriFoldMetricRow(
                label = "Navigation",
                value = if (config.adaptiveLayout.useNavigationRail) "Nav Rail" else "Bottom Pill"
            )
        }

        TriFoldTelemetrySectionCard(
            eyebrow = "SYSTEM SNAPSHOT",
            title = "Theme & Readiness",
            icon = Icons.Rounded.AutoAwesome
        ) {
            TriFoldMetricRow(
                label = "AMOLED Black",
                value = if (state.themePreferences.amoledPureBlack) "ON" else "OFF",
                highlight = state.themePreferences.amoledPureBlack
            )
            TriFoldMetricRow(
                label = "Profile Tint",
                value = if (state.themePreferences.profileTintedAccent) "ON" else "OFF"
            )
            TriFoldMetricRow(
                label = "Guards Active",
                value = "$grantedPermissionsCount / 6",
                highlight = grantedPermissionsCount >= 6
            )
            TriFoldMetricRow(
                label = "Onboarding",
                value = if (state.hasCompletedOnboarding) "DONE" else "PENDING"
            )
        }
    }
}

/**
 * Third-column Live Setup Readiness Inspector inside [FirstLaunchSetupWizard] when in Tri-Fold mode.
 */
@Composable
fun TriFoldOnboardingReadinessInspector(
    currentStep: OnboardingStep,
    state: FocusSessionState,
    activateOnFinish: Boolean,
    grantedPermissionsCount: Int,
    modifier: Modifier = Modifier
) {
    val preferred = state.preferredFocusProfile.takeIf { it != FocusProfile.OFF }
        ?: FocusProfile.DO_NOT_DISTURB
    val progress by animateFloatAsState(
        targetValue = (grantedPermissionsCount.coerceIn(0, 6) / 6f),
        animationSpec = ExpressiveMotion.entranceTransitionSpring(),
        label = "trifold_wizard_readiness_progress"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("trifold_onboarding_readiness_inspector"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TriFoldTelemetrySectionCard(
            eyebrow = "LIVE SETUP INSPECTOR",
            title = "Your Shield Blueprint",
            icon = Icons.Rounded.AutoAwesome
        ) {
            TriFoldMetricRow(
                label = "Current Stage",
                value = "Step ${currentStep.stepNumber} / ${OnboardingStep.entries.size}",
                highlight = true
            )
            TriFoldMetricRow(
                label = "Default Profile",
                value = preferred.displayName,
                highlight = true
            )
            TriFoldMetricRow(
                label = "Session Timer",
                value = state.durationOption.label
            )
            TriFoldMetricRow(
                label = "Call Auto-Reply",
                value = if (state.autoReplyEnabled) "ENABLED" else "PAUSED",
                highlight = state.autoReplyEnabled
            )
            TriFoldMetricRow(
                label = "Arm on Finish",
                value = if (activateOnFinish) "YES" else "STANDBY"
            )
        }

        TriFoldTelemetrySectionCard(
            eyebrow = "LIVE GUARD STATUS",
            title = "$grantedPermissionsCount / 6 Permissions Active",
            icon = Icons.Rounded.Timer
        ) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Updates automatically as you toggle controls across Steps 1–4.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
