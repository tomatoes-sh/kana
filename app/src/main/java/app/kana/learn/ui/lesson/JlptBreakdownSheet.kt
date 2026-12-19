package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*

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
 * Dedicated structured JLPT Vocab/Kanji/Grammar/Reading breakdown sheet shown on BOTH
 * misses ("Not quite") and right answers ("Spot on"). Never renders LookalikeStrokeCanvas.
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
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val accent = if (isCorrect) palette.matcha else palette.ankiLearnRed
    val accentSoft = if (isCorrect) palette.ankiReviewGreenSoft else palette.ankiLearnRedSoft
    val verdict = if (isCorrect) "Spot on" else "Not quite"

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
        modifier = modifier.fillMaxSize().background(Color(0xAD000000)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        StudyPlate(
            elevated = false,
            cornerRadius = 24.dp,
            borderColor = Color.Transparent,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IosSheetGrabber(verticalPadding = 6.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(if (isCorrect) KanaIcons.Check else KanaIcons.Close, verdict, tint = accent, modifier = Modifier.size(18.dp))
                        }
                        Text(verdict, color = accent, style = KanaType.title3.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black))
                    }
                    question.audioKey?.takeIf { it.isNotBlank() }?.let { wordAudio ->
                        val intSrc = remember { MutableInteractionSource() }
                        val pressed by intSrc.collectIsPressedAsState()
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .iosPressScale(pressed = pressed)
                                .clip(CircleShape)
                                .background(palette.elevatedL2)
                                .clickable(interactionSource = intSrc, indication = null, role = Role.Button) { onPlayAudio(wordAudio, slowMode) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(KanaIcons.Speaker, "Play word audio", tint = palette.inkPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                if (!isCorrect && pickedLabel.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.ankiLearnRedSoft)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("You picked:", color = palette.ankiLearnRed, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold))
                        Text(pickedLabel, color = palette.inkPrimary, style = KanaType.footnote)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.elevatedL2)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (targetWord.isNotBlank()) {
                        FuriganaText(
                            raw = targetRuby,
                            showFurigana = true,
                            fontSize = if (targetWord.length <= 2) 34.sp else 24.sp,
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
                        HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.elevatedL2)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Example sentence", color = palette.ankiReviewGreen, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold))
                                FuriganaText(raw = exampleRuby, showFurigana = true, fontSize = 17.sp, color = palette.inkPrimary)
                                if (exampleReading.isNotBlank() && !exampleRuby.contains("[") && exampleReading != exampleJp) {
                                    Text(exampleReading, color = palette.inkMuted, style = KanaType.footnote.copy(fontWeight = FontWeight.Normal))
                                }
                            }
                            if (!sentenceAudio.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .iosPressScale(pressed = playPressed)
                                        .clip(CircleShape)
                                        .background(palette.vermilionSoft)
                                        .clickable(interactionSource = playInt, indication = null, role = Role.Button) { onPlayAudio(sentenceAudio, slowMode) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(KanaIcons.Speaker, "Play sentence audio", tint = palette.vermilion, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        if (exampleEn.isNotBlank()) {
                            Text(exampleEn, color = palette.inkSecondary, style = KanaType.subhead)
                        }
                    }
                }

                val ctaInt = remember { MutableInteractionSource() }
                val ctaPressed by ctaInt.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .iosPressScale(pressed = ctaPressed)
                        .clip(CircleShape)
                        .background(if (isCorrect) palette.matcha else palette.vermilion)
                        .clickable(interactionSource = ctaInt, indication = null, role = Role.Button, onClick = onContinue),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Continue", color = Color.White, style = KanaType.headline)
                }
            }
        }
    }
}
