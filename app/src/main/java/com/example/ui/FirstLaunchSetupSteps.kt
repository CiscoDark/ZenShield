package com.example.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneCallback
import androidx.compose.material.icons.rounded.PhoneMissed
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DurationOption
import com.example.core.FocusProfile
import com.example.core.FocusSessionState
import com.example.core.FocusStateManager
import com.example.ui.theme.ExpressiveHaptics
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Sequential 4-step structure for Sentinal's first-launch interactive setup guide.
 */
enum class OnboardingStep(
    val stepNumber: Int,
    val badgeLabel: String,
    val title: String,
    val subtitle: String,
    @DrawableRes val heroDrawableRes: Int,
    val heroContentDescription: String,
    val primaryActionLabel: String
) {
    WELCOME(
        stepNumber = 1,
        badgeLabel = "STEP 1 • OVERVIEW",
        title = "Welcome to Sentinal",
        subtitle = "Silence noise, bounce unwanted calls, and protect deep work, gaming, sleep, or theater sessions automatically.",
        heroDrawableRes = R.drawable.img_onboarding_welcome,
        heroContentDescription = "Sentinal luminous protective focus shield illustration",
        primaryActionLabel = "Explore Call Shield"
    ),
    SHIELD_PREVIEW(
        stepNumber = 2,
        badgeLabel = "STEP 2 • LIVE SANDBOX",
        title = "Call Auto-Reply & Shield",
        subtitle = "Test how Sentinal declines distractions with a courteous reply while letting urgent 2FA codes break through.",
        heroDrawableRes = R.drawable.img_onboarding_shield_preview,
        heroContentDescription = "Sentinal call bouncer auto-reply and urgent breakthrough illustration",
        primaryActionLabel = "Choose Default Focus"
    ),
    PROFILE_AND_TIMER(
        stepNumber = 3,
        badgeLabel = "STEP 3 • PERSONALIZE",
        title = "Default Focus & Timer",
        subtitle = "Pick the focus profile and timer duration that Sentinal arms whenever you tap Activate.",
        heroDrawableRes = R.drawable.img_onboarding_profile_timer,
        heroContentDescription = "Sentinal focus modes and timer dial illustration",
        primaryActionLabel = "Configure Permissions"
    ),
    PERMISSIONS(
        stepNumber = 4,
        badgeLabel = "STEP 4 • SYSTEM GUARDS",
        title = "Live System Permissions",
        subtitle = "Grant Android system guards now for full automation, or skip and finish anytime inside System settings.",
        heroDrawableRes = R.drawable.img_onboarding_permissions,
        heroContentDescription = "Sentinal Android system permission security nodes illustration",
        primaryActionLabel = "Finish Setup"
    )
}

private enum class ShieldSandboxSimulation {
    IDLE,
    INCOMING_CALL,
    URGENT_OTP
}

/**
 * Illustrated hero banner card displaying the custom 16:9 artwork for the active setup step.
 */
@Composable
fun OnboardingHeroArtworkCard(
    step: OnboardingStep,
    modifier: Modifier = Modifier,
    compactAspect: Boolean = false
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("onboarding_hero_card_${step.name.lowercase()}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (compactAspect) 2.15f else 16f / 9f)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            ) {
                Image(
                    painter = painterResource(id = step.heroDrawableRes),
                    contentDescription = step.heroContentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.25f),
                                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
                                )
                            )
                        )
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = step.badgeLabel,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = step.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Step 1: Concise 3-pillar value overview for Sentinal.
 */
@Composable
fun OnboardingWelcomePanel(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("onboarding_step_welcome_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OnboardingPillarCard(
            icon = Icons.Rounded.Shield,
            title = "5 Dedicated Focus Profiles",
            description = "Tailored shielding for Do Not Disturb, Gaming, Deep Work, Sleep, and Cinema with one tap."
        )
        OnboardingPillarCard(
            icon = Icons.Rounded.PhoneCallback,
            title = "Smart Call Auto-Reply Bouncer",
            description = "Silently declines non-starred interruptions and sends a custom auto-reply with 3-minute cooldowns."
        )
        OnboardingPillarCard(
            icon = Icons.Rounded.Memory,
            title = "Adaptive & Rust-Accelerated Engine",
            description = "Sub-millisecond notification classification, battery-aware polling, and foldable multi-pane polish."
        )
    }
}

@Composable
private fun OnboardingPillarCard(
    icon: ImageVector,
    title: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Step 2: Interactive Call Auto-Reply & Shield Preview Sandbox.
 */
@Composable
fun OnboardingShieldPreviewPanel(
    state: FocusSessionState,
    stateManager: FocusStateManager,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var simulation by remember { mutableStateOf(ShieldSandboxSimulation.INCOMING_CALL) }
    val previewProfile = state.preferredFocusProfile.takeIf { it != FocusProfile.OFF }
        ?: FocusProfile.DO_NOT_DISTURB
    val autoReplyPreviewText = remember(
        state.autoReplyMessageTemplate,
        state.perProfileAutoReplyMessages,
        previewProfile
    ) {
        stateManager.getAutoReplyMessage(previewProfile)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("onboarding_step_shield_preview_panel"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Auto-Reply Toggle Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhoneCallback,
                    contentDescription = "Declined Call Auto-Reply",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Declined Call Auto-Reply",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (state.autoReplyEnabled) {
                            "Enabled • Replies with 3-min per-caller cooldown"
                        } else {
                            "Paused • Calls are still declined silently"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.autoReplyEnabled,
                    onCheckedChange = { enabled ->
                        ExpressiveHaptics.playSpringTap(context)
                        stateManager.setAutoReplyEnabled(enabled)
                    },
                    modifier = Modifier.testTag("onboarding_auto_reply_switch")
                )
            }
        }

        // Interactive Sandbox Trigger Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val isCallSim = simulation == ShieldSandboxSimulation.INCOMING_CALL
            FilledTonalButton(
                onClick = {
                    ExpressiveHaptics.playSpringTap(context)
                    simulation = ShieldSandboxSimulation.INCOMING_CALL
                },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (isCallSim) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (isCallSim) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_sim_call_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhoneMissed,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Simulate Call",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold
                )
            }

            val isOtpSim = simulation == ShieldSandboxSimulation.URGENT_OTP
            FilledTonalButton(
                onClick = {
                    ExpressiveHaptics.playSpringTap(context)
                    simulation = ShieldSandboxSimulation.URGENT_OTP
                },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (isOtpSim) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (isOtpSim) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_sim_otp_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MarkEmailRead,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Simulate OTP",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Spring-Animated Live Simulation Outcome Card
        AnimatedContent(
            targetState = Pair(simulation, state.autoReplyEnabled),
            transitionSpec = {
                (fadeIn(ExpressiveMotion.entranceTransitionSpring()) +
                    scaleIn(initialScale = 0.96f, animationSpec = ExpressiveMotion.entranceTransitionSpring()))
                    .togetherWith(
                        fadeOut(ExpressiveMotion.entranceTransitionSpring()) +
                            scaleOut(targetScale = 0.96f, animationSpec = ExpressiveMotion.entranceTransitionSpring())
                    )
            },
            label = "onboarding_shield_sandbox_preview"
        ) { (simMode, autoReplyOn) ->
            when (simMode) {
                ShieldSandboxSimulation.URGENT_OTP -> {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_sim_result_otp")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Allowed Urgent OTP",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "P1 CRITICAL • ALLOWED THROUGH",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            Text(
                                text = "Authenticator: Your 2FA code is 491-820",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Sentinal recognizes security codes, emergency keywords, and starred contacts so vital alerts never get missed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                ShieldSandboxSimulation.INCOMING_CALL, ShieldSandboxSimulation.IDLE -> {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_sim_result_call")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhoneMissed,
                                    contentDescription = "Simulated Declined Call",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (autoReplyOn) {
                                        "CALL BOUNCED • AUTO-REPLY SENT"
                                    } else {
                                        "CALL BOUNCED SILENTLY"
                                    },
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "Incoming call from Alex Rivera (+1 415-555-0199)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (autoReplyOn) {
                                        autoReplyPreviewText
                                    } else {
                                        "Auto-reply is currently toggled OFF. Sentinal quietly declines the call without dispatching a message."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Step 3: Default Focus Profile & Timer Duration Picker.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingProfileAndTimerPanel(
    state: FocusSessionState,
    stateManager: FocusStateManager,
    activateOnFinish: Boolean,
    onActivateOnFinishChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selectableProfiles = remember {
        listOf(
            FocusProfile.DO_NOT_DISTURB,
            FocusProfile.GAMING,
            FocusProfile.WORK,
            FocusProfile.SLEEP,
            FocusProfile.CINEMA
        )
    }
    val selectedProfile = state.preferredFocusProfile.takeIf { it != FocusProfile.OFF }
        ?: FocusProfile.DO_NOT_DISTURB

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("onboarding_step_profile_timer_panel"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Preferred Focus Profile",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            selectableProfiles.chunked(2).forEach { rowProfiles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowProfiles.forEach { profile ->
                        val isSelected = selectedProfile == profile
                        val scale by animateFloatAsState(
                            targetValue = if (isSelected) 1.015f else 1f,
                            animationSpec = ExpressiveMotion.entranceTransitionSpring(),
                            label = "onboarding_profile_scale_${profile.id}"
                        )
                        val containerColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                profile.accentColor.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            animationSpec = ExpressiveMotion.smoothColorSpring(),
                            label = "onboarding_profile_bg_${profile.id}"
                        )
                        val borderColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                profile.accentColor
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            },
                            animationSpec = ExpressiveMotion.smoothColorSpring(),
                            label = "onboarding_profile_border_${profile.id}"
                        )

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = containerColor,
                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 76.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    ExpressiveHaptics.playSpringTap(context)
                                    stateManager.setPreferredFocusProfile(profile)
                                }
                                .testTag("onboarding_profile_${profile.id.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = profile.accentColor.copy(alpha = if (isSelected) 0.32f else 0.16f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = profile.icon,
                                            contentDescription = profile.displayName,
                                            tint = profile.accentColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isSelected) "Selected default" else "Tap to choose",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (rowProfiles.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Default Timer Selection
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Default Session Timer",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DurationOption.entries.forEach { option ->
                    val selected = state.durationOption == option
                    FilterChip(
                        selected = selected,
                        onClick = {
                            ExpressiveHaptics.playSpringTap(context)
                            stateManager.setDuration(option)
                        },
                        label = {
                            Text(
                                text = option.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("onboarding_duration_${option.name.lowercase()}")
                    )
                }
            }
        }

        // Optional Immediate Activation Switch
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Activate ${selectedProfile.displayName} after setup",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Starts your chosen shield immediately on Finish",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = activateOnFinish,
                    onCheckedChange = { checked ->
                        ExpressiveHaptics.playSpringTap(context)
                        onActivateOnFinishChange(checked)
                    },
                    modifier = Modifier.testTag("onboarding_activate_immediately_switch")
                )
            }
        }
    }
}

/**
 * Step 4: Grouped Live 6-Permission Checklist with Non-Blocking Skip Option.
 */
@Composable
fun OnboardingPermissionsPanel(
    hasNotificationListener: Boolean,
    hasDndAccess: Boolean,
    hasRuntimePermissions: Boolean,
    hasBatteryExemption: Boolean,
    hasUsageStatsAccess: Boolean,
    hasOverlayPermission: Boolean,
    grantedPermissionsCount: Int,
    onRequestRuntimePermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val progress by animateFloatAsState(
        targetValue = (grantedPermissionsCount.coerceIn(0, 6) / 6f),
        animationSpec = ExpressiveMotion.entranceTransitionSpring(),
        label = "onboarding_permissions_progress"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("onboarding_step_permissions_panel"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Permission Readiness Progress Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "System Guard Readiness",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$grantedPermissionsCount/6 ACTIVE",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("onboarding_permissions_counter")
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
                Text(
                    text = if (grantedPermissionsCount >= 6) {
                        "Every Android system guard is active — Sentinal is operating at full capability."
                    } else {
                        "Grant what you need now. Status updates live when you return, or tap Skip for Now."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Group 1: Core Focus Guards
        OnboardingPermissionGroupCard(
            groupTitle = "Core Focus Guards",
            groupIcon = Icons.Rounded.Security
        ) {
            OnboardingPermissionRow(
                title = "Notification Listener",
                rationale = "Silences distracting alerts and detects declined calls for auto-reply.",
                isGranted = hasNotificationListener,
                actionLabel = "Enable",
                testTagName = "onboarding_perm_notification_listener",
                onGrantClick = {
                    ExpressiveHaptics.playSpringTap(context)
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            OnboardingPermissionRow(
                title = "DND Interruption Policy",
                rationale = "Syncs Android's Do Not Disturb filter with your active focus profile.",
                isGranted = hasDndAccess,
                actionLabel = "Grant",
                testTagName = "onboarding_perm_dnd_access",
                onGrantClick = {
                    ExpressiveHaptics.playSpringTap(context)
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                    }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            OnboardingPermissionRow(
                title = "Contacts, Calls & Alerts",
                rationale = "Lets starred contacts break through and bounces spam calls cleanly.",
                isGranted = hasRuntimePermissions,
                actionLabel = "Allow",
                testTagName = "onboarding_perm_runtime",
                onGrantClick = onRequestRuntimePermissions
            )
        }

        // Group 2: Smart Automation & Reliability
        OnboardingPermissionGroupCard(
            groupTitle = "Automation & Reliability",
            groupIcon = Icons.Rounded.Tune
        ) {
            OnboardingPermissionRow(
                title = "Usage Stats Access",
                rationale = "Detects when you launch a game to offer instant Gaming Mode.",
                isGranted = hasUsageStatsAccess,
                actionLabel = "Grant",
                testTagName = "onboarding_perm_usage_stats",
                onGrantClick = {
                    ExpressiveHaptics.playSpringTap(context)
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        })
                    }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            OnboardingPermissionRow(
                title = "Display Over Other Apps",
                rationale = "Shows the non-intrusive 5-second Gaming Mode pill over full-screen games.",
                isGranted = hasOverlayPermission,
                actionLabel = "Grant",
                testTagName = "onboarding_perm_overlay",
                onGrantClick = {
                    ExpressiveHaptics.playSpringTap(context)
                    GamingModePopupManager.requestOverlayPermission(context)
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            OnboardingPermissionRow(
                title = "Battery Exemption",
                rationale = "Keeps focus timers and call guards alive without OEM background kills.",
                isGranted = hasBatteryExemption,
                actionLabel = "Exempt",
                testTagName = "onboarding_perm_battery",
                onGrantClick = {
                    ExpressiveHaptics.playSpringTap(context)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        runCatching {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        }.onFailure {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun OnboardingPermissionGroupCard(
    groupTitle: String,
    groupIcon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = groupIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = groupTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun OnboardingPermissionRow(
    title: String,
    rationale: String,
    isGranted: Boolean,
    actionLabel: String,
    testTagName: String,
    onGrantClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = rationale,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (isGranted) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.testTag("${testTagName}_active")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "$title active",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Active",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        } else {
            FilledTonalButton(
                onClick = onGrantClick,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(testTagName)
            ) {
                Text(
                    text = actionLabel,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * System tab card allowing users to replay the First-Launch Tutorial & Setup Guide anytime.
 */
@Composable
fun SystemSetupGuideReplayCard(
    hasCompletedOnboarding: Boolean,
    preferredProfile: FocusProfile,
    grantedPermissionsCount: Int,
    onReplayTutorial: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("system_setup_guide_replay_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "First-Launch Setup Guide",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "First-Launch Tutorial & Setup Guide",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Default: ${preferredProfile.displayName} • $grantedPermissionsCount/6 guards active",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (hasCompletedOnboarding) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    }
                ) {
                    Text(
                        text = if (hasCompletedOnboarding) "SETUP COMPLETE" else "PENDING",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (hasCompletedOnboarding) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                FilledTonalButton(
                    onClick = {
                        ExpressiveHaptics.playSpringTap(context)
                        onReplayTutorial()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_replay_onboarding_tutorial")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Replay Tutorial",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
