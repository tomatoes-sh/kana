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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.LookalikeStrokeCanvas
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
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
    val palette = KanaThemeTokens.palette
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xB8000000)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        StudyPlate(
            elevated = false,
            cornerRadius = 26.dp,
            borderColor = Color.Transparent,
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IosSheetGrabber(verticalPadding = 6.dp)

                when (session.phase) {
                    AnswerPhase.SOCRATIC_PROBE -> SocraticProbeBody(question, onAnswerSocratic)
                    AnswerPhase.MNEMONIC_PROMPT -> MnemonicPromptBody(
                        session = session,
                        question = question,
                        onMnemonicDraftChange = onMnemonicDraftChange,
                        onSaveMnemonic = onSaveMnemonic,
                        onSkipMnemonic = onSkipMnemonic,
                    )
                    else -> RevealedWrongBody(
                        session = session,
                        question = question,
                        slowMode = slowMode,
                        onContinue = onContinue,
                        onPlayAudio = onPlayAudio,
                    )
                }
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
    val innerRadius = concentricRadius(26.dp, 12.dp)

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(innerRadius))
                    .background(palette.canvasAlt)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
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
                    style = KanaType.footnote,
                )
                Text(
                    text = probe.question,
                    color = palette.inkPrimary,
                    style = KanaType.headline,
                )
            }
        }

        ordered.forEach { (label, isCorrectFeature) ->
            SpringKeycap(
                onClick = { onAnswerSocratic(isCorrectFeature) },
                containerColor = palette.canvasAlt,
                contentColor = palette.inkPrimary,
                borderColor = Color.Transparent,
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp),
            ) {
                Text(
                    text = label,
                    color = palette.inkPrimary,
                    style = KanaType.body,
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
    val expected = question.explainJp.ifBlank { question.heroGlyph }
    val picked = session.pickedCharGlyph
    val showDual = !picked.isNullOrBlank() && picked != expected
    val pickedReading = remember(question.options, session.selectedOptionId, picked) {
        val opt = question.options.firstOrNull { it.id == session.selectedOptionId }
        val raw = opt?.subText?.ifBlank { opt.primaryText }.orEmpty()
        if (raw.isNotBlank() && raw != picked) raw else ""
    }
    val headline = when {
        showDual -> "You picked $picked. This was $expected."
        session.typedInput.isNotBlank() -> "You typed \"${session.typedInput}\". Answer: ${question.explainReading.ifBlank { expected }}."
        else -> "Answer: ${question.explainReading.ifBlank { question.explainEn.ifBlank { expected } }}"
    }
    val innerRadius = concentricRadius(26.dp, 12.dp)

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = headline,
                color = palette.inkPrimary,
                style = KanaType.headline,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            if (!question.audioKey.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.vermilionSoft)
                        .clickable(role = Role.Button) { onPlayAudio(question.audioKey, slowMode) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KanaIcons.Speaker,
                        contentDescription = "Play answer audio",
                        tint = palette.vermilion,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Live side-by-side stroke anatomy comparing picked vs correct glyph in vermilion vs matcha
        if (showDual) {
            val chosenGlyph = picked.orEmpty()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(palette.vermilionSoft)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (pickedReading.isNotBlank()) "You picked $chosenGlyph ($pickedReading)" else "You picked $chosenGlyph",
                        color = palette.vermilion,
                        style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(palette.matchaSoft)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (question.explainReading.isNotBlank()) "This was $expected (${question.explainReading})" else "This was $expected",
                        color = palette.matcha,
                        style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
            }

            LookalikeStrokeCanvas(
                leftGlyph = chosenGlyph,
                rightGlyph = expected,
                accentLeft = palette.vermilion,
                accentRight = palette.matcha,
                highlightCue = "",
                height = 148.dp,
            )
        }

        val cue = question.socraticProbe?.visualCue?.ifBlank { null } ?: question.explainNote.ifBlank { null }
        if (cue != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(innerRadius))
                    .background(palette.canvasAlt)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "What to look for",
                    color = palette.ankiNewBlue,
                    style = KanaType.footnote,
                )
                Text(
                    text = cue,
                    color = palette.inkPrimary,
                    style = KanaType.subhead,
                )
            }
        } else if (question.explainEn.isNotBlank()) {
            Text(
                text = question.explainEn,
                color = palette.inkSecondary,
                style = KanaType.subhead,
            )
        }

        SpringKeycap(
            onClick = onContinue,
            containerColor = palette.vermilion,
            contentColor = Color.White,
            borderColor = Color.Transparent,
            cornerRadius = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) {
            Text(
                text = "Got it",
                color = Color.White,
                style = KanaType.headline,
            )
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
        Text(
            text = "Missed $glyph three times today",
            color = palette.vermilion,
            style = KanaType.headline,
        )
        Text(
            text = "Write your own memory hook for $glyph (${question.explainReading}). Personal notes stay local on this device.",
            color = palette.inkSecondary,
            style = KanaType.subhead,
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Your memory hook",
                color = palette.inkSecondary,
                style = KanaType.footnote,
            )
            OutlinedTextField(
                value = session.mnemonicDraft,
                onValueChange = onMnemonicDraftChange,
                maxLines = 3,
                textStyle = KanaType.body.copy(color = palette.inkPrimary),
                placeholder = {
                    Text(
                        text = "What visual detail makes $glyph stick?",
                        color = palette.inkMuted,
                        style = KanaType.subhead,
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.canvasAlt,
                    unfocusedContainerColor = palette.canvasAlt,
                    focusedBorderColor = palette.vermilion,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = palette.inkPrimary,
                    unfocusedTextColor = palette.inkPrimary,
                    cursorColor = palette.vermilion,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SpringKeycap(
                onClick = onSkipMnemonic,
                containerColor = palette.canvasAlt,
                contentColor = palette.inkSecondary,
                borderColor = Color.Transparent,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
            ) {
                Text(
                    text = "Skip",
                    color = palette.inkSecondary,
                    style = KanaType.headline,
                )
            }
            SpringKeycap(
                onClick = { onSaveMnemonic(charId, session.mnemonicDraft.trim()) },
                enabled = session.mnemonicDraft.isNotBlank() && charId.isNotBlank(),
                containerColor = palette.vermilion,
                contentColor = Color.White,
                borderColor = Color.Transparent,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .weight(1.4f)
                    .height(54.dp),
            ) {
                Text(
                    text = "Save note",
                    color = Color.White,
                    style = KanaType.headline,
                )
            }
        }
    }
}
