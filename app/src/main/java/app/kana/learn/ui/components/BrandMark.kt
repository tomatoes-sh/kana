package app.kana.learn.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import kotlinx.coroutines.delay

/**
 * Sunny Yuzu-Amber brand wordmark with a tactile 2.5D ceramic tile emblem matching the app icon.
 * Strictly uses KanaType's 4 locked UI sizes and KanaPalette/KanaSpacing tokens (zero raw hex/.dp/.sp).
 */
@Composable
fun KanaWordmark(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showSubtitle: Boolean = false,
) {
    val palette = KanaThemeTokens.palette
    val tileSize = if (compact) KanaSpacing.section else KanaSpacing.minTouchTarget
    val tileRadius = if (compact) KanaRadii.badge else KanaRadii.control
    val tileLip = if (compact) KanaSpacing.xxs else KanaSpacing.xs

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) KanaSpacing.sm else KanaSpacing.md),
    ) {
        Box(
            modifier = Modifier.size(width = tileSize, height = tileSize + tileLip),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(tileSize)
                    .clip(RoundedCornerShape(tileRadius))
                    .background(palette.brandLip),
            )
            Box(
                modifier = Modifier
                    .size(tileSize)
                    .clip(RoundedCornerShape(tileRadius))
                    .background(palette.brandFill),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "か",
                    color = palette.brandOnFill,
                    style = if (compact) KanaType.headline else KanaType.title2,
                )
            }
        }

        Column(verticalArrangement = Arrangement.Center) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
            ) {
                Text(
                    text = "かな",
                    color = palette.inkPrimary,
                    style = if (compact) KanaType.title2 else KanaType.largeTitle,
                )
                Box(
                    modifier = Modifier
                        .size(if (compact) KanaSpacing.xs else KanaSpacing.sm)
                        .clip(CircleShape)
                        .background(palette.brandFill),
                )
                Text(
                    text = "kana",
                    color = palette.inkSecondary,
                    style = if (compact) KanaType.headline else KanaType.title2,
                )
            }
            if (showSubtitle && !compact) {
                Text(
                    text = "Japanese reading studio",
                    color = palette.inkMuted,
                    style = KanaType.caption1,
                )
            }
        }
    }
}

/**
 * Crisp Sunny Yuzu-Amber Hachi boot transition overlay matching the Adaptive Launcher Icon (`A19`).
 * Honors both in-app and OS Reduce Motion (`M14`) with a short zero-movement cross-fade.
 */
@Composable
fun KanaSplashReveal(
    visible: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()

    if (!visible) return

    val sweepProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val badgeScale = remember { Animatable(if (reduceMotion) 1f else KanaMotion.SPLASH_START_SCALE) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(visible, reduceMotion) {
        if (reduceMotion) {
            delay(KanaMotion.SPLASH_REDUCE_HOLD_MS)
            onFinished()
            return@LaunchedEffect
        }
        sweepProgress.animateTo(
            1f,
            tween(durationMillis = KanaMotion.SPLASH_SWEEP_MS, easing = KanaMotion.standardDecelEasing),
        )
        badgeScale.animateTo(1f, KanaMotion.pressReleaseSpring())
        delay(KanaMotion.SPLASH_SETTLE_HOLD_MS)
        overlayAlpha.animateTo(0f, KanaMotion.bannerExitSpec())
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(overlayAlpha.value)
            .background(palette.canvas),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                scaleX = badgeScale.value
                scaleY = badgeScale.value
            },
        ) {
            Box(
                modifier = Modifier.size(KanaSpacing.splashHaloDiameter),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = size.minDimension * 0.055f
                    val pad = strokeW
                    drawArc(
                        color = palette.brandFill,
                        startAngle = -110f,
                        sweepAngle = 315f * sweepProgress.value,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = Size(size.width - pad * 2f, size.height - pad * 2f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                }
                CastStageView(
                    member = CastMember.HACHI,
                    decorative = true,
                    modifier = Modifier
                        .size(KanaSpacing.splashCastSize)
                        .offset(y = KanaSpacing.xs),
                )
            }
            Spacer(Modifier.height(KanaSpacing.lg))
            KanaWordmark(compact = false, showSubtitle = false)
        }
    }
}

/**
 * Authentic Japanese vermilion Hanko completion seal ("済" or "合格") with tactile spring-overshoot slam.
 * Uses strictly locked KanaType styles (`A05`: zero ad-hoc .sp math).
 */
@Composable
fun HankoStamp(
    text: String = "済",
    modifier: Modifier = Modifier,
    size: Dp = KanaSpacing.hankoDefaultSize,
    animateIn: Boolean = true,
    tint: Color? = null,
    rotationDeg: Float = -8f,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val stampColor = tint ?: palette.vermilion

    val scaleAnim = remember(animateIn, reduceMotion) {
        Animatable(if (animateIn && !reduceMotion) KanaMotion.HANKO_SLAM_START_SCALE else 1f)
    }
    val alphaAnim = remember(animateIn, reduceMotion) {
        Animatable(if (animateIn && !reduceMotion) 0f else 1f)
    }

    LaunchedEffect(animateIn, reduceMotion) {
        if (animateIn && !reduceMotion) {
            alphaAnim.animateTo(1f, KanaMotion.pressDownSpec())
            scaleAnim.animateTo(1f, KanaMotion.hankoSlamSpring())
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
            val halfStroke = outerStroke * 0.5f
            val corner = CornerRadius(w * 0.16f)
            drawRoundRect(color = stampColor.copy(alpha = KanaAlphas.hankoWash), cornerRadius = corner)
            drawRoundRect(
                color = stampColor,
                topLeft = Offset(halfStroke, halfStroke),
                size = Size(w - outerStroke, h - outerStroke),
                cornerRadius = corner,
                style = Stroke(width = outerStroke, join = StrokeJoin.Round),
            )
            val innerInset = outerStroke * 2.1f
            drawRoundRect(
                color = stampColor.copy(alpha = KanaAlphas.hankoInnerStroke),
                topLeft = Offset(innerInset, innerInset),
                size = Size(w - innerInset * 2f, h - innerInset * 2f),
                cornerRadius = CornerRadius(w * 0.10f),
                style = Stroke(width = (outerStroke * 0.42f).coerceAtLeast(1f)),
            )
        }
        val stampStyle = (if (text.length <= 1) KanaType.title2 else KanaType.footnote)
            .copy(fontWeight = FontWeight.Black)
        Text(
            text = text,
            color = stampColor,
            style = stampStyle,
            maxLines = 1,
        )
    }
}
