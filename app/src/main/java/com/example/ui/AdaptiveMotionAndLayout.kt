package com.example.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.SentinalWorkspaceTab
import com.example.ui.theme.ExpressiveHaptics
import com.example.ui.theme.ExpressiveMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Container-based responsive width breakpoints following Material Design 3 adaptive guidelines.
 */
enum class SentinalWindowWidthClass {
    COMPACT,   // < 600.dp (phones, portrait)
    MEDIUM,    // 600.dp..839.dp (foldables unfolded, small tablets)
    EXPANDED   // >= 840.dp (landscape tablets, large foldables, ChromeOS)
}

/**
 * Adaptive layout & accessibility scaling tokens computed from actual available
 * container constraints (`BoxWithConstraints`) and `LocalDensity.current.fontScale`.
 */
@Immutable
data class SentinalAdaptiveLayout(
    val widthClass: SentinalWindowWidthClass,
    val maxWidthDp: Dp,
    val fontScale: Float,
    val isNarrowPhone: Boolean,
    val isLargeFontScale: Boolean,
    val shouldStackCompactRows: Boolean,
    val useNavigationRail: Boolean,
    val useTwoPaneLayout: Boolean,
    val contentHorizontalPadding: Dp,
    val cardPadding: Dp,
    val sectionSpacing: Dp,
    val bentoColumns: Int,
    val quickRulesColumns: Int,
    val maxReadableContentWidth: Dp
) {
    companion object {
        fun fromConstraints(maxWidth: Dp, fontScale: Float = 1.0f): SentinalAdaptiveLayout {
            val widthClass = when {
                maxWidth >= 840.dp -> SentinalWindowWidthClass.EXPANDED
                maxWidth >= 600.dp -> SentinalWindowWidthClass.MEDIUM
                else -> SentinalWindowWidthClass.COMPACT
            }
            val isNarrow = maxWidth < 360.dp
            val isLargeFont = fontScale >= 1.25f
            val shouldStack = isNarrow || isLargeFont
            val useRail = widthClass != SentinalWindowWidthClass.COMPACT
            val useTwoPane = widthClass == SentinalWindowWidthClass.EXPANDED

            val hPad = when {
                isNarrow -> 12.dp
                widthClass == SentinalWindowWidthClass.COMPACT -> 16.dp
                widthClass == SentinalWindowWidthClass.MEDIUM -> 20.dp
                else -> 24.dp
            }
            val cardPad = when {
                isNarrow -> 14.dp
                widthClass == SentinalWindowWidthClass.COMPACT -> 16.dp
                else -> 20.dp
            }
            val sectionGap = when {
                isNarrow -> 12.dp
                widthClass == SentinalWindowWidthClass.COMPACT -> 14.dp
                else -> 18.dp
            }
            val bentoCols = when {
                isNarrow && isLargeFont -> 1
                widthClass == SentinalWindowWidthClass.COMPACT -> 2
                widthClass == SentinalWindowWidthClass.MEDIUM -> 3
                else -> 2 // Inside two-pane right column on EXPANDED
            }
            val quickRuleCols = when {
                isNarrow && isLargeFont -> 1
                else -> 2
            }
            val maxReadable = when (widthClass) {
                SentinalWindowWidthClass.COMPACT -> Dp.Unspecified
                SentinalWindowWidthClass.MEDIUM -> 740.dp
                SentinalWindowWidthClass.EXPANDED -> 1160.dp
            }

            return SentinalAdaptiveLayout(
                widthClass = widthClass,
                maxWidthDp = maxWidth,
                fontScale = fontScale,
                isNarrowPhone = isNarrow,
                isLargeFontScale = isLargeFont,
                shouldStackCompactRows = shouldStack,
                useNavigationRail = useRail,
                useTwoPaneLayout = useTwoPane,
                contentHorizontalPadding = hPad,
                cardPadding = cardPad,
                sectionSpacing = sectionGap,
                bentoColumns = bentoCols,
                quickRulesColumns = quickRuleCols,
                maxReadableContentWidth = maxReadable
            )
        }
    }
}

val LocalSentinalAdaptiveLayout = staticCompositionLocalOf {
    SentinalAdaptiveLayout.fromConstraints(maxWidth = 411.dp, fontScale = 1.0f)
}

/**
 * Container-aware provider wrapping the root workspace in `BoxWithConstraints` so
 * foldables, tablets, multi-window mode, and large system font scales update reactively.
 */
@Composable
fun ProvideSentinalAdaptiveLayout(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val adaptiveLayout = remember(maxWidth, fontScale) {
            SentinalAdaptiveLayout.fromConstraints(
                maxWidth = maxWidth,
                fontScale = fontScale
            )
        }
        CompositionLocalProvider(LocalSentinalAdaptiveLayout provides adaptiveLayout) {
            content()
        }
    }
}

/**
 * Staggered expressive spring entrance modifier for dashboard cards and sections.
 * Respects [ExpressiveMotion.effectiveScaleFactor] so `0x` / reduced-motion snaps immediately.
 */
fun Modifier.expressiveEntrance(
    index: Int = 0,
    enabled: Boolean = true
): Modifier = composed {
    val scaleFactor = ExpressiveMotion.effectiveScaleFactor()
    if (!enabled || scaleFactor <= 0.01f) {
        this
    } else {
        val progress = remember { Animatable(0f) }
        val alpha = remember { Animatable(0f) }

        LaunchedEffect(Unit) {
            val staggerMs = ExpressiveMotion.computeScaledDurationMillis(
                baseDurationMillis = index.coerceIn(0, 6) * 34
            ).toLong()
            if (staggerMs > 0L) {
                delay(staggerMs)
            }
            launch {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = ExpressiveMotion.entranceTransitionSpring()
                )
            }
            launch {
                alpha.animateTo(
                    targetValue = 1f,
                    animationSpec = ExpressiveMotion.entranceTransitionSpring()
                )
            }
        }

        val density = LocalDensity.current
        val offsetPx = with(density) { 18.dp.toPx() }
        this.graphicsLayer {
            val p = progress.value
            this.alpha = alpha.value.coerceIn(0f, 1f)
            translationY = (1f - p) * offsetPx
            val s = 0.965f + (0.035f * p)
            scaleX = s
            scaleY = s
        }
    }
}

/**
 * Custom medium-bouncy, low-stiffness spring transition for full-screen overlays
 * (Cinema Mode, Session History).
 */
fun expressiveOverlayEnter(): EnterTransition =
    slideInVertically(animationSpec = ExpressiveMotion.entranceTransitionSpring()) { fullHeight ->
        (fullHeight * 0.08f).toInt()
    } + fadeIn(animationSpec = ExpressiveMotion.entranceTransitionSpring()) +
        scaleIn(initialScale = 0.96f, animationSpec = ExpressiveMotion.entranceTransitionSpring())

fun expressiveOverlayExit(): ExitTransition =
    slideOutVertically(animationSpec = ExpressiveMotion.entranceTransitionSpring()) { fullHeight ->
        (fullHeight * 0.06f).toInt()
    } + fadeOut(animationSpec = ExpressiveMotion.entranceTransitionSpring()) +
        scaleOut(targetScale = 0.97f, animationSpec = ExpressiveMotion.entranceTransitionSpring())

/**
 * Custom medium-bouncy, low-stiffness spring expand/collapse transition for conditional banners,
 * expandable cards, and live panels.
 */
fun expressiveBannerEnter(): EnterTransition =
    expandVertically(
        animationSpec = ExpressiveMotion.entranceTransitionSpring(),
        expandFrom = Alignment.Top
    ) + fadeIn(animationSpec = ExpressiveMotion.entranceTransitionSpring())

fun expressiveBannerExit(): ExitTransition =
    shrinkVertically(
        animationSpec = ExpressiveMotion.entranceTransitionSpring(),
        shrinkTowards = Alignment.Top
    ) + fadeOut(animationSpec = ExpressiveMotion.entranceTransitionSpring())

/**
 * Custom medium-bouncy, low-stiffness spring scale + fade transition for inline pills, chips,
 * and countdown badges.
 */
fun expressiveScaleFadeEnter(initialScale: Float = 0.88f): EnterTransition =
    scaleIn(
        initialScale = initialScale,
        animationSpec = ExpressiveMotion.entranceTransitionSpring()
    ) + fadeIn(animationSpec = ExpressiveMotion.entranceTransitionSpring())

fun expressiveScaleFadeExit(targetScale: Float = 0.88f): ExitTransition =
    scaleOut(
        targetScale = targetScale,
        animationSpec = ExpressiveMotion.entranceTransitionSpring()
    ) + fadeOut(animationSpec = ExpressiveMotion.entranceTransitionSpring())

/**
 * Compact 48dp circular tonal icon button with fluid spring press compression,
 * corner-radius morphing, Material ripple feedback, and haptic spring tap.
 */
@Composable
fun ExpressiveTactileIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color? = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
    testTagName: String? = null
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 13.dp else 24.dp,
        animationSpec = ExpressiveMotion.snappySpatialSpring(),
        label = "tactile_icon_corner_$contentDescription"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = ExpressiveMotion.bouncySpatialSpring(),
        label = "tactile_icon_scale_$contentDescription"
    )

    val taggedModifier = if (testTagName != null) {
        modifier.testTag(testTagName)
    } else {
        modifier
    }

    Box(
        modifier = taggedModifier.size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            border = borderColor?.let { BorderStroke(1.dp, it) },
            modifier = Modifier
                .size(42.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(RoundedCornerShape(cornerRadius))
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current
                ) {
                    ExpressiveHaptics.playSpringTap(context)
                    onClick()
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Persistent Material 3 Expressive Navigation Rail for Medium (foldables) and Expanded (tablets)
 * screen widths, replacing the floating bottom dock for ergonomic thumb reach.
 */
@Composable
fun SentinalAdaptiveNavigationRail(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
        ),
        modifier = modifier
            .fillMaxHeight()
            .width(88.dp)
            .testTag("expressive_adaptive_nav_rail")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            SentinalWorkspaceTab.entries.forEachIndexed { index, tab ->
                val isSelected = selectedTabIndex == index
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val itemScale by animateFloatAsState(
                    targetValue = when {
                        isPressed -> 0.91f
                        isSelected -> 1.04f
                        else -> 1f
                    },
                    animationSpec = ExpressiveMotion.bouncySpatialSpring(),
                    label = "rail_scale_${tab.name}"
                )
                val pillCorner by animateDpAsState(
                    targetValue = when {
                        isPressed -> 12.dp
                        isSelected -> 20.dp
                        else -> 14.dp
                    },
                    animationSpec = ExpressiveMotion.bouncySpatialSpring(),
                    label = "rail_corner_${tab.name}"
                )
                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        Color.Transparent
                    },
                    animationSpec = ExpressiveMotion.smoothColorSpring(),
                    label = "rail_bg_${tab.name}"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = ExpressiveMotion.smoothColorSpring(),
                    label = "rail_fg_${tab.name}"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = itemScale
                            scaleY = itemScale
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current
                        ) {
                            if (index != selectedTabIndex) {
                                ExpressiveHaptics.playSpringTap(context)
                                onTabSelected(index)
                            }
                        }
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                        .testTag(tab.tag)
                ) {
                    Surface(
                        shape = RoundedCornerShape(pillCorner),
                        color = containerColor,
                        border = if (isSelected) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                        } else {
                            null
                        },
                        modifier = Modifier.size(width = 56.dp, height = 36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else contentColor,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
