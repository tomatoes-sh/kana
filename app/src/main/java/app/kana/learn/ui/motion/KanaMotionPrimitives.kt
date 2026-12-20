package app.kana.learn.ui.motion

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.tabular
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** Tactile GPU-only press compression (0.965f snappy spring); opacity-only under [reduceMotion]. */
@Composable
fun Modifier.iosPressScale(
    pressed: Boolean,
    reduceMotion: Boolean = rememberEffectiveReduceMotion(),
    pressedScale: Float = 0.965f,
    pressedAlpha: Float = 0.88f,
): Modifier {
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = KanaSprings.snappy,
        label = "iosPressScale",
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (pressed) pressedAlpha else 1f,
        animationSpec = tween(120),
        label = "iosPressAlpha",
    )
    return graphicsLayer { scaleX = scale; scaleY = scale; alpha = pressAlpha }
}

/** Apple `.numericText()` per-digit vertical slot-roll counter using tabular numerals ("tnum"). */
@Composable
fun RollingNumberText(
    value: Int,
    modifier: Modifier = Modifier,
    color: Color = KanaThemeTokens.palette.inkPrimary,
    style: TextStyle = KanaType.headline,
    prefix: String = "",
    suffix: String = "",
    reduceMotion: Boolean = rememberEffectiveReduceMotion(),
) {
    val tabularStyle = remember(style) { style.tabular() }
    val previousRef = remember { IntArray(1) { value } }
    val increasing = value >= previousRef[0]
    SideEffect { previousRef[0] = value }
    val digits = value.toString()

    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = "$prefix$digits$suffix" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (prefix.isNotEmpty()) Text(text = prefix, color = color, style = tabularStyle, maxLines = 1)
        digits.forEachIndexed { index, ch ->
            val placeFromRight = digits.length - 1 - index
            key(placeFromRight) {
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        if (reduceMotion) {
                            (fadeIn(tween(160)) togetherWith fadeOut(tween(120))).using(SizeTransform(clip = false))
                        } else {
                            val spec = KanaSprings.snappyIntOffset()
                            val enter = slideInVertically(animationSpec = spec) { if (increasing) it else -it } + fadeIn(tween(140))
                            val exit = slideOutVertically(animationSpec = spec) { if (increasing) -it else it } + fadeOut(tween(100))
                            (enter togetherWith exit).using(SizeTransform(clip = true))
                        }
                    },
                    label = "digitSlot_$placeFromRight",
                ) { digitChar ->
                    Text(text = digitChar.toString(), color = color, style = tabularStyle, maxLines = 1)
                }
            }
        }
        if (suffix.isNotEmpty()) Text(text = suffix, color = color, style = tabularStyle, maxLines = 1)
    }
}

/** Compact, non-blocking spring-pop streak pill for 2x / 3x / 5x+ answer combos. */
@Composable
fun ComboStreakBadge(
    streak: Int,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = rememberEffectiveReduceMotion(),
) {
    val palette = KanaThemeTokens.palette
    val popScale = remember { Animatable(1f) }
    val tiltDeg = remember { Animatable(0f) }

    LaunchedEffect(streak, reduceMotion) {
        if (streak >= 2 && !reduceMotion) {
            popScale.snapTo(if (streak >= 5) 0.78f else 0.84f)
            if (streak >= 5) tiltDeg.snapTo(-4.5f)
            popScale.animateTo(1f, KanaSprings.bouncy)
            if (streak >= 5) tiltDeg.animateTo(0f, KanaSprings.snappy)
        } else {
            popScale.snapTo(1f)
            tiltDeg.snapTo(0f)
        }
    }

    AnimatedVisibility(
        visible = streak >= 2,
        modifier = modifier,
        enter = if (reduceMotion) fadeIn(tween(160)) else fadeIn(tween(140)) + scaleIn(animationSpec = KanaSprings.bouncy, initialScale = 0.75f),
        exit = if (reduceMotion) fadeOut(tween(140)) else fadeOut(tween(120)) + scaleOut(animationSpec = tween(120), targetScale = 0.82f),
    ) {
        val bg = when {
            streak >= 5 -> palette.brandFill
            streak >= 3 -> palette.brandSoft
            else -> palette.amberSoft
        }
        val fg = when {
            streak >= 5 -> palette.brandOnFill
            streak >= 3 -> palette.brandInk
            else -> palette.amber
        }
        Row(
            modifier = Modifier
                .graphicsLayer { scaleX = popScale.value; scaleY = popScale.value; rotationZ = tiltDeg.value }
                .heightIn(min = 28.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(bg)
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .semantics(mergeDescendants = true) { contentDescription = "$streak answer streak" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(imageVector = if (streak >= 5) KanaIcons.Spark else KanaIcons.Flame, contentDescription = null, modifier = Modifier.size(13.dp), tint = fg)
            RollingNumberText(
                value = streak.coerceAtLeast(2),
                color = fg,
                style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                suffix = "×",
                reduceMotion = reduceMotion,
            )
        }
    }
}

/** Crisp 12-particle radial vermilion/gold vector spark burst fired on combos and clears. */
@Composable
fun InkSparkBurst(
    triggerKey: Int,
    color: Color = KanaThemeTokens.palette.brandFill,
    modifier: Modifier = Modifier,
    secondaryColor: Color = KanaThemeTokens.palette.amber,
    radius: Dp = 44.dp,
    reduceMotion: Boolean = rememberEffectiveReduceMotion(),
) {
    if (reduceMotion) return
    val progress = remember { Animatable(1f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(440, easing = FastOutSlowInEasing))
        }
    }
    val t = progress.value
    if (triggerKey <= 0 || t >= 0.999f) return

    Canvas(modifier = modifier.size(radius * 2).graphicsLayer { }) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val maxR = size.minDimension * 0.48f
        val fade = 1f - ((t - 0.42f) / 0.58f).coerceIn(0f, 1f)
        val strokeBase = 3.2.dp.toPx() * (1f - 0.62f * t)
        for (i in 0 until 12) {
            val primary = i % 2 == 0
            val rad = (i * 30f + if (primary) -8f else 7f) * (PI / 180.0)
            val cosA = cos(rad).toFloat()
            val sinA = sin(rad).toFloat()
            val reach = maxR * if (primary) 1.0f else 0.74f
            val headR = reach * (0.20f + 0.80f * t)
            val tailR = (headR - reach * (if (primary) 0.28f else 0.18f) * (1f - 0.72f * t)).coerceAtLeast(maxR * 0.10f)
            drawLine(
                color = (if (primary) color else secondaryColor).copy(alpha = fade),
                start = Offset(cx + cosA * tailR, cy + sinA * tailR),
                end = Offset(cx + cosA * headR, cy + sinA * headR),
                strokeWidth = strokeBase * if (primary) 1.0f else 0.78f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** Physical spring deal-in lift + slight tilt settle and flick-off exit between lesson cards. */
@Composable
fun CardDealContainer(
    cardKey: Any,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = rememberEffectiveReduceMotion(),
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val liftPx = with(density) { 18.dp.toPx() }
    AnimatedContent(
        targetState = cardKey,
        modifier = modifier,
        transitionSpec = {
            if (reduceMotion) {
                (fadeIn(tween(180)) togetherWith fadeOut(tween(140))).using(SizeTransform(clip = false))
            } else {
                val enter = fadeIn(tween(170)) + scaleIn(animationSpec = KanaSprings.snappy, initialScale = 0.955f)
                val exit = slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { -(it * 0.22f).toInt() } +
                    scaleOut(animationSpec = tween(170), targetScale = 0.94f) + fadeOut(tween(140))
                (enter togetherWith exit).using(SizeTransform(clip = false))
            }
        },
        label = "cardDealContainer",
    ) { targetKey ->
        val settle = remember(targetKey) { Animatable(if (reduceMotion) 1f else 0f) }
        LaunchedEffect(targetKey, reduceMotion) {
            if (reduceMotion) settle.snapTo(1f) else { settle.snapTo(0f); settle.animateTo(1f, KanaSprings.snappy) }
        }
        Box(
            modifier = Modifier.graphicsLayer {
                if (!reduceMotion) {
                    val rem = 1f - settle.value
                    translationY = rem * liftPx
                    rotationZ = rem * -1.8f
                    cameraDistance = 12f * density.density
                }
            },
            content = content,
        )
    }
}

/** Converts normalized (0f..1f) stroke point polylines into reusable [StrokePathAnimator] builders. */
fun normalizedPointsToStrokes(
    normalizedStrokes: List<List<Offset>>,
): List<Path.(width: Float, height: Float) -> Unit> = normalizedStrokes.map { pts ->
    { w, h ->
        if (pts.isNotEmpty()) {
            moveTo(pts[0].x * w, pts[0].y * h)
            for (i in 1 until pts.size) {
                val prev = pts[i - 1]
                val curr = pts[i]
                if (i == pts.lastIndex) lineTo(curr.x * w, curr.y * h)
                else quadraticTo(prev.x * w, prev.y * h, (prev.x + curr.x) * 0.5f * w, (prev.y + curr.y) * 0.5f * h)
            }
        }
    }
}

/** Live progressive path-trim stroke animator using reusable Path + PathMeasure buffers for 120fps. */
@Composable
fun StrokePathAnimator(
    strokes: List<Path.(width: Float, height: Float) -> Unit>,
    modifier: Modifier = Modifier,
    strokeColor: Color = KanaThemeTokens.palette.inkPrimary,
    guideColor: Color = KanaThemeTokens.palette.divider,
    activeStrokeColor: Color = KanaThemeTokens.palette.brandFill,
    strokeWidth: Dp = 8.dp,
    durationPerStrokeMs: Int = 520,
    repeat: Boolean = false,
    playKey: Any = Unit,
    reduceMotion: Boolean = rememberEffectiveReduceMotion(),
    onComplete: () -> Unit = {},
) {
    val count = strokes.size
    val progress = remember(playKey, count) { Animatable(if (reduceMotion) count.toFloat() else 0f) }
    val fullPath = remember { Path() }
    val trimPath = remember { Path() }
    val measure = remember { PathMeasure() }

    LaunchedEffect(playKey, count, durationPerStrokeMs, repeat, reduceMotion) {
        if (count == 0) return@LaunchedEffect
        if (reduceMotion) { progress.snapTo(count.toFloat()); onComplete(); return@LaunchedEffect }
        val totalMs = (count * durationPerStrokeMs).coerceAtLeast(240)
        if (repeat) {
            while (isActive) {
                progress.snapTo(0f)
                progress.animateTo(count.toFloat(), tween(totalMs, easing = LinearEasing))
                delay(650L)
            }
        } else {
            progress.snapTo(0f)
            progress.animateTo(count.toFloat(), tween(totalMs, easing = LinearEasing))
            onComplete()
        }
    }

    Canvas(modifier = modifier.graphicsLayer { }) {
        if (count == 0 || size.width <= 1f || size.height <= 1f) return@Canvas
        val strokePx = strokeWidth.toPx()
        val drawStyle = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val guideStyle = Stroke(width = strokePx * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val current = if (reduceMotion) count.toFloat() else progress.value
        strokes.forEachIndexed { idx, builder ->
            fullPath.reset()
            fullPath.builder(size.width, size.height)
            drawPath(fullPath, guideColor.copy(alpha = 0.34f), style = guideStyle)
            val local = (current - idx).coerceIn(0f, 1f)
            if (local > 0f) {
                val eased = if (reduceMotion || local >= 1f) 1f else FastOutSlowInEasing.transform(local)
                measure.setPath(fullPath, forceClosed = false)
                val len = measure.length
                if (len > 0f) {
                    trimPath.reset()
                    if (measure.getSegment(0f, len * eased, trimPath, startWithMoveTo = true)) {
                        val tint = if (local < 1f || idx == count - 1) activeStrokeColor else strokeColor
                        drawPath(trimPath, tint, style = drawStyle)
                        if (!reduceMotion && local in 0.02f..0.98f) {
                            drawCircle(activeStrokeColor, strokePx * 0.58f, measure.getPosition(len * eased))
                        }
                    }
                }
            }
        }
    }
}
