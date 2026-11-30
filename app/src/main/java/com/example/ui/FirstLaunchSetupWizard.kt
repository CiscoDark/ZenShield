package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.FocusSessionState
import com.example.core.FocusStateManager
import com.example.ui.theme.ExpressiveHaptics
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Full-screen interactive First-Launch Tutorial & Setup Wizard for Sentinal.
 *
 * Adapts dynamically to Compact phones, Expanded tablets (Two-Pane Horizontal),
 * Foldable Book posture (vertical hinge spine), and Foldable Tabletop posture
 * (top hero display + horizontal hinge strip + bottom interactive controls).
 */
@Composable
fun FirstLaunchSetupWizard(
    state: FocusSessionState,
    stateManager: FocusStateManager,
    hasNotificationListener: Boolean,
    hasDndAccess: Boolean,
    hasRuntimePermissions: Boolean,
    hasBatteryExemption: Boolean,
    hasUsageStatsAccess: Boolean,
    hasOverlayPermission: Boolean,
    grantedPermissionsCount: Int,
    onRequestRuntimePermissions: () -> Unit,
    onFinish: (activatePreferredProfile: Boolean) -> Unit,
    onSkip: () -> Unit,
    isReplay: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val windowConfig = LocalAdaptiveWindowConfig.current
    val adaptive = windowConfig.adaptiveLayout

    val steps = OnboardingStep.entries
    var currentStepIndex by rememberSaveable { mutableIntStateOf(0) }
    var activateOnFinish by rememberSaveable { mutableStateOf(false) }

    val currentStep = steps[currentStepIndex.coerceIn(0, steps.lastIndex)]
    val isFirstStep = currentStepIndex == 0
    val isLastStep = currentStepIndex == steps.lastIndex

    // Step backward on system Back; allow closing on Step 1 when replaying from System settings
    BackHandler(enabled = !isFirstStep || isReplay) {
        ExpressiveHaptics.playSpringTap(context)
        if (!isFirstStep) {
            currentStepIndex -= 1
        } else {
            onSkip()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxSize()
            .testTag("first_launch_setup_wizard")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Top Progress Header & Skip Action
            OnboardingTopProgressHeader(
                currentStepIndex = currentStepIndex,
                totalSteps = steps.size,
                isReplay = isReplay,
                onSkip = {
                    ExpressiveHaptics.playSpringTap(context)
                    onSkip()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = adaptive.contentHorizontalPadding, vertical = 10.dp)
            )

            // Main Adaptive Content Area with Medium-Bouncy Low-Stiffness Spring Transitions
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val enterSlide = slideInHorizontally(
                        animationSpec = ExpressiveMotion.entranceTransitionSpring()
                    ) { width -> if (forward) (width * 0.28f).toInt() else -(width * 0.28f).toInt() }
                    val exitSlide = slideOutHorizontally(
                        animationSpec = ExpressiveMotion.entranceTransitionSpring()
                    ) { width -> if (forward) -(width * 0.22f).toInt() else (width * 0.22f).toInt() }

                    (enterSlide + fadeIn(ExpressiveMotion.entranceTransitionSpring()))
                        .togetherWith(exitSlide + fadeOut(ExpressiveMotion.entranceTransitionSpring()))
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "onboarding_step_transition"
            ) { step ->
                val interactiveStepContent: @Composable () -> Unit = {
                    when (step) {
                        OnboardingStep.WELCOME -> {
                            OnboardingWelcomePanel()
                        }
                        OnboardingStep.SHIELD_PREVIEW -> {
                            OnboardingShieldPreviewPanel(
                                state = state,
                                stateManager = stateManager
                            )
                        }
                        OnboardingStep.PROFILE_AND_TIMER -> {
                            OnboardingProfileAndTimerPanel(
                                state = state,
                                stateManager = stateManager,
                                activateOnFinish = activateOnFinish,
                                onActivateOnFinishChange = { activateOnFinish = it }
                            )
                        }
                        OnboardingStep.PERMISSIONS -> {
                            OnboardingPermissionsPanel(
                                hasNotificationListener = hasNotificationListener,
                                hasDndAccess = hasDndAccess,
                                hasRuntimePermissions = hasRuntimePermissions,
                                hasBatteryExemption = hasBatteryExemption,
                                hasUsageStatsAccess = hasUsageStatsAccess,
                                hasOverlayPermission = hasOverlayPermission,
                                grantedPermissionsCount = grantedPermissionsCount,
                                onRequestRuntimePermissions = onRequestRuntimePermissions
                            )
                        }
                    }
                }

                when (windowConfig.paneMode) {
                    AdaptivePaneMode.SINGLE_PANE -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 640.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(
                                        horizontal = adaptive.contentHorizontalPadding,
                                        vertical = 8.dp
                                    ),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                OnboardingHeroArtworkCard(step = step)
                                interactiveStepContent()
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }

                    AdaptivePaneMode.TWO_PANE_HORIZONTAL -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 1200.dp)
                                    .padding(
                                        horizontal = adaptive.contentHorizontalPadding,
                                        vertical = 8.dp
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(24.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(windowConfig.primaryPaneWeight)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    OnboardingHeroArtworkCard(step = step)
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f - windowConfig.primaryPaneWeight)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    interactiveStepContent()
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }
                        }
                    }

                    AdaptivePaneMode.TWO_PANE_BOOK -> {
                        val hingeGap = maxOf(18.dp, windowConfig.hinge.thicknessDp + 14.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    horizontal = adaptive.contentHorizontalPadding,
                                    vertical = 8.dp
                                ),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(windowConfig.primaryPaneWeight)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                OnboardingHeroArtworkCard(step = step)
                            }
                            Box(
                                modifier = Modifier
                                    .width(hingeGap)
                                    .fillMaxHeight()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .fillMaxHeight()
                                        .background(
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
                                            CircleShape
                                        )
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f - windowConfig.primaryPaneWeight)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                interactiveStepContent()
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }

                    AdaptivePaneMode.TWO_PANE_TABLETOP -> {
                        val hingeGap = maxOf(22.dp, windowConfig.hinge.thicknessDp + 12.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = adaptive.contentHorizontalPadding)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(windowConfig.primaryPaneWeight)
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 6.dp)
                            ) {
                                OnboardingHeroArtworkCard(
                                    step = step,
                                    compactAspect = true
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(hingeGap),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.5.dp)
                                        .background(
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                            CircleShape
                                        )
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = "SETUP GUIDE • INTERACTIVE",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.5.dp)
                                        .background(
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                            CircleShape
                                        )
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f - windowConfig.primaryPaneWeight)
                                    .verticalScroll(rememberScrollState())
                                    .padding(top = 6.dp, bottom = 10.dp)
                            ) {
                                interactiveStepContent()
                            }
                        }
                    }

                    AdaptivePaneMode.THREE_PANE_TRIFOLD -> {
                        val weights = windowConfig.triFoldWeights
                        val hinge1 = windowConfig.hinges.getOrNull(0)
                        val hinge2 = windowConfig.hinges.getOrNull(1)

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .testTag("onboarding_trifold_three_pane"),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(weights.primary)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OnboardingHeroArtworkCard(step = step)
                            }

                            TriFoldVerticalHingeSpine(
                                hingeNumber = 1,
                                hinge = hinge1,
                                testTagName = "onboarding_trifold_hinge_1"
                            )

                            Column(
                                modifier = Modifier
                                    .weight(weights.supporting)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                interactiveStepContent()
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            TriFoldVerticalHingeSpine(
                                hingeNumber = 2,
                                hinge = hinge2,
                                testTagName = "onboarding_trifold_hinge_2"
                            )

                            Column(
                                modifier = Modifier
                                    .weight(weights.telemetry)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TriFoldOnboardingReadinessInspector(
                                    currentStep = step,
                                    state = state,
                                    activateOnFinish = activateOnFinish,
                                    grantedPermissionsCount = grantedPermissionsCount
                                )
                            }
                        }
                    }
                }
            }

            // Sticky Bottom Navigation Dock
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(
                            horizontal = adaptive.contentHorizontalPadding,
                            vertical = 12.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isFirstStep) {
                        OutlinedButton(
                            onClick = {
                                ExpressiveHaptics.playSpringTap(context)
                                currentStepIndex = (currentStepIndex - 1).coerceAtLeast(0)
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Previous step",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Back", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (isLastStep && grantedPermissionsCount < 6) {
                        TextButton(
                            onClick = {
                                ExpressiveHaptics.playSpringTap(context)
                                onFinish(activateOnFinish)
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_skip_permissions_button")
                        ) {
                            Text(
                                text = "Skip for Now",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = {
                            ExpressiveHaptics.playSpringTap(context)
                            if (isLastStep) {
                                onFinish(activateOnFinish)
                            } else {
                                currentStepIndex = (currentStepIndex + 1).coerceAtMost(steps.lastIndex)
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("onboarding_next_button")
                    ) {
                        Text(
                            text = currentStep.primaryActionLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = if (isLastStep) {
                                Icons.Rounded.Check
                            } else {
                                Icons.AutoMirrored.Rounded.ArrowForward
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingTopProgressHeader(
    currentStepIndex: Int,
    totalSteps: Int,
    isReplay: Boolean,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "Sentinal Setup",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isReplay) "Sentinal Setup Guide" else "Sentinal First-Launch",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Step ${currentStepIndex + 1} of $totalSteps",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            TextButton(
                onClick = onSkip,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_skip_button")
            ) {
                Text(
                    text = if (isReplay) "Close" else "Skip",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 4-Segment Spring-Animated Step Progress Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(totalSteps) { index ->
                val isCompletedOrActive = index <= currentStepIndex
                val segmentColor by animateColorAsState(
                    targetValue = if (isCompletedOrActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    animationSpec = ExpressiveMotion.smoothColorSpring(),
                    label = "onboarding_segment_color_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(segmentColor)
                )
            }
        }
    }
}
