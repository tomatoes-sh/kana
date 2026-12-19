package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily

@Composable
fun SocraticRevealSheet(
    session: LessonSessionState,
    question: LessonQuestion,
    slowMode: Boolean,
    onAnswerSocratic: (pickedCorrectFeature: Boolean) -> Unit,
    onContinue: () -> Unit,
    onMnemonicDraftChange: (String) -> Unit,
    onSaveMnemonic: (charId: String, note: String) -> Unit,
    onSkipMnemonic: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize().background(Color(0xD810131C)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        StudyPlate(
            elevated = true,
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            when (session.phase) {
                AnswerPhase.SOCRATIC_PROBE -> SocraticProbeBody(question, onAnswerSocratic)
                AnswerPhase.MNEMONIC_PROMPT -> MnemonicPromptBody(
                    session,
                    question,
                    onMnemonicDraftChange,
                    onSaveMnemonic,
                    onSkipMnemonic,
                )
                else -> RevealedWrongBody(session, question, slowMode, onContinue, onPlayAudio)
            }
        }
    }
}

@Composable
private fun SocraticProbeBody(
    question: LessonQuestion,
    onAnswerSocratic: (Boolean) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val probe = question.socraticProbe ?: return
    val ordered = remember(question.id, probe.correctOption, probe.distractorOption) {
        if ((question.id.hashCode() and 1) == 0) {
            listOf(probe.correctOption to true, probe.distractorOption to false)
        } else {
            listOf(probe.distractorOption to false, probe.correctOption to true)
        }
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StudyPlate(
                elevated = false,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text(
                    text = question.explainJp.ifBlank { question.heroGlyph },
                    color = palette.inkPrimary,
                    fontFamily = glyphFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 54.sp,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Look closely first",
                    color = palette.vermilion,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                )
                Text(
                    text = probe.question,
                    color = palette.inkPrimary,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                )
            }
        }
        ordered.forEach { (label, isCorrectFeature) ->
            SpringKeycap(
                onClick = { onAnswerSocratic(isCorrectFeature) },
                containerColor = palette.canvasAlt,
                contentColor = palette.inkPrimary,
                borderColor = palette.studyPlateBorder,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = label,
                    color = palette.inkPrimary,
                    fontFamily = ZenKakuFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = KanaIcons.ChevronRight,
                    contentDescription = null,
                    tint = palette.inkMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun RevealedWrongBody(
    session: LessonSessionState,
    question: LessonQuestion,
    slowMode: Boolean,
    onContinue: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val expected = question.explainJp.ifBlank { question.heroGlyph }
    val picked = session.pickedCharGlyph
    val showDual = !picked.isNullOrBlank() && picked != expected
    val pickedReading = remember(question.options, session.selectedOptionId, picked) {
        val opt = question.options.firstOrNull { it.id == session.selectedOptionId }
        val raw = opt?.subText?.ifBlank { opt.primaryText }.orEmpty()
        if (raw.isNotBlank() && raw != picked) raw else ""
    }
    val headline = when {
        showDual -> "You chose $picked. This was $expected."
        session.typedInput.isNotBlank() -> "You typed \"${session.typedInput}\". Answer: ${question.explainReading.ifBlank { expected }}."
        else -> "Answer: ${question.explainReading.ifBlank { question.explainEn.ifBlank { expected } }}"
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = headline,
                color = palette.inkPrimary,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                lineHeight = 23.sp,
                modifier = Modifier.weight(1f),
            )
            if (!question.audioKey.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.vermilionSoft)
                        .clickable { onPlayAudio(question.audioKey, slowMode) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KanaIcons.Speaker, "Play answer audio", tint = palette.vermilion, modifier = Modifier.size(22.dp))
                }
            }
        }

        if (showDual) {
            val chosenGlyph = picked.orEmpty()
            val chosenLabel = if (pickedReading.isNotBlank()) "You chose ($pickedReading)" else "You chose"
            val expectedLabel = if (question.explainReading.isNotBlank()) "This was (${question.explainReading})" else "This was"
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ComparisonGlyphPlate(chosenLabel, chosenGlyph, palette.vermilion, glyphFont, Modifier.weight(1f))
                ComparisonGlyphPlate(expectedLabel, expected, palette.matcha, glyphFont, Modifier.weight(1f))
            }
        }

        val cue = question.socraticProbe?.visualCue?.ifBlank { null } ?: question.explainNote.ifBlank { null }
        if (cue != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.canvasAlt)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text("What to look for", color = palette.indigo, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(cue, color = palette.inkPrimary, fontFamily = ZenKakuFamily, fontSize = 14.sp, lineHeight = 20.sp)
            }
        } else if (question.explainEn.isNotBlank()) {
            Text(question.explainEn, color = palette.inkSecondary, fontFamily = ZenKakuFamily, fontSize = 14.5.sp)
        }

        SpringKeycap(
            onClick = onContinue,
            containerColor = palette.vermilion,
            contentColor = Color.White,
            borderColor = palette.vermilion,
            modifier = Modifier.fillMaxWidth().height(54.dp),
        ) {
            Text("Got it", color = Color.White, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
private fun ComparisonGlyphPlate(
    label: String,
    glyph: String,
    accent: Color,
    glyphFont: androidx.compose.ui.text.font.FontFamily,
    modifier: Modifier,
) {
    val palette = KanaThemeTokens.palette
    StudyPlate(
        elevated = false,
        borderColor = accent.copy(alpha = 0.50f),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = accent, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(glyph, color = palette.inkPrimary, fontFamily = glyphFont, fontWeight = FontWeight.Bold, fontSize = 68.sp, lineHeight = 76.sp)
        }
    }
}

@Composable
private fun MnemonicPromptBody(
    session: LessonSessionState,
    question: LessonQuestion,
    onMnemonicDraftChange: (String) -> Unit,
    onSaveMnemonic: (String, String) -> Unit,
    onSkipMnemonic: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val charId = session.mnemonicCharId ?: question.targetCharId ?: ""
    val glyph = question.explainJp.ifBlank { question.heroGlyph }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Missed $glyph three times today", color = palette.vermilion, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(
            text = "Write your own memory hook for $glyph (${question.explainReading}). We never auto-fill these.",
            color = palette.inkSecondary,
            fontFamily = ZenKakuFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
        OutlinedTextField(
            value = session.mnemonicDraft,
            onValueChange = onMnemonicDraftChange,
            maxLines = 3,
            placeholder = { Text("What visual detail makes $glyph stick for you?", color = palette.inkMuted, fontFamily = ZenKakuFamily) },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.vermilion,
                unfocusedBorderColor = palette.studyPlateBorder,
                focusedTextColor = palette.inkPrimary,
                unfocusedTextColor = palette.inkPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SpringKeycap(
                onClick = onSkipMnemonic,
                containerColor = palette.canvasAlt,
                contentColor = palette.inkSecondary,
                borderColor = palette.studyPlateBorder,
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                Text("Skip", color = palette.inkSecondary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            SpringKeycap(
                onClick = { onSaveMnemonic(charId, session.mnemonicDraft.trim()) },
                enabled = session.mnemonicDraft.isNotBlank() && charId.isNotBlank(),
                containerColor = palette.vermilion,
                contentColor = Color.White,
                borderColor = palette.vermilion,
                modifier = Modifier.weight(1.4f).height(52.dp),
            ) {
                Text("Save note", color = Color.White, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}
