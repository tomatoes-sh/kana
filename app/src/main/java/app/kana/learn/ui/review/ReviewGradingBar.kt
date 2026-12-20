package app.kana.learn.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.kana.learn.model.SrsGrade
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.components.TactileOptionKeycap
import app.kana.learn.ui.lottie.KanaLottieAssets
import app.kana.learn.ui.lottie.MicroBurstLottieOverlay
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular
import app.kana.learn.ui.theme.tactileColors

/**
 * R3.1 Tactile 3D Bevel bottom grading bar for Anki/FSRS-5 Review:
 * Front shows Sunny Yuzu "Show answer"; Back shows 4-way tactile bevel Again/Hard/Good/Easy keycaps
 * (reflowing cleanly to a uniform 2x2 grid at AX3 >= 1.30x font scale).
 */
@Composable
internal fun ReviewGradingBar(
    isRevealed: Boolean,
    intervalLabels: Map<SrsGrade, String>,
    gradeActionSubtitles: Map<SrsGrade, String>,
    correctBurstTrigger: Int,
    enabled: Boolean,
    onRevealAnswer: () -> Unit,
    onGradeCard: (SrsGrade) -> Unit,
) {
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = KanaSpacing.puckDiameter),
        contentAlignment = Alignment.Center,
    ) {
        if (!isRevealed) {
            TactileBevelTextButton(
                text = "Show answer",
                onClick = onRevealAnswer,
                tone = KanaButtonTone.BRAND_YUZU,
                enabled = enabled,
                cornerRadius = KanaRadii.control,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            val gradeTones = listOf(
                SrsGrade.AGAIN to KanaButtonTone.AGAIN_CORAL,
                SrsGrade.HARD to KanaButtonTone.HARD_TANGERINE,
                SrsGrade.GOOD to KanaButtonTone.GOOD_GREEN,
                SrsGrade.EASY to KanaButtonTone.SKY_BLUE,
            )
            if (isAx) {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm)) {
                    gradeTones.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm)) {
                            pair.forEach { (grade, tone) ->
                                ReviewGradeKeycap(
                                    grade = grade,
                                    tone = tone,
                                    interval = intervalLabels[grade].orEmpty(),
                                    subtitle = gradeActionSubtitles[grade].orEmpty(),
                                    isAx = true,
                                    enabled = enabled,
                                    onGradeCard = onGradeCard,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm)) {
                    gradeTones.forEach { (grade, tone) ->
                        ReviewGradeKeycap(
                            grade = grade,
                            tone = tone,
                            interval = intervalLabels[grade].orEmpty(),
                            subtitle = gradeActionSubtitles[grade].orEmpty(),
                            isAx = false,
                            enabled = enabled,
                            onGradeCard = onGradeCard,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        MicroBurstLottieOverlay(
            assetName = KanaLottieAssets.CORRECT_SPARKLE_BURST,
            triggerKey = correctBurstTrigger,
            durationMs = KanaMotion.BURST_CORRECT_MS,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(KanaSpacing.burstMicroSize),
        )
    }
}

@Composable
private fun ReviewGradeKeycap(
    grade: SrsGrade,
    tone: KanaButtonTone,
    interval: String,
    subtitle: String,
    isAx: Boolean,
    enabled: Boolean,
    onGradeCard: (SrsGrade) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    TactileOptionKeycap(
        onClick = { onGradeCard(grade) },
        colors = palette.tactileColors(tone),
        enabled = enabled,
        cornerRadius = KanaRadii.keycap,
        lipDepth = KanaSpacing.bevelLipKeycap,
        minHeight = KanaSpacing.gradeButtonMinHeight,
        contentPadding = PaddingValues(horizontal = KanaSpacing.xs, vertical = KanaSpacing.xs),
        modifier = modifier,
    ) { fg ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs, Alignment.CenterVertically),
        ) {
            Text(
                text = grade.label,
                color = fg,
                style = KanaType.footnote.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold),
                maxLines = if (isAx) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (interval.isNotBlank()) {
                Text(
                    text = interval,
                    color = fg,
                    style = KanaType.caption1.copy(fontWeight = FontWeight.Bold).tabular(),
                    maxLines = if (isAx) Int.MAX_VALUE else 1,
                    textAlign = TextAlign.Center,
                )
            }
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = fg,
                    style = KanaType.caption1,
                    maxLines = if (isAx) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
