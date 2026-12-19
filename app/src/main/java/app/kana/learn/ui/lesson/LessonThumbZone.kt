package app.kana.learn.ui.lesson

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonOption
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily

@Composable
internal fun LessonThumbZone(
    session: LessonSessionState,
    question: LessonQuestion,
    onSelectOption: (LessonOption) -> Unit,
    onSubmitTyped: () -> Unit,
    onSpeedSwipe: (Boolean) -> Unit,
    onContinueAfterReveal: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val handwriting = LocalHandwritingFont.current
    val glyphFont = studyGlyphFontFamily(handwriting)
    val isTyped = question.kind == ExerciseKind.GLYPH_TO_ROMAJI_TYPED ||
        (question.kind == ExerciseKind.WORD_READING && question.options.isEmpty())

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when {
            question.kind == ExerciseKind.SPEED_SWIPE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SpringKeycap(
                        onClick = { onSpeedSwipe(false) },
                        containerColor = palette.ankiLearnRedSoft,
                        contentColor = palette.ankiLearnRed,
                        borderColor = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp),
                    ) {
                        Text(
                            text = "Paused",
                            color = palette.ankiLearnRed,
                            style = KanaType.headline,
                        )
                    }
                    SpringKeycap(
                        onClick = { onSpeedSwipe(true) },
                        containerColor = palette.ankiReviewGreenSoft,
                        contentColor = palette.ankiReviewGreen,
                        borderColor = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp),
                    ) {
                        Text(
                            text = "Knew it",
                            color = palette.ankiReviewGreen,
                            style = KanaType.headline,
                        )
                    }
                }
            }

            isTyped -> {
                val canSubmit = session.typedInput.isNotBlank() && session.phase == AnswerPhase.ASKING
                val isCorrect = session.phase == AnswerPhase.REVEALED_CORRECT
                SpringKeycap(
                    onClick = if (isCorrect) onContinueAfterReveal else onSubmitTyped,
                    enabled = isCorrect || canSubmit,
                    containerColor = if (isCorrect) palette.matcha else palette.vermilion,
                    contentColor = Color.White,
                    borderColor = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                ) {
                    Text(
                        text = if (isCorrect) "Continue" else "Check reading",
                        color = Color.White,
                        style = KanaType.headline,
                    )
                }
            }

            else -> {
                val options = question.options.take(4)
                val rows = options.chunked(2)
                val isGlyphOption = question.kind in setOf(
                    ExerciseKind.ROMAJI_TO_GLYPH,
                    ExerciseKind.CONTRAST_PAIR,
                    ExerciseKind.ODD_ONE_OUT,
                    ExerciseKind.AUDIO_TO_GLYPH,
                )
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowItems.forEach { opt ->
                            val isSelected = session.selectedOptionId == opt.id
                            val isCorrectOpt = opt.id == question.correctOptionId
                            val revealed = session.phase == AnswerPhase.REVEALED_CORRECT &&
                                session.mode != LessonMode.DIAGNOSTIC
                            val bg = when {
                                revealed && isCorrectOpt -> palette.ankiReviewGreenSoft
                                isSelected && session.mode == LessonMode.DIAGNOSTIC -> palette.ankiNewBlueSoft
                                else -> palette.studyPlate
                            }
                            val border = when {
                                revealed && isCorrectOpt -> palette.ankiReviewGreen
                                isSelected && session.mode == LessonMode.DIAGNOSTIC -> palette.ankiNewBlue
                                else -> Color.Transparent
                            }
                            val txtColor = when {
                                revealed && isCorrectOpt -> palette.ankiReviewGreen
                                isSelected && session.mode == LessonMode.DIAGNOSTIC -> palette.ankiNewBlue
                                else -> palette.inkPrimary
                            }
                            SpringKeycap(
                                onClick = {
                                    if (session.phase == AnswerPhase.ASKING) {
                                        onSelectOption(opt)
                                    } else if (session.phase == AnswerPhase.REVEALED_CORRECT) {
                                        onContinueAfterReveal()
                                    }
                                },
                                containerColor = bg,
                                contentColor = txtColor,
                                borderColor = border,
                                cornerRadius = 18.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = if (isGlyphOption) 76.dp else 64.dp),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (revealed && isCorrectOpt) {
                                            Icon(
                                                imageVector = KanaIcons.Check,
                                                contentDescription = "Correct option",
                                                tint = palette.ankiReviewGreen,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Text(
                                            text = opt.primaryText,
                                            color = txtColor,
                                            fontFamily = if (isGlyphOption) glyphFont else ZenKakuFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (isGlyphOption) 32.sp else 17.sp,
                                            lineHeight = if (isGlyphOption) 38.sp else 22.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                    if (opt.subText.isNotBlank()) {
                                        Text(
                                            text = opt.subText,
                                            color = palette.inkSecondary,
                                            style = KanaType.caption1,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Fixed-height confirmation slot keeps zero vertical layout jump on answer.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (session.phase == AnswerPhase.REVEALED_CORRECT && session.mode != LessonMode.DIAGNOSTIC) {
                        SpringKeycap(
                            onClick = onContinueAfterReveal,
                            containerColor = palette.matcha,
                            contentColor = Color.White,
                            borderColor = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                        ) {
                            Icon(
                                imageVector = KanaIcons.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Next",
                                color = Color.White,
                                style = KanaType.headline,
                            )
                        }
                    } else if (session.mode == LessonMode.DIAGNOSTIC) {
                        Text(
                            text = "Answers stay hidden until the end.",
                            color = palette.inkSecondary,
                            style = KanaType.footnote,
                        )
                    }
                }
            }
        }
    }
}
