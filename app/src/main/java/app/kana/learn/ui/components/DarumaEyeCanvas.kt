package app.kana.learn.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion

/**
 * Handcrafted Takasaki Daruma painted on Compose Canvas:
 * - eyesPainted = 0: two blank ivory eyes (awaiting a track vow)
 * - eyesPainted = 1: left sumi-ink eye painted with calligraphy brush stroke animation
 * - eyesPainted = 2: both sumi-ink eyes painted + luminous gold crane-brow flourish
 * Respects LocalReduceMotion by rendering completed eyes and gold flourish statically.
 */
@Composable
fun DarumaEyeCanvas(
    eyesPainted: Int,
    trackLabel: String = "",
    size: Dp = 84.dp,
    animateLatestEye: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val clampedEyes = eyesPainted.coerceIn(0, 2)

    val latestEyeProgress = remember(clampedEyes, animateLatestEye, reduceMotion) {
        Animatable(if (animateLatestEye && !reduceMotion && clampedEyes > 0) 0f else 1f)
    }
    val flourishProgress = remember(clampedEyes, animateLatestEye, reduceMotion) {
        Animatable(if (animateLatestEye && !reduceMotion && clampedEyes >= 2) 0f else 1f)
    }

    LaunchedEffect(clampedEyes, animateLatestEye, reduceMotion) {
        if (clampedEyes == 0) {
            latestEyeProgress.snapTo(0f)
            flourishProgress.snapTo(0f)
            return@LaunchedEffect
        }
        if (reduceMotion || !animateLatestEye) {
            latestEyeProgress.snapTo(1f)
            flourishProgress.snapTo(if (clampedEyes >= 2) 1f else 0f)
            return@LaunchedEffect
        }
        latestEyeProgress.snapTo(0f)
        latestEyeProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 540, easing = FastOutSlowInEasing),
        )
        if (clampedEyes >= 2) {
            flourishProgress.snapTo(0f)
            flourishProgress.animateTo(
                targetValue = 1f,
                animationSpec = KanaSprings.bouncy,
            )
        }
    }

    val leftEyeFill = when {
        clampedEyes >= 2 -> 1f
        clampedEyes == 1 -> latestEyeProgress.value.coerceIn(0f, 1f)
        else -> 0f
    }
    val rightEyeFill = if (clampedEyes >= 2) latestEyeProgress.value.coerceIn(0f, 1f) else 0f
    val goldFlourish = if (clampedEyes >= 2) flourishProgress.value.coerceIn(0f, 1f) else 0f

    val accessibilityText = buildString {
        if (trackLabel.isNotBlank()) {
            append(trackLabel)
            append(" Daruma, ")
        } else {
            append("Daruma, ")
        }
        when (clampedEyes) {
            0 -> append("0 of 2 eyes painted, track not started")
            1 -> append("1 of 2 eyes painted, track in progress")
            else -> append("2 of 2 eyes painted, track completed")
        }
    }

    Column(
        modifier = modifier.semantics { contentDescription = accessibilityText },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height

            val vermilionLight = if (palette.isDark) Color(0xFFFF695A) else Color(0xFFEA5140)
            val vermilionMid = if (palette.isDark) Color(0xFFE04233) else Color(0xFFD94334)
            val vermilionDeep = Color(0xFF8E1F15)
            val ivoryFace = Color(0xFFFFF8EC)
            val ivoryShade = Color(0xFFF3E6CE)
            val sumiInk = Color(0xFF17181E)
            val goldBright = Color(0xFFF7CE5B)
            val goldDeep = Color(0xFFC98D26)

            // Subtle grounding contact shadow under weighted tumbler base
            drawOval(
                color = if (palette.isDark) Color(0x55000000) else Color(0x2014161C),
                topLeft = Offset(w * 0.16f, h * 0.87f),
                size = Size(w * 0.68f, h * 0.11f),
            )

            // Celebratory gold halo rays behind crown when both eyes are painted
            if (goldFlourish > 0.02f) {
                val rayAlpha = (0.85f * goldFlourish).coerceIn(0f, 0.85f)
                val rayStroke = (w * 0.026f).coerceAtLeast(1.6.dp.toPx())
                val rayLen = h * 0.085f * goldFlourish
                drawLine(
                    color = goldBright.copy(alpha = rayAlpha),
                    start = Offset(w * 0.50f, h * 0.09f),
                    end = Offset(w * 0.50f, h * 0.09f - rayLen),
                    strokeWidth = rayStroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = goldBright.copy(alpha = rayAlpha * 0.88f),
                    start = Offset(w * 0.30f, h * 0.13f),
                    end = Offset(w * 0.30f - rayLen * 0.65f, h * 0.13f - rayLen * 0.72f),
                    strokeWidth = rayStroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = goldBright.copy(alpha = rayAlpha * 0.88f),
                    start = Offset(w * 0.70f, h * 0.13f),
                    end = Offset(w * 0.70f + rayLen * 0.65f, h * 0.13f - rayLen * 0.72f),
                    strokeWidth = rayStroke,
                    cap = StrokeCap.Round,
                )
            }

            // Sculpted Takasaki Daruma weighted tumbler silhouette
            val bodyPath = Path().apply {
                moveTo(w * 0.50f, h * 0.10f)
                cubicTo(w * 0.77f, h * 0.10f, w * 0.90f, h * 0.34f, w * 0.89f, h * 0.60f)
                cubicTo(w * 0.88f, h * 0.82f, w * 0.74f, h * 0.92f, w * 0.50f, h * 0.92f)
                cubicTo(w * 0.26f, h * 0.92f, w * 0.12f, h * 0.82f, w * 0.11f, h * 0.60f)
                cubicTo(w * 0.10f, h * 0.34f, w * 0.23f, h * 0.10f, w * 0.50f, h * 0.10f)
                close()
            }

            drawPath(
                path = bodyPath,
                brush = Brush.radialGradient(
                    colors = listOf(vermilionLight, vermilionMid, vermilionDeep),
                    center = Offset(w * 0.38f, h * 0.30f),
                    radius = w * 0.66f,
                ),
            )

            // Soft paper-mache lacquer specular highlight on upper-left shoulder
            drawOval(
                color = Color.White.copy(alpha = 0.18f),
                topLeft = Offset(w * 0.22f, h * 0.16f),
                size = Size(w * 0.18f, h * 0.10f),
            )

            // Auspicious gold kimono belly sash & vertical gold stripes
            val goldStroke = (w * 0.028f).coerceAtLeast(1.5.dp.toPx())
            val sashPath = Path().apply {
                moveTo(w * 0.22f, h * 0.68f)
                quadraticTo(w * 0.50f, h * 0.77f, w * 0.78f, h * 0.68f)
            }
            drawPath(
                path = sashPath,
                brush = Brush.horizontalGradient(listOf(goldDeep, goldBright, goldDeep)),
                style = Stroke(width = goldStroke * 1.1f, cap = StrokeCap.Round),
            )
            // Three gold robe pleats on weighted lower belly
            val pleatColor = goldBright.copy(alpha = 0.88f)
            drawLine(pleatColor, Offset(w * 0.34f, h * 0.74f), Offset(w * 0.31f, h * 0.86f), strokeWidth = goldStroke, cap = StrokeCap.Round)
            drawLine(pleatColor, Offset(w * 0.50f, h * 0.76f), Offset(w * 0.50f, h * 0.88f), strokeWidth = goldStroke * 1.15f, cap = StrokeCap.Round)
            drawLine(pleatColor, Offset(w * 0.66f, h * 0.74f), Offset(w * 0.69f, h * 0.86f), strokeWidth = goldStroke, cap = StrokeCap.Round)

            // Ivory face medallion inset inside lacquer hood
            val facePath = Path().apply {
                moveTo(w * 0.50f, h * 0.23f)
                cubicTo(w * 0.69f, h * 0.23f, w * 0.78f, h * 0.33f, w * 0.76f, h * 0.49f)
                cubicTo(w * 0.74f, h * 0.61f, w * 0.64f, h * 0.65f, w * 0.50f, h * 0.65f)
                cubicTo(w * 0.36f, h * 0.65f, w * 0.26f, h * 0.61f, w * 0.24f, h * 0.49f)
                cubicTo(w * 0.22f, h * 0.33f, w * 0.31f, h * 0.23f, w * 0.50f, h * 0.23f)
                close()
            }
            drawPath(
                path = facePath,
                brush = Brush.verticalGradient(listOf(ivoryFace, ivoryShade)),
            )
            drawPath(
                path = facePath,
                color = goldDeep.copy(alpha = 0.65f),
                style = Stroke(width = (w * 0.018f).coerceAtLeast(1.dp.toPx())),
            )

            // Takasaki Crane Eyebrows (bold sumi brush arcs)
            val browW = (w * 0.048f).coerceAtLeast(2.4.dp.toPx())
            val leftBrow = Path().apply {
                moveTo(w * 0.28f, h * 0.34f)
                quadraticTo(w * 0.37f, h * 0.26f, w * 0.46f, h * 0.33f)
            }
            val rightBrow = Path().apply {
                moveTo(w * 0.72f, h * 0.34f)
                quadraticTo(w * 0.63f, h * 0.26f, w * 0.54f, h * 0.33f)
            }
            drawPath(leftBrow, color = sumiInk, style = Stroke(width = browW, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(rightBrow, color = sumiInk, style = Stroke(width = browW, cap = StrokeCap.Round, join = StrokeJoin.Round))

            // Gold crane-brow celebratory flourish when track completed (eyesPainted == 2)
            if (goldFlourish > 0.02f) {
                val flourishW = (browW * 0.44f).coerceAtLeast(1.2.dp.toPx())
                val leftGoldBrow = Path().apply {
                    moveTo(w * 0.29f, h * 0.31f)
                    quadraticTo(w * 0.37f, h * 0.23f, w * 0.45f, h * 0.30f)
                }
                val rightGoldBrow = Path().apply {
                    moveTo(w * 0.71f, h * 0.31f)
                    quadraticTo(w * 0.63f, h * 0.23f, w * 0.55f, h * 0.30f)
                }
                val gColor = goldBright.copy(alpha = goldFlourish.coerceIn(0f, 1f))
                drawPath(leftGoldBrow, color = gColor, style = Stroke(width = flourishW, cap = StrokeCap.Round))
                drawPath(rightGoldBrow, color = gColor, style = Stroke(width = flourishW, cap = StrokeCap.Round))
            }

            // Sculpted Tortoise cheek beard + resolute mouth
            val beardW = (w * 0.032f).coerceAtLeast(1.6.dp.toPx())
            val mustache = Path().apply {
                moveTo(w * 0.31f, h * 0.56f)
                quadraticTo(w * 0.40f, h * 0.51f, w * 0.50f, h * 0.54f)
                quadraticTo(w * 0.60f, h * 0.51f, w * 0.69f, h * 0.56f)
            }
            drawPath(mustache, color = sumiInk, style = Stroke(width = beardW, cap = StrokeCap.Round))
            // Determined small curved mouth
            val mouth = Path().apply {
                moveTo(w * 0.44f, h * 0.60f)
                quadraticTo(w * 0.50f, h * 0.58f, w * 0.56f, h * 0.60f)
            }
            drawPath(mouth, color = vermilionMid, style = Stroke(width = beardW * 0.85f, cap = StrokeCap.Round))

            // Two circular eye sockets + animated sumi-ink brush strokes
            val eyeRadius = w * 0.095f
            val leftEyeCenter = Offset(w * 0.38f, h * 0.43f)
            val rightEyeCenter = Offset(w * 0.62f, h * 0.43f)
            val eyeRimW = (w * 0.022f).coerceAtLeast(1.3.dp.toPx())

            drawDarumaEyeSocket(
                center = leftEyeCenter,
                radius = eyeRadius,
                rimWidth = eyeRimW,
                ivory = ivoryFace,
                ink = sumiInk,
                paintProgress = leftEyeFill,
            )
            drawDarumaEyeSocket(
                center = rightEyeCenter,
                radius = eyeRadius,
                rimWidth = eyeRimW,
                ivory = ivoryFace,
                ink = sumiInk,
                paintProgress = rightEyeFill,
            )
        }

        if (trackLabel.isNotBlank()) {
            Text(
                text = trackLabel,
                color = palette.inkSecondary,
                style = KanaType.caption1.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
        }
    }
}

private fun DrawScope.drawDarumaEyeSocket(
    center: Offset,
    radius: Float,
    rimWidth: Float,
    ivory: Color,
    ink: Color,
    paintProgress: Float,
) {
    // Blank ivory sclera + crisp sumi socket rim
    drawCircle(color = ivory, radius = radius, center = center)
    drawCircle(color = ink, radius = radius, center = center, style = Stroke(width = rimWidth))

    if (paintProgress <= 0.01f) return

    val p = paintProgress.coerceIn(0f, 1f)
    // Sweeping calligraphic brush ring around pupil
    val ringSweep = (p / 0.72f).coerceIn(0f, 1f) * 360f
    val brushStroke = radius * 0.52f
    val arcR = radius * 0.40f
    drawArc(
        color = ink,
        startAngle = -125f,
        sweepAngle = ringSweep,
        useCenter = false,
        topLeft = Offset(center.x - arcR, center.y - arcR),
        size = Size(arcR * 2f, arcR * 2f),
        style = Stroke(width = brushStroke, cap = StrokeCap.Round),
    )

    // Sumi ink center dab bloom finishing the bold black eye
    val centerBloom = ((p - 0.30f) / 0.70f).coerceIn(0f, 1f)
    if (centerBloom > 0.01f) {
        drawCircle(
            color = ink,
            radius = radius * 0.70f * centerBloom,
            center = center,
        )
        // Tiny dry-brush glaze glint on painted sumi ink
        if (centerBloom > 0.75f) {
            drawCircle(
                color = Color.White.copy(alpha = 0.28f * centerBloom),
                radius = radius * 0.16f,
                center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
            )
        }
    }
}
