package com.example.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.FocusProfile
import com.example.core.FocusStateManager
import com.example.ui.theme.ExpressiveHaptics
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import java.util.Locale

internal fun formatRustFocusDuration(totalMinutes: Long): String {
    val safe = totalMinutes.coerceAtLeast(0L)
    val hrs = safe / 60L
    val mins = safe % 60L
    return when {
        hrs > 0L && mins > 0L -> "${hrs}h ${mins}m"
        hrs > 0L -> "${hrs}h"
        else -> "${mins}m"
    }
}

private data class ModeUsageRowSpec(
    val profile: FocusProfile,
    val label: String,
    val minutes: Int,
    val color: Color
)

/**
 * Material 3 Expressive Compose card backed by the Rust `usage_stats` core module
 * via the Sentinal JNI bridge ([FocusStateManager.rustUsageStatsFlow]).
 *
 * Displays active focus hours, today's focus time, consecutive-day streak,
 * top focus mode, distractions blocked, and a segmented per-mode breakdown.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RustUsageStatisticsCard(
    stateManager: FocusStateManager,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val adaptive = LocalSentinalAdaptiveLayout.current
    val usage by stateManager.rustUsageStatsFlow.collectAsState()
    val sessionState by stateManager.state.collectAsState()

    val isLiveSessionActive = sessionState.activeProfile != FocusProfile.OFF &&
        sessionState.sessionStartTimeMillis != null

    // Keep live active focus hours fresh every 60 seconds while a focus session is active
    LaunchedEffect(sessionState.activeProfile, sessionState.sessionStartTimeMillis) {
        stateManager.refreshRustUsageStatistics()
        if (isLiveSessionActive) {
            while (true) {
                delay(60_000L)
                stateManager.refreshRustUsageStatistics()
            }
        }
    }

    val modeRows = listOf(
        ModeUsageRowSpec(FocusProfile.WORK, "Work", usage.modeBreakdown.workMinutes, Color(0xFF4ADE80)),
        ModeUsageRowSpec(FocusProfile.GAMING, "Gaming", usage.modeBreakdown.gamingMinutes, Color(0xFF60A5FA)),
        ModeUsageRowSpec(FocusProfile.SLEEP, "Sleep", usage.modeBreakdown.sleepMinutes, Color(0xFFA78BFA)),
        ModeUsageRowSpec(FocusProfile.DO_NOT_DISTURB, "DND", usage.modeBreakdown.dndMinutes, Color(0xFFFB7185)),
        ModeUsageRowSpec(FocusProfile.CINEMA, "Cinema", usage.modeBreakdown.cinemaMinutes, Color(0xFFFBBF24))
    ).sortedByDescending { it.minutes }

    val totalBreakdownMinutes = modeRows.sumOf { it.minutes }.coerceAtLeast(1)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = ExpressiveMotion.entranceTransitionSpring())
            .testTag("rust_usage_statistics_card"),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(adaptive.cardPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header Row with JNI Bridge telemetry badge & manual refresh action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.QueryStats,
                                contentDescription = "Rust Active Focus Statistics",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Active Focus Hours",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (usage.isNativeJniSource) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                }
                            ) {
                                Text(
                                    text = if (usage.isNativeJniSource) {
                                        "JNI • ${usage.executionMicros}µs"
                                    } else {
                                        "RUST • ${usage.executionMicros}µs"
                                    },
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (usage.isNativeJniSource) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Rust usage_stats.rs • JNI Bridge Telemetry",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = {
                        ExpressiveHaptics.playSpringTap(context)
                        stateManager.refreshRustUsageStatistics()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("refresh_rust_usage_stats_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Rust usage statistics",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 2. Hero Active Focus Hours Panel
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rust_usage_hero_panel")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Hero Focus Hours + Adaptive Streak/Live Badges (stacks cleanly on narrow/large font)
                    val badgesContent: @Composable () -> Unit = {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = "Focus Streak",
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${usage.currentStreakDays}d streak",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        maxLines = 1,
                                        modifier = Modifier.testTag("rust_usage_streak_badge")
                                    )
                                }
                            }

                            if (isLiveSessionActive) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF10B981).copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.55f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF10B981))
                                        )
                                        Text(
                                            text = "LIVE • ${sessionState.activeProfile.displayName}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF10B981),
                                            maxLines = 1
                                        )
                                    }
                                }
                            } else if (usage.topFocusMode != FocusProfile.OFF) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "Top: ${usage.topFocusMode.displayName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (adaptive.shouldStackCompactRows) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "TOTAL ACTIVE FOCUS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.2f", usage.activeFocusHours),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("rust_active_focus_hours_value")
                                )
                                Text(
                                    text = "hrs",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                            Text(
                                text = "${formatRustFocusDuration(usage.totalActiveFocusMinutes)} across ${usage.activeDaysCount} active day${if (usage.activeDaysCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            badgesContent()
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "TOTAL ACTIVE FOCUS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%.2f", usage.activeFocusHours),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("rust_active_focus_hours_value")
                                    )
                                    Text(
                                        text = "hrs",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 5.dp)
                                    )
                                }
                                Text(
                                    text = "${formatRustFocusDuration(usage.totalActiveFocusMinutes)} across ${usage.activeDaysCount} active day${if (usage.activeDaysCount == 1) "" else "s"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                badgesContent()
                            }
                        }
                    }

                    // Today Focus Strip (wraps cleanly under large font scales)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Today: ${formatRustFocusDuration(usage.todayFocusMinutes.toLong())}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${usage.totalDistractionsBlocked} blocked",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 3. Adaptive 4-Metric KPI Row (reflows to 2x2 grid on narrow phones or large font scales)
            if (adaptive.shouldStackCompactRows) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UsageKpiTile(
                            label = "Sessions",
                            value = usage.totalSessions.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        UsageKpiTile(
                            label = "Avg",
                            value = "${usage.averageSessionMinutes}m",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UsageKpiTile(
                            label = "Longest",
                            value = formatRustFocusDuration(usage.longestSessionMinutes.toLong()),
                            modifier = Modifier.weight(1f)
                        )
                        UsageKpiTile(
                            label = "Blocked",
                            value = usage.totalDistractionsBlocked.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UsageKpiTile(
                        label = "Sessions",
                        value = usage.totalSessions.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    UsageKpiTile(
                        label = "Avg",
                        value = "${usage.averageSessionMinutes}m",
                        modifier = Modifier.weight(1f)
                    )
                    UsageKpiTile(
                        label = "Longest",
                        value = formatRustFocusDuration(usage.longestSessionMinutes.toLong()),
                        modifier = Modifier.weight(1f)
                    )
                    UsageKpiTile(
                        label = "Blocked",
                        value = usage.totalDistractionsBlocked.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4. Segmented Focus Hours Breakdown by Mode
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Focus Time by Mode",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Stacked horizontal bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val nonZeroModes = modeRows.filter { it.minutes > 0 }
                    if (nonZeroModes.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        )
                    } else {
                        nonZeroModes.forEach { spec ->
                            val fraction = (spec.minutes.toFloat() / totalBreakdownMinutes.toFloat())
                                .coerceIn(0.03f, 1f)
                            val animatedWeight by animateFloatAsState(
                                targetValue = fraction,
                                animationSpec = tween(durationMillis = 450),
                                label = "mode_bar_${spec.label}"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(animatedWeight)
                                    .fillMaxHeight()
                                    .background(spec.color)
                            )
                        }
                    }
                }

                // Compact mode breakdown rows
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    modeRows.forEach { spec ->
                        val sharePct = if (usage.totalActiveFocusMinutes > 0L) {
                            ((spec.minutes * 100L) / totalBreakdownMinutes).toInt()
                        } else {
                            0
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(spec.color)
                                )
                                Text(
                                    text = spec.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = formatRustFocusDuration(spec.minutes.toLong()),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${sharePct}%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(34.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageKpiTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
