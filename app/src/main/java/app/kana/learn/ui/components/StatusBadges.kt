package app.kana.learn.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.ZenMaruFamily

/**
 * Cat 8: Warm Japanese chochin lantern badge displaying the user's honest day streak.
 */
@Composable
fun StreakLanternBadge(
    streakDays: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val palette = KanaThemeTokens.palette
    val lit = streakDays > 0
    val bgColor = if (lit) palette.amberSoft else palette.canvasAlt
    val borderColor = if (lit) palette.amber.copy(alpha = 0.42f) else palette.divider
    val textColor = if (lit) palette.inkPrimary else palette.inkMuted

    val clickMod = if (onClick != null) {
        Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick)
    } else {
        Modifier.defaultMinSize(minHeight = 36.dp)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(999.dp))
            .then(clickMod)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val w = size.width
            val h = size.height
            val capColor = if (lit) palette.inkPrimary else palette.inkMuted
            drawLine(capColor, Offset(w * 0.5f, h * 0.04f), Offset(w * 0.5f, h * 0.18f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            drawRoundRect(
                color = capColor,
                topLeft = Offset(w * 0.30f, h * 0.16f),
                size = Size(w * 0.40f, h * 0.10f),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
            val bodyBrush = if (lit) {
                Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD670), palette.amber, palette.vermilion),
                    center = Offset(w * 0.5f, h * 0.52f),
                    radius = w * 0.48f,
                )
            } else {
                Brush.verticalGradient(listOf(palette.wakeUnlit, palette.divider))
            }
            drawRoundRect(
                brush = bodyBrush,
                topLeft = Offset(w * 0.16f, h * 0.25f),
                size = Size(w * 0.68f, h * 0.56f),
                cornerRadius = CornerRadius(w * 0.30f),
            )
            val ribColor = if (lit) Color.White.copy(alpha = 0.34f) else palette.inkMuted.copy(alpha = 0.22f)
            drawLine(ribColor, Offset(w * 0.20f, h * 0.44f), Offset(w * 0.80f, h * 0.44f), strokeWidth = 1.dp.toPx())
            drawLine(ribColor, Offset(w * 0.20f, h * 0.62f), Offset(w * 0.80f, h * 0.62f), strokeWidth = 1.dp.toPx())
            drawRoundRect(
                color = capColor,
                topLeft = Offset(w * 0.32f, h * 0.80f),
                size = Size(w * 0.36f, h * 0.10f),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
        }
        Text(
            text = streakDays.toString(),
            color = textColor,
            fontFamily = ZenMaruFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}

/**
 * Cat 8: Luminous due-card indicator gem with gentle pulse when cards await review.
 */
@Composable
fun DuePulseGem(
    count: Int,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val active = count > 0

    val pulseAlpha = if (active && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "dueGemPulse")
        val value by transition.animateFloat(
            initialValue = 0.22f,
            targetValue = 0.58f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dueGemAlpha",
        )
        value
    } else {
        0.24f
    }

    val gemColor = if (active) palette.vermilion else palette.matcha

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) palette.vermilionSoft else palette.matchaSoft)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Canvas(modifier = Modifier.size(12.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(color = gemColor.copy(alpha = pulseAlpha), radius = size.minDimension * 0.50f, center = c)
            drawCircle(color = gemColor, radius = size.minDimension * 0.28f, center = c)
        }
        Text(
            text = label ?: if (active) "$count due" else "All caught up",
            color = if (active) palette.vermilion else palette.matcha,
            fontFamily = ZenMaruFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}

/**
 * Cat 8: Sculpted miniature Torii gate status badge for progression gates.
 */
@Composable
fun ToriiGateBadge(
    unlocked: Boolean,
    modifier: Modifier = Modifier,
    label: String = "",
) {
    val palette = KanaThemeTokens.palette
    val gateColor = if (unlocked) palette.vermilion else palette.inkMuted
    val bgColor = if (unlocked) palette.vermilionSoft else palette.canvasAlt

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .border(1.dp, gateColor.copy(alpha = 0.34f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val w = size.width
            val h = size.height
            val stroke = 2.dp.toPx()
            val topArch = Path().apply {
                moveTo(w * 0.08f, h * 0.22f)
                quadraticTo(w * 0.5f, h * 0.34f, w * 0.92f, h * 0.22f)
            }
            drawPath(topArch, color = gateColor, style = Stroke(width = stroke, cap = StrokeCap.Round))
            drawLine(gateColor, Offset(w * 0.18f, h * 0.44f), Offset(w * 0.82f, h * 0.44f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
            drawLine(gateColor, Offset(w * 0.30f, h * 0.30f), Offset(w * 0.25f, h * 0.88f), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
            drawLine(gateColor, Offset(w * 0.70f, h * 0.30f), Offset(w * 0.75f, h * 0.88f), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
            drawLine(gateColor, Offset(w * 0.50f, h * 0.28f), Offset(w * 0.50f, h * 0.44f), strokeWidth = stroke * 0.8f)
        }
        if (label.isNotEmpty()) {
            Text(
                text = label,
                color = gateColor,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            )
        }
    }
}
