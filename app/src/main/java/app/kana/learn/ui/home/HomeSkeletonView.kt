package app.kana.learn.ui.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens

/**
 * R7.2 Layout-matched Home loading skeleton (`B21`/`S01`: zero blank spinner screens).
 * Pulses opacity cleanly at 1400ms sinusoidal cadence (`0.55..1.0`) or holds static `0.85`
 * under in-app or OS Reduce Motion (`M14`).
 */
@Composable
fun HomeSkeletonView(
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val pulseAlpha = if (reduceMotion) {
        KanaAlphas.skeletonStatic
    } else {
        val transition = rememberInfiniteTransition(label = "homeSkeletonPulse")
        val animated by transition.animateFloat(
            initialValue = KanaAlphas.skeletonLow,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = KanaMotion.SKELETON_PULSE_MS,
                    easing = KanaMotion.sinusoidalEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "homeSkeletonAlpha",
        )
        animated
    }

    val cardRadius = KanaRadii.card
    val innerRadius = KanaRadii.concentric(cardRadius, KanaSpacing.md)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md)
            .alpha(pulseAlpha)
            .semantics { contentDescription = "Preparing your study queue" },
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
    ) {
        // Top header pills skeleton
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(KanaSpacing.topHeaderBarHeight),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(KanaSpacing.castAvatarHero)
                    .height(KanaSpacing.emblemInlineSize)
                    .clip(CircleShape)
                    .background(palette.studyPlate),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm)) {
                Box(
                    modifier = Modifier
                        .width(KanaSpacing.puckDiameter)
                        .height(KanaSpacing.emblemInlineSize)
                        .clip(CircleShape)
                        .background(palette.studyPlate),
                )
                Box(
                    modifier = Modifier
                        .size(KanaSpacing.emblemInlineSize)
                        .clip(CircleShape)
                        .background(palette.studyPlate),
                )
            }
        }

        // "Today" large title bar
        Box(
            modifier = Modifier
                .width(KanaSpacing.castAvatarEmpty)
                .height(KanaSpacing.skeletonTitleHeight)
                .clip(RoundedCornerShape(KanaRadii.badge))
                .background(palette.studyPlate),
        )

        // Today Focus card skeleton mirroring exact concentric layout
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(cardRadius))
                .background(palette.studyPlate)
                .padding(KanaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.46f)
                            .height(KanaSpacing.skeletonBarHeight)
                            .clip(RoundedCornerShape(KanaRadii.micro))
                            .background(palette.elevatedL2),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .height(KanaSpacing.skeletonTitleHeight)
                            .clip(RoundedCornerShape(KanaRadii.badge))
                            .background(palette.elevatedL2),
                    )
                }
                Spacer(Modifier.width(KanaSpacing.md))
                Box(
                    modifier = Modifier
                        .size(KanaSpacing.castAvatarCompact)
                        .clip(CircleShape)
                        .background(palette.elevatedL2),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(KanaSpacing.audioChipMinHeight)
                            .clip(RoundedCornerShape(innerRadius))
                            .background(palette.elevatedL2),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(KanaSpacing.minTouchTarget)
                    .clip(RoundedCornerShape(innerRadius))
                    .background(palette.elevatedL2),
            )
        }

        // Review queue skeleton
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(KanaSpacing.skeletonRowHeight)
                .clip(RoundedCornerShape(cardRadius))
                .background(palette.studyPlate),
        )

        // 2x2 Quick Practice bento skeleton
        repeat(2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
            ) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(KanaSpacing.bentoMinHeight)
                            .clip(RoundedCornerShape(cardRadius))
                            .background(palette.studyPlate),
                    )
                }
            }
        }
    }
}
