package app.kana.learn.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaThemeTokens
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Cat 21: Interactive Bencho WakeBars with velocity-coupled rAF exponential decay exp(-dt * 6.5),
 * horizontal drag scrubbing, and color-mix unlit bars.
 */
@Composable
fun WakeBars(
    progress: Float,
    modifier: Modifier = Modifier,
    bars: Int = 28,
    accentColor: Color? = null,
    height: Dp = 22.dp,
    interactiveRange: IntRange? = null,
    interactiveValue: Int? = null,
    onInteractiveChange: ((Int) -> Unit)? = null,
    onTickHaptic: (() -> Unit)? = null,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val accent = accentColor ?: palette.brandFill
    val count = bars.coerceIn(10, 48)
    val isInteractive = interactiveRange != null && interactiveValue != null && onInteractiveChange != null

    val ratio = if (isInteractive) {
        val range = interactiveRange!!
        val span = (range.last - range.first).coerceAtLeast(1)
        ((interactiveValue!! - range.first).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    } else {
        progress.coerceIn(0f, 1f)
    }
    val filledCount = (ratio * count).roundToInt()

    val energies = remember(count) { FloatArray(count) }
    var animActive by remember { mutableStateOf(false) }
    var frameTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(animActive, reduceMotion) {
        if (!animActive || reduceMotion) return@LaunchedEffect
        var prevNanos = withFrameNanos { it }
        while (animActive) {
            val now = withFrameNanos { it }
            val dt = ((now - prevNanos) / 1_000_000_000.0).coerceIn(0.001, 0.05)
            prevNanos = now
            val fall = exp(-dt * 6.5).toFloat()
            var anyLive = false
            for (i in 0 until count) {
                energies[i] *= fall
                if (energies[i] < 0.004f) {
                    energies[i] = 0f
                } else {
                    anyLive = true
                }
            }
            frameTick++
            if (!anyLive) {
                animActive = false
            }
        }
    }

    val touchHeight = if (isInteractive) height.coerceAtLeast(48.dp) else height.coerceAtLeast(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(touchHeight)
            .pointerInput(count, isInteractive, interactiveRange, interactiveValue, reduceMotion) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var lastX = down.position.x
                    var lastTimeMs = System.nanoTime() / 1_000_000L
                    var lastBar = -1
                    var lastEmitted = interactiveValue ?: Int.MIN_VALUE

                    fun excite(xPx: Float) {
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val frac = (xPx / w).coerceIn(0f, 1f)
                        val barIdx = floor(frac * count).toInt().coerceIn(0, count - 1)
                        val nowMs = System.nanoTime() / 1_000_000L
                        val dtSec = max(0.008f, (nowMs - lastTimeMs) / 1000f)
                        val speed = abs(xPx - lastX) / dtSec
                        lastX = xPx
                        lastTimeMs = nowMs

                        if (!reduceMotion) {
                            val push = (0.35f + (1f - exp(-speed / 900f)) * 0.65f).coerceAtMost(1f)
                            for (offset in -2..2) {
                                val idx = barIdx + offset
                                if (idx in 0 until count) {
                                    val falloff = when (abs(offset)) {
                                        0 -> 1f
                                        1 -> 0.62f
                                        else -> 0.28f
                                    }
                                    energies[idx] = max(energies[idx], push * falloff)
                                }
                            }
                            frameTick++
                            animActive = true
                        }

                        if (barIdx != lastBar) {
                            lastBar = barIdx
                            if (isInteractive) {
                                val range = interactiveRange!!
                                val raw = range.first + frac * (range.last - range.first)
                                val snapped = raw.roundToInt().coerceIn(range.first, range.last)
                                if (snapped != lastEmitted) {
                                    lastEmitted = snapped
                                    onTickHaptic?.invoke()
                                    onInteractiveChange!!(snapped)
                                }
                            } else {
                                onTickHaptic?.invoke()
                            }
                        }
                    }

                    excite(down.position.x)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        if (isInteractive) change.consume()
                        excite(change.position.x)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
        ) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick

            val maxBarW = if (count <= 18) 4.0.dp.toPx() else 3.2.dp.toPx()
            val minBarW = 2.4.dp.toPx()
            val idealBarW = (size.width / (count * 2.4f)).coerceIn(minBarW, maxBarW)
            val barW = if (count * idealBarW > size.width * 0.72f) {
                (size.width * 0.65f / count).coerceAtLeast(1.8.dp.toPx())
            } else {
                idealBarW
            }
            val step = if (count > 1) (size.width - barW) / (count - 1) else 0f
            val baseH = (size.height * 0.72f).coerceIn(10.dp.toPx(), 18.dp.toPx())
            val corner = CornerRadius(barW * 0.5f)
            val unlitFrontierMix = lerp(palette.wakeUnlit, accent, 0.16f)

            for (i in 0 until count) {
                val energy = if (reduceMotion) 0f else energies[i]
                val lit = i < filledCount
                val barH = (baseH * (1f + energy * 0.38f)).coerceAtMost(size.height)
                val x = i * step
                val y = (size.height - barH) * 0.5f
                val color = when {
                    lit -> lerp(accent, Color.White, energy * 0.18f)
                    i == filledCount -> lerp(unlitFrontierMix, accent, energy * 0.35f)
                    else -> lerp(palette.wakeUnlit, accent, energy * 0.25f)
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = corner,
                )
            }
        }
    }
}
