package app.kana.learn.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private data class StrokeSpec(
    val isDiagnostic: Boolean,
    val showArrowHead: Boolean = false,
    val build: Path.(w: Float, h: Float) -> Unit,
)

private data class LookalikeBlueprint(
    val strokes: List<StrokeSpec>,
    val focusCenter: Offset, // normalized 0..1
    val focusRadius: Float,  // normalized fraction of minDimension
    val badgeTag: String,
)

private fun blueprintForGlyph(glyph: String): LookalikeBlueprint? = when (glyph.trim()) {
    "ぬ" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.35f, h * 0.20f)
                quadraticTo(w * 0.35f, h * 0.48f, w * 0.42f, h * 0.72f)
            },
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.62f, h * 0.23f)
                cubicTo(w * 0.56f, h * 0.48f, w * 0.38f, h * 0.72f, w * 0.24f, h * 0.66f)
                cubicTo(w * 0.16f, h * 0.60f, w * 0.28f, h * 0.38f, w * 0.56f, h * 0.36f)
                cubicTo(w * 0.78f, h * 0.35f, w * 0.86f, h * 0.56f, w * 0.74f, h * 0.73f)
                // Signature closed noodle loop at bottom-right
                cubicTo(w * 0.65f, h * 0.84f, w * 0.56f, h * 0.74f, w * 0.64f, h * 0.67f)
                cubicTo(w * 0.71f, h * 0.61f, w * 0.82f, h * 0.70f, w * 0.86f, h * 0.78f)
            },
        ),
        focusCenter = Offset(0.72f, 0.72f),
        focusRadius = 0.18f,
        badgeTag = "Closed loop",
    )

    "め" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.35f, h * 0.20f)
                quadraticTo(w * 0.35f, h * 0.48f, w * 0.42f, h * 0.72f)
            },
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.62f, h * 0.23f)
                cubicTo(w * 0.56f, h * 0.48f, w * 0.38f, h * 0.72f, w * 0.24f, h * 0.66f)
                cubicTo(w * 0.16f, h * 0.60f, w * 0.28f, h * 0.38f, w * 0.56f, h * 0.36f)
                cubicTo(w * 0.78f, h * 0.35f, w * 0.84f, h * 0.58f, w * 0.66f, h * 0.78f)
            },
        ),
        focusCenter = Offset(0.68f, 0.74f),
        focusRadius = 0.17f,
        badgeTag = "Open sweep",
    )

    "わ" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.36f, h * 0.16f)
                lineTo(w * 0.36f, h * 0.84f)
            },
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.20f, h * 0.36f)
                lineTo(w * 0.47f, h * 0.30f)
                lineTo(w * 0.20f, h * 0.62f)
                cubicTo(w * 0.42f, h * 0.38f, w * 0.68f, h * 0.30f, w * 0.79f, h * 0.46f)
                cubicTo(w * 0.86f, h * 0.58f, w * 0.78f, h * 0.76f, w * 0.60f, h * 0.82f)
            },
        ),
        focusCenter = Offset(0.70f, 0.74f),
        focusRadius = 0.18f,
        badgeTag = "Inward curl",
    )

    "れ" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.35f, h * 0.16f)
                lineTo(w * 0.35f, h * 0.84f)
            },
            StrokeSpec(isDiagnostic = true, showArrowHead = true) { w, h ->
                moveTo(w * 0.19f, h * 0.36f)
                lineTo(w * 0.46f, h * 0.30f)
                lineTo(w * 0.19f, h * 0.62f)
                cubicTo(w * 0.40f, h * 0.40f, w * 0.62f, h * 0.32f, w * 0.66f, h * 0.46f)
                cubicTo(w * 0.68f, h * 0.58f, w * 0.61f, h * 0.76f, w * 0.72f, h * 0.79f)
                quadraticTo(w * 0.81f, h * 0.80f, w * 0.87f, h * 0.66f)
            },
        ),
        focusCenter = Offset(0.79f, 0.73f),
        focusRadius = 0.17f,
        badgeTag = "Outward kick",
    )

    "ね" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.34f, h * 0.16f)
                lineTo(w * 0.34f, h * 0.84f)
            },
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.18f, h * 0.36f)
                lineTo(w * 0.45f, h * 0.30f)
                lineTo(w * 0.18f, h * 0.62f)
                cubicTo(w * 0.42f, h * 0.38f, w * 0.66f, h * 0.31f, w * 0.72f, h * 0.50f)
                cubicTo(w * 0.76f, h * 0.64f, w * 0.74f, h * 0.82f, w * 0.61f, h * 0.79f)
                cubicTo(w * 0.54f, h * 0.76f, w * 0.58f, h * 0.66f, w * 0.68f, h * 0.68f)
                quadraticTo(w * 0.78f, h * 0.70f, w * 0.84f, h * 0.79f)
            },
        ),
        focusCenter = Offset(0.70f, 0.74f),
        focusRadius = 0.18f,
        badgeTag = "Tail loop",
    )

    "る" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.30f, h * 0.21f)
                lineTo(w * 0.68f, h * 0.19f)
                lineTo(w * 0.32f, h * 0.48f)
                cubicTo(w * 0.54f, h * 0.38f, w * 0.80f, h * 0.48f, w * 0.76f, h * 0.68f)
                cubicTo(w * 0.73f, h * 0.82f, w * 0.54f, h * 0.85f, w * 0.43f, h * 0.79f)
                cubicTo(w * 0.36f, h * 0.74f, w * 0.41f, h * 0.64f, w * 0.51f, h * 0.67f)
                cubicTo(w * 0.59f, h * 0.70f, w * 0.62f, h * 0.78f, w * 0.56f, h * 0.82f)
            },
        ),
        focusCenter = Offset(0.50f, 0.74f),
        focusRadius = 0.17f,
        badgeTag = "Ruby loop",
    )

    "ろ" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.30f, h * 0.21f)
                lineTo(w * 0.68f, h * 0.19f)
                lineTo(w * 0.32f, h * 0.48f)
                cubicTo(w * 0.54f, h * 0.38f, w * 0.80f, h * 0.48f, w * 0.75f, h * 0.68f)
                cubicTo(w * 0.70f, h * 0.80f, w * 0.52f, h * 0.84f, w * 0.36f, h * 0.83f)
            },
        ),
        focusCenter = Offset(0.46f, 0.80f),
        focusRadius = 0.17f,
        badgeTag = "Open tail",
    )

    "シ" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.25f, h * 0.24f)
                lineTo(w * 0.42f, h * 0.31f)
            },
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.19f, h * 0.47f)
                lineTo(w * 0.36f, h * 0.54f)
            },
            StrokeSpec(isDiagnostic = true, showArrowHead = true) { w, h ->
                moveTo(w * 0.29f, h * 0.80f)
                cubicTo(w * 0.52f, h * 0.73f, w * 0.72f, h * 0.54f, w * 0.83f, h * 0.31f)
            },
        ),
        focusCenter = Offset(0.30f, 0.40f),
        focusRadius = 0.21f,
        badgeTag = "Sweep UP",
    )

    "ツ" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.24f, h * 0.24f)
                lineTo(w * 0.32f, h * 0.43f)
            },
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.46f, h * 0.20f)
                lineTo(w * 0.53f, h * 0.39f)
            },
            StrokeSpec(isDiagnostic = true, showArrowHead = true) { w, h ->
                moveTo(w * 0.79f, h * 0.25f)
                cubicTo(w * 0.71f, h * 0.52f, w * 0.54f, h * 0.72f, w * 0.31f, h * 0.82f)
            },
        ),
        focusCenter = Offset(0.38f, 0.31f),
        focusRadius = 0.21f,
        badgeTag = "Sweep DOWN",
    )

    "ソ" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.28f, h * 0.23f)
                lineTo(w * 0.39f, h * 0.44f)
            },
            StrokeSpec(isDiagnostic = true, showArrowHead = true) { w, h ->
                moveTo(w * 0.76f, h * 0.24f)
                cubicTo(w * 0.67f, h * 0.52f, w * 0.51f, h * 0.72f, w * 0.30f, h * 0.82f)
            },
        ),
        focusCenter = Offset(0.34f, 0.34f),
        focusRadius = 0.19f,
        badgeTag = "Top-down",
    )

    "ン" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.23f, h * 0.30f)
                lineTo(w * 0.42f, h * 0.39f)
            },
            StrokeSpec(isDiagnostic = true, showArrowHead = true) { w, h ->
                moveTo(w * 0.28f, h * 0.78f)
                cubicTo(w * 0.52f, h * 0.71f, w * 0.71f, h * 0.54f, w * 0.82f, h * 0.34f)
            },
        ),
        focusCenter = Offset(0.33f, 0.35f),
        focusRadius = 0.19f,
        badgeTag = "Bottom-up",
    )

    "は" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.27f, h * 0.20f)
                quadraticTo(w * 0.21f, h * 0.52f, w * 0.27f, h * 0.80f)
            },
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.45f, h * 0.37f)
                lineTo(w * 0.80f, h * 0.33f)
            },
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.66f, h * 0.19f)
                lineTo(w * 0.66f, h * 0.72f)
                cubicTo(w * 0.66f, h * 0.83f, w * 0.46f, h * 0.83f, w * 0.47f, h * 0.72f)
                cubicTo(w * 0.48f, h * 0.64f, w * 0.66f, h * 0.66f, w * 0.80f, h * 0.77f)
            },
        ),
        focusCenter = Offset(0.64f, 0.34f),
        focusRadius = 0.18f,
        badgeTag = "1 bar, pokes up",
    )

    "ほ" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.24f, h * 0.20f)
                quadraticTo(w * 0.19f, h * 0.52f, w * 0.25f, h * 0.80f)
            },
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.44f, h * 0.25f)
                lineTo(w * 0.81f, h * 0.23f)
            },
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.45f, h * 0.45f)
                lineTo(w * 0.79f, h * 0.43f)
            },
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.64f, h * 0.25f)
                lineTo(w * 0.64f, h * 0.72f)
                cubicTo(w * 0.64f, h * 0.83f, w * 0.45f, h * 0.83f, w * 0.46f, h * 0.72f)
                cubicTo(w * 0.47f, h * 0.64f, w * 0.65f, h * 0.66f, w * 0.80f, h * 0.77f)
            },
        ),
        focusCenter = Offset(0.63f, 0.34f),
        focusRadius = 0.20f,
        badgeTag = "2 bars, capped",
    )

    "ま" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.24f, h * 0.31f)
                lineTo(w * 0.77f, h * 0.27f)
            },
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.27f, h * 0.50f)
                lineTo(w * 0.74f, h * 0.47f)
            },
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.52f, h * 0.16f)
                lineTo(w * 0.52f, h * 0.73f)
                cubicTo(w * 0.52f, h * 0.84f, w * 0.31f, h * 0.83f, w * 0.33f, h * 0.71f)
                cubicTo(w * 0.35f, h * 0.62f, w * 0.56f, h * 0.65f, w * 0.74f, h * 0.78f)
            },
        ),
        focusCenter = Offset(0.52f, 0.26f),
        focusRadius = 0.19f,
        badgeTag = "Center mast",
    )

    "き" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.24f, h * 0.31f)
                lineTo(w * 0.75f, h * 0.24f)
            },
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.26f, h * 0.49f)
                lineTo(w * 0.76f, h * 0.42f)
            },
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.44f, h * 0.16f)
                lineTo(w * 0.62f, h * 0.61f)
            },
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.30f, h * 0.68f)
                quadraticTo(w * 0.44f, h * 0.84f, w * 0.68f, h * 0.78f)
            },
        ),
        focusCenter = Offset(0.51f, 0.37f),
        focusRadius = 0.20f,
        badgeTag = "2 crossbars",
    )

    "さ" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.24f, h * 0.36f)
                lineTo(w * 0.77f, h * 0.29f)
            },
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.45f, h * 0.17f)
                lineTo(w * 0.63f, h * 0.60f)
            },
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.30f, h * 0.69f)
                quadraticTo(w * 0.46f, h * 0.84f, w * 0.68f, h * 0.78f)
            },
        ),
        focusCenter = Offset(0.51f, 0.33f),
        focusRadius = 0.18f,
        badgeTag = "1 crossbar",
    )

    "ち" -> LookalikeBlueprint(
        strokes = listOf(
            StrokeSpec(isDiagnostic = false) { w, h ->
                moveTo(w * 0.24f, h * 0.31f)
                lineTo(w * 0.75f, h * 0.27f)
            },
            StrokeSpec(isDiagnostic = true) { w, h ->
                moveTo(w * 0.45f, h * 0.16f)
                lineTo(w * 0.37f, h * 0.54f)
                cubicTo(w * 0.54f, h * 0.43f, w * 0.80f, h * 0.48f, w * 0.76f, h * 0.68f)
                cubicTo(w * 0.72f, h * 0.82f, w * 0.52f, h * 0.85f, w * 0.38f, h * 0.82f)
            },
        ),
        focusCenter = Offset(0.65f, 0.64f),
        focusRadius = 0.19f,
        badgeTag = "5-curve belly",
    )

    else -> null
}

/**
 * Pedagogical animated Canvas visually comparing Japanese lookalike confusion pairs
 * (ぬ/め, わ/れ/ね, る/ろ, シ/ツ, ソ/ン, は/ほ/ま, き/さ/ち, plus clean directional-guide
 * fallback for any other kana/kanji pair). Uses PathMeasure stroke-by-stroke animation
 * with a subtle pulsing highlight ring on the exact anatomical difference.
 * Renders the completed anatomical highlight statically without looping under Reduce Motion.
 */
@Composable
fun LookalikeStrokeCanvas(
    leftGlyph: String,
    rightGlyph: String,
    accentLeft: Color = KanaThemeTokens.palette.brandFill,
    accentRight: Color = KanaThemeTokens.palette.ankiNewBlue,
    highlightCue: String = "",
    playAnimation: Boolean = true,
    modifier: Modifier = Modifier,
    height: Dp = KanaSpacing.lookalikeCanvasDefaultHeight,
    cornerRadius: Dp = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md),
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val animate = playAnimation && !reduceMotion

    val cycleProgress = if (animate) {
        val transition = rememberInfiniteTransition(label = "lookalikeStrokeLoop")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = KanaMotion.LOOKALIKE_CYCLE_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "strokeProgress",
        )
        value
    } else {
        1f
    }

    val pulsePhase = if (animate) {
        val transition = rememberInfiniteTransition(label = "lookalikePulse")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = KanaMotion.LOOKALIKE_PULSE_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "highlightPulse",
        )
        value
    } else {
        0.5f
    }

    val semanticSummary = buildString {
        append("Visual stroke comparison between $leftGlyph and $rightGlyph")
        if (highlightCue.isNotBlank()) {
            append(". ")
            append(highlightCue)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = semanticSummary },
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
        ) {
            LookalikeGlyphTile(
                glyph = leftGlyph,
                accent = accentLeft,
                cycleProgress = cycleProgress,
                pulsePhase = pulsePhase,
                animate = animate,
                isRightSide = false,
                height = height,
                cornerRadius = cornerRadius,
                modifier = Modifier.weight(1f),
            )
            LookalikeGlyphTile(
                glyph = rightGlyph,
                accent = accentRight,
                cycleProgress = cycleProgress,
                pulsePhase = pulsePhase,
                animate = animate,
                isRightSide = true,
                height = height,
                cornerRadius = cornerRadius,
                modifier = Modifier.weight(1f),
            )
        }

        if (highlightCue.isNotBlank()) {
            Text(
                text = highlightCue,
                color = palette.inkSecondary,
                style = KanaType.subhead,
            )
        }
    }
}

@Composable
private fun LookalikeGlyphTile(
    glyph: String,
    accent: Color,
    cycleProgress: Float,
    pulsePhase: Float,
    animate: Boolean,
    isRightSide: Boolean,
    height: Dp,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val handwriting = LocalHandwritingFont.current
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val blueprint = remember(glyph) { blueprintForGlyph(glyph) }
    val pathMeasure = remember { PathMeasure() }
    val reusablePath = remember { Path() }
    val segmentPath = remember { Path() }
    val tileShape = RoundedCornerShape(cornerRadius)
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }

    Column(
        modifier = modifier
            .clip(tileShape)
            .background(palette.canvasAlt)
            .padding(KanaSpacing.smPlus),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height - KanaSpacing.lookalikeGlyphHeaderInset),
            contentAlignment = Alignment.Center,
        ) {
            if (blueprint != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val side = minOf(size.width, size.height)
                    val ox = (size.width - side) * 0.5f
                    val oy = (size.height - side) * 0.5f

                    drawCalligraphyGuide(
                        ox = ox,
                        oy = oy,
                        side = side,
                        guideColor = palette.divider.copy(alpha = 0.60f),
                        dash = dashEffect,
                    )

                    val strokeCount = blueprint.strokes.size
                    val drawWindow = 0.68f // First 68% draws strokes; final 32% holds completed highlight
                    val drawRatio = if (!animate) 1f else (cycleProgress / drawWindow).coerceIn(0f, 1f)
                    val strokeW = (side * 0.072f).coerceIn(4.dp.toPx(), 8.5.dp.toPx())

                    // Subtle ghost reference silhouette so character reads instantaneously
                    blueprint.strokes.forEach { spec ->
                        reusablePath.reset()
                        spec.build(reusablePath, side, side)
                        reusablePath.translate(Offset(ox, oy))
                        drawPath(
                            path = reusablePath,
                            color = palette.inkMuted.copy(alpha = 0.16f),
                            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }

                    // Animated PathMeasure stroke-by-stroke drawing
                    blueprint.strokes.forEachIndexed { idx, spec ->
                        val startFrac = idx.toFloat() / strokeCount
                        val endFrac = (idx + 1f) / strokeCount
                        val localP = if (!animate) {
                            1f
                        } else {
                            ((drawRatio - startFrac) / (endFrac - startFrac)).coerceIn(0f, 1f)
                        }
                        if (localP > 0.005f) {
                            reusablePath.reset()
                            spec.build(reusablePath, side, side)
                            reusablePath.translate(Offset(ox, oy))
                            pathMeasure.setPath(reusablePath, false)
                            val totalLen = pathMeasure.length
                            if (totalLen > 0f) {
                                val dist = totalLen * localP
                                segmentPath.reset()
                                pathMeasure.getSegment(0f, dist, segmentPath, startWithMoveTo = true)
                                val inkColor = if (spec.isDiagnostic) accent else palette.inkPrimary
                                drawPath(
                                    path = segmentPath,
                                    color = inkColor,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                                if (spec.showArrowHead && localP > 0.72f) {
                                    val tip = pathMeasure.getPosition(dist)
                                    val tan = pathMeasure.getTangent(dist)
                                    drawArrowTip(
                                        tip = tip,
                                        tangent = tan,
                                        color = inkColor,
                                        headLength = strokeW * 1.9f,
                                        strokeWidth = strokeW * 0.78f,
                                    )
                                }
                                if (animate && localP < 0.99f) {
                                    val tip = pathMeasure.getPosition(dist)
                                    drawCircle(
                                        color = inkColor.copy(alpha = 0.30f),
                                        radius = strokeW * 0.95f,
                                        center = tip,
                                    )
                                }
                            }
                        }
                    }

                    // Anatomical difference focus ring (pulsing subtly when animating; static under Reduce Motion)
                    val ringReveal = if (!animate) 1f else ((cycleProgress - 0.56f) / 0.16f).coerceIn(0f, 1f)
                    if (ringReveal > 0.01f) {
                        val center = Offset(
                            ox + blueprint.focusCenter.x * side,
                            oy + blueprint.focusCenter.y * side,
                        )
                        val baseRadius = blueprint.focusRadius * side
                        val pulseScale = if (animate) 0.94f + 0.12f * pulsePhase else 1.0f
                        drawCircle(
                            color = accent.copy(alpha = (if (animate) 0.12f + 0.08f * pulsePhase else 0.14f) * ringReveal),
                            radius = baseRadius * pulseScale,
                            center = center,
                        )
                        drawCircle(
                            color = accent.copy(alpha = 0.85f * ringReveal),
                            radius = baseRadius * pulseScale,
                            center = center,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }
            } else {
                // Clean contrasting stroke-angle guide fallback for any other kana/kanji pair
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val side = minOf(size.width, size.height)
                    val ox = (size.width - side) * 0.5f
                    val oy = (size.height - side) * 0.5f
                    drawCalligraphyGuide(
                        ox = ox,
                        oy = oy,
                        side = side,
                        guideColor = palette.divider.copy(alpha = 0.55f),
                        dash = dashEffect,
                    )

                    val guideP = if (!animate) 1f else (cycleProgress / 0.72f).coerceIn(0f, 1f)
                    reusablePath.reset()
                    if (!isRightSide) {
                        reusablePath.moveTo(ox + side * 0.22f, oy + side * 0.76f)
                        reusablePath.quadraticTo(
                            ox + side * 0.52f,
                            oy + side * 0.62f,
                            ox + side * 0.78f,
                            oy + side * 0.26f,
                        )
                    } else {
                        reusablePath.moveTo(ox + side * 0.78f, oy + side * 0.24f)
                        reusablePath.quadraticTo(
                            ox + side * 0.58f,
                            oy + side * 0.58f,
                            ox + side * 0.24f,
                            oy + side * 0.78f,
                        )
                    }
                    pathMeasure.setPath(reusablePath, false)
                    val len = pathMeasure.length
                    if (len > 0f && guideP > 0.01f) {
                        segmentPath.reset()
                        pathMeasure.getSegment(0f, len * guideP, segmentPath, startWithMoveTo = true)
                        drawPath(
                            path = segmentPath,
                            color = accent.copy(alpha = 0.42f),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                        )
                        val tip = pathMeasure.getPosition(len * guideP)
                        val tan = pathMeasure.getTangent(len * guideP)
                        drawArrowTip(
                            tip = tip,
                            tangent = tan,
                            color = accent.copy(alpha = 0.65f),
                            headLength = 9.dp.toPx(),
                            strokeWidth = 2.4.dp.toPx(),
                        )
                    }

                    val ringCenter = if (!isRightSide) {
                        Offset(ox + side * 0.66f, oy + side * 0.66f)
                    } else {
                        Offset(ox + side * 0.36f, oy + side * 0.36f)
                    }
                    val pulseScale = if (animate) 0.94f + 0.10f * pulsePhase else 1.0f
                    drawCircle(
                        color = accent.copy(alpha = 0.14f),
                        radius = side * 0.17f * pulseScale,
                        center = ringCenter,
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.70f),
                        radius = side * 0.17f * pulseScale,
                        center = ringCenter,
                        style = Stroke(width = 1.8.dp.toPx()),
                    )
                }

                Text(
                    text = glyph,
                    color = palette.inkPrimary,
                    fontFamily = studyGlyphFontFamily(handwriting),
                    fontWeight = FontWeight.Medium,
                    fontSize = 54.sp,
                )
            }
        }

        // Crisp glyph + anatomical cue footer chip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
        ) {
            Text(
                text = glyph,
                color = accent,
                style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold),
            )
            Text(
                text = blueprint?.badgeTag ?: if (isRightSide) "Compare" else "Target",
                color = palette.inkSecondary,
                style = KanaType.caption1,
                maxLines = if (isAx) Int.MAX_VALUE else 1,
            )
        }
    }
}

private fun DrawScope.drawCalligraphyGuide(
    ox: Float,
    oy: Float,
    side: Float,
    guideColor: Color,
    dash: PathEffect,
) {
    val lineW = 0.8.dp.toPx()
    drawLine(
        color = guideColor,
        start = Offset(ox + side * 0.5f, oy + side * 0.08f),
        end = Offset(ox + side * 0.5f, oy + side * 0.92f),
        strokeWidth = lineW,
        pathEffect = dash,
    )
    drawLine(
        color = guideColor,
        start = Offset(ox + side * 0.08f, oy + side * 0.5f),
        end = Offset(ox + side * 0.92f, oy + side * 0.5f),
        strokeWidth = lineW,
        pathEffect = dash,
    )
}

private fun DrawScope.drawArrowTip(
    tip: Offset,
    tangent: Offset,
    color: Color,
    headLength: Float,
    strokeWidth: Float,
) {
    if (tangent == Offset.Zero || tip == Offset.Unspecified) return
    val angle = atan2(tangent.y.toDouble(), tangent.x.toDouble())
    val spread = PI * 0.78
    val leftWing = Offset(
        tip.x + (cos(angle + spread) * headLength).toFloat(),
        tip.y + (sin(angle + spread) * headLength).toFloat(),
    )
    val rightWing = Offset(
        tip.x + (cos(angle - spread) * headLength).toFloat(),
        tip.y + (sin(angle - spread) * headLength).toFloat(),
    )
    drawLine(color = color, start = leftWing, end = tip, strokeWidth = strokeWidth, cap = StrokeCap.Round)
    drawLine(color = color, start = rightWing, end = tip, strokeWidth = strokeWidth, cap = StrokeCap.Round)
}
