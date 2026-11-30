package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Foldable physical posture derived from Jetpack WindowManager [FoldingFeature] telemetry
 * or an active live layout preview override.
 */
enum class FoldPosture(val displayLabel: String) {
    FLAT("Flat"),
    BOOK_POSTURE("Book Posture"),
    TABLETOP_POSTURE("Tabletop Posture")
}

/**
 * Resolved pane topology rendered by [AdaptiveMultiPaneContainer] across all Sentinal tabs.
 */
enum class AdaptivePaneMode(val displayLabel: String) {
    SINGLE_PANE("Single-Pane"),
    TWO_PANE_HORIZONTAL("Two-Pane Split"),
    TWO_PANE_BOOK("Book Hinge Split"),
    TWO_PANE_TABLETOP("Tabletop Split")
}

/**
 * Interactive session-scoped layout override allowing users to preview any WindowSizeClass
 * or foldable posture on any device, or stay on automatic hardware/window detection.
 */
enum class AdaptiveLayoutOverride(
    val label: String,
    val shortBadge: String,
    val description: String
) {
    AUTO(
        label = "Auto",
        shortBadge = "AUTO",
        description = "Follows live WindowSizeClass & foldable hinge sensors"
    ),
    COMPACT_PHONE(
        label = "Phone",
        shortBadge = "PHONE",
        description = "Compact single-pane column with bottom floating dock"
    ),
    FOLDABLE_BOOK(
        label = "Book",
        shortBadge = "BOOK",
        description = "Half-opened vertical hinge two-pane split with nav rail"
    ),
    FOLDABLE_TABLETOP(
        label = "Tabletop",
        shortBadge = "TABLETOP",
        description = "Horizontal hinge split: live status top, controls bottom"
    ),
    EXPANDED_TABLET(
        label = "Tablet",
        shortBadge = "TABLET",
        description = "Expanded landscape two-pane layout with nav rail"
    )
}

/**
 * Pure, testable snapshot extracted from Jetpack WindowManager's [FoldingFeature].
 */
@Immutable
data class FoldingFeatureSnapshot(
    val isSeparating: Boolean,
    val isHalfOpened: Boolean,
    val isVertical: Boolean,
    val isOccluding: Boolean,
    val hingeThicknessDp: Dp = 0.dp,
    val hingeCenterFraction: Float = 0.5f
)

/**
 * Physical or simulated hinge geometry used to align panes without overlapping the fold crease.
 */
@Immutable
data class HingeGeometry(
    val isSeparating: Boolean = false,
    val isVertical: Boolean = true,
    val thicknessDp: Dp = 0.dp,
    val centerFraction: Float = 0.5f,
    val isOccluding: Boolean = false
)

/**
 * Unified immutable window configuration exposed through [LocalAdaptiveWindowConfig].
 * Bridges official Material 3 [WindowSizeClass] (width + height), Jetpack WindowManager
 * [FoldPosture] / [HingeGeometry], accessibility font scaling, and [SentinalAdaptiveLayout].
 */
@Immutable
data class AdaptiveWindowConfig(
    val widthSizeClass: WindowWidthSizeClass,
    val heightSizeClass: WindowHeightSizeClass,
    val foldPosture: FoldPosture,
    val paneMode: AdaptivePaneMode,
    val hinge: HingeGeometry,
    val overrideMode: AdaptiveLayoutOverride,
    val primaryPaneWeight: Float,
    val adaptiveLayout: SentinalAdaptiveLayout
) {
    val isMultiPane: Boolean
        get() = paneMode != AdaptivePaneMode.SINGLE_PANE

    val isBookPosture: Boolean
        get() = paneMode == AdaptivePaneMode.TWO_PANE_BOOK

    val isTabletopPosture: Boolean
        get() = paneMode == AdaptivePaneMode.TWO_PANE_TABLETOP

    val isOverridden: Boolean
        get() = overrideMode != AdaptiveLayoutOverride.AUTO

    val widthClassLabel: String
        get() = when (widthSizeClass) {
            WindowWidthSizeClass.Compact -> "Compact"
            WindowWidthSizeClass.Medium -> "Medium"
            WindowWidthSizeClass.Expanded -> "Expanded"
            else -> "Compact"
        }

    val heightClassLabel: String
        get() = when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> "Compact"
            WindowHeightSizeClass.Medium -> "Medium"
            WindowHeightSizeClass.Expanded -> "Expanded"
            else -> "Medium"
        }

    val summaryBadge: String
        get() = "$widthClassLabel • ${paneMode.displayLabel}"

    companion object {
        @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
        fun defaultConfig(): AdaptiveWindowConfig {
            val sizeClass = WindowSizeClass.calculateFromSize(DpSize(411.dp, 891.dp))
            return resolve(
                windowSizeClass = sizeClass,
                maxWidthDp = 411.dp,
                maxHeightDp = 891.dp,
                fontScale = 1.0f,
                foldingFeature = null,
                overrideMode = AdaptiveLayoutOverride.AUTO
            )
        }

        /**
         * Pure deterministic resolver mapping official [WindowSizeClass], container dimensions,
         * [FoldingFeatureSnapshot], system [fontScale], and optional [overrideMode] into a single
         * [AdaptiveWindowConfig] consumed by the entire Sentinal UI tree.
         */
        @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
        fun resolve(
            windowSizeClass: WindowSizeClass,
            maxWidthDp: Dp,
            maxHeightDp: Dp,
            fontScale: Float = 1.0f,
            foldingFeature: FoldingFeatureSnapshot? = null,
            overrideMode: AdaptiveLayoutOverride = AdaptiveLayoutOverride.AUTO
        ): AdaptiveWindowConfig {
            val effectiveWidthClass: WindowWidthSizeClass
            val effectiveHeightClass: WindowHeightSizeClass
            val effectiveWidthDp: Dp
            val effectiveFold: FoldingFeatureSnapshot?

            when (overrideMode) {
                AdaptiveLayoutOverride.AUTO -> {
                    effectiveWidthClass = windowSizeClass.widthSizeClass
                    effectiveHeightClass = windowSizeClass.heightSizeClass
                    effectiveWidthDp = maxWidthDp
                    effectiveFold = foldingFeature
                }
                AdaptiveLayoutOverride.COMPACT_PHONE -> {
                    effectiveWidthClass = WindowWidthSizeClass.Compact
                    effectiveHeightClass = WindowHeightSizeClass.Medium
                    effectiveWidthDp = minOf(maxWidthDp, 411.dp)
                    effectiveFold = null
                }
                AdaptiveLayoutOverride.FOLDABLE_BOOK -> {
                    effectiveWidthClass = WindowWidthSizeClass.Medium
                    effectiveHeightClass = WindowHeightSizeClass.Medium
                    effectiveWidthDp = maxOf(maxWidthDp, 720.dp)
                    effectiveFold = FoldingFeatureSnapshot(
                        isSeparating = true,
                        isHalfOpened = true,
                        isVertical = true,
                        isOccluding = false,
                        hingeThicknessDp = 12.dp,
                        hingeCenterFraction = 0.48f
                    )
                }
                AdaptiveLayoutOverride.FOLDABLE_TABLETOP -> {
                    effectiveWidthClass = windowSizeClass.widthSizeClass
                    effectiveHeightClass = WindowHeightSizeClass.Medium
                    effectiveWidthDp = maxWidthDp
                    effectiveFold = FoldingFeatureSnapshot(
                        isSeparating = true,
                        isHalfOpened = true,
                        isVertical = false,
                        isOccluding = false,
                        hingeThicknessDp = 12.dp,
                        hingeCenterFraction = 0.46f
                    )
                }
                AdaptiveLayoutOverride.EXPANDED_TABLET -> {
                    effectiveWidthClass = WindowWidthSizeClass.Expanded
                    effectiveHeightClass = WindowHeightSizeClass.Expanded
                    effectiveWidthDp = maxOf(maxWidthDp, 960.dp)
                    effectiveFold = null
                }
            }

            // Determine physical foldable posture from FoldingFeature state & orientation
            val foldPosture = when {
                effectiveFold == null -> FoldPosture.FLAT
                !effectiveFold.isVertical && (effectiveFold.isHalfOpened || effectiveFold.isSeparating) ->
                    FoldPosture.TABLETOP_POSTURE
                effectiveFold.isVertical && (effectiveFold.isHalfOpened || effectiveFold.isSeparating) ->
                    FoldPosture.BOOK_POSTURE
                else -> FoldPosture.FLAT
            }

            val hingeGeometry = if (effectiveFold != null && foldPosture != FoldPosture.FLAT) {
                HingeGeometry(
                    isSeparating = effectiveFold.isSeparating,
                    isVertical = effectiveFold.isVertical,
                    thicknessDp = effectiveFold.hingeThicknessDp.coerceAtLeast(0.dp),
                    centerFraction = effectiveFold.hingeCenterFraction.coerceIn(0.36f, 0.64f),
                    isOccluding = effectiveFold.isOccluding
                )
            } else {
                HingeGeometry()
            }

            val isLargeFont = fontScale >= 1.25f

            // Resolve canonical pane mode dynamically from posture + WindowSizeClass
            val paneMode = when {
                foldPosture == FoldPosture.TABLETOP_POSTURE -> AdaptivePaneMode.TWO_PANE_TABLETOP
                foldPosture == FoldPosture.BOOK_POSTURE -> AdaptivePaneMode.TWO_PANE_BOOK
                effectiveWidthClass == WindowWidthSizeClass.Expanded -> AdaptivePaneMode.TWO_PANE_HORIZONTAL
                effectiveWidthClass == WindowWidthSizeClass.Medium && effectiveWidthDp >= 680.dp && !isLargeFont ->
                    AdaptivePaneMode.TWO_PANE_HORIZONTAL
                else -> AdaptivePaneMode.SINGLE_PANE
            }

            // Primary pane weight respects actual physical hinge center fraction when separating
            val primaryWeight = when (paneMode) {
                AdaptivePaneMode.TWO_PANE_BOOK -> hingeGeometry.centerFraction.coerceIn(0.40f, 0.56f)
                AdaptivePaneMode.TWO_PANE_TABLETOP -> hingeGeometry.centerFraction.coerceIn(0.40f, 0.54f)
                AdaptivePaneMode.TWO_PANE_HORIZONTAL -> 0.47f
                AdaptivePaneMode.SINGLE_PANE -> 1.0f
            }

            val mappedWidthClass = when (effectiveWidthClass) {
                WindowWidthSizeClass.Expanded -> SentinalWindowWidthClass.EXPANDED
                WindowWidthSizeClass.Medium -> SentinalWindowWidthClass.MEDIUM
                else -> SentinalWindowWidthClass.COMPACT
            }

            val useRail = effectiveWidthClass != WindowWidthSizeClass.Compact ||
                paneMode == AdaptivePaneMode.TWO_PANE_BOOK
            val useTwoPane = paneMode != AdaptivePaneMode.SINGLE_PANE

            val baseLayout = SentinalAdaptiveLayout.fromConstraints(
                maxWidth = effectiveWidthDp,
                fontScale = fontScale
            ).copy(
                widthClass = mappedWidthClass,
                useNavigationRail = useRail,
                useTwoPaneLayout = useTwoPane,
                bentoColumns = when {
                    paneMode == AdaptivePaneMode.TWO_PANE_BOOK -> 2
                    paneMode == AdaptivePaneMode.TWO_PANE_HORIZONTAL -> 2
                    paneMode == AdaptivePaneMode.TWO_PANE_TABLETOP && effectiveWidthClass != WindowWidthSizeClass.Compact -> 3
                    effectiveWidthDp < 360.dp && isLargeFont -> 1
                    mappedWidthClass == SentinalWindowWidthClass.MEDIUM -> 3
                    else -> 2
                },
                maxReadableContentWidth = when (paneMode) {
                    AdaptivePaneMode.TWO_PANE_HORIZONTAL -> 1240.dp
                    AdaptivePaneMode.TWO_PANE_BOOK -> Dp.Unspecified
                    AdaptivePaneMode.TWO_PANE_TABLETOP -> 960.dp
                    AdaptivePaneMode.SINGLE_PANE -> if (mappedWidthClass == SentinalWindowWidthClass.MEDIUM) {
                        740.dp
                    } else {
                        Dp.Unspecified
                    }
                }
            )

            return AdaptiveWindowConfig(
                widthSizeClass = effectiveWidthClass,
                heightSizeClass = effectiveHeightClass,
                foldPosture = foldPosture,
                paneMode = paneMode,
                hinge = hingeGeometry,
                overrideMode = overrideMode,
                primaryPaneWeight = primaryWeight,
                adaptiveLayout = baseLayout
            )
        }
    }
}

val LocalAdaptiveWindowConfig = staticCompositionLocalOf {
    AdaptiveWindowConfig.defaultConfig()
}

val LocalAdaptiveLayoutOverrideController = staticCompositionLocalOf<(AdaptiveLayoutOverride) -> Unit> {
    {}
}

private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}

/**
 * Root `WindowSizeClass` & Jetpack WindowManager configuration provider.
 *
 * Collects live [WindowLayoutInfo] folding features from [WindowInfoTracker] alongside
 * container-relative [BoxWithConstraints] dimensions to compute official Material 3
 * [WindowSizeClass] (width + height), physical foldable Book/Tabletop posture, and hinge clearance.
 * Publishes [LocalAdaptiveWindowConfig], [LocalAdaptiveLayoutOverrideController], and
 * [LocalSentinalAdaptiveLayout] to the entire Compose hierarchy.
 */
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun WindowSizeClassConfigProvider(
    modifier: Modifier = Modifier,
    initialOverride: AdaptiveLayoutOverride = AdaptiveLayoutOverride.AUTO,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val activity = remember(context) { context.findActivityOrNull() }
    var overrideMode by remember { mutableStateOf(initialOverride) }

    val windowLayoutInfo by produceState<WindowLayoutInfo?>(initialValue = null, key1 = activity) {
        if (activity != null) {
            runCatching {
                WindowInfoTracker.getOrCreate(activity)
                    .windowLayoutInfo(activity)
                    .collect { info ->
                        value = info
                    }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxWidthDp = maxWidth
        val maxHeightDp = maxHeight
        val fontScale = density.fontScale

        val foldingSnapshot = remember(windowLayoutInfo, maxWidthDp, maxHeightDp, density) {
            val feature = windowLayoutInfo?.displayFeatures
                ?.filterIsInstance<FoldingFeature>()
                ?.firstOrNull()
            if (feature == null) {
                null
            } else {
                val isVertical = feature.orientation == FoldingFeature.Orientation.VERTICAL
                val bounds = feature.bounds
                val thicknessPx = if (isVertical) bounds.width() else bounds.height()
                val thicknessDp = with(density) { thicknessPx.toDp() }
                val totalExtentPx = with(density) {
                    if (isVertical) maxWidthDp.toPx() else maxHeightDp.toPx()
                }.coerceAtLeast(1f)
                val centerPx = if (isVertical) bounds.exactCenterX() else bounds.exactCenterY()
                val centerFraction = if (centerPx > 0f && totalExtentPx > 0f) {
                    (centerPx / totalExtentPx).coerceIn(0.35f, 0.65f)
                } else {
                    0.5f
                }
                FoldingFeatureSnapshot(
                    isSeparating = feature.isSeparating,
                    isHalfOpened = feature.state == FoldingFeature.State.HALF_OPENED,
                    isVertical = isVertical,
                    isOccluding = feature.occlusionType == FoldingFeature.OcclusionType.FULL,
                    hingeThicknessDp = thicknessDp,
                    hingeCenterFraction = centerFraction
                )
            }
        }

        val windowSizeClass = remember(maxWidthDp, maxHeightDp) {
            WindowSizeClass.calculateFromSize(DpSize(maxWidthDp, maxHeightDp))
        }

        val config = remember(
            windowSizeClass,
            maxWidthDp,
            maxHeightDp,
            fontScale,
            foldingSnapshot,
            overrideMode
        ) {
            AdaptiveWindowConfig.resolve(
                windowSizeClass = windowSizeClass,
                maxWidthDp = maxWidthDp,
                maxHeightDp = maxHeightDp,
                fontScale = fontScale,
                foldingFeature = foldingSnapshot,
                overrideMode = overrideMode
            )
        }

        CompositionLocalProvider(
            LocalAdaptiveWindowConfig provides config,
            LocalAdaptiveLayoutOverrideController provides { selected -> overrideMode = selected },
            LocalSentinalAdaptiveLayout provides config.adaptiveLayout
        ) {
            content()
        }
    }
}

/**
 * Shared declarative multi-pane container driven by [LocalAdaptiveWindowConfig].
 *
 * Dynamically transitions using Sentinal's custom medium-bouncy low-stiffness spring between:
 * - [AdaptivePaneMode.SINGLE_PANE]: single edge-to-edge column (Compact phones)
 * - [AdaptivePaneMode.TWO_PANE_HORIZONTAL]: balanced side-by-side panes (Expanded tablets)
 * - [AdaptivePaneMode.TWO_PANE_BOOK]: left/right panes separated around a vertical foldable hinge
 * - [AdaptivePaneMode.TWO_PANE_TABLETOP]: upright top status pane + resting bottom control deck
 */
@Composable
fun AdaptiveMultiPaneContainer(
    primaryPane: LazyListScope.() -> Unit,
    supportingPane: LazyListScope.() -> Unit,
    modifier: Modifier = Modifier,
    primaryPaneTag: String = "adaptive_primary_pane",
    supportingPaneTag: String = "adaptive_supporting_pane",
    tabletopPrimaryLabel: String = "LIVE DISPLAY",
    tabletopSupportingLabel: String = "CONTROL DECK"
) {
    val config = LocalAdaptiveWindowConfig.current
    val adaptive = config.adaptiveLayout

    AnimatedContent(
        targetState = config.paneMode,
        transitionSpec = {
            (fadeIn(animationSpec = ExpressiveMotion.entranceTransitionSpring()) +
                scaleIn(
                    initialScale = 0.985f,
                    animationSpec = ExpressiveMotion.entranceTransitionSpring()
                ))
                .togetherWith(
                    fadeOut(animationSpec = ExpressiveMotion.entranceTransitionSpring()) +
                        scaleOut(
                            targetScale = 0.985f,
                            animationSpec = ExpressiveMotion.entranceTransitionSpring()
                        )
                )
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("adaptive_multi_pane_${config.paneMode.name.lowercase()}"),
        label = "adaptive_pane_mode_transition"
    ) { mode ->
        when (mode) {
            AdaptivePaneMode.SINGLE_PANE -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = adaptive.maxReadableContentWidth)
                            .testTag(primaryPaneTag),
                        contentPadding = PaddingValues(
                            start = adaptive.contentHorizontalPadding,
                            top = 8.dp,
                            end = adaptive.contentHorizontalPadding,
                            bottom = 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(adaptive.sectionSpacing)
                    ) {
                        primaryPane()
                        supportingPane()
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
                            .widthIn(max = adaptive.maxReadableContentWidth)
                            .padding(horizontal = adaptive.contentHorizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(config.primaryPaneWeight)
                                .fillMaxHeight()
                                .testTag(primaryPaneTag),
                            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(adaptive.sectionSpacing),
                            content = primaryPane
                        )
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f - config.primaryPaneWeight)
                                .fillMaxHeight()
                                .testTag(supportingPaneTag),
                            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(adaptive.sectionSpacing),
                            content = supportingPane
                        )
                    }
                }
            }

            AdaptivePaneMode.TWO_PANE_BOOK -> {
                val hingeGap = maxOf(18.dp, config.hinge.thicknessDp + 14.dp)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = adaptive.contentHorizontalPadding),
                    verticalAlignment = Alignment.Top
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(config.primaryPaneWeight)
                            .fillMaxHeight()
                            .testTag(primaryPaneTag),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(adaptive.sectionSpacing),
                        content = primaryPane
                    )

                    // Vertical Hinge Clearance Spine (guarantees zero controls cross the physical fold)
                    Box(
                        modifier = Modifier
                            .width(hingeGap)
                            .fillMaxHeight()
                            .padding(vertical = 20.dp)
                            .testTag("foldable_vertical_hinge_divider"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
                                    shape = CircleShape
                                )
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f - config.primaryPaneWeight)
                            .fillMaxHeight()
                            .testTag(supportingPaneTag),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(adaptive.sectionSpacing),
                        content = supportingPane
                    )
                }
            }

            AdaptivePaneMode.TWO_PANE_TABLETOP -> {
                val hingeGap = maxOf(22.dp, config.hinge.thicknessDp + 14.dp)
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = adaptive.maxReadableContentWidth)
                            .padding(horizontal = adaptive.contentHorizontalPadding)
                    ) {
                        // Top Upright Display Pane (above horizontal hinge)
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(config.primaryPaneWeight)
                                .testTag(primaryPaneTag),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(adaptive.sectionSpacing),
                            content = primaryPane
                        )

                        // Horizontal Hinge Separation Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(hingeGap)
                                .testTag("foldable_horizontal_hinge_divider"),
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
                                    text = "$tabletopPrimaryLabel • $tabletopSupportingLabel",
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

                        // Bottom Resting Interactive Control Deck (below horizontal hinge)
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f - config.primaryPaneWeight)
                                .testTag(supportingPaneTag),
                            contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(adaptive.sectionSpacing),
                            content = supportingPane
                        )
                    }
                }
            }
        }
    }
}
