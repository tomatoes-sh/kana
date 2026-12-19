package app.kana.learn.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.tabular
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Interruptible iOS-calibrated spring presets and Reduce Motion 180ms opacity fallback specs.
 */
object KanaSprings {
    /** Critically damped calm spring (damping = 1.0, stiffness = 340) for sheets, reflows, snapbacks. */
    val smooth: SpringSpec<Float> = spring(dampingRatio = 1.0f, stiffness = 340f)

    /** Quick subtle-bounce spring (damping = 0.82, stiffness = 460) for pills, toggles, segmented thumbs. */
    val snappy: SpringSpec<Float> = spring(dampingRatio = 0.82f, stiffness = 460f)

    /** Lively celebratory spring (damping = 0.66, stiffness = 360) for milestones and stamps. */
    val bouncy: SpringSpec<Float> = spring(dampingRatio = 0.66f, stiffness = 360f)

    /** Low-latency finger-tracking spring (damping = 0.86, stiffness = 680) for drag interactions. */
    val interactive: SpringSpec<Float> = spring(dampingRatio = 0.86f, stiffness = 680f)

    /** Mandatory Reduce Motion opacity cross-fade tween (180ms). */
    val reduceMotionFade: FiniteAnimationSpec<Float> = tween(durationMillis = 180)

    fun <T> smoothSpec(): SpringSpec<T> = spring(dampingRatio = 1.0f, stiffness = 340f)
    fun <T> snappySpec(): SpringSpec<T> = spring(dampingRatio = 0.82f, stiffness = 460f)
    fun <T> bouncySpec(): SpringSpec<T> = spring(dampingRatio = 0.66f, stiffness = 360f)
    fun <T> interactiveSpec(): SpringSpec<T> = spring(dampingRatio = 0.86f, stiffness = 680f)
    fun <T> reduceMotionSpec(): FiniteAnimationSpec<T> = tween(durationMillis = 180)

    fun smoothDp(): SpringSpec<Dp> = smoothSpec()
    fun snappyDp(): SpringSpec<Dp> = snappySpec()
    fun smoothIntOffset(): SpringSpec<IntOffset> = smoothSpec()
    fun snappyIntOffset(): SpringSpec<IntOffset> = snappySpec()

    fun <T> smoothOrFade(reduceMotion: Boolean): FiniteAnimationSpec<T> =
        if (reduceMotion) reduceMotionSpec() else smoothSpec()

    fun <T> snappyOrFade(reduceMotion: Boolean): FiniteAnimationSpec<T> =
        if (reduceMotion) reduceMotionSpec() else snappySpec()

    fun <T> bouncyOrFade(reduceMotion: Boolean): FiniteAnimationSpec<T> =
        if (reduceMotion) reduceMotionSpec() else bouncySpec()

    fun <T> interactiveOrFade(reduceMotion: Boolean): FiniteAnimationSpec<T> =
        if (reduceMotion) reduceMotionSpec() else interactiveSpec()
}

/**
 * Digit-rolling AnimatedContent counter using tabular numerals ("tnum") for Anki
 * New / Learn / Due queues, streaks, and mastery totals.
 * Uses clean 180ms opacity cross-fade under Reduce Motion.
 */
@Composable
fun RollingCounterText(
    count: Int,
    modifier: Modifier = Modifier,
    color: Color = KanaThemeTokens.palette.inkPrimary,
    style: TextStyle = KanaType.headline,
    prefix: String = "",
    suffix: String = "",
) {
    val reduceMotion = LocalReduceMotion.current
    val tabularStyle = remember(style) { style.tabular() }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (prefix.isNotEmpty()) {
            Text(
                text = prefix,
                color = color,
                style = tabularStyle,
                maxLines = 1,
            )
        }
        AnimatedContent(
            targetState = count,
            transitionSpec = {
                if (reduceMotion) {
                    (fadeIn(tween(180)) togetherWith fadeOut(tween(140)))
                        .using(SizeTransform(clip = false))
                } else {
                    val increasing = targetState > initialState
                    val slideSpec = KanaSprings.snappyIntOffset()
                    val enter = slideInVertically(animationSpec = slideSpec) { height ->
                        if (increasing) height else -height
                    } + fadeIn(tween(160))
                    val exit = slideOutVertically(animationSpec = slideSpec) { height ->
                        if (increasing) -height else height
                    } + fadeOut(tween(120))
                    (enter togetherWith exit).using(SizeTransform(clip = true))
                }
            },
            label = "rollingCounter",
        ) { target ->
            Text(
                text = target.toString(),
                color = color,
                style = tabularStyle,
                maxLines = 1,
            )
        }
        if (suffix.isNotEmpty()) {
            Text(
                text = suffix,
                color = color,
                style = tabularStyle,
                maxLines = 1,
            )
        }
    }
}

/**
 * Damped horizontal sine-wave error shake (+-10dp -> +-6dp -> +-3dp -> 0dp) fired whenever
 * [shakeTrigger] increments above 0. Disabled cleanly under Reduce Motion.
 */
@Composable
fun Modifier.dampedErrorShake(shakeTrigger: Int): Modifier {
    val reduceMotion = LocalReduceMotion.current
    if (reduceMotion) return this

    val density = LocalDensity.current
    val progress = remember { Animatable(1f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = LinearEasing),
            )
        }
    }

    val t = progress.value
    if (t >= 1f || shakeTrigger <= 0) return this

    val envelope = exp(-2.554f * t) * 12.91f
    val tailTaper = 1f - ((t - 0.78f) / 0.22f).coerceIn(0f, 1f)
    val offsetDp = envelope * sin(t * 5f * PI.toFloat()) * tailTaper
    val offsetPx = with(density) { offsetDp.dp.toPx() }

    return this.graphicsLayer {
        translationX = offsetPx
    }
}

/**
 * Alias matching capitalized spec naming for [dampedErrorShake].
 */
@Composable
fun Modifier.DampedErrorShake(shakeTrigger: Int): Modifier = dampedErrorShake(shakeTrigger)

/**
 * Crisp 14.dp upward spring reveal staggered by 35ms * index (capped at 8).
 * Renders immediately at full opacity and resting position under Reduce Motion.
 */
@Composable
fun Modifier.staggeredSpringReveal(
    index: Int,
    key: Any = Unit,
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    if (reduceMotion) return this

    val density = LocalDensity.current
    val progress = remember(key, index) { Animatable(0f) }

    LaunchedEffect(key, index) {
        val staggerMs = 35L * index.coerceIn(0, 8)
        if (staggerMs > 0L) {
            delay(staggerMs)
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = KanaSprings.smooth,
        )
    }

    val p = progress.value
    if (p >= 0.999f) return this

    val shiftPx = with(density) { ((1f - p) * 14f).dp.toPx() }
    return this.graphicsLayer {
        alpha = p.coerceIn(0f, 1f)
        translationY = shiftPx
    }
}

/**
 * Alias matching capitalized spec naming for [staggeredSpringReveal].
 */
@Composable
fun Modifier.StaggeredSpringReveal(
    index: Int,
    key: Any = Unit,
): Modifier = staggeredSpringReveal(index = index, key = key)
