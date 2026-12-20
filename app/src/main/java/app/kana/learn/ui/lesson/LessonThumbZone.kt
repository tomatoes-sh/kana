package app.kana.learn.ui.lesson

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonOption
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.TactileBevelButton
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.components.TactileOptionKeycap
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.KanaLottieAssets
import app.kana.learn.ui.lottie.MicroBurstLottieOverlay
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tactileColors

/**
 * Bottom thumb-arc answer zone built on R3.1 TactileOptionKeycap (3dp bevel lip)
 * with R4.1 correct_sparkle_burst micro-burst on right picks.
 */
@Composable
internal fun LessonThumbZone(
    session: LessonSessionState,
    question: LessonQuestion,
    correctBurstTrigger: Int,
    soundFxEnabled: Boolean,
    hapticsEnabled: Boolean,
    onSelectOption: (LessonOption) -> Unit,
    onTypedInputChange: (String) -> Unit,
    onSubmitTyped: () -> Unit,
    onSpeedSwipe: (Boolean) -> Unit,
    onContinueAfterReveal: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val isTyped = question.kind == ExerciseKind.GLYPH_TO_ROMAJI_TYPED ||
        (question.kind == ExerciseKind.WORD_READING && question.options.isEmpty())

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
        when {
            question.kind == ExerciseKind.SPEED_SWIPE -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
                    TactileBevelTextButton(
                        text = "Missed",
                        onClick = { onSpeedSwipe(false) },
                        tone = KanaButtonTone.AGAIN_CORAL,
                        modifier = Modifier.weight(1f),
                    )
                    TactileBevelTextButton(
                        text = "Knew it",
                        onClick = { onSpeedSwipe(true) },
                        tone = KanaButtonTone.GOOD_GREEN,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            question.kind == ExerciseKind.PAIR_MATCH_4X2 -> {
                Box(
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = KanaSpacing.topHeaderBarHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    if (session.phase == AnswerPhase.REVEALED_CORRECT) {
                        TactileBevelButton(
                            onClick = onContinueAfterReveal,
                            tone = KanaButtonTone.GOOD_GREEN,
                            modifier = Modifier.fillMaxWidth(),
                        ) { fg ->
                            Icon(KanaIcons.Check, null, tint = fg, modifier = Modifier.size(KanaSpacing.closeGlyphSize))
                            Text("Continue", color = fg, style = KanaType.headline)
                        }
                    } else {
                        Text("Tap a Japanese item, then its match.", color = palette.inkSecondary, style = KanaType.footnote)
                    }
                }
            }

            isTyped -> ThumbRomajiPad(
                typedInput = session.typedInput,
                phase = session.phase,
                soundFxEnabled = soundFxEnabled,
                hapticsEnabled = hapticsEnabled,
                onTypedInputChange = onTypedInputChange,
                onSubmitTyped = onSubmitTyped,
                onContinueAfterReveal = onContinueAfterReveal,
            )

            question.kind == ExerciseKind.CONTRAST_PAIR && question.options.size == 2 -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
                    question.options.forEach { opt ->
                        AnswerKeycapCard(
                            option = opt,
                            session = session,
                            question = question,
                            correctBurstTrigger = correctBurstTrigger,
                            fontFamily = glyphFont,
                            textStyle = KanaStudyGlyphType.wordLg,
                            minHeight = KanaSpacing.contrastCardMinHeight,
                            cornerRadius = KanaRadii.card,
                            onSelectOption = onSelectOption,
                            onContinueAfterReveal = onContinueAfterReveal,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                ThumbConfirmationSlot(session, question, onContinueAfterReveal)
            }

            else -> {
                val isGlyphOption = question.kind in setOf(
                    ExerciseKind.ROMAJI_TO_GLYPH,
                    ExerciseKind.CONTRAST_PAIR,
                    ExerciseKind.ODD_ONE_OUT,
                    ExerciseKind.AUDIO_TO_GLYPH,
                )
                question.options.take(4).chunked(2).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
                        rowItems.forEach { opt ->
                            AnswerKeycapCard(
                                option = opt,
                                session = session,
                                question = question,
                                correctBurstTrigger = correctBurstTrigger,
                                fontFamily = if (isGlyphOption) glyphFont else ZenKakuFamily,
                                textStyle = if (isGlyphOption) KanaStudyGlyphType.tile else KanaType.headline,
                                minHeight = if (isGlyphOption) KanaSpacing.glyphKeycapMinHeight else KanaSpacing.textKeycapMinHeight,
                                cornerRadius = KanaRadii.keycap,
                                onSelectOption = onSelectOption,
                                onContinueAfterReveal = onContinueAfterReveal,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
                ThumbConfirmationSlot(session, question, onContinueAfterReveal)
            }
        }
    }
}

@Composable
private fun AnswerKeycapCard(
    option: LessonOption,
    session: LessonSessionState,
    question: LessonQuestion,
    correctBurstTrigger: Int,
    fontFamily: FontFamily,
    textStyle: TextStyle,
    minHeight: Dp,
    cornerRadius: Dp,
    onSelectOption: (LessonOption) -> Unit,
    onContinueAfterReveal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold

    val isSelected = session.selectedOptionId == option.id
    val isCorrectOpt = option.id == question.correctOptionId
    val revealedCorrect = session.phase == AnswerPhase.REVEALED_CORRECT && session.mode != LessonMode.DIAGNOSTIC
    val revealedWrong = (session.phase == AnswerPhase.REVEALED_WRONG || session.phase == AnswerPhase.SOCRATIC_PROBE) &&
        session.mode != LessonMode.DIAGNOSTIC

    val tone = when {
        revealedCorrect && isCorrectOpt -> KanaButtonTone.GOOD_GREEN
        revealedWrong && isSelected && !isCorrectOpt -> KanaButtonTone.AGAIN_CORAL
        isSelected && session.mode == LessonMode.DIAGNOSTIC -> KanaButtonTone.SKY_BLUE
        else -> KanaButtonTone.SURFACE_NEUTRAL
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        TactileOptionKeycap(
            onClick = {
                if (session.phase == AnswerPhase.ASKING) {
                    onSelectOption(option)
                } else if (session.phase == AnswerPhase.REVEALED_CORRECT) {
                    onContinueAfterReveal()
                }
            },
            colors = palette.tactileColors(tone),
            cornerRadius = cornerRadius,
            lipDepth = KanaSpacing.bevelLipKeycap,
            minHeight = minHeight,
            contentPadding = PaddingValues(horizontal = KanaSpacing.md, vertical = KanaSpacing.smPlus),
            modifier = Modifier.fillMaxWidth(),
        ) { fg ->
            if (revealedCorrect && isCorrectOpt) {
                Icon(
                    imageVector = KanaIcons.Check,
                    contentDescription = "Correct option",
                    tint = fg,
                    modifier = Modifier.align(Alignment.TopEnd).size(KanaSpacing.iconSm),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(
                    text = option.primaryText,
                    color = fg,
                    style = textStyle.copy(fontFamily = fontFamily),
                    maxLines = if (isAx) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                if (option.subText.isNotBlank()) {
                    Text(
                        text = option.subText,
                        color = if (tone == KanaButtonTone.SURFACE_NEUTRAL) palette.inkSecondary else fg,
                        style = KanaType.caption1,
                        maxLines = if (isAx) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (revealedCorrect && isCorrectOpt) {
            MicroBurstLottieOverlay(
                assetName = KanaLottieAssets.CORRECT_SPARKLE_BURST,
                triggerKey = correctBurstTrigger,
                durationMs = KanaMotion.BURST_CORRECT_MS,
                modifier = Modifier.size(KanaSpacing.burstMicroSize),
            )
        }
    }
}

@Composable
private fun ThumbConfirmationSlot(
    session: LessonSessionState,
    question: LessonQuestion,
    onContinueAfterReveal: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val showInlineNext = session.phase == AnswerPhase.REVEALED_CORRECT &&
        session.mode != LessonMode.DIAGNOSTIC &&
        !isJlptBreakdownKind(question.kind)

    Box(
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = KanaSpacing.topHeaderBarHeight),
        contentAlignment = Alignment.Center,
    ) {
        if (showInlineNext) {
            TactileBevelButton(
                onClick = onContinueAfterReveal,
                tone = KanaButtonTone.GOOD_GREEN,
                modifier = Modifier.fillMaxWidth(),
            ) { fg ->
                Icon(KanaIcons.Check, null, tint = fg, modifier = Modifier.size(KanaSpacing.closeGlyphSize))
                Text("Next", color = fg, style = KanaType.headline)
            }
        } else if (session.mode == LessonMode.DIAGNOSTIC) {
            Text("Answers stay hidden until the end.", color = palette.inkSecondary, style = KanaType.footnote)
        }
    }
}
