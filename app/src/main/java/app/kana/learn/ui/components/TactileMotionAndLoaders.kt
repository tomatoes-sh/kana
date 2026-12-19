package app.kana.learn.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.ZenMaruFamily
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.tanh

/**
 * Cat 23: Tactile 3D flashcard swap container with exact 160 * tanh(dx / 160) rubber-band drag,
 * subtle perspective tilt, peeking next-card stack elevation, and quiet corner decision pills.
 */
@Composable
fun DraggableCardSwap(
    cardKey: Any,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    swipeThresholdDp: Dp = 84.dp,
    leftLabel: String = "Again",
    rightLabel: String = "Good",
    onSwipeLeft: (() -> Unit)? = null,
    onSwipeRight: (() -> Unit)? = null,
    peekContent: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val rawDragDp = remember { Animatable(0f) }
    var activeSwipeDir by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(cardKey) {
        activeSwipeDir = 0f
        rawDragDp.snapTo(0f)
    }

    val rubberDp = (160f * tanh((rawDragDp.value / 160f).toDouble())).toFloat()
    val thresholdDp = swipeThresholdDp.value.coerceAtLeast(48f)
    val dragFraction = (abs(rubberDp) / thresholdDp).coerceIn(0f, 1f)
    val rubberPx = with(density) { rubberDp.dp.toPx() }
    val tiltDeg = if (reduceMotion) 0f else (rubberDp / 160f) * 7.5f

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Peeking stacked card sits cleanly visible 10dp below front card like Bencho CardSwap
        if (peekContent != null) {
            val peekScaleX = 0.93f + 0.055f * dragFraction
            val peekTopInset = ((1f - dragFraction) * 14f).dp
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(top = peekTopInset)
                    .graphicsLayer {
                        scaleX = peekScaleX
                        alpha = 0.80f + 0.20f * dragFraction
                    },
                content = peekContent,
            )
        }

        // Front interactive card
        val dragModifier = if (enabled && !reduceMotion && (onSwipeLeft != null || onSwipeRight != null)) {
            Modifier.pointerInput(cardKey, enabled) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmountPx ->
                        val deltaDp = dragAmountPx / density.density
                        scope.launch {
                            val next = rawDragDp.value + deltaDp
                            rawDragDp.snapTo(next)
                            activeSwipeDir = next
                        }
                    },
                    onDragEnd = {
                        val currentRubber = (160f * tanh((rawDragDp.value / 160f).toDouble())).toFloat()
                        when {
                            currentRubber <= -thresholdDp && onSwipeLeft != null -> {
                                scope.launch {
                                    rawDragDp.animateTo(-420f, tween(durationMillis = 150))
                                    onSwipeLeft()
                                    rawDragDp.snapTo(0f)
                                }
                            }
                            currentRubber >= thresholdDp && onSwipeRight != null -> {
                                scope.launch {
                                    rawDragDp.animateTo(420f, tween(durationMillis = 150))
                                    onSwipeRight()
                                    rawDragDp.snapTo(0f)
                                }
                            }
                            else -> {
                                scope.launch {
                                    rawDragDp.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
                                    )
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            rawDragDp.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 460f))
                        }
                    },
                )
            }
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (peekContent != null) 12.dp else 0.dp)
                .then(dragModifier)
                .graphicsLayer {
                    translationX = rubberPx
                    rotationZ = tiltDeg
                    cameraDistance = 16f * density.density
                },
        ) {
            content()

            // Quiet semantic corner pills during drag
            if (dragFraction > 0.14f) {
                val swipingRight = rubberDp > 0f
                val pillColor = if (swipingRight) palette.matcha else palette.vermilion
                val pillBg = if (swipingRight) palette.matchaSoft else palette.vermilionSoft
                val pillText = if (swipingRight) rightLabel else leftLabel
                Box(
                    modifier = Modifier
                        .align(if (swipingRight) Alignment.TopStart else Alignment.TopEnd)
                        .padding(14.dp)
                        .alpha(((dragFraction - 0.14f) / 0.65f).coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(999.dp))
                        .background(pillBg)
                        .border(1.25.dp, pillColor, RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = pillText,
                        color = pillColor,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                    )
                }
            }
        }
    }
}

/**
 * Cat 22: Playful bouncing mochi + calligraphic ink brush arc Canvas loader.
 */
@Composable
fun MochiInkLoader(
    modifier: Modifier = Modifier,
    label: String? = null,
    size: Dp = 56.dp,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current

    val phase = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "mochiLoader")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "mochiPhase",
        )
        anim
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val strokeW = 3.5.dp.toPx()

            // Outer calligraphic ink enso ring
            drawArc(
                color = palette.inkPrimary.copy(alpha = 0.14f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(strokeW, strokeW),
                size = Size(w - strokeW * 2f, h - strokeW * 2f),
                style = Stroke(width = strokeW),
            )
            drawArc(
                color = palette.vermilion,
                startAngle = -90f + phase * 360f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(strokeW, strokeW),
                size = Size(w - strokeW * 2f, h - strokeW * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )

            // Squishy bouncing cream mochi bun in center
            val bounce = kotlin.math.sin(phase * Math.PI * 2.0).toFloat()
            val squashX = 1f - bounce * 0.10f
            val squashY = 1f + bounce * 0.10f
            val mochiW = w * 0.42f * squashX
            val mochiH = h * 0.34f * squashY
            val mochiY = h * 0.54f - abs(bounce) * h * 0.10f

            drawOval(
                color = if (palette.isDark) Color(0xFFF3EFE8) else Color(0xFFFFFCF7),
                topLeft = Offset((w - mochiW) / 2f, mochiY - mochiH / 2f),
                size = Size(mochiW, mochiH),
            )
            drawOval(
                color = palette.inkPrimary.copy(alpha = 0.25f),
                topLeft = Offset((w - mochiW) / 2f, mochiY - mochiH / 2f),
                size = Size(mochiW, mochiH),
                style = Stroke(width = 1.4.dp.toPx()),
            )
            // Tiny roasted matcha leaf dot on top of mochi
            drawCircle(
                color = palette.matcha,
                radius = w * 0.055f,
                center = Offset(w * 0.5f, mochiY - mochiH * 0.48f),
            )
        }

        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                color = palette.inkSecondary,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
            )
        }
    }
}

/**
 * Cat 22: Warm sunlit washi / lantern slate shimmer skeleton plate for .apkg deck import.
 */
@Composable
fun WarmShimmerPlate(
    modifier: Modifier = Modifier,
    height: Dp = 76.dp,
    cornerRadius: Dp = 18.dp,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current

    val shift = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "warmShimmer")
        val value by transition.animateFloat(
            initialValue = -0.5f,
            targetValue = 1.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "shimmerShift",
        )
        value
    }

    val base = palette.canvasAlt
    val highlight = if (palette.isDark) Color(0xFF28324B) else Color(0xFFFFFCF7)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .border(1.dp, palette.studyPlateBorder, shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(shift * 420f - 220f, 0f),
                    end = Offset(shift * 420f + 220f, 180f),
                ),
            ),
    )
}
