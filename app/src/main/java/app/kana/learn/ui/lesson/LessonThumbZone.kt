package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.*
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*

/**
 * Bottom thumb-arc answer zone with iosPressScale on every keycap:
 * - CONTRAST_PAIR (2 options): two bold 124dp-tall 52sp side-by-side comparison cards
 * - GLYPH_TO_ROMAJI_TYPED: built-in ThumbRomajiPad (zero Gboard slamming)
 * - SPEED_SWIPE: "Missed" vs "Knew it" tactile pills
 * - Standard 4-option multiple choice: crisp 2x2 Apple elevated keycap grid
 */
@Composable
internal fun LessonThumbZone(
    session: LessonSessionState,
    question: LessonQuestion,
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

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when {
            question.kind == ExerciseKind.SPEED_SWIPE -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThumbPillButton("Missed", palette.ankiLearnRedSoft, palette.ankiLearnRed, { onSpeedSwipe(false) }, Modifier.weight(1f).height(56.dp))
                    ThumbPillButton("Knew it", palette.ankiReviewGreenSoft, palette.ankiReviewGreen, { onSpeedSwipe(true) }, Modifier.weight(1f).height(56.dp))
                }
            }

            question.kind == ExerciseKind.PAIR_MATCH_4X2 -> {
                Box(modifier = Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
                    if (session.phase == AnswerPhase.REVEALED_CORRECT) {
                        ThumbPillButton("Continue", palette.matcha, Color.White, onContinueAfterReveal, Modifier.fillMaxWidth().height(52.dp), leadingCheck = true)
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    question.options.forEach { opt ->
                        AnswerKeycapCard(
                            option = opt,
                            session = session,
                            question = question,
                            fontFamily = glyphFont,
                            fontSize = 52.sp,
                            minHeight = 124.dp,
                            cornerRadius = 20.dp,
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowItems.forEach { opt ->
                            AnswerKeycapCard(
                                option = opt,
                                session = session,
                                question = question,
                                fontFamily = if (isGlyphOption) glyphFont else ZenKakuFamily,
                                fontSize = if (isGlyphOption) 32.sp else 17.sp,
                                minHeight = if (isGlyphOption) 78.dp else 64.dp,
                                cornerRadius = 18.dp,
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
    fontFamily: FontFamily,
    fontSize: TextUnit,
    minHeight: Dp,
    cornerRadius: Dp,
    onSelectOption: (LessonOption) -> Unit,
    onContinueAfterReveal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val isSelected = session.selectedOptionId == option.id
    val isCorrectOpt = option.id == question.correctOptionId
    val revealed = session.phase == AnswerPhase.REVEALED_CORRECT && session.mode != LessonMode.DIAGNOSTIC

    val bg = when {
        revealed && isCorrectOpt -> palette.ankiReviewGreenSoft
        isSelected && session.mode == LessonMode.DIAGNOSTIC -> palette.ankiNewBlueSoft
        else -> palette.studyPlate
    }
    val borderColor = when {
        revealed && isCorrectOpt -> palette.ankiReviewGreen
        isSelected && session.mode == LessonMode.DIAGNOSTIC -> palette.ankiNewBlue
        else -> palette.studyPlateBorder
    }
    val borderW = if ((revealed && isCorrectOpt) || (isSelected && session.mode == LessonMode.DIAGNOSTIC)) 1.5.dp else 0.5.dp
    val txtColor = when {
        revealed && isCorrectOpt -> palette.ankiReviewGreen
        isSelected && session.mode == LessonMode.DIAGNOSTIC -> palette.ankiNewBlue
        else -> palette.inkPrimary
    }
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .iosPressScale(pressed = pressed)
            .clip(shape)
            .background(bg)
            .border(borderW, borderColor, shape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                if (session.phase == AnswerPhase.ASKING) {
                    onSelectOption(option)
                } else if (session.phase == AnswerPhase.REVEALED_CORRECT) {
                    onContinueAfterReveal()
                }
            }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (revealed && isCorrectOpt) {
            Icon(KanaIcons.Check, "Correct option", tint = palette.ankiReviewGreen, modifier = Modifier.align(Alignment.TopEnd).size(16.dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(
                text = option.primaryText,
                color = txtColor,
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                lineHeight = (fontSize.value * 1.18f).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (option.subText.isNotBlank()) {
                Text(option.subText, color = palette.inkSecondary, style = KanaType.caption1, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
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

    Box(modifier = Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
        if (showInlineNext) {
            ThumbPillButton("Next", palette.matcha, Color.White, onContinueAfterReveal, Modifier.fillMaxWidth().height(52.dp), leadingCheck = true)
        } else if (session.mode == LessonMode.DIAGNOSTIC) {
            Text("Answers stay hidden until the end.", color = palette.inkSecondary, style = KanaType.footnote)
        }
    }
}

@Composable
private fun ThumbPillButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingCheck: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = modifier
            .iosPressScale(pressed = pressed)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingCheck) Icon(KanaIcons.Check, null, tint = contentColor, modifier = Modifier.size(18.dp))
        Text(label, color = contentColor, style = KanaType.headline)
    }
}
