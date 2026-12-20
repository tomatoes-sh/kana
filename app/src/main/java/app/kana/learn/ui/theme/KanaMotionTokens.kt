package app.kana.learn.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Exact numeric timings and easing curves locked in Gate 3 (`gate1_to_3_motion_specs.md`).
 * Zero linear easing on non-looping UI/character motion (`M07`).
 */
object KanaMotion {
    const val PRESS_DOWN_MS: Int = 90
    const val PRESS_RELEASE_MS: Int = 110
    const val PRESS_REDUCE_MOTION_MS: Int = 80
    const val ENTER_BANNER_MS: Int = 240
    const val EXIT_BANNER_MS: Int = 180
    const val CROSS_FADE_MS: Int = 150
    const val REDUCE_MOTION_FADE_MS: Int = 120
    const val PROGRESS_ADVANCE_MS: Int = 300
    const val PROGRESS_PULSE_MS: Int = 420
    const val ERROR_SHAKE_MS: Int = 340
    const val PAIR_FADE_MS: Int = 220
    const val PAIR_COLOR_MS: Int = 140
    const val BURST_CORRECT_MS: Long = 450L
    const val BURST_STREAK_MS: Long = 600L
    const val TOOLTIP_BOB_MS: Int = 1400
    const val SKELETON_PULSE_MS: Int = 1400
    const val LOOKALIKE_CYCLE_MS: Int = 2800
    const val LOOKALIKE_PULSE_MS: Int = 1300
    const val STROKE_GUIDE_DURATION_MS: Int = 760
    const val COMPLETE_XP_DELAY_MS: Long = 120L
    const val COMPLETE_METRIC_STEP_MS: Long = 80L
    const val PAIR_MATCH_FLASH_MS: Long = 200L
    const val PAIR_COMPLETE_SETTLE_MS: Long = 140L
    const val PAIR_MISMATCH_HOLD_MS: Long = 240L
    const val STROKE_VERIFY_DELAY_MS: Long = 240L
    const val TIMER_TICK_MS: Long = 1000L
    const val SPLASH_REDUCE_HOLD_MS: Long = 140L
    const val SPLASH_SWEEP_MS: Int = 260
    const val SPLASH_SETTLE_HOLD_MS: Long = 120L
    const val SPLASH_START_SCALE: Float = 0.86f
    const val ROUTE_ENTER_MS: Int = 180
    const val ROUTE_EXIT_MS: Int = 160
    const val ROUTE_FADE_MS: Int = 200
    const val TAB_ENTER_MS: Int = 170
    const val TAB_EXIT_MS: Int = 130
    const val SEARCH_EXIT_MS: Int = 140
    const val SCALE_LESSON_ENTER: Float = 0.92f
    const val SCALE_LESSON_EXIT: Float = 0.94f
    const val SCALE_ROUTE_BACKDROP: Float = 0.97f
    const val SCALE_ROUTE_RESUME: Float = 0.96f
    const val SCALE_TAB_SUBTLE: Float = 0.985f
    const val SCALE_PRESS_SUBTLE: Float = 0.985f
    const val SCALE_PRESS_CARD: Float = 0.98f
    const val SCALE_MORPH_PILL: Float = 0.96f
    const val SEARCH_SLIDE_DIVISOR: Int = 16
    const val BANNER_SLIDE_DIVISOR: Int = 4
    const val SCROLL_DISMISS_DELTA_PX: Float = 4f
    const val HANKO_SLAM_START_SCALE: Float = 1.48f
    const val HANKO_SLAM_DAMPING: Float = 0.56f
    const val HANKO_SLAM_STIFFNESS: Float = 480f

    /** Matches SwiftUI `.spring(response: 0.18, dampingFraction: 0.72)` -> (2*pi/0.18)^2 ~= 1218f */
    const val PRESS_RELEASE_DAMPING: Float = 0.72f
    const val PRESS_RELEASE_STIFFNESS: Float = 1218f

    val pressDownEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val fastOutEasing: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val standardDecelEasing: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val exitAccelEasing: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    val settleEasing: Easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    val sinusoidalEasing: Easing = CubicBezierEasing(0.45f, 0.05f, 0.55f, 0.95f)

    fun <T> pressDownSpec(): TweenSpec<T> = tween(durationMillis = PRESS_DOWN_MS, easing = pressDownEasing)
    fun <T> pressReleaseSpring(): SpringSpec<T> = spring(
        dampingRatio = PRESS_RELEASE_DAMPING,
        stiffness = PRESS_RELEASE_STIFFNESS,
    )
    fun <T> reduceMotionTintSpec(): TweenSpec<T> = tween(durationMillis = PRESS_REDUCE_MOTION_MS, easing = pressDownEasing)
    fun <T> bannerEnterSpec(): TweenSpec<T> = tween(durationMillis = ENTER_BANNER_MS, easing = fastOutEasing)
    fun <T> bannerExitSpec(): TweenSpec<T> = tween(durationMillis = EXIT_BANNER_MS, easing = exitAccelEasing)
    fun <T> progressAdvanceSpec(): TweenSpec<T> = tween(durationMillis = PROGRESS_ADVANCE_MS, easing = standardDecelEasing)
    fun <T> hankoSlamSpring(): SpringSpec<T> = spring(
        dampingRatio = HANKO_SLAM_DAMPING,
        stiffness = HANKO_SLAM_STIFFNESS,
    )
}

@Immutable
data class TactileButtonColors(
    val fill: Color,
    val lip: Color,
    val onFill: Color,
    val border: Color = Color.Transparent,
    val lightenOnReduceMotionPress: Boolean = false,
)

enum class KanaButtonTone {
    BRAND_YUZU,
    GOOD_GREEN,
    SKY_BLUE,
    HARD_TANGERINE,
    AGAIN_CORAL,
    BERRY_PLUM,
    SURFACE_NEUTRAL,
    SURFACE_ELEVATED,
}

fun KanaPalette.tactileColors(tone: KanaButtonTone): TactileButtonColors = when (tone) {
    KanaButtonTone.BRAND_YUZU -> TactileButtonColors(fill = brandFill, lip = brandLip, onFill = brandOnFill)
    KanaButtonTone.GOOD_GREEN -> TactileButtonColors(fill = gameGoodFill, lip = gameGoodLip, onFill = gameGoodOnFill)
    KanaButtonTone.SKY_BLUE -> TactileButtonColors(fill = gameSkyFill, lip = gameSkyLip, onFill = gameSkyOnFill)
    KanaButtonTone.HARD_TANGERINE -> TactileButtonColors(fill = gameHardFill, lip = gameHardLip, onFill = gameHardOnFill)
    KanaButtonTone.AGAIN_CORAL -> TactileButtonColors(fill = gameAgainFill, lip = gameAgainLip, onFill = gameAgainOnFill)
    KanaButtonTone.BERRY_PLUM -> TactileButtonColors(fill = gameBerryFill, lip = gameBerryLip, onFill = gameBerryOnFill)
    KanaButtonTone.SURFACE_NEUTRAL -> TactileButtonColors(
        fill = studyPlate,
        lip = surfaceNeutralLip,
        onFill = inkPrimary,
        border = divider,
        lightenOnReduceMotionPress = isDark,
    )
    KanaButtonTone.SURFACE_ELEVATED -> TactileButtonColors(
        fill = elevatedL2,
        lip = surfaceElevatedLip,
        onFill = inkPrimary,
        border = divider,
        lightenOnReduceMotionPress = isDark,
    )
}
