package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ExpressiveHaptics
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.JetBrainsMonoFontFamily

private fun AdaptiveLayoutOverride.iconVector(): ImageVector = when (this) {
    AdaptiveLayoutOverride.AUTO -> Icons.Rounded.AutoAwesome
    AdaptiveLayoutOverride.COMPACT_PHONE -> Icons.Rounded.PhoneAndroid
    AdaptiveLayoutOverride.FOLDABLE_BOOK -> Icons.Rounded.MenuBook
    AdaptiveLayoutOverride.FOLDABLE_TABLETOP -> Icons.Rounded.Splitscreen
    AdaptiveLayoutOverride.EXPANDED_TABLET -> Icons.Rounded.TabletAndroid
    AdaptiveLayoutOverride.TRIFOLD -> Icons.Rounded.ViewWeek
}

/**
 * Interactive WindowSizeClass, Multi-Hinge & Tri-Fold Studio card inside the System tab.
 * Shows live width/height WindowSizeClass, form factor, fold posture, hinge count, pane mode,
 * and allows instant one-tap preview overrides across Cover/Phone, Book, Tabletop, Tablet, and Tri-Fold.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdaptiveLayoutSwitcherCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val config = LocalAdaptiveWindowConfig.current
    val onSelectOverride = LocalAdaptiveLayoutOverrideController.current
    val adaptive = config.adaptiveLayout

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = ExpressiveMotion.entranceTransitionSpring())
            .testTag("adaptive_layout_switcher_card"),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (config.isOverridden) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(adaptive.cardPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Devices,
                            contentDescription = "Adaptive WindowSizeClass Studio",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto Layout & Tri-Fold Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = config.overrideMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Live WindowSizeClass & Multi-Hinge Telemetry Strip
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LayoutTelemetryBadge(
                        label = "WIDTH",
                        value = config.widthClassLabel
                    )
                    LayoutTelemetryBadge(
                        label = "POSTURE",
                        value = config.foldPosture.displayLabel
                    )
                    LayoutTelemetryBadge(
                        label = "PANES",
                        value = config.paneMode.displayLabel
                    )
                    LayoutTelemetryBadge(
                        label = "HINGES",
                        value = "${config.hingeCount}"
                    )
                    LayoutTelemetryBadge(
                        label = "NAV",
                        value = if (adaptive.useNavigationRail) "Nav Rail" else "Bottom Pill"
                    )
                    if (config.isTriFold) {
                        val w = config.triFoldWeights
                        LayoutTelemetryBadge(
                            label = "SPLIT",
                            value = "${(w.primary * 100).toInt()}/${(w.supporting * 100).toInt()}/${(w.telemetry * 100).toInt()}%"
                        )
                    } else if (config.hinge.isSeparating) {
                        LayoutTelemetryBadge(
                            label = "HINGE",
                            value = "${config.hinge.thicknessDp.value.toInt()}dp"
                        )
                    }
                }
            }

            // Live Layout Override Switcher Chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdaptiveLayoutOverride.entries.forEach { preset ->
                    val isSelected = config.overrideMode == preset
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        animationSpec = ExpressiveMotion.smoothColorSpring(),
                        label = "override_chip_bg_${preset.name}"
                    )
                    val fgColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = ExpressiveMotion.smoothColorSpring(),
                        label = "override_chip_fg_${preset.name}"
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Surface(
                        shape = CircleShape,
                        color = bgColor,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            }
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = LocalIndication.current
                            ) {
                                ExpressiveHaptics.playSpringTap(context)
                                onSelectOverride(preset)
                            }
                            .testTag("layout_override_chip_${preset.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = preset.iconVector(),
                                contentDescription = preset.label,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else fgColor,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = fgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LayoutTelemetryBadge(
    label: String,
    value: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Compact TopAppBar pill shown whenever a manual layout preview override is active,
 * allowing instant one-tap reset back to [AdaptiveLayoutOverride.AUTO] from any tab.
 */
@Composable
fun ActiveLayoutOverrideChip(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val config = LocalAdaptiveWindowConfig.current
    val onSelectOverride = LocalAdaptiveLayoutOverrideController.current

    if (!config.isOverridden) return

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .clickable {
                ExpressiveHaptics.playSpringTap(context)
                onSelectOverride(AdaptiveLayoutOverride.AUTO)
            }
            .testTag("active_layout_override_reset_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = config.overrideMode.shortBadge,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Reset layout override to Auto",
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
