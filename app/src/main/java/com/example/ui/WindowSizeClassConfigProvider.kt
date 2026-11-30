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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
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
 * (including dual-hinge tri-fold devices) or an active live layout preview override.
 */
enum class FoldPosture(val displayLabel: String) {
    FLAT("Flat"),
    BOOK_POSTURE("Dual-Fold Book"),
    TABLETOP_POSTURE("Tabletop Posture"),
    TRIFOLD_POSTURE("Tri-Fold")
}

/**
 * Resolved pane topology rendered by [AdaptiveMultiPaneContainer] across all Sentinal tabs
 * and [FirstLaunchSetupWizard].
 */
enum class AdaptivePaneMode(val displayLabel: String) {
    SINGLE_PANE("Single-Pane"),
    TWO_PANE_HORIZONTAL("Two-Pane Split"),
    TWO_PANE_BOOK("Book Hinge Split"),
    TWO_PANE_TABLETOP("Tabletop Split"),
    THREE_PANE_TRIFOLD("Tri-Fold 3-Pane")
}

/**
 * Interactive session-scoped layout override allowing users to preview any WindowSizeClass,
 * single-cover phone, dual-fold book, tabletop, tablet, or full tri-fold 3-pane workspace.
 */
enum class AdaptiveLayoutOverride(
    val label: String,
    val shortBadge: String,
    val description: String
) {
    AUTO(
        label = "Auto",
        shortBadge = "AUTO",
        description = "Auto-detects WindowSizeClass, single/dual hinges & extra-wide displays"
    ),
    COMPACT_PHONE(
        label = "Cover / Phone",
        shortBadge = "COVER",
        description = "Single cover screen or compact phone column with bottom dock"
    ),
    FOLDABLE_BOOK(
        label = "Dual-Fold Book",
        shortBadge = "BOOK",
        description = "Half-opened single vertical hinge split with navigation rail"
    ),
    FOLDABLE_TABLETOP(
        label = "Tabletop",
        shortBadge = "TABLETOP",
        description = "Horizontal hinge split: live status top, controls bottom"
    ),
    EXPANDED_TABLET(
        label = "Tablet",
        shortBadge = "TABLET",
        description = "Expanded landscape two-pane layout with navigation rail"
    ),
    TRIFOLD(
        label = "Tri-Fold",
        shortBadge = "TRIFOLD",
        description = "Full 3-pane tri-fold workspace with dual hinges & live telemetry column"
    )
}

/**
 * Pure, testable snapshot extracted from a single Jetpack WindowManager [FoldingFeature].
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
 * Physical or simulated hinge geometry used to align panes without overlapping fold creases.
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
 * Clamped proportional weights for the three columns of a Tri-Fold 3-pane workspace.
 */
@Immutable
data class TriFoldPaneWeights(
    val primary: Float = 0.34f,
    val supporting: Float = 0.36f,
    val telemetry: Float = 0.30f
)

/**
 * Unified immutable window configuration exposed through [LocalAdaptiveWindowConfig].
 * Bridges official Material 3 [WindowSizeClass] (width + height), Jetpack WindowManager
 * multi-hinge [FoldPosture] / [HingeGeometry], accessibility font scaling, and [SentinalAdaptiveLayout].
 */
@Immutable
data class AdaptiveWindowConfig(
    val widthSizeClass: WindowWidthSizeClass,
    val heightSizeClass: WindowHeightSizeClass,
    val foldPosture: FoldPosture,
    val paneMode: AdaptivePaneMode,
    val hinge: HingeGeometry,
    val hinges: List<HingeGeometry> = emptyList(),
    val overrideMode: AdaptiveLayoutOverride,
    val primaryPaneWeight: Float,
    val triFoldWeights: TriFoldPaneWeights = TriFoldPaneWeights(),
    val isExtraWideCanvas: Boolean = false,
    val adaptiveLayout: SentinalAdaptiveLayout
) {
    val isMultiPane: Boolean
        get() = paneMode != AdaptivePaneMode.SINGLE_PANE

    val isBookPosture: Boolean
        get() = paneMode == AdaptivePaneMode.TWO_PANE_BOOK

    val isTabletopPosture: Boolean
        get() = paneMode == AdaptivePaneMode.TWO_PANE_TABLETOP

    val isTriFold: Boolean
        get() = paneMode == AdaptivePaneMode.THREE_PANE_TRIFOLD

    val isOverridden: Boolean
        get() = overrideMode != AdaptiveLayoutOverride.AUTO

    val hingeCount: Int
        get() = hinges.count { it.isSeparating }

    val widthClassLabel: String
        get() = when {
            isTriFold && isExtraWideCanvas -> "Extra-Wide"
            widthSizeClass == WindowWidthSizeClass.Compact -> "Compact"
            widthSizeClass == WindowWidthSizeClass.Medium -> "Medium"
            widthSizeClass == WindowWidthSizeClass.Expanded -> "Expanded"
            else -> "Compact"
        }

    val heightClassLabel: String
        get() = when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> "Compact"
            WindowHeightSizeClass.Medium -> "Medium"
            WindowHeightSizeClass.Expanded -> "Expanded"
            else -> "Medium"
        }

    val formFactorLabel: String
        get() = when (paneMode) {
            AdaptivePaneMode.THREE_PANE_TRIFOLD -> if (hingeCount >= 2) "Tri-Fold (2 Hinges)" else "Ultra-Wide 3-Pane"
            AdaptivePaneMode.TWO_PANE_BOOK -> "Dual-Fold Book"
            AdaptivePaneMode.TWO_PANE_TABLETOP -> "Tabletop Fold"
            AdaptivePaneMode.TWO_PANE_HORIZONTAL -> "Expanded Tablet"
            AdaptivePaneMode.SINGLE_PANE -> "Cover / Phone"
        }

    val summaryBadge: String
        get() = "$widthClassLabel • ${paneMode.displayLabel}"

    companion object {
        val EXTRA_WIDE_TRIFOLD_THRESHOLD_DP: Dp = 1100.dp

        @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
        fun defaultConfig(): AdaptiveWindowConfig {
            val sizeClass = WindowSizeClass.calculateFromSize(DpSize(411.dp, 891.dp))
            return resolve(
                windowSizeClass = sizeClass,
                maxWidthDp = 411.dp,
                maxHeightDp = 891.dp,
                fontScale = 1.0f,
                foldingFeatures = emptyList(),
                overrideMode = AdaptiveLayoutOverride.AUTO
            )
        }

        /**
         * Computes safe, clamped 3-pane weights directly from two vertical hinge center fractions
         * so no card ever straddles either crease and no column collapses below 26% width.
         */
        fun computeTriFoldWeights(
            hinge1Center: Float,
            hinge2Center: Float
        ): TriFoldPaneWeights {
            val first = minOf(hinge1Center, hinge2Center).coerceIn(0.26f, 0.42f)
            val second = maxOf(hinge1Center, hinge2Center).coerceIn(first + 0.26f, 0.74f)
            val left = first
            val center = (second - first).coerceAtLeast(0.26f)
            val right = (1f - left - center).coerceAtLeast(0.26f)
            val total = left + center + right
            return TriFoldPaneWeights(
                primary = left / total,
                supporting = center / total,
                telemetry = right / total
            )
        }

        /**
         * Pure deterministic resolver mapping official [WindowSizeClass], container dimensions,
         * all hardware [FoldingFeatureSnapshot] items (0, 1, or 2+ hinges), system [fontScale],
         * and optional [overrideMode] into a single [AdaptiveWindowConfig].
         */
        @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
        fun resolve(
            windowSizeClass: WindowSizeClass,
            maxWidthDp: Dp,
            maxHeightDp: Dp,
            fontScale: Float = 1.0f,
            foldingFeature: FoldingFeatureSnapshot? = null,
            foldingFeatures: List<FoldingFeatureSnapshot> = listOfNotNull(foldingFeature),
            overrideMode: AdaptiveLayoutOverride = AdaptiveLayoutOverride.AUTO
        ): AdaptiveWindowConfig {
            val effectiveWidthClass: WindowWidthSizeClass
            val effectiveHeightClass: WindowHeightSizeClass
            val effectiveWidthDp: Dp
            val effectiveFolds: List<FoldingFeatureSnapshot>

            when (overrideMode) {
                AdaptiveLayoutOverride.AUTO -> {
                    effectiveWidthClass = windowSizeClass.widthSizeClass
                    effectiveHeightClass = windowSizeClass.heightSizeClass
                    effectiveWidthDp = maxWidthDp
                    effectiveFolds = foldingFeatures
                }
                AdaptiveLayoutOverride.COMPACT_PHONE -> {
                    effectiveWidthClass = WindowWidthSizeClass.Compact
                    effectiveHeightClass = WindowHeightSizeClass.Medium
                    effectiveWidthDp = minOf(maxWidthDp, 411.dp)
                    effectiveFolds = emptyList()
                }
                AdaptiveLayoutOverride.FOLDABLE_BOOK -> {
                    effectiveWidthClass = WindowWidthSizeClass.Medium
                    effectiveHeightClass = WindowHeightSizeClass.Medium
                    effectiveWidthDp = maxOf(maxWidthDp, 720.dp)
                    effectiveFolds = listOf(
                        FoldingFeatureSnapshot(
                            isSeparating = true,
                            isHalfOpened = true,
                            isVertical = true,
                            isOccluding = false,
                            hingeThicknessDp = 12.dp,
                            hingeCenterFraction = 0.48f
                        )
                    )
                }
                AdaptiveLayoutOverride.FOLDABLE_TABLETOP -> {
                    effectiveWidthClass = windowSizeClass.widthSizeClass
                    effectiveHeightClass = WindowHeightSizeClass.Medium
                    effectiveWidthDp = maxWidthDp
                    effectiveFolds = listOf(
                        FoldingFeatureSnapshot(
                            isSeparating = true,
                            isHalfOpened = true,
                            isVertical = false,
                            isOccluding = false,
                            hingeThicknessDp = 12.dp,
                            hingeCenterFraction = 0.46f
                        )
                    )
                }
                AdaptiveLayoutOverride.EXPANDED_TABLET -> {
                    effectiveWidthClass = WindowWidthSizeClass.Expanded
                    effectiveHeightClass = WindowHeightSizeClass.Expanded
                    effectiveWidthDp = maxOf(maxWidthDp, 960.dp)
                    effectiveFolds = emptyList()
                }
                AdaptiveLayoutOverride.TRIFOLD -> {
                    effectiveWidthClass = WindowWidthSizeClass.Expanded
                    effectiveHeightClass = WindowHeightSizeClass.Expanded
                    effectiveWidthDp = maxOf(maxWidthDp, 1180.dp)
                    effectiveFolds = listOf(
                        FoldingFeatureSnapshot(
                            isSeparating = true,
                            isHalfOpened = false,
                            isVertical = true,
                            isOccluding = false,
                            hingeThicknessDp = 10.dp,
                            hingeCenterFraction = 0.34f
                        ),
                        FoldingFeatureSnapshot(
                            isSeparating = true,
                            isHalfOpened = false,
                            isVertical = true,
                            isOccluding = false,
                            hingeThicknessDp = 10.dp,
                            hingeCenterFraction = 0.68f
                        )
                    )
                }
            }

            // Sort vertical and horizontal hinges deterministically
            val verticalFolds = effectiveFolds
                .filter { it.isVertical }
                .sortedBy { it.hingeCenterFraction }
            val activeVerticalFolds = verticalFolds.filter { it.isSeparating || it.isHalfOpened }
            val horizontalFolds = effectiveFolds
                .filter { !it.isVertical && (it.isSeparating || it.isHalfOpened) }
                .sortedBy { it.hingeCenterFraction }

            val isLargeFont = fontScale >= 1.25f
            val isVeryLargeFont = fontScale >= 1.35f
            val isExtraWide = effectiveWidthDp >= EXTRA_WIDE_TRIFOLD_THRESHOLD_DP

            // Dual vertical hinges (hardware tri-fold or Tri-Fold override) take highest priority
            val hasDualVerticalHinges = verticalFolds.size >= 2

            val foldPosture = when {
                hasDualVerticalHinges -> FoldPosture.TRIFOLD_POSTURE
                horizontalFolds.isNotEmpty() -> FoldPosture.TABLETOP_POSTURE
                activeVerticalFolds.isNotEmpty() -> FoldPosture.BOOK_POSTURE
                else -> FoldPosture.FLAT
            }

            val resolvedHinges: List<HingeGeometry> = when (foldPosture) {
                FoldPosture.TRIFOLD_POSTURE -> verticalFolds.take(2).map { fold ->
                    HingeGeometry(
                        isSeparating = true,
                        isVertical = true,
                        thicknessDp = fold.hingeThicknessDp.coerceAtLeast(0.dp),
                        centerFraction = fold.hingeCenterFraction.coerceIn(0.25f, 0.75f),
                        isOccluding = fold.isOccluding
                    )
                }
                FoldPosture.TABLETOP_POSTURE -> horizontalFolds.take(1).map { fold ->
                    HingeGeometry(
                        isSeparating = fold.isSeparating || fold.isHalfOpened,
                        isVertical = false,
                        thicknessDp = fold.hingeThicknessDp.coerceAtLeast(0.dp),
                        centerFraction = fold.hingeCenterFraction.coerceIn(0.36f, 0.64f),
                        isOccluding = fold.isOccluding
                    )
                }
                FoldPosture.BOOK_POSTURE -> activeVerticalFolds.take(1).map { fold ->
                    HingeGeometry(
                        isSeparating = fold.isSeparating || fold.isHalfOpened,
                        isVertical = true,
                        thicknessDp = fold.hingeThicknessDp.coerceAtLeast(0.dp),
                        centerFraction = fold.hingeCenterFraction.coerceIn(0.36f, 0.64f),
                        isOccluding = fold.isOccluding
                    )
                }
                FoldPosture.FLAT -> emptyList()
            }

            val primaryHinge = resolvedHinges.firstOrNull() ?: HingeGeometry()

            // Resolve canonical pane mode dynamically from multi-hinge posture, width, and font safety
            val paneMode = when {
                foldPosture == FoldPosture.TRIFOLD_POSTURE -> AdaptivePaneMode.THREE_PANE_TRIFOLD
                foldPosture == FoldPosture.TABLETOP_POSTURE -> AdaptivePaneMode.TWO_PANE_TABLETOP
                foldPosture == FoldPosture.BOOK_POSTURE -> AdaptivePaneMode.TWO_PANE_BOOK
                isExtraWide && !isVeryLargeFont -> AdaptivePaneMode.THREE_PANE_TRIFOLD
                effectiveWidthClass == WindowWidthSizeClass.Expanded -> AdaptivePaneMode.TWO_PANE_HORIZONTAL
                effectiveWidthClass == WindowWidthSizeClass.Medium && effectiveWidthDp >= 680.dp && !isLargeFont ->
                    AdaptivePaneMode.TWO_PANE_HORIZONTAL
                else -> AdaptivePaneMode.SINGLE_PANE
            }

            val primaryWeight = when (paneMode) {
                AdaptivePaneMode.TWO_PANE_BOOK -> primaryHinge.centerFraction.coerceIn(0.40f, 0.56f)
                AdaptivePaneMode.TWO_PANE_TABLETOP -> primaryHinge.centerFraction.coerceIn(0.40f, 0.54f)
                AdaptivePaneMode.TWO_PANE_HORIZONTAL -> 0.47f
                AdaptivePaneMode.THREE_PANE_TRIFOLD -> if (resolvedHinges.size >= 2) {
                    computeTriFoldWeights(
                        resolvedHinges[0].centerFraction,
                        resolvedHinges[1].centerFraction
                    ).primary
                } else {
                    0.34f
                }
                AdaptivePaneMode.SINGLE_PANE -> 1.0f
            }

            val triFoldWeights = if (paneMode == AdaptivePaneMode.THREE_PANE_TRIFOLD && resolvedHinges.size >= 2) {
                computeTriFoldWeights(
                    hinge1Center = resolvedHinges[0].centerFraction,
                    hinge2Center = resolvedHinges[1].centerFraction
                )
            } else {
                TriFoldPaneWeights(primary = 0.34f, supporting = 0.36f, telemetry = 0.30f)
            }

            val mappedWidthClass = when (effectiveWidthClass) {
                WindowWidthSizeClass.Expanded -> SentinalWindowWidthClass.EXPANDED
                WindowWidthSizeClass.Medium -> SentinalWindowWidthClass.MEDIUM
                else -> SentinalWindowWidthClass.COMPACT
            }

            val useRail = effectiveWidthClass != WindowWidthSizeClass.Compact ||
                paneMode == AdaptivePaneMode.TWO_PANE_BOOK ||
                paneMode == AdaptivePaneMode.THREE_PANE_TRIFOLD
            val useTwoPane = paneMode != AdaptivePaneMode.SINGLE_PANE

            val baseLayout = SentinalAdaptiveLayout.fromConstraints(
                maxWidth = effectiveWidthDp,
                fontScale = fontScale
            ).copy(
                widthClass = mappedWidthClass,
                useNavigationRail = useRail,
                useTwoPaneLayout = useTwoPane,
                bentoColumns = when {
                    paneMode == AdaptivePaneMode.THREE_PANE_TRIFOLD -> 2
                    paneMode == AdaptivePaneMode.TWO_PANE_BOOK -> 2
                    paneMode == AdaptivePaneMode.TWO_PANE_HORIZONTAL -> 2
                    paneMode == AdaptivePaneMode.TWO_PANE_TABLETOP && effectiveWidthClass != WindowWidthSizeClass.Compact -> 3
                    effectiveWidthDp < 360.dp && isLargeFont -> 1
                    mappedWidthClass == SentinalWindowWidthClass.MEDIUM -> 3
                    else -> 2
                },
                maxReadableContentWidth = when (paneMode) {
                    AdaptivePaneMode.THREE_PANE_TRIFOLD -> Dp.Unspecified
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
                hinge = primaryHinge,
                hinges = resolvedHinges,
                overrideMode = overrideMode,
                primaryPaneWeight = primaryWeight,
                triFoldWeights = triFoldWeights,
                isExtraWideCanvas = isExtraWide,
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
 * Root `WindowSizeClass` & Jetpack WindowManager multi-hinge configuration provider.
 *
 * Collects ALL [FoldingFeature] entries from [WindowInfoTracker] (supporting single-hinge
 * foldables and dual-hinge tri-fold devices) alongside container-relative [BoxWithConstraints]
 * dimensions to compute Material 3 [WindowSizeClass], posture, hinge clearance, and 3-pane weights.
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

        val foldingSnapshots = remember(windowLayoutInfo, maxWidthDp, maxHeightDp, density) {
            val features = windowLayoutInfo?.displayFeatures
                ?.filterIsInstance<FoldingFeature>()
                .orEmpty()
            features.map { feature ->
                val isVertical = feature.orientation == FoldingFeature.Orientation.VERTICAL
                val bounds = feature.bounds
                val thicknessPx = if (isVertical) bounds.width() else bounds.height()
                val thicknessDp = with(density) { thicknessPx.toDp() }
                val totalExtentPx = with(density) {
                    if (isVertical) maxWidthDp.toPx() else maxHeightDp.toPx()
                }.coerceAtLeast(1f)
                val centerPx = if (isVertical) bounds.exactCenterX() else bounds.exactCenterY()
                val centerFraction = if (centerPx > 0f && totalExtentPx > 0f) {
                    (centerPx / totalExtentPx).coerceIn(0.22f, 0.78f)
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
            foldingSnapshots,
            overrideMode
        ) {
            AdaptiveWindowConfig.resolve(
                windowSizeClass = windowSizeClass,
                maxWidthDp = maxWidthDp,
                maxHeightDp = maxHeightDp,
                fontScale = fontScale,
                foldingFeatures = foldingSnapshots,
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
 * Live visual vertical hinge indicator rendered along each physical or simulated fold crease
 * in Tri-Fold 3-Pane mode, ensuring touch-safe clearance with subtle `H1` / `H2` badges.
 */
@Composable
fun TriFoldVerticalHingeSpine(
    hingeNumber: Int,
    hinge: HingeGeometry?,
    modifier: Modifier = Modifier,
    testTagName: String = "trifold_hinge_divider_$hingeNumber"
) {
    val isPhysicalHinge = hinge?.isSeparating == true
    val gapWidth = if (isPhysicalHinge) {
        maxOf(22.dp, (hinge?.thicknessDp ?: 10.dp) + 14.dp)
    } else {
        18.dp
    }
    val lineColor = if (isPhysicalHinge) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f)
    }

    Box(
        modifier = modifier
            .width(gapWidth)
            .fillMaxHeight()
            .padding(vertical = 14.dp)
            .testTag(testTagName),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(if (isPhysicalHinge) 2.dp else 1.dp)
                .fillMaxHeight()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.08f),
                            lineColor,
                            lineColor,
                            lineColor.copy(alpha = 0.08f)
                        )
                    ),
                    shape = CircleShape
                )
        )

        if (isPhysicalHinge) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = "H$hingeNumber",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Shared declarative multi-pane container driven by [LocalAdaptiveWindowConfig].
 *
 * Dynamically transitions using Sentinal's custom medium-bouncy low-stiffness spring between:
 * - [AdaptivePaneMode.SINGLE_PANE]: single edge-to-edge column (Compact phones / Cover display)
 * - [AdaptivePaneMode.TWO_PANE_HORIZONTAL]: balanced side-by-side panes (Expanded tablets)
 * - [AdaptivePaneMode.TWO_PANE_BOOK]: left/right panes separated around a vertical foldable hinge
 * - [AdaptivePaneMode.TWO_PANE_TABLETOP]: upright top status pane + resting bottom control deck
 * - [AdaptivePaneMode.THREE_PANE_TRIFOLD]: 3-column workspace with dual visual hinge spines
 *   and a dedicated live telemetry column on the right
 */
@Composable
fun AdaptiveMultiPaneContainer(
    primaryPane: LazyListScope.() -> Unit,
    supportingPane: LazyListScope.() -> Unit,
    modifier: Modifier = Modifier,
    telemetryPane: (LazyListScope.() -> Unit)? = null,
    primaryPaneTag: String = "adaptive_primary_pane",
    supportingPaneTag: String = "adaptive_supporting_pane",
    telemetryPaneTag: String = "adaptive_telemetry_pane",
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
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(config.primaryPaneWeight)
                                .testTag(primaryPaneTag),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(adaptive.sectionSpacing),
                            content = primaryPane
                        )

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

            AdaptivePaneMode.THREE_PANE_TRIFOLD -> {
                val weights = config.triFoldWeights
                val hinge1 = config.hinges.getOrNull(0)
                val hinge2 = config.hinges.getOrNull(1)

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Panel 1: Primary Focus Command Pane
                    LazyColumn(
                        modifier = Modifier
                            .weight(weights.primary)
                            .fillMaxHeight()
                            .testTag(primaryPaneTag),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(adaptive.sectionSpacing),
                        content = primaryPane
                    )

                    // Visual Hinge 1 Spine
                    TriFoldVerticalHingeSpine(
                        hingeNumber = 1,
                        hinge = hinge1,
                        testTagName = "trifold_hinge_divider_1"
                    )

                    // Panel 2: Supporting Controls & Rules Pane
                    LazyColumn(
                        modifier = Modifier
                            .weight(weights.supporting)
                            .fillMaxHeight()
                            .testTag(supportingPaneTag),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(adaptive.sectionSpacing),
                        content = supportingPane
                    )

                    // Visual Hinge 2 Spine
                    TriFoldVerticalHingeSpine(
                        hingeNumber = 2,
                        hinge = hinge2,
                        testTagName = "trifold_hinge_divider_2"
                    )

                    // Panel 3: Dedicated Live Telemetry & Guard Status Column
                    LazyColumn(
                        modifier = Modifier
                            .weight(weights.telemetry)
                            .fillMaxHeight()
                            .testTag(telemetryPaneTag),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (telemetryPane != null) {
                            telemetryPane()
                        } else {
                            item(key = "trifold_default_telemetry_header") {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "LIVE TELEMETRY",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = config.formFactorLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
