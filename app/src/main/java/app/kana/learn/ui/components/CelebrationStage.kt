package app.kana.learn.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.art.AnimalMood
import app.kana.learn.ui.art.MarkerAnimal
import app.kana.learn.ui.art.MarkerAnimalCanvas
import app.kana.learn.ui.art.MarkerPalette
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.ZenMaruFamily
import kotlin.math.cos
import kotlin.math.sin

private data class MarkerConfettiPiece(
    val xFrac: Float,
    val vx: Float,
    val vy: Float,
    val sizeDp: Float,
    val spinDeg: Float,
    val colorIndex: Int,
    val shapeKind: Int, // 0 = flat tag, 1 = triangle pennant, 2 = 4-point ink sparkle
)

/**
 * Joyful 120fps vector CelebrationStage featuring hopping hand-drawn Shiba + fanning
 * nine-tailed Kurama, crisp flat-marker confetti, and a spring-overshoot vermilion HankoStamp slam.
 * Zero ExoPlayer video loading; keeps legacy parameter signature backward-compatible.
 */
@Composable
fun CelebrationStage(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") videoAssetPath: String = KanaAssets.VIDEO_CELEBRATE_KOKO,
    posterDrawableName: String = KanaAssets.CELEBRATE_POSTER_KOKO,
    stampText: String = "済",
    title: String = "",
    subtitle: String = "",
    height: Dp = 228.dp,
    showConfetti: Boolean = true,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val shape = RoundedCornerShape(24.dp)
    val isRetryMood = !showConfetti || posterDrawableName == KanaAssets.SPOT_LOOKALIKE
    val stageBg = if (palette.isDark) Color(0xFF1C1C1E) else MarkerPalette.WashiCard

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.studyPlate),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((height - 54.dp).coerceAtLeast(136.dp))
                .background(stageBg),
        ) {
            // Crisp flat hand-drawn ground arc + festive riso dots behind the cast
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val lineColor = if (palette.isDark) Color(0xFF3A3A40) else MarkerPalette.InkBlack.copy(alpha = 0.22f)
                val arc = Path().apply {
                    moveTo(w * 0.08f, h * 0.84f)
                    quadraticTo(w * 0.50f, h * 0.78f, w * 0.92f, h * 0.84f)
                }
                drawPath(arc, color = lineColor, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))

                if (!isRetryMood) {
                    // Hand-drawn festival pennant string along top margin
                    val stringPath = Path().apply {
                        moveTo(w * 0.04f, h * 0.10f)
                        quadraticTo(w * 0.50f, h * 0.22f, w * 0.96f, h * 0.10f)
                    }
                    drawPath(stringPath, color = lineColor, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
                    val flagColors = listOf(
                        MarkerPalette.KuramaVermilion,
                        MarkerPalette.Gold,
                        MarkerPalette.LeafMatcha,
                        MarkerPalette.Indigo,
                        MarkerPalette.KuramaVermilion,
                    )
                    flagColors.forEachIndexed { idx, col ->
                        val t = 0.15f + idx * 0.175f
                        val fx = w * t
                        val fy = h * (0.10f + 0.09f * (1f - (2f * t - 1f) * (2f * t - 1f)))
                        val flag = Path().apply {
                            moveTo(fx - 7.dp.toPx(), fy)
                            lineTo(fx + 7.dp.toPx(), fy)
                            lineTo(fx, fy + 11.dp.toPx())
                            close()
                        }
                        drawPath(flag, color = col)
                        drawPath(
                            flag,
                            color = MarkerPalette.InkBlack,
                            style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round),
                        )
                    }
                }
            }

            // Living 120fps Shiba + Kurama cheering duo (or encouraging Shiba + Tanuki on retry)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom,
            ) {
                MarkerAnimalCanvas(
                    animal = MarkerAnimal.SHIBA,
                    mood = if (isRetryMood) AnimalMood.THINKING else AnimalMood.CHEERING,
                    contentDescription = "Shiba celebrating",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(0.92f),
                )
                MarkerAnimalCanvas(
                    animal = if (isRetryMood) MarkerAnimal.TANUKI else MarkerAnimal.KURAMA,
                    mood = if (isRetryMood) AnimalMood.IDLE else AnimalMood.CHEERING,
                    contentDescription = if (isRetryMood) "Tanuki encouraging" else "Kurama nine-tailed fox celebrating",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(0.96f),
                )
            }

            // Crisp flat-marker confetti burst (zero gradients)
            if (showConfetti && !reduceMotion) {
                MarkerConfettiLayer(modifier = Modifier.fillMaxSize())
            }

            // If no lower title band is shown, slam the vermilion HankoStamp in the top-right corner
            if (title.isEmpty() && subtitle.isEmpty()) {
                HankoStamp(
                    text = stampText,
                    size = 46.dp,
                    animateIn = true,
                    rotationDeg = -10f,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                )
            }
        }

        // Dedicated lower stamp band so title, subtitle, and spring-overshoot vermilion Hanko seal stay crystal-clear
        if (title.isNotEmpty() || subtitle.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (title.isNotEmpty()) {
                        Text(
                            text = title,
                            color = palette.inkPrimary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                        )
                    }
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            color = palette.inkSecondary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                        )
                    }
                }
                HankoStamp(
                    text = stampText,
                    size = 48.dp,
                    animateIn = true,
                    rotationDeg = -10f,
                )
            }
        }
    }
}

@Composable
private fun MarkerConfettiLayer(modifier: Modifier = Modifier) {
    val spotColors = remember {
        listOf(
            MarkerPalette.KuramaVermilion,
            MarkerPalette.Gold,
            MarkerPalette.LeafMatcha,
            MarkerPalette.Indigo,
            MarkerPalette.BandanaRed,
        )
    }
    val pieces = remember {
        List(28) { i ->
            val seed = ((i + 1) * 2654435761L) and 0xFFFFL
            val angle = -Math.PI * 0.16 - ((i % 14) / 13.0) * Math.PI * 0.68
            val speed = 0.28f + ((seed % 100) / 100f) * 0.56f
            MarkerConfettiPiece(
                xFrac = 0.12f + ((i * 37) % 76) / 100f,
                vx = (cos(angle) * speed * 0.48).toFloat(),
                vy = (sin(angle) * speed).toFloat(),
                sizeDp = 5.5f + (i % 4) * 2.0f,
                spinDeg = (if (i % 2 == 0) 1f else -1f) * (135f + (i % 5) * 42f),
                colorIndex = i % 5,
                shapeKind = i % 3,
            )
        }
    }

    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (elapsedSec < 3.4f) {
            val now = withFrameNanos { it }
            elapsedSec = ((now - startNanos) / 1_000_000_000f).coerceAtLeast(0f)
        }
    }

    if (elapsedSec >= 3.35f) return

    Canvas(modifier = modifier) {
        val t = elapsedSec
        val alphaFade = (1f - ((t - 2.15f) / 1.20f).coerceIn(0f, 1f))
        val gravity = 0.66f
        val outlineStroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val ink = MarkerPalette.InkBlack.copy(alpha = alphaFade * 0.85f)

        pieces.forEach { p ->
            val x = (p.xFrac + p.vx * t) * size.width
            val y = (0.36f + p.vy * t + 0.5f * gravity * t * t) * size.height
            if (y > -20f && y < size.height + 24f) {
                val fill = spotColors[p.colorIndex].copy(alpha = alphaFade)
                val sz = p.sizeDp.dp.toPx()
                rotate(degrees = p.spinDeg * t, pivot = Offset(x, y)) {
                    when (p.shapeKind) {
                        0 -> {
                            drawRoundRect(
                                color = fill,
                                topLeft = Offset(x - sz * 0.55f, y - sz * 0.34f),
                                size = Size(sz * 1.1f, sz * 0.68f),
                                cornerRadius = CornerRadius(1.5.dp.toPx()),
                            )
                            drawRoundRect(
                                color = ink,
                                topLeft = Offset(x - sz * 0.55f, y - sz * 0.34f),
                                size = Size(sz * 1.1f, sz * 0.68f),
                                cornerRadius = CornerRadius(1.5.dp.toPx()),
                                style = outlineStroke,
                            )
                        }

                        1 -> {
                            val tri = Path().apply {
                                moveTo(x, y - sz * 0.55f)
                                lineTo(x + sz * 0.55f, y + sz * 0.45f)
                                lineTo(x - sz * 0.55f, y + sz * 0.45f)
                                close()
                            }
                            drawPath(tri, color = fill)
                            drawPath(tri, color = ink, style = outlineStroke)
                        }

                        else -> {
                            drawLine(fill, Offset(x - sz * 0.65f, y), Offset(x + sz * 0.65f, y), strokeWidth = 2.0.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(fill, Offset(x, y - sz * 0.65f), Offset(x, y + sz * 0.65f), strokeWidth = 2.0.dp.toPx(), cap = StrokeCap.Round)
                        }
                    }
                }
            }
        }
    }
}
