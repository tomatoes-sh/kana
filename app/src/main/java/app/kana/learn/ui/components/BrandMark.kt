package app.kana.learn.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.ZenMaruFamily
import kotlinx.coroutines.delay

/**
 * Cat 2: Bespoke rounded calligraphic wordmark paired with a carved vermilion square hanko seal.
 */
@Composable
fun KanaWordmark(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showSubtitle: Boolean = false,
) {
    val palette = KanaThemeTokens.palette
    val sealSize = if (compact) 26.dp else 34.dp
    val jpFontSize = if (compact) 20.sp else 26.sp
    val latinFontSize = if (compact) 14.sp else 17.sp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(sealSize)
                .clip(RoundedCornerShape(if (compact) 7.dp else 9.dp))
                .background(palette.vermilion)
                .border(
                    width = 1.5.dp,
                    color = Color.White.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(if (compact) 7.dp else 9.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = size.minDimension * 0.12f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.52f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            Text(
                text = "仮",
                color = Color(0xFFFFFBF6),
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Black,
                fontSize = if (compact) 14.sp else 18.sp,
                lineHeight = if (compact) 16.sp else 20.sp,
            )
        }

        Column(verticalArrangement = Arrangement.Center) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "かな",
                    color = palette.inkPrimary,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = jpFontSize,
                    letterSpacing = (-0.5).sp,
                )
                Box(
                    modifier = Modifier
                        .size(if (compact) 4.dp else 5.dp)
                        .clip(CircleShape)
                        .background(palette.vermilion),
                )
                Text(
                    text = "kana",
                    color = palette.inkSecondary,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = latinFontSize,
                    letterSpacing = 0.2.sp,
                )
            }
            if (showSubtitle && !compact) {
                Text(
                    text = "Japanese reading studio",
                    color = palette.inkMuted,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                )
            }
        }
    }
}

/**
 * Cat 3: Crisp 600ms ink-and-seal boot transition overlay.
 * Sweeps a calligraphic enso stroke, presses the vermilion hanko seal, and dissolves cleanly.
 */
@Composable
fun KanaSplashReveal(
    visible: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current

    if (!visible) return

    val sweepProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val sealScale = remember { Animatable(if (reduceMotion) 1f else 1.42f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(visible, reduceMotion) {
        if (reduceMotion) {
            delay(140)
            onFinished()
            return@LaunchedEffect
        }
        sweepProgress.animateTo(1f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
        sealScale.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = 520f))
        delay(120)
        overlayAlpha.animateTo(0f, tween(durationMillis = 180))
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(overlayAlpha.value)
            .background(palette.canvas),
        contentAlignment = Alignment.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(144.dp)) {
                val strokeW = 7.dp.toPx()
                val pad = strokeW
                drawArc(
                    color = palette.inkPrimary.copy(alpha = 0.14f),
                    startAngle = -110f,
                    sweepAngle = 310f * sweepProgress.value,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = Size(size.width - pad * 2f, size.height - pad * 2f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
            }
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = sealScale.value
                    scaleY = sealScale.value
                },
            ) {
                KanaWordmark(compact = false, showSubtitle = false)
            }
        }
    }
}

/**
 * Cat 8: Authentic Japanese vermilion Hanko seal ("済" or "合格") with tactile spring-overshoot slam.
 */
@Composable
fun HankoStamp(
    text: String = "済",
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
    animateIn: Boolean = true,
    tint: Color? = null,
    rotationDeg: Float = -8f,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val stampColor = tint ?: palette.vermilion

    val scaleAnim = remember(animateIn, reduceMotion) {
        Animatable(if (animateIn && !reduceMotion) 1.55f else 1f)
    }
    val alphaAnim = remember(animateIn, reduceMotion) {
        Animatable(if (animateIn && !reduceMotion) 0f else 1f)
    }

    LaunchedEffect(animateIn, reduceMotion) {
        if (animateIn && !reduceMotion) {
            alphaAnim.animateTo(1f, tween(durationMillis = 90))
            scaleAnim.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 460f))
        } else {
            alphaAnim.snapTo(1f)
            scaleAnim.snapTo(1f)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
                alpha = alphaAnim.value
            }
            .rotate(rotationDeg),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val outerStroke = (w * 0.065f).coerceAtLeast(2f)
            val corner = CornerRadius(w * 0.16f)
            drawRoundRect(color = stampColor.copy(alpha = 0.10f), cornerRadius = corner)
            drawRoundRect(
                color = stampColor,
                topLeft = Offset(outerStroke / 2f, outerStroke / 2f),
                size = Size(w - outerStroke, h - outerStroke),
                cornerRadius = corner,
                style = Stroke(width = outerStroke, join = StrokeJoin.Round),
            )
            val innerInset = outerStroke * 2.1f
            drawRoundRect(
                color = stampColor.copy(alpha = 0.55f),
                topLeft = Offset(innerInset, innerInset),
                size = Size(w - innerInset * 2f, h - innerInset * 2f),
                cornerRadius = CornerRadius(w * 0.10f),
                style = Stroke(width = (outerStroke * 0.42f).coerceAtLeast(1f)),
            )
        }
        val fontSizeSp = if (text.length <= 1) (size.value * 0.44f).sp else (size.value * 0.28f).sp
        Text(
            text = text,
            color = stampColor,
            fontFamily = ZenMaruFamily,
            fontWeight = FontWeight.Black,
            fontSize = fontSizeSp,
            lineHeight = fontSizeSp,
        )
    }
}
