package app.kana.learn.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenMaruFamily
import kotlin.math.roundToInt

/**
 * Cat 21: Concentric Canvas mastery progress ring with rounded caps and tabular center readout.
 */
@Composable
fun MasteryRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp,
    strokeWidth: Dp = 7.dp,
    accentColor: Color? = null,
    secondaryProgress: Float? = null,
    centerLabel: String? = null,
    centerSubLabel: String? = null,
) {
    val palette = KanaThemeTokens.palette
    val accent = accentColor ?: palette.vermilion
    val clamped = progress.coerceIn(0f, 1f)

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx * 0.5f
            val outerSize = Size(this.size.width - strokePx, this.size.height - strokePx)

            drawArc(
                color = palette.wakeUnlit,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = outerSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            if (clamped > 0f) {
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = outerSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
            if (secondaryProgress != null) {
                val innerInset = strokePx * 1.85f
                val innerSize = Size(
                    (this.size.width - innerInset * 2f).coerceAtLeast(4f),
                    (this.size.height - innerInset * 2f).coerceAtLeast(4f),
                )
                val innerStroke = strokePx * 0.58f
                drawArc(
                    color = palette.wakeUnlit.copy(alpha = 0.65f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(innerInset, innerInset),
                    size = innerSize,
                    style = Stroke(width = innerStroke, cap = StrokeCap.Round),
                )
                val sec = secondaryProgress.coerceIn(0f, 1f)
                if (sec > 0f) {
                    drawArc(
                        color = palette.matcha,
                        startAngle = -90f,
                        sweepAngle = 360f * sec,
                        useCenter = false,
                        topLeft = Offset(innerInset, innerInset),
                        size = innerSize,
                        style = Stroke(width = innerStroke, cap = StrokeCap.Round),
                    )
                }
            }
        }

        if (centerLabel != null || centerSubLabel != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (centerLabel != null) {
                    Text(
                        text = centerLabel,
                        color = palette.inkPrimary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
                if (centerSubLabel != null) {
                    Text(
                        text = centerSubLabel,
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

/**
 * Cat 21: Seven-day ceramic habit pebbles showing honest daily study rhythm.
 */
@Composable
fun WeeklyHabitPebbles(
    days: List<Pair<String, Int>>,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
) {
    val palette = KanaThemeTokens.palette
    val accent = accentColor ?: palette.matcha
    val displayDays = if (days.isNotEmpty()) days.takeLast(7) else listOf(
        "M" to 0, "T" to 0, "W" to 0, "T" to 0, "F" to 0, "S" to 0, "S" to 0,
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        displayDays.forEach { (dayLabel, count) ->
            val fillColor = when {
                count >= 10 -> accent
                count > 0 -> accent.copy(alpha = if (palette.isDark) 0.32f else 0.44f)
                else -> palette.canvasAlt
            }
            val borderMod = if (count in 1..9) {
                Modifier.border(1.25.dp, accent, CircleShape)
            } else {
                Modifier
            }
            val countColor = when {
                count >= 10 && palette.isDark -> Color(0xFF06210E)
                count >= 10 -> Color.White
                else -> palette.inkPrimary
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(fillColor)
                        .then(borderMod),
                    contentAlignment = Alignment.Center,
                ) {
                    if (count > 0) {
                        Text(
                            text = count.coerceAtMost(99).toString(),
                            color = countColor,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }
                Text(
                    text = dayLabel.take(2),
                    color = palette.inkMuted,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

/**
 * Cat 21: 14-day FSRS-5 stacked pill bar forecast chart.
 */
@Composable
fun FsrsForecastChart(
    counts: List<Int>,
    modifier: Modifier = Modifier,
    height: Dp = 120.dp,
    accentColor: Color? = null,
) {
    val palette = KanaThemeTokens.palette
    val accent = accentColor ?: palette.indigo
    val bars = remember(counts) {
        if (counts.size >= 14) counts.take(14) else counts + List(14 - counts.size) { 0 }
    }
    val maxVal = (bars.maxOrNull() ?: 0).coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
        ) {
            val count = bars.size
            val gap = 6.dp.toPx()
            val colW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4.dp.toPx())
            val maxSegs = 6
            val segGap = 3.dp.toPx()
            val segH = ((size.height - segGap * (maxSegs - 1)) / maxSegs).coerceAtLeast(4.dp.toPx())
            val pillRadius = CornerRadius(colW * 0.45f)

            for (i in 0 until count) {
                val v = bars[i].coerceAtLeast(0)
                val x = i * (colW + gap)
                val activeSegs = if (v == 0) 0 else ((v.toFloat() / maxVal) * maxSegs).roundToInt().coerceIn(1, maxSegs)
                for (s in 0 until maxSegs) {
                    val y = size.height - (s + 1) * segH - s * segGap
                    val lit = s < activeSegs
                    val segColor = when {
                        !lit -> palette.wakeUnlit.copy(alpha = 0.55f)
                        i == 0 -> palette.vermilion
                        else -> lerp(accent.copy(alpha = 0.65f), accent, s.toFloat() / maxSegs)
                    }
                    drawRoundRect(
                        color = segColor,
                        topLeft = Offset(x, y),
                        size = Size(colW, segH),
                        cornerRadius = pillRadius,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Today", color = palette.inkMuted, fontFamily = ZenMaruFamily, fontSize = 11.sp)
            Text("+7d", color = palette.inkMuted, fontFamily = ZenMaruFamily, fontSize = 11.sp)
            Text("+14d", color = palette.inkMuted, fontFamily = ZenMaruFamily, fontSize = 11.sp)
        }
    }
}
