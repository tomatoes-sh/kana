package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily

internal fun isJlptBreakdownKind(kind: ExerciseKind): Boolean = kind in setOf(
    ExerciseKind.JLPT_KANJI_MEANING,
    ExerciseKind.JLPT_KANJI_READING,
    ExerciseKind.JLPT_VOCAB_MEANING,
    ExerciseKind.JLPT_VOCAB_AUDIO,
    ExerciseKind.JLPT_GRAMMAR_CLOZE,
    ExerciseKind.JLPT_READING_PASSAGE,
    ExerciseKind.SENTENCE_BUILD,
)

/**
 * Structured JLPT Vocab/Kanji/Grammar/Reading breakdown sheet shown on misses and right answers.
 * Uses exact concentric inner radii and never renders LookalikeStrokeCanvas.
 */
@Composable
internal fun JlptBreakdownSheet(
    session: LessonSessionState,
    question: LessonQuestion,
    isCorrect: Boolean,
    slowMode: Boolean,
    onContinue: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val accent = if (isCorrect) palette.matcha else palette.ankiLearnRed
    val accentSoft = if (isCorrect) palette.ankiReviewGreenSoft else palette.ankiLearnRedSoft
    val verdict = if (isCorrect) "Spot on" else "Not quite"
    val innerRadius = KanaRadii.concentric(KanaRadii.sheet, KanaSpacing.lg)

    val targetWord = question.targetWord.ifBlank { question.explainJp.ifBlank { question.heroGlyph } }
    val targetReading = question.targetReading.ifBlank { question.explainReading }
    val targetMeaning = question.targetMeaning.ifBlank { question.explainEn }
    val nuanceNote = question.nuanceNote.ifBlank { question.explainNote }
    val exampleJp = question.exampleJp
    val exampleReading = question.exampleReading
    val exampleEn = question.exampleEn
    val sentenceAudio = question.sentenceAudio ?: exampleJp.takeIf { it.isNotBlank() }

    val pickedLabel = remember(session.selectedOptionId, session.assembledTiles, session.typedInput, question.options) {
        when {
            question.kind == ExerciseKind.SENTENCE_BUILD && session.assembledTiles.isNotEmpty() -> session.assembledTiles.joinToString("")
            session.typedInput.isNotBlank() -> session.typedInput.trim()
            else -> question.options.firstOrNull { it.id == session.selectedOptionId }?.primaryText.orEmpty()
        }
    }
    val targetRuby = remember(targetWord, targetReading) {
        if (targetWord.isNotBlank() && targetReading.isNotBlank() && !targetReading.contains("/")) {
            buildInlineKanjiRuby(targetWord, targetReading)
        } else {
            targetWord
        }
    }
    val showSeparateReading = targetReading.isNotBlank() &&
        !targetReading.trim().equals(targetWord.trim(), ignoreCase = true) &&
        !targetRuby.contains("[")
    val showSeparateMeaning = targetMeaning.isNotBlank() &&
        !targetMeaning.trim().equals(targetReading.trim(), ignoreCase = true) &&
        !targetMeaning.trim().equals(targetWord.trim(), ignoreCase = true)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.reduceMotionDarkenTarget.copy(alpha = KanaAlphas.modalScrim)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        StudyPlate(
            elevated = false,
            cornerRadius = KanaRadii.sheet,
            borderColor = Color.Transparent,
            contentPadding = PaddingValues(KanaSpacing.lg),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(KanaSpacing.smPlus),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
            ) {
                IosSheetGrabber(verticalPadding = KanaSpacing.xs)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
                    ) {
                        Box(
                            modifier = Modifier.size(KanaSpacing.emblemInlineSize).clip(CircleShape).background(accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isCorrect) KanaIcons.Check else KanaIcons.Close,
                                contentDescription = verdict,
                                tint = accent,
                                modifier = Modifier.size(KanaSpacing.closeGlyphSize),
                            )
                        }
                        Text(
                            text = verdict,
                            color = accent,
                            style = KanaType.title2.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black),
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    question.audioKey?.takeIf { it.isNotBlank() }?.let { wordAudio ->
                        val intSrc = remember { MutableInteractionSource() }
                        val pressed by intSrc.collectIsPressedAsState()
                        Box(
                            modifier = Modifier
                                .size(KanaSpacing.minTouchTarget)
                                .iosPressScale(pressed = pressed, reduceMotion = reduceMotion)
                                .clip(CircleShape)
                                .background(palette.elevatedL2)
                                .clickable(interactionSource = intSrc, indication = null, role = Role.Button) {
                                    onPlayAudio(wordAudio, slowMode)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(KanaIcons.Speaker, "Play word audio", tint = palette.inkPrimary, modifier = Modifier.size(KanaSpacing.inlineIconSize))
                        }
                    }
                }

                if (!isCorrect && pickedLabel.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(innerRadius))
                            .background(palette.ankiLearnRedSoft)
                            .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                    ) {
                        Text("You picked:", color = palette.ankiLearnRed, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold))
                        Text(pickedLabel, color = palette.inkPrimary, style = KanaType.footnote)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(innerRadius))
                        .background(palette.elevatedL2)
                        .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                ) {
                    if (targetWord.isNotBlank()) {
                        FuriganaText(
                            raw = targetRuby,
                            showFurigana = true,
                            fontSize = if (targetWord.length <= 2) KanaStudyGlyphType.tile.fontSize else KanaStudyGlyphType.sentencePrompt.fontSize,
                            fontFamily = glyphFont,
                            fontWeight = FontWeight.Bold,
                            color = palette.inkPrimary,
                        )
                    }
                    if (showSeparateReading) {
                        Text(targetReading, color = palette.ankiNewBlue, style = KanaType.subhead.copy(fontWeight = FontWeight.SemiBold))
                    }
                    if (showSeparateMeaning) {
                        Text(targetMeaning, color = palette.inkPrimary, style = KanaType.headline)
                    }
                    if (nuanceNote.isNotBlank()) {
                        HorizontalDivider(thickness = KanaSpacing.hairline, color = palette.divider)
                        Text(nuanceNote, color = palette.inkSecondary, style = KanaType.subhead)
                    }
                }

                if (exampleJp.isNotBlank()) {
                    val exampleRuby = remember(exampleJp, exampleReading) { buildInlineKanjiRuby(exampleJp, exampleReading) }
                    val playInt = remember { MutableInteractionSource() }
                    val playPressed by playInt.collectIsPressedAsState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(innerRadius))
                            .background(palette.elevatedL2)
                            .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                                Text("Example sentence", color = palette.ankiReviewGreen, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold))
                                FuriganaText(
                                    raw = exampleRuby,
                                    showFurigana = true,
                                    fontSize = KanaStudyGlyphType.rubyInline.fontSize,
                                    color = palette.inkPrimary,
                                )
                                if (exampleReading.isNotBlank() && !exampleRuby.contains("[") && exampleReading != exampleJp) {
                                    Text(exampleReading, color = palette.inkMuted, style = KanaType.footnote.copy(fontWeight = FontWeight.Normal))
                                }
                            }
                            if (!sentenceAudio.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .size(KanaSpacing.minTouchTarget)
                                        .iosPressScale(pressed = playPressed, reduceMotion = reduceMotion)
                                        .clip(CircleShape)
                                        .background(palette.brandSoft)
                                        .clickable(interactionSource = playInt, indication = null, role = Role.Button) {
                                            onPlayAudio(sentenceAudio, slowMode)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(KanaIcons.Speaker, "Play sentence audio", tint = palette.brandInk, modifier = Modifier.size(KanaSpacing.inlineIconSize))
                                }
                            }
                        }
                        if (exampleEn.isNotBlank()) {
                            Text(exampleEn, color = palette.inkSecondary, style = KanaType.subhead)
                        }
                    }
                }

                TactileBevelTextButton(
                    text = "Continue",
                    onClick = onContinue,
                    tone = if (isCorrect) KanaButtonTone.GOOD_GREEN else KanaButtonTone.BRAND_YUZU,
                    cornerRadius = innerRadius,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
