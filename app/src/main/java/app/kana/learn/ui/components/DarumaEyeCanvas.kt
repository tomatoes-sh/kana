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
import app.kana.learn.ui.art.MarkerPalette
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion

/**
 * Hand-drawn flat thick-marker Takasaki Daruma painted on Compose Canvas:
 * - eyesPainted = 0: two blank ivory eyes awaiting a study vow
 * - eyesPainted = 1: left matte sumi-ink (#111111) brush eye painted
 * - eyesPainted = 2: both matte sumi-ink eyes painted + flat gold crane-brow flourish & crown rays
 * Zero gradients, zero glossy cartoon eyeball highlights; die-cut warm sticker outline pops on OLED dark & warm paper.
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
    val reduceMotion = rememberEffectiveReduceMotion()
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
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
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

            val vermilion = MarkerPalette.BandanaRed
            val ivoryFace = MarkerPalette.CreamBelly
            val stickerBg = MarkerPalette.StickerPaper
            val markerInk = MarkerPalette.InkBlack
            val matteSumi = Color(0xFF111111)
            val gold = MarkerPalette.Gold

            val outlineW = (w * 0.032f).coerceAtLeast(1.8.dp.toPx())
            val stickerW = (w * 0.095f).coerceAtLeast(4.5.dp.toPx())
            val roundStroke = Stroke(width = outlineW, cap = StrokeCap.Round, join = StrokeJoin.Round)

            // Flat gold crown rays when both sumi eyes are completed
            if (goldFlourish > 0.02f) {
                val rayStroke = (w * 0.032f).coerceAtLeast(1.8.dp.toPx())
                val rayLen = h * 0.075f * goldFlourish
                val rayCol = gold.copy(alpha = goldFlourish.coerceIn(0f, 1f))
                drawLine(rayCol, Offset(w * 0.50f, h * 0.10f), Offset(w * 0.50f, h * 0.10f - rayLen), strokeWidth = rayStroke, cap = StrokeCap.Round)
                drawLine(rayCol, Offset(w * 0.30f, h * 0.14f), Offset(w * 0.30f - rayLen * 0.65f, h * 0.14f - rayLen * 0.7f), strokeWidth = rayStroke, cap = StrokeCap.Round)
                drawLine(rayCol, Offset(w * 0.70f, h * 0.14f), Offset(w * 0.70f + rayLen * 0.65f, h * 0.14f - rayLen * 0.7f), strokeWidth = rayStroke, cap = StrokeCap.Round)
            }

            // Rounded Takasaki Daruma tumbler silhouette
            val bodyPath = Path().apply {
                moveTo(w * 0.50f, h * 0.14f)
                cubicTo(w * 0.76f, h * 0.14f, w * 0.88f, h * 0.36f, w * 0.87f, h * 0.61f)
                cubicTo(w * 0.86f, h * 0.81f, w * 0.73f, h * 0.90f, w * 0.50f, h * 0.90f)
                cubicTo(w * 0.27f, h * 0.90f, w * 0.14f, h * 0.81f, w * 0.13f, h * 0.61f)
                cubicTo(w * 0.12f, h * 0.36f, w * 0.24f, h * 0.14f, w * 0.50f, h * 0.14f)
                close()
            }

            // Warm off-white die-cut sticker border so Daruma pops on pure #000000 OLED Dark & #FAF9F6 Paper
            drawPath(bodyPath, color = stickerBg)
            drawPath(bodyPath, color = stickerBg, style = Stroke(width = stickerW, cap = StrokeCap.Round, join = StrokeJoin.Round))

            // Flat solid vermilion fill + thick black marker outline
            drawPath(bodyPath, color = vermilion)

            // Flat auspicious gold kimono belly sash & three pleats
            val goldStroke = (w * 0.032f).coerceAtLeast(1.6.dp.toPx())
            val sashPath = Path().apply {
                moveTo(w * 0.21f, h * 0.68f)
                quadraticTo(w * 0.50f, h * 0.76f, w * 0.79f, h * 0.68f)
            }
            drawPath(sashPath, color = gold, style = Stroke(width = goldStroke * 1.15f, cap = StrokeCap.Round))
            drawLine(gold, Offset(w * 0.34f, h * 0.74f), Offset(w * 0.31f, h * 0.85f), strokeWidth = goldStroke, cap = StrokeCap.Round)
            drawLine(gold, Offset(w * 0.50f, h * 0.76f), Offset(w * 0.50f, h * 0.86f), strokeWidth = goldStroke * 1.1f, cap = StrokeCap.Round)
            drawLine(gold, Offset(w * 0.66f, h * 0.74f), Offset(w * 0.69f, h * 0.85f), strokeWidth = goldStroke, cap = StrokeCap.Round)

            // Flat ivory face medallion inset inside hood
            val facePath = Path().apply {
                moveTo(w * 0.50f, h * 0.25f)
                cubicTo(w * 0.68f, h * 0.25f, w * 0.77f, h * 0.35f, w * 0.75f, h * 0.50f)
                cubicTo(w * 0.73f, h * 0.61f, w * 0.63f, h * 0.65f, w * 0.50f, h * 0.65f)
                cubicTo(w * 0.37f, h * 0.65f, w * 0.27f, h * 0.61f, w * 0.25f, h * 0.50f)
                cubicTo(w * 0.23f, h * 0.35f, w * 0.32f, h * 0.25f, w * 0.50f, h * 0.25f)
                close()
            }
            drawPath(facePath, color = ivoryFace)
            drawPath(facePath, color = markerInk, style = Stroke(width = outlineW * 0.78f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(bodyPath, color = markerInk, style = roundStroke)

            // Bold matte sumi Takasaki crane eyebrows
            val browW = (w * 0.048f).coerceAtLeast(2.2.dp.toPx())
            val leftBrow = Path().apply {
                moveTo(w * 0.29f, h * 0.36f)
                quadraticTo(w * 0.37f, h * 0.28f, w * 0.46f, h * 0.35f)
            }
            val rightBrow = Path().apply {
                moveTo(w * 0.71f, h * 0.36f)
                quadraticTo(w * 0.63f, h * 0.28f, w * 0.54f, h * 0.35f)
            }
            drawPath(leftBrow, color = matteSumi, style = Stroke(width = browW, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(rightBrow, color = matteSumi, style = Stroke(width = browW, cap = StrokeCap.Round, join = StrokeJoin.Round))

            // Flat gold celebratory crane-brow accent when 2/2 eyes painted
            if (goldFlourish > 0.02f) {
                val flourishW = (browW * 0.42f).coerceAtLeast(1.2.dp.toPx())
                val gCol = gold.copy(alpha = goldFlourish.coerceIn(0f, 1f))
                val lGold = Path().apply {
                    moveTo(w * 0.30f, h * 0.33f)
                    quadraticTo(w * 0.37f, h * 0.26f, w * 0.45f, h * 0.32f)
                }
                val rGold = Path().apply {
                    moveTo(w * 0.70f, h * 0.33f)
                    quadraticTo(w * 0.63f, h * 0.26f, w * 0.55f, h * 0.32f)
                }
                drawPath(lGold, color = gCol, style = Stroke(width = flourishW, cap = StrokeCap.Round))
                drawPath(rGold, color = gCol, style = Stroke(width = flourishW, cap = StrokeCap.Round))
            }

            // Matte sumi tortoise cheek mustache + resolute vermilion mouth
            val beardW = (w * 0.032f).coerceAtLeast(1.5.dp.toPx())
            val mustache = Path().apply {
                moveTo(w * 0.32f, h * 0.57f)
                quadraticTo(w * 0.40f, h * 0.52f, w * 0.50f, h * 0.55f)
                quadraticTo(w * 0.60f, h * 0.52f, w * 0.68f, h * 0.57f)
            }
            drawPath(mustache, color = matteSumi, style = Stroke(width = beardW, cap = StrokeCap.Round))
            val mouth = Path().apply {
                moveTo(w * 0.44f, h * 0.60f)
                quadraticTo(w * 0.50f, h * 0.58f, w * 0.56f, h * 0.60f)
            }
            drawPath(mouth, color = vermilion, style = Stroke(width = beardW * 0.85f, cap = StrokeCap.Round))

            // Two crisp eye sockets + bold matte #111111 sumi-ink brush circles (ZERO glossy white highlight!)
            val eyeRadius = w * 0.095f
            val eyeRimW = (w * 0.024f).coerceAtLeast(1.3.dp.toPx())

            drawMatteSumiDarumaEye(
                center = Offset(w * 0.385f, h * 0.445f),
                radius = eyeRadius,
                rimWidth = eyeRimW,
                ivory = ivoryFace,
                sumiInk = matteSumi,
                paintProgress = leftEyeFill,
            )
            drawMatteSumiDarumaEye(
                center = Offset(w * 0.615f, h * 0.445f),
                radius = eyeRadius,
                rimWidth = eyeRimW,
                ivory = ivoryFace,
                sumiInk = matteSumi,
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

private fun DrawScope.drawMatteSumiDarumaEye(
    center: Offset,
    radius: Float,
    rimWidth: Float,
    ivory: Color,
    sumiInk: Color,
    paintProgress: Float,
) {
    // Blank ivory socket + crisp sumi outline
    drawCircle(color = ivory, radius = radius, center = center)
    drawCircle(color = sumiInk, radius = radius, center = center, style = Stroke(width = rimWidth))

    if (paintProgress <= 0.01f) return

    val p = paintProgress.coerceIn(0f, 1f)
    // Calligraphic outer sumi brush ring sweep
    val sweep = (p / 0.70f).coerceIn(0f, 1f) * 360f
    val arcR = radius * 0.43f
    drawArc(
        color = sumiInk,
        startAngle = -130f,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(center.x - arcR, center.y - arcR),
        size = Size(arcR * 2f, arcR * 2f),
        style = Stroke(width = radius * 0.54f, cap = StrokeCap.Round),
    )

    // Matte hand-brushed organic sumi dab (slightly irregular brush edge, ZERO glossy white dot!)
    val dab = ((p - 0.25f) / 0.75f).coerceIn(0f, 1f)
    if (dab > 0.01f) {
        val r = radius * 0.74f * dab
        val brushPath = Path().apply {
            moveTo(center.x, center.y - r * 1.03f)
            cubicTo(center.x + r * 0.66f, center.y - r * 1.01f, center.x + r * 1.06f, center.y - r * 0.48f, center.x + r * 0.98f, center.y + r * 0.06f)
            cubicTo(center.x + r * 0.95f, center.y + r * 0.64f, center.x + r * 0.52f, center.y + r * 1.04f, center.x - r * 0.04f, center.y + r * 0.99f)
            cubicTo(center.x - r * 0.62f, center.y + r * 0.98f, center.x - r * 1.04f, center.y + r * 0.50f, center.x - r * 1.00f, center.y - r * 0.08f)
            cubicTo(center.x - r * 0.96f, center.y - r * 0.66f, center.x - r * 0.52f, center.y - r * 1.04f, center.x, center.y - r * 1.03f)
            close()
        }
        drawPath(path = brushPath, color = sumiInk)
    }
}
