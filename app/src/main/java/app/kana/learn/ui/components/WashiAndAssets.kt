package app.kana.learn.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.ZenMaruFamily
import kotlin.math.cos
import kotlin.math.sin

enum class WashiPattern {
    SEIGAIHA,
    ASANOHA,
}

/**
 * Cat 20: Procedural warm Japanese washi paper grain layered with an ultra-subtle 2%
 * geometric Seigaiha or Asanoha Canvas pattern behind Liquid Glass chrome.
 */
@Composable
fun WashiBackground(
    modifier: Modifier = Modifier,
    pattern: WashiPattern = WashiPattern.SEIGAIHA,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current

    val grainSeeds = remember {
        FloatArray(180) { i ->
            val v = ((i * 73856093) xor (i * 19349663)) and 0xFFFF
            v / 65535f
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (!palette.isDark) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.canvas,
                            palette.canvasAlt.copy(alpha = 0.45f),
                            palette.canvas,
                        ),
                    ),
                )
            }

            val patternAlpha = if (palette.isDark) 0.028f else 0.024f
            val strokeColor = palette.inkPrimary.copy(alpha = patternAlpha)
            val lineW = 1.dp.toPx()

            if (!reduceMotion) {
                when (pattern) {
                    WashiPattern.SEIGAIHA -> {
                        val cellW = 56.dp.toPx()
                        val cellH = 28.dp.toPx()
                        val radii = floatArrayOf(24.dp.toPx(), 17.dp.toPx(), 10.dp.toPx())
                        val cols = (size.width / cellW).toInt() + 2
                        val rows = (size.height / cellH).toInt() + 2
                        for (row in -1..rows) {
                            val xOffset = if (row % 2 == 0) 0f else cellW * 0.5f
                            val cy = row * cellH
                            for (col in -1..cols) {
                                val cx = col * cellW + xOffset
                                for (r in radii) {
                                    drawCircle(
                                        color = strokeColor,
                                        radius = r,
                                        center = Offset(cx, cy),
                                        style = Stroke(width = lineW),
                                    )
                                }
                            }
                        }
                    }

                    WashiPattern.ASANOHA -> {
                        val step = 52.dp.toPx()
                        val cols = (size.width / step).toInt() + 2
                        val rows = (size.height / step).toInt() + 2
                        val r = step * 0.5f
                        for (row in 0..rows) {
                            for (col in 0..cols) {
                                val cx = col * step + if (row % 2 == 1) step * 0.5f else 0f
                                val cy = row * step * 0.866f
                                for (k in 0 until 6) {
                                    val ang = (k * 60.0) * Math.PI / 180.0
                                    val end = Offset(
                                        cx + (cos(ang) * r).toFloat(),
                                        cy + (sin(ang) * r).toFloat(),
                                    )
                                    drawLine(strokeColor, Offset(cx, cy), end, strokeWidth = lineW)
                                }
                            }
                        }
                    }
                }
            }

            val speckColor = palette.inkPrimary.copy(alpha = if (palette.isDark) 0.025f else 0.022f)
            var idx = 0
            while (idx + 2 < grainSeeds.size) {
                val gx = grainSeeds[idx] * size.width
                val gy = grainSeeds[idx + 1] * size.height
                val gr = (0.7f + grainSeeds[idx + 2] * 1.1f).dp.toPx()
                drawCircle(color = speckColor, radius = gr, center = Offset(gx, gy))
                idx += 3
            }
        }

        content()
    }
}

/**
 * Cat 23: Resolves drawable assets via KanaAssets.resolveDrawable and renders a warm
 * Japanese stationery framed placeholder whenever a drawable is still generating or absent.
 */
@Composable
fun KanaAssetImage(
    drawableName: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    cornerRadius: Dp = 16.dp,
    lockedSilhouette: Boolean = false,
    fallbackLabel: String = "",
    alignment: Alignment = Alignment.Center,
) {
    val context = LocalContext.current
    val palette = KanaThemeTokens.palette
    val resId = remember(drawableName) {
        KanaAssets.resolveDrawable(context, drawableName)
    }
    val shape = RoundedCornerShape(cornerRadius)

    if (resId != 0) {
        val colorFilter = remember(lockedSilhouette, palette.isDark) {
            if (!lockedSilhouette) {
                null
            } else if (palette.isDark) {
                // Luminance-lifted grayscale pewter so locked dark craft keepsakes stay >= 3:1 legible on #2C2C2E
                val scale = 1.22f
                val lift = 84f
                val rW = 0.2126f * scale
                val gW = 0.7152f * scale
                val bW = 0.0722f * scale
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            rW, gW, bW, 0f, lift,
                            rW, gW, bW, 0f, lift,
                            rW, gW, bW, 0f, lift,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    ),
                )
            } else {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            }
        }
        val effectiveAlpha = when {
            !lockedSilhouette -> 1f
            palette.isDark -> 0.60f
            else -> 0.36f
        }
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            colorFilter = colorFilter,
            alpha = effectiveAlpha,
            modifier = modifier.clip(shape),
        )
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(palette.canvasAlt)
                .border(1.dp, palette.studyPlateBorder, shape),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(10.dp),
            ) {
                Icon(
                    imageVector = KanaIcons.Spark,
                    contentDescription = contentDescription,
                    tint = palette.inkMuted.copy(alpha = 0.55f),
                    modifier = Modifier.size(22.dp),
                )
                if (fallbackLabel.isNotEmpty()) {
                    Text(
                        text = fallbackLabel,
                        color = palette.inkMuted,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}
