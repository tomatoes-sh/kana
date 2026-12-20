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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenMaruFamily
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.tanh

/**
 * Tactile 3D flashcard swap container with 160 * tanh(dx / 160) rubber-band drag,
 * subtle perspective tilt, peeking next-card stack elevation (scale 0.94f, translationY 14.dp
 * springing smoothly to 1.0f, 0.dp), semantic decision stamp pills, and programmatic
 * button-driven fly-off arc via [programmaticSwipeSignal] (Pair of nonce to direction: -1 left, +1 right).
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
    programmaticSwipeSignal: Pair<Int, Int>? = null,
    programmaticStampLabel: String? = null,
    onProgrammaticSwipeComplete: ((Int) -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val rawDragDp = remember { Animatable(0f) }
    val flyOutProgress = remember { Animatable(0f) }
    var flyOutDirection by remember { mutableIntStateOf(0) }
    var flyOutStampLabel by remember { mutableStateOf<String?>(null) }
    var isCommitting by remember { mutableStateOf(false) }
    var lastHandledSignalNonce by remember { mutableIntStateOf(Int.MIN_VALUE) }

    LaunchedEffect(cardKey) {
        isCommitting = false
        flyOutDirection = 0
        flyOutStampLabel = null
        rawDragDp.snapTo(0f)
        flyOutProgress.snapTo(0f)
    }

    LaunchedEffect(programmaticSwipeSignal, reduceMotion) {
        val signal = programmaticSwipeSignal ?: return@LaunchedEffect
        val (nonce, rawDir) = signal
        if (rawDir == 0 || nonce == lastHandledSignalNonce || isCommitting) return@LaunchedEffect
        lastHandledSignalNonce = nonce
        val dir = if (rawDir < 0) -1 else 1

        if (reduceMotion) {
            if (onProgrammaticSwipeComplete != null) {
                onProgrammaticSwipeComplete(dir)
            } else if (dir < 0) {
                onSwipeLeft?.invoke()
            } else {
                onSwipeRight?.invoke()
            }
            return@LaunchedEffect
        }

        isCommitting = true
        flyOutDirection = dir
        flyOutStampLabel = programmaticStampLabel ?: if (dir < 0) leftLabel else rightLabel
        flyOutProgress.snapTo(0f)
        flyOutProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.84f,
                stiffness = 380f,
                visibilityThreshold = 0.02f,
            ),
        )
        if (onProgrammaticSwipeComplete != null) {
            onProgrammaticSwipeComplete(dir)
        } else if (dir < 0) {
            onSwipeLeft?.invoke()
        } else {
            onSwipeRight?.invoke()
        }
        rawDragDp.snapTo(0f)
        flyOutProgress.snapTo(0f)
        flyOutDirection = 0
        flyOutStampLabel = null
        isCommitting = false
    }

    val rubberDp = (160f * tanh((rawDragDp.value / 160f).toDouble())).toFloat()
    val thresholdDp = swipeThresholdDp.value.coerceAtLeast(48f)
    val dragFraction = (abs(rubberDp) / thresholdDp).coerceIn(0f, 1f)
    val flyP = flyOutProgress.value.coerceIn(0f, 1f)
    val revealProgress = maxOf(dragFraction, flyP).coerceIn(0f, 1f)

    val flyDistanceDp = 420f
    val totalXDp = if (flyOutDirection != 0 && flyP > 0f) {
        rubberDp + (flyOutDirection * flyDistanceDp - rubberDp) * flyP
    } else {
        rubberDp
    }
    val totalYPx = if (reduceMotion) 0f else with(density) { (26f * flyP * flyP).dp.toPx() }
    val totalXPx = with(density) { totalXDp.dp.toPx() }
    val tiltDeg = if (reduceMotion) {
        0f
    } else if (flyOutDirection != 0 && flyP > 0f) {
        val baseTilt = (rubberDp / 160f) * 7.5f
        val targetTilt = flyOutDirection * 14.5f
        baseTilt + (targetTilt - baseTilt) * flyP
    } else {
        (rubberDp / 160f) * 7.5f
    }
    val cardAlpha = if (flyP > 0.62f) {
        (1f - ((flyP - 0.62f) / 0.38f)).coerceIn(0f, 1f)
    } else {
        1f
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Peeking underlying card smoothly rises from scale = 0.94f, translationY = 14.dp -> 1.0f, 0.dp
        if (peekContent != null) {
            val peekScale = 0.94f + 0.06f * revealProgress
            val peekTranslateYPx = with(density) { ((1f - revealProgress) * 14f).dp.toPx() }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = peekScale
                        scaleY = peekScale
                        translationY = peekTranslateYPx
                        alpha = 0.82f + 0.18f * revealProgress
                    },
                content = peekContent,
            )
        }

        // Front interactive card
        val dragModifier = if (enabled && !reduceMotion && !isCommitting && (onSwipeLeft != null || onSwipeRight != null)) {
            Modifier.pointerInput(cardKey, enabled) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmountPx ->
                        if (isCommitting) return@detectHorizontalDragGestures
                        val deltaDp = dragAmountPx / density.density
                        scope.launch {
                            rawDragDp.snapTo(rawDragDp.value + deltaDp)
                        }
                    },
                    onDragEnd = {
                        if (isCommitting) return@detectHorizontalDragGestures
                        val currentRubber = (160f * tanh((rawDragDp.value / 160f).toDouble())).toFloat()
                        when {
                            currentRubber <= -thresholdDp && onSwipeLeft != null -> {
                                scope.launch {
                                    isCommitting = true
                                    flyOutDirection = -1
                                    flyOutStampLabel = leftLabel
                                    flyOutProgress.snapTo(0f)
                                    flyOutProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = 0.84f,
                                            stiffness = 380f,
                                            visibilityThreshold = 0.02f,
                                        ),
                                    )
                                    onSwipeLeft()
                                    rawDragDp.snapTo(0f)
                                    flyOutProgress.snapTo(0f)
                                    flyOutDirection = 0
                                    flyOutStampLabel = null
                                    isCommitting = false
                                }
                            }
                            currentRubber >= thresholdDp && onSwipeRight != null -> {
                                scope.launch {
                                    isCommitting = true
                                    flyOutDirection = 1
                                    flyOutStampLabel = rightLabel
                                    flyOutProgress.snapTo(0f)
                                    flyOutProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = 0.84f,
                                            stiffness = 380f,
                                            visibilityThreshold = 0.02f,
                                        ),
                                    )
                                    onSwipeRight()
                                    rawDragDp.snapTo(0f)
                                    flyOutProgress.snapTo(0f)
                                    flyOutDirection = 0
                                    flyOutStampLabel = null
                                    isCommitting = false
                                }
                            }
                            else -> {
                                scope.launch {
                                    rawDragDp.animateTo(
                                        targetValue = 0f,
                                        animationSpec = KanaSprings.smooth,
                                    )
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        if (!isCommitting) {
                            scope.launch {
                                rawDragDp.animateTo(0f, KanaSprings.smooth)
                            }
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
                .padding(bottom = if (peekContent != null) 14.dp else 0.dp)
                .then(dragModifier)
                .graphicsLayer {
                    translationX = totalXPx
                    translationY = totalYPx
                    rotationZ = tiltDeg
                    alpha = cardAlpha
                    cameraDistance = 16f * density.density
                },
        ) {
            content()

            // Semantic decision stamp pill during live drag or programmatic fly-off
            val showStamp = (dragFraction > 0.14f) || (flyOutDirection != 0 && flyP > 0.03f)
            if (showStamp) {
                val swipingRight = if (flyOutDirection != 0) flyOutDirection > 0 else rubberDp > 0f
                val pillText = flyOutStampLabel ?: if (swipingRight) rightLabel else leftLabel
                val isHardStamp = pillText.contains("Hard", ignoreCase = true)
                val isEasyStamp = pillText.contains("Easy", ignoreCase = true)
                val pillColor = when {
                    isHardStamp -> palette.amber
                    isEasyStamp -> palette.ankiNewBlue
                    swipingRight -> palette.ankiReviewGreen
                    else -> palette.ankiLearnRed
                }
                val pillBg = when {
                    isHardStamp -> palette.amberSoft
                    isEasyStamp -> palette.ankiNewBlueSoft
                    swipingRight -> palette.ankiReviewGreenSoft
                    else -> palette.ankiLearnRedSoft
                }
                val pillAlpha = if (flyOutDirection != 0 && flyP > 0.03f) {
                    (flyP * 3.5f).coerceIn(0f, 1f)
                } else {
                    ((dragFraction - 0.14f) / 0.65f).coerceIn(0f, 1f)
                }
                Box(
                    modifier = Modifier
                        .align(if (swipingRight) Alignment.TopStart else Alignment.TopEnd)
                        .padding(14.dp)
                        .alpha(pillAlpha)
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
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

/**
 * Playful bouncing mochi + calligraphic ink brush arc Canvas loader.
 */
@Composable
fun MochiInkLoader(
    modifier: Modifier = Modifier,
    label: String? = null,
    size: Dp = 56.dp,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()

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
 * Borderless tonal shimmer skeleton plate for .apkg deck import and async placeholders.
 */
@Composable
fun WarmShimmerPlate(
    modifier: Modifier = Modifier,
    height: Dp = 76.dp,
    cornerRadius: Dp = 18.dp,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()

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
    val highlight = if (palette.isDark) palette.elevatedL3 else Color.White
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(shift * 420f - 220f, 0f),
                    end = Offset(shift * 420f + 220f, 180f),
                ),
            ),
    )
}
