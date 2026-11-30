package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.FocusProfile
import java.util.Locale

data class FocusThemePreferences(
    val followSystemWallpaper: Boolean = true,
    val profileTintedAccent: Boolean = true,
    val amoledPureBlack: Boolean = false
)

/**
 * Material 3 Expressive Shape Scale:
 * Sculpted squircles through generous pill-like radii that pair with dynamic corner morphing.
 */
val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(38.dp)
)

enum class AnimationScalePreset(
    val scaleFactor: Float,
    val label: String,
    val badge: String
) {
    OFF(0.0f, "0x Off", "INSTANT"),
    FAST_0_5X(0.5f, "0.5x Fast", "SNAPPY"),
    NORMAL_1X(1.0f, "1.0x Normal", "M3 DEFAULT"),
    SLOW_2X(2.0f, "2.0x Slow", "DEBUG 2X"),
    ULTRA_SLOW_5X(5.0f, "5.0x Inspect", "FRAME INSPECT");

    companion object {
        fun fromScaleFactor(scale: Float): AnimationScalePreset? {
            return entries.firstOrNull { kotlin.math.abs(it.scaleFactor - scale) < 0.06f }
        }
    }
}

/**
 * Official Material Design 3 / Material You Cubic-Bezier Easing Presets:
 * Defines control points P1(x1, y1) and P2(x2, y2) and recommended base durations (ms).
 */
enum class MaterialYouCubicBezierPreset(
    val label: String,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val defaultDurationMs: Int,
    val description: String
) {
    EMPHASIZED(
        label = "M3 Emphasized",
        x1 = 0.20f,
        y1 = 0.00f,
        x2 = 0.00f,
        y2 = 1.00f,
        defaultDurationMs = 500,
        description = "Material You hero & full-surface transitions"
    ),
    EMPHASIZED_DECELERATE(
        label = "Emphasized Decelerate",
        x1 = 0.05f,
        y1 = 0.70f,
        x2 = 0.10f,
        y2 = 1.00f,
        defaultDurationMs = 400,
        description = "Entering screens, expanding cards & bottom sheets"
    ),
    EMPHASIZED_ACCELERATE(
        label = "Emphasized Accelerate",
        x1 = 0.30f,
        y1 = 0.00f,
        x2 = 0.80f,
        y2 = 0.15f,
        defaultDurationMs = 200,
        description = "Exiting elements & collapsing containers"
    ),
    STANDARD(
        label = "M3 Standard",
        x1 = 0.20f,
        y1 = 0.00f,
        x2 = 0.00f,
        y2 = 1.00f,
        defaultDurationMs = 300,
        description = "Balanced spatial & dynamic color transitions"
    ),
    STANDARD_DECELERATE(
        label = "Standard Decelerate",
        x1 = 0.00f,
        y1 = 0.00f,
        x2 = 0.00f,
        y2 = 1.00f,
        defaultDurationMs = 250,
        description = "Smooth fade-in & micro-interaction arrivals"
    ),
    STANDARD_ACCELERATE(
        label = "Standard Accelerate",
        x1 = 0.30f,
        y1 = 0.00f,
        x2 = 1.00f,
        y2 = 1.00f,
        defaultDurationMs = 200,
        description = "Crisp fade-out & dismissal transitions"
    ),
    EXPRESSIVE_OVERSHOOT(
        label = "Expressive Overshoot",
        x1 = 0.34f,
        y1 = 1.45f,
        x2 = 0.64f,
        y2 = 1.00f,
        defaultDurationMs = 420,
        description = "Material 3 Expressive bezier with elastic crest"
    ),
    CUSTOM(
        label = "Custom Bezier",
        x1 = 0.20f,
        y1 = 0.00f,
        x2 = 0.00f,
        y2 = 1.00f,
        defaultDurationMs = 350,
        description = "User-defined P1(x1, y1) and P2(x2, y2) control points"
    );

    val shortBadge: String
        get() = when (this) {
            EMPHASIZED -> "M3 EMPHASIZED"
            EMPHASIZED_DECELERATE -> "M3 DECEL"
            EMPHASIZED_ACCELERATE -> "M3 ACCEL"
            STANDARD -> "M3 STANDARD"
            STANDARD_DECELERATE -> "STD DECEL"
            STANDARD_ACCELERATE -> "STD ACCEL"
            EXPRESSIVE_OVERSHOOT -> "OVERSHOOT"
            CUSTOM -> "CUSTOM BEZIER"
        }

    fun toCubicBezierEasing(): CubicBezierEasing = CubicBezierEasing(x1, y1, x2, y2)

    fun formatCssSignature(): String =
        String.format(Locale.US, "cubic-bezier(%.2f, %.2f, %.2f, %.2f)", x1, y1, x2, y2)

    companion object {
        fun fromName(name: String?): MaterialYouCubicBezierPreset = fromNameOrDefault(name)

        fun fromNameOrDefault(name: String?): MaterialYouCubicBezierPreset {
            if (name.isNullOrBlank()) return EMPHASIZED_DECELERATE
            return entries.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
                ?: EMPHASIZED_DECELERATE
        }
    }
}

data class AnimationDebugConfig(
    val animationScaleFactor: Float = 1.0f,
    val followSystemAnimatorScale: Boolean = false,
    val customDampingRatio: Float = 0.62f,
    val customBaseStiffness: Float = 380f,
    val showFloatingDebugHud: Boolean = false,
    val highlightSpringOvershoot: Boolean = true,
    val useCubicBezierTransitions: Boolean = true,
    val selectedBezierPreset: MaterialYouCubicBezierPreset = MaterialYouCubicBezierPreset.EMPHASIZED_DECELERATE,
    val bezierX1: Float = MaterialYouCubicBezierPreset.EMPHASIZED_DECELERATE.x1,
    val bezierY1: Float = MaterialYouCubicBezierPreset.EMPHASIZED_DECELERATE.y1,
    val bezierX2: Float = MaterialYouCubicBezierPreset.EMPHASIZED_DECELERATE.x2,
    val bezierY2: Float = MaterialYouCubicBezierPreset.EMPHASIZED_DECELERATE.y2
) {
    fun formatActiveBezierSignature(): String =
        String.format(Locale.US, "cubic-bezier(%.2f, %.2f, %.2f, %.2f)", bezierX1, bezierY1, bezierX2, bezierY2)
}

data class AnimationTelemetryEvent(
    val id: Long,
    val timestampMillis: Long,
    val label: String,
    val scaleFactor: Float,
    val dampingRatio: Float,
    val effectiveStiffness: Float,
    val estimatedSettlingMs: Int
)

/**
 * Material 3 Expressive Motion Tokens, Material You Cubic-Bezier Easing Controller,
 * and Live Animation Scaling / Debugging Engine:
 * Combines Material You standard/emphasized cubic-bezier curves with physics-based
 * springs, dynamically scaled by [AnimationDebugConfig] for real-time motion debugging.
 */
object ExpressiveMotion {
    private val _configFlow = kotlinx.coroutines.flow.MutableStateFlow(AnimationDebugConfig())
    val configFlow: kotlinx.coroutines.flow.StateFlow<AnimationDebugConfig> = _configFlow

    private val _telemetryFlow = kotlinx.coroutines.flow.MutableStateFlow<List<AnimationTelemetryEvent>>(emptyList())
    val telemetryFlow: kotlinx.coroutines.flow.StateFlow<List<AnimationTelemetryEvent>> = _telemetryFlow

    @Volatile
    private var nextEventId: Long = 1L

    @Volatile
    var systemAnimatorDurationScale: Float = 1.0f

    // Official Material Design 3 / Material You Cubic-Bezier Easing Instances
    val EmphasizedEasing: CubicBezierEasing =
        MaterialYouCubicBezierPreset.EMPHASIZED.toCubicBezierEasing()
    val EmphasizedDecelerateEasing: CubicBezierEasing =
        MaterialYouCubicBezierPreset.EMPHASIZED_DECELERATE.toCubicBezierEasing()
    val EmphasizedAccelerateEasing: CubicBezierEasing =
        MaterialYouCubicBezierPreset.EMPHASIZED_ACCELERATE.toCubicBezierEasing()
    val StandardEasing: CubicBezierEasing =
        MaterialYouCubicBezierPreset.STANDARD.toCubicBezierEasing()
    val StandardDecelerateEasing: CubicBezierEasing =
        MaterialYouCubicBezierPreset.STANDARD_DECELERATE.toCubicBezierEasing()
    val StandardAccelerateEasing: CubicBezierEasing =
        MaterialYouCubicBezierPreset.STANDARD_ACCELERATE.toCubicBezierEasing()
    val ExpressiveOvershootEasing: CubicBezierEasing =
        MaterialYouCubicBezierPreset.EXPRESSIVE_OVERSHOOT.toCubicBezierEasing()

    val currentConfig: AnimationDebugConfig
        get() = _configFlow.value

    fun updateConfig(config: AnimationDebugConfig) {
        _configFlow.value = config
    }

    fun effectiveScaleFactor(
        config: AnimationDebugConfig = _configFlow.value,
        systemScale: Float = systemAnimatorDurationScale
    ): Float {
        val raw = if (config.followSystemAnimatorScale) systemScale else config.animationScaleFactor
        return raw.coerceIn(0f, 5f)
    }

    /**
     * Returns the user's currently configured custom [CubicBezierEasing] from [AnimationDebugConfig].
     */
    fun activeCubicBezierEasing(config: AnimationDebugConfig = _configFlow.value): CubicBezierEasing {
        return CubicBezierEasing(
            a = config.bezierX1.coerceIn(0f, 1f),
            b = config.bezierY1.coerceIn(-0.5f, 2.0f),
            c = config.bezierX2.coerceIn(0f, 1f),
            d = config.bezierY2.coerceIn(-0.5f, 2.0f)
        )
    }

    /**
     * Evaluates a cubic-bezier easing curve $y(x)$ for normalized input progress $x \in [0, 1]$
     * given control points $P_1(x_1, y_1)$ and $P_2(x_2, y_2)$ with endpoints $P_0(0,0)$ and $P_3(1,1)$.
     * Solves $X(u) = x$ for parameter $u \in [0, 1]$ via binary subdivision and evaluates $Y(u)$.
     */
    fun evaluateCubicBezier(
        fraction: Float,
        x1: Float = _configFlow.value.bezierX1,
        y1: Float = _configFlow.value.bezierY1,
        x2: Float = _configFlow.value.bezierX2,
        y2: Float = _configFlow.value.bezierY2
    ): Float {
        val x = fraction.coerceIn(0f, 1f)
        if (x <= 0f) return 0f
        if (x >= 1f) return 1f
        val cx1 = x1.coerceIn(0f, 1f)
        val cx2 = x2.coerceIn(0f, 1f)

        fun sampleCurve(a1: Float, a2: Float, u: Float): Float {
            val inv = 1f - u
            return 3f * inv * inv * u * a1 + 3f * inv * u * u * a2 + u * u * u
        }

        var low = 0f
        var high = 1f
        var u = x
        for (i in 0 until 18) {
            u = 0.5f * (low + high)
            val xEst = sampleCurve(cx1, cx2, u)
            if (kotlin.math.abs(xEst - x) < 1e-5f) break
            if (xEst < x) {
                low = u
            } else {
                high = u
            }
        }
        return sampleCurve(y1, y2, u)
    }

    /**
     * Scales spring stiffness $k$ inversely with the square of the time scale factor ($k_{eff} = k / S^2$)
     * so that the natural period $T = 2\pi\sqrt{m / k_{eff}}$ scales linearly with $S$.
     * When $S \approx 0$, stiffness is boosted to near-instant snap.
     */
    fun computeScaledStiffness(
        baseStiffness: Float,
        scaleFactor: Float = effectiveScaleFactor()
    ): Float {
        val clampedBase = baseStiffness.coerceIn(50f, 5_000f)
        if (scaleFactor <= 0.01f) {
            return 100_000f
        }
        val scaled = clampedBase / (scaleFactor * scaleFactor)
        return scaled.coerceIn(8f, 100_000f)
    }

    /**
     * Scales a base duration in milliseconds by the active animation scale factor.
     */
    fun computeScaledDurationMillis(
        baseDurationMillis: Int,
        scaleFactor: Float = effectiveScaleFactor()
    ): Int {
        if (scaleFactor <= 0.01f) return 0
        return (baseDurationMillis * scaleFactor.coerceIn(0f, 10f) + 0.5f).toInt()
    }

    /**
     * Estimates the 2% settling time (in milliseconds) for a 2nd-order spring with unit mass:
     * $t_s \approx \frac{4}{\zeta \omega_n} \times 1000\text{ ms}$, where $\omega_n = \sqrt{k_{eff}}$.
     */
    fun estimateSettlingTimeMillis(
        dampingRatio: Float = _configFlow.value.customDampingRatio,
        effectiveStiffness: Float = computeScaledStiffness(_configFlow.value.customBaseStiffness)
    ): Int {
        if (effectiveStiffness >= 50_000f) return 0
        val zeta = dampingRatio.coerceIn(0.15f, 2.0f)
        val omegaN = kotlin.math.sqrt(effectiveStiffness.coerceAtLeast(1f))
        val seconds = 4.0f / (zeta * omegaN)
        return (seconds * 1000f).toInt().coerceIn(1, 15_000)
    }

    /**
     * Computes peak percentage overshoot for an under-damped 2nd-order spring:
     * $M_p = \exp\left(-\frac{\pi \zeta}{\sqrt{1 - \zeta^2}}\right) \times 100\%$.
     */
    fun computePeakOvershootPercent(dampingRatio: Float = _configFlow.value.customDampingRatio): Float {
        val zeta = dampingRatio.coerceIn(0.1f, 2.0f)
        if (zeta >= 1.0f) return 0f
        val exponent = (-Math.PI * zeta / kotlin.math.sqrt((1f - zeta * zeta).toDouble())).toFloat()
        return (kotlin.math.exp(exponent) * 100f).coerceIn(0f, 100f)
    }

    /**
     * Evaluates the normalized step response $x(t) \in [0, 1 + \text{overshoot}]$ at [timeSeconds]
     * for plotting the live spring oscilloscope curve and unit verification.
     */
    fun evaluateSpringDisplacement(
        timeSeconds: Float,
        dampingRatio: Float = _configFlow.value.customDampingRatio,
        effectiveStiffness: Float = computeScaledStiffness(_configFlow.value.customBaseStiffness)
    ): Float {
        if (timeSeconds <= 0f) return 0f
        if (effectiveStiffness >= 50_000f) return 1f
        val zeta = dampingRatio.coerceIn(0.15f, 2.0f)
        val omegaN = kotlin.math.sqrt(effectiveStiffness.coerceAtLeast(1f))
        return if (zeta < 0.999f) {
            val sqrtTerm = kotlin.math.sqrt(1f - zeta * zeta)
            val omegaD = omegaN * sqrtTerm
            val envelope = kotlin.math.exp(-zeta * omegaN * timeSeconds)
            val cosPart = kotlin.math.cos(omegaD * timeSeconds)
            val sinPart = (zeta / sqrtTerm) * kotlin.math.sin(omegaD * timeSeconds)
            1f - envelope * (cosPart + sinPart)
        } else {
            // Critically damped / overdamped approximation
            val envelope = kotlin.math.exp(-omegaN * timeSeconds)
            1f - envelope * (1f + omegaN * timeSeconds)
        }
    }

    fun recordAnimationTrigger(label: String) {
        val cfg = _configFlow.value
        val scale = effectiveScaleFactor(cfg)
        val effStiffness = computeScaledStiffness(cfg.customBaseStiffness, scale)
        val settlingMs = estimateSettlingTimeMillis(cfg.customDampingRatio, effStiffness)
        val event = AnimationTelemetryEvent(
            id = nextEventId++,
            timestampMillis = System.currentTimeMillis(),
            label = label,
            scaleFactor = scale,
            dampingRatio = cfg.customDampingRatio,
            effectiveStiffness = effStiffness,
            estimatedSettlingMs = settlingMs
        )
        _telemetryFlow.value = (listOf(event) + _telemetryFlow.value).take(20)
    }

    fun clearTelemetry() {
        _telemetryFlow.value = emptyList()
    }

    // =========================================================================
    // MATERIAL YOU CUBIC-BEZIER TWEEN SPEC BUILDERS (SCALED BY ANIMATION SCALE)
    // =========================================================================

    fun <T> cubicBezierTween(
        baseDurationMillis: Int = 350,
        delayMillis: Int = 0,
        easing: Easing = activeCubicBezierEasing()
    ): TweenSpec<T> {
        val scaledDuration = computeScaledDurationMillis(baseDurationMillis)
        val scaledDelay = computeScaledDurationMillis(delayMillis)
        return tween(
            durationMillis = scaledDuration,
            delayMillis = scaledDelay,
            easing = easing
        )
    }

    fun <T> emphasizedBezierTween(
        baseDurationMillis: Int = MaterialYouCubicBezierPreset.EMPHASIZED.defaultDurationMs,
        delayMillis: Int = 0
    ): TweenSpec<T> = cubicBezierTween(
        baseDurationMillis = baseDurationMillis,
        delayMillis = delayMillis,
        easing = EmphasizedEasing
    )

    fun <T> emphasizedDecelerateTween(
        baseDurationMillis: Int = MaterialYouCubicBezierPreset.EMPHASIZED_DECELERATE.defaultDurationMs,
        delayMillis: Int = 0
    ): TweenSpec<T> {
        val cfg = _configFlow.value
        val easing = if (cfg.useCubicBezierTransitions) {
            activeCubicBezierEasing(cfg)
        } else {
            EmphasizedDecelerateEasing
        }
        return cubicBezierTween(
            baseDurationMillis = baseDurationMillis,
            delayMillis = delayMillis,
            easing = easing
        )
    }

    fun <T> emphasizedAccelerateTween(
        baseDurationMillis: Int = MaterialYouCubicBezierPreset.EMPHASIZED_ACCELERATE.defaultDurationMs,
        delayMillis: Int = 0
    ): TweenSpec<T> = cubicBezierTween(
        baseDurationMillis = baseDurationMillis,
        delayMillis = delayMillis,
        easing = EmphasizedAccelerateEasing
    )

    fun <T> standardBezierTween(
        baseDurationMillis: Int = MaterialYouCubicBezierPreset.STANDARD.defaultDurationMs,
        delayMillis: Int = 0
    ): TweenSpec<T> = cubicBezierTween(
        baseDurationMillis = baseDurationMillis,
        delayMillis = delayMillis,
        easing = StandardEasing
    )

    fun <T> standardDecelerateTween(
        baseDurationMillis: Int = MaterialYouCubicBezierPreset.STANDARD_DECELERATE.defaultDurationMs,
        delayMillis: Int = 0
    ): TweenSpec<T> = cubicBezierTween(
        baseDurationMillis = baseDurationMillis,
        delayMillis = delayMillis,
        easing = StandardDecelerateEasing
    )

    fun <T> standardAccelerateTween(
        baseDurationMillis: Int = MaterialYouCubicBezierPreset.STANDARD_ACCELERATE.defaultDurationMs,
        delayMillis: Int = 0
    ): TweenSpec<T> = cubicBezierTween(
        baseDurationMillis = baseDurationMillis,
        delayMillis = delayMillis,
        easing = StandardAccelerateEasing
    )

    fun <T> bouncySpatialSpring() = run {
        val cfg = _configFlow.value
        val scale = effectiveScaleFactor(cfg)
        val damping = if (scale <= 0.01f) Spring.DampingRatioNoBouncy else cfg.customDampingRatio.coerceIn(0.30f, 1.0f)
        val stiffness = computeScaledStiffness(cfg.customBaseStiffness, scale)
        spring<T>(
            dampingRatio = damping,
            stiffness = stiffness
        )
    }

    /**
     * Smooth, fluid spring tuned for container size morphs, staggered card reveals,
     * and full-screen overlay glides without jittery bounce.
     */
    fun <T> fluidSpatialSpring() = run {
        val cfg = _configFlow.value
        val scale = effectiveScaleFactor(cfg)
        val damping = if (scale <= 0.01f) {
            Spring.DampingRatioNoBouncy
        } else {
            (cfg.customDampingRatio + 0.12f).coerceIn(0.68f, 0.92f)
        }
        val stiffness = computeScaledStiffness(cfg.customBaseStiffness * 0.92f, scale)
        spring<T>(
            dampingRatio = damping,
            stiffness = stiffness
        )
    }

    /**
     * Custom expressive spring specification for all component entrance and transition states.
     * Uses [Spring.DampingRatioMediumBouncy] with [Spring.StiffnessLow] at default 1.0x animation
     * scale, while preserving reduced-motion (`0x`) and live debug scaling overrides.
     */
    fun <T> entranceTransitionSpring(): SpringSpec<T> {
        val scale = effectiveScaleFactor()
        if (scale <= 0.01f) {
            return spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = computeScaledStiffness(Spring.StiffnessLow, scale)
            )
        }
        return if (kotlin.math.abs(scale - 1.0f) < 0.001f) {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = computeScaledStiffness(Spring.StiffnessLow, scale)
            )
        }
    }

    fun <T> snappySpatialSpring() = run {
        val cfg = _configFlow.value
        val scale = effectiveScaleFactor(cfg)
        val damping = if (scale <= 0.01f) {
            Spring.DampingRatioNoBouncy
        } else {
            (cfg.customDampingRatio + 0.14f).coerceIn(0.40f, 1.0f)
        }
        val stiffness = computeScaledStiffness(cfg.customBaseStiffness * 1.47f, scale)
        spring<T>(
            dampingRatio = damping,
            stiffness = stiffness
        )
    }

    fun <T> smoothColorSpring() = run {
        val cfg = _configFlow.value
        val scale = effectiveScaleFactor(cfg)
        val stiffness = computeScaledStiffness(Spring.StiffnessMediumLow, scale)
        spring<T>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = stiffness
        )
    }
}

private val DefaultZenDarkColorScheme = darkColorScheme(
    primary = ZenPrimaryDark,
    onPrimary = ZenOnPrimaryDark,
    primaryContainer = ZenPrimaryContainerDark,
    onPrimaryContainer = ZenOnPrimaryContainerDark,
    secondary = ZenSecondaryDark,
    onSecondary = ZenOnSecondaryDark,
    secondaryContainer = ZenSecondaryContainerDark,
    onSecondaryContainer = ZenOnSecondaryContainerDark,
    tertiary = ZenTertiaryDark,
    onTertiary = ZenOnTertiaryDark,
    tertiaryContainer = ZenTertiaryContainerDark,
    onTertiaryContainer = ZenOnTertiaryContainerDark,
    background = ZenBackgroundDark,
    onBackground = ZenOnBackgroundDark,
    surface = ZenSurfaceDark,
    onSurface = ZenOnSurfaceDark
)

private val DefaultZenLightColorScheme = lightColorScheme(
    primary = ZenPrimaryLight,
    onPrimary = ZenOnPrimaryLight,
    primaryContainer = ZenPrimaryContainerLight,
    onPrimaryContainer = ZenOnPrimaryContainerLight,
    secondary = ZenSecondaryLight,
    onSecondary = ZenOnSecondaryLight,
    secondaryContainer = ZenSecondaryContainerLight,
    onSecondaryContainer = ZenOnSecondaryContainerLight,
    tertiary = ZenTertiaryLight,
    onTertiary = ZenOnTertiaryLight,
    tertiaryContainer = ZenTertiaryContainerLight,
    onTertiaryContainer = ZenOnTertiaryContainerLight,
    background = ZenBackgroundLight,
    onBackground = ZenOnBackgroundLight,
    surface = ZenSurfaceLight,
    onSurface = ZenOnSurfaceLight
)

// Profile tailored dark color schemes
private val DndDarkColorScheme = DefaultZenDarkColorScheme.copy(
    primary = DndPrimaryDark,
    onPrimary = DndOnPrimaryDark,
    primaryContainer = DndPrimaryContainerDark,
    onPrimaryContainer = DndOnPrimaryContainerDark,
    secondary = DndSecondaryDark,
    tertiary = DndTertiaryDark
)

private val GamingDarkColorScheme = DefaultZenDarkColorScheme.copy(
    primary = GamingPrimaryDark,
    onPrimary = GamingOnPrimaryDark,
    primaryContainer = GamingPrimaryContainerDark,
    onPrimaryContainer = GamingOnPrimaryContainerDark,
    secondary = GamingSecondaryDark,
    tertiary = GamingTertiaryDark
)

private val WorkDarkColorScheme = DefaultZenDarkColorScheme.copy(
    primary = WorkPrimaryDark,
    onPrimary = WorkOnPrimaryDark,
    primaryContainer = WorkPrimaryContainerDark,
    onPrimaryContainer = WorkOnPrimaryContainerDark,
    secondary = WorkSecondaryDark,
    tertiary = WorkTertiaryDark
)

private val SleepDarkColorScheme = DefaultZenDarkColorScheme.copy(
    primary = SleepPrimaryDark,
    onPrimary = SleepOnPrimaryDark,
    primaryContainer = SleepPrimaryContainerDark,
    onPrimaryContainer = SleepOnPrimaryContainerDark,
    secondary = SleepSecondaryDark,
    tertiary = SleepTertiaryDark
)

private val CinemaDarkColorScheme = DefaultZenDarkColorScheme.copy(
    primary = CinemaPrimaryDark,
    onPrimary = CinemaOnPrimaryDark,
    primaryContainer = CinemaPrimaryContainerDark,
    onPrimaryContainer = CinemaOnPrimaryContainerDark,
    secondary = CinemaSecondaryDark,
    tertiary = CinemaTertiaryDark
)

// Profile tailored light color schemes
private val DndLightColorScheme = DefaultZenLightColorScheme.copy(
    primary = Color(0xFFB24A00),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCC2),
    onPrimaryContainer = Color(0xFF3B1400),
    secondary = Color(0xFF755846),
    tertiary = Color(0xFF8C4A48)
)

private val GamingLightColorScheme = DefaultZenLightColorScheme.copy(
    primary = Color(0xFF7B1FA2),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF4D9FF),
    onPrimaryContainer = Color(0xFF310047),
    secondary = Color(0xFF68586B),
    tertiary = Color(0xFF006874)
)

private val WorkLightColorScheme = DefaultZenLightColorScheme.copy(
    primary = Color(0xFF006495),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCBE6FF),
    onPrimaryContainer = Color(0xFF001E30),
    secondary = Color(0xFF50606F),
    tertiary = Color(0xFF006B60)
)

private val SleepLightColorScheme = DefaultZenLightColorScheme.copy(
    primary = Color(0xFF3F4DA8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDEE0FF),
    onPrimaryContainer = Color(0xFF081662),
    secondary = Color(0xFF5B5D72),
    tertiary = Color(0xFF6B538C)
)

private val CinemaLightColorScheme = DefaultZenLightColorScheme.copy(
    primary = Color(0xFF7D5700),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDEA5),
    onPrimaryContainer = Color(0xFF271900),
    secondary = Color(0xFF6E5C40),
    tertiary = Color(0xFF904A45)
)

private fun getProfileColorScheme(profile: FocusProfile, darkTheme: Boolean): ColorScheme {
    return if (darkTheme) {
        when (profile) {
            FocusProfile.DO_NOT_DISTURB -> DndDarkColorScheme
            FocusProfile.GAMING -> GamingDarkColorScheme
            FocusProfile.WORK -> WorkDarkColorScheme
            FocusProfile.SLEEP -> SleepDarkColorScheme
            FocusProfile.CINEMA -> CinemaDarkColorScheme
            FocusProfile.OFF -> DefaultZenDarkColorScheme
        }
    } else {
        when (profile) {
            FocusProfile.DO_NOT_DISTURB -> DndLightColorScheme
            FocusProfile.GAMING -> GamingLightColorScheme
            FocusProfile.WORK -> WorkLightColorScheme
            FocusProfile.SLEEP -> SleepLightColorScheme
            FocusProfile.CINEMA -> CinemaLightColorScheme
            FocusProfile.OFF -> DefaultZenLightColorScheme
        }
    }
}

/**
 * Harmonizes Android 12+ wallpaper-derived dynamic color surfaces with the active
 * Focus Profile's signature accent palette.
 */
fun harmonizeDynamicWithProfile(
    wallpaperScheme: ColorScheme,
    profileScheme: ColorScheme,
    darkTheme: Boolean
): ColorScheme {
    val accentBlend = 0.76f
    val containerBlend = 0.68f
    val surfaceHarmonize = if (darkTheme) 0.16f else 0.12f

    return wallpaperScheme.copy(
        primary = lerp(wallpaperScheme.primary, profileScheme.primary, accentBlend),
        onPrimary = profileScheme.onPrimary,
        primaryContainer = lerp(wallpaperScheme.primaryContainer, profileScheme.primaryContainer, containerBlend),
        onPrimaryContainer = profileScheme.onPrimaryContainer,
        secondary = lerp(wallpaperScheme.secondary, profileScheme.secondary, accentBlend),
        secondaryContainer = lerp(wallpaperScheme.secondaryContainer, profileScheme.primaryContainer, 0.45f),
        tertiary = lerp(wallpaperScheme.tertiary, profileScheme.tertiary, accentBlend),
        background = lerp(wallpaperScheme.background, profileScheme.background, surfaceHarmonize),
        surface = lerp(wallpaperScheme.surface, profileScheme.surface, surfaceHarmonize),
        surfaceVariant = lerp(wallpaperScheme.surfaceVariant, profileScheme.primaryContainer, surfaceHarmonize),
        surfaceContainerLowest = lerp(wallpaperScheme.surfaceContainerLowest, profileScheme.background, surfaceHarmonize),
        surfaceContainerLow = lerp(wallpaperScheme.surfaceContainerLow, profileScheme.primaryContainer, surfaceHarmonize * 0.7f),
        surfaceContainer = lerp(wallpaperScheme.surfaceContainer, profileScheme.primaryContainer, surfaceHarmonize * 0.9f),
        surfaceContainerHigh = lerp(wallpaperScheme.surfaceContainerHigh, profileScheme.primaryContainer, surfaceHarmonize * 1.1f),
        surfaceContainerHighest = lerp(wallpaperScheme.surfaceContainerHighest, profileScheme.primaryContainer, surfaceHarmonize * 1.3f)
    )
}

@Composable
fun animateHarmonizedColorScheme(target: ColorScheme): ColorScheme {
    val cfg = ExpressiveMotion.currentConfig
    val spec: androidx.compose.animation.core.AnimationSpec<Color> = if (cfg.useCubicBezierTransitions) {
        ExpressiveMotion.standardBezierTween(baseDurationMillis = 320)
    } else {
        ExpressiveMotion.smoothColorSpring()
    }
    val primary by animateColorAsState(target.primary, spec, label = "cs_primary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "cs_onPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "cs_primaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "cs_onPrimaryContainer")
    val secondary by animateColorAsState(target.secondary, spec, label = "cs_secondary")
    val onSecondary by animateColorAsState(target.onSecondary, spec, label = "cs_onSecondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "cs_secondaryContainer")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "cs_onSecondaryContainer")
    val tertiary by animateColorAsState(target.tertiary, spec, label = "cs_tertiary")
    val onTertiary by animateColorAsState(target.onTertiary, spec, label = "cs_onTertiary")
    val tertiaryContainer by animateColorAsState(target.tertiaryContainer, spec, label = "cs_tertiaryContainer")
    val onTertiaryContainer by animateColorAsState(target.onTertiaryContainer, spec, label = "cs_onTertiaryContainer")
    val background by animateColorAsState(target.background, spec, label = "cs_background")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "cs_onBackground")
    val surface by animateColorAsState(target.surface, spec, label = "cs_surface")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "cs_onSurface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "cs_surfaceVariant")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "cs_onSurfaceVariant")
    val surfaceContainerLowest by animateColorAsState(target.surfaceContainerLowest, spec, label = "cs_sclowest")
    val surfaceContainerLow by animateColorAsState(target.surfaceContainerLow, spec, label = "cs_sclow")
    val surfaceContainer by animateColorAsState(target.surfaceContainer, spec, label = "cs_sc")
    val surfaceContainerHigh by animateColorAsState(target.surfaceContainerHigh, spec, label = "cs_schigh")
    val surfaceContainerHighest by animateColorAsState(target.surfaceContainerHighest, spec, label = "cs_schighest")

    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest
    )
}

/**
 * DynamicTheme: Core Material 3 Expressive dynamic color theme wrapper.
 * On Android 12+ (API 31+), it dynamically extracts and applies the user's personal wallpaper
 * palette via dynamicDarkColorScheme and dynamicLightColorScheme, and harmonizes it with the
 * active Focus Profile's signature accent palette when profileTintedAccent is enabled.
 */
@Composable
fun DynamicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    activeProfile: FocusProfile = FocusProfile.OFF,
    preferences: FocusThemePreferences = FocusThemePreferences(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val supportsWallpaperDynamic = dynamicColor && preferences.followSystemWallpaper && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val baseColorScheme: ColorScheme = when {
        // 1. Both Wallpaper Dynamic Colors and Profile-Tinted Accents enabled -> Harmonize both!
        supportsWallpaperDynamic && preferences.profileTintedAccent && activeProfile != FocusProfile.OFF -> {
            val wallpaperScheme = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            val profileScheme = getProfileColorScheme(activeProfile, darkTheme)
            harmonizeDynamicWithProfile(wallpaperScheme, profileScheme, darkTheme)
        }

        // 2. Follow System Wallpaper (Material You Dynamic Colors on Android 12+)
        supportsWallpaperDynamic -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        // 3. Profile-Tinted Accent Mode when dynamic wallpaper colors are disabled or pre-Android 12
        preferences.profileTintedAccent && activeProfile != FocusProfile.OFF -> {
            getProfileColorScheme(activeProfile, darkTheme)
        }

        // 4. Fallback Theme
        darkTheme -> DefaultZenDarkColorScheme
        else -> DefaultZenLightColorScheme
    }

    // 5. AMOLED Pure Black Dark Mode (preserves M3 primary/secondary/tertiary palettes while setting pure black backgrounds)
    val finalColorScheme = if (darkTheme && preferences.amoledPureBlack) {
        baseColorScheme.copy(
            surface = Color.Black,
            background = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF070A0F),
            surfaceContainer = Color(0xFF0F141E),
            surfaceContainerHigh = Color(0xFF171E2B),
            surfaceContainerHighest = Color(0xFF1F2838),
            surfaceDim = Color.Black
        )
    } else {
        baseColorScheme
    }

    val animatedColorScheme = animateHarmonizedColorScheme(finalColorScheme)

    MaterialTheme(
        colorScheme = animatedColorScheme,
        typography = Typography,
        shapes = ExpressiveShapes,
        content = content
    )
}

@Composable
fun SentinalTheme(
    activeProfile: FocusProfile = FocusProfile.OFF,
    preferences: FocusThemePreferences = FocusThemePreferences(),
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = preferences.followSystemWallpaper,
    content: @Composable () -> Unit
) {
    DynamicTheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        activeProfile = activeProfile,
        preferences = preferences,
        content = content
    )
}

@Composable
fun ZenShieldTheme(
    activeProfile: FocusProfile = FocusProfile.OFF,
    preferences: FocusThemePreferences = FocusThemePreferences(),
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    DynamicTheme(
        darkTheme = darkTheme,
        dynamicColor = preferences.followSystemWallpaper,
        activeProfile = activeProfile,
        preferences = preferences,
        content = content
    )
}

// Backwards-compatible alias for template references
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    DynamicTheme(darkTheme = darkTheme, content = content)
}
