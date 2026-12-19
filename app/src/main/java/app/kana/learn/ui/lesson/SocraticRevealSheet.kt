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
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.art.AnimalMood
import app.kana.learn.ui.art.LookalikeHookArtForGlyph
import app.kana.learn.ui.art.MarkerAnimal
import app.kana.learn.ui.art.MarkerAnimalRig
import app.kana.learn.ui.art.lookalikeClusterForGlyph
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.LookalikeStrokeCanvas
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.studyGlyphFontFamily

/**
 * Kana-only Socratic lookalike reveal sheet (2-option distinguishing feature check ->
 * side-by-side LookalikeStrokeCanvas + LookalikeHookArtForGlyph + thinking Tanuki).
 * Strictly guards LookalikeStrokeCanvas so non-Kana JLPT questions can NEVER trigger it.
 */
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
        modifier = modifier.fillMaxSize().background(Color(0xB8000000)),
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
                when (session.phase) {
                    AnswerPhase.SOCRATIC_PROBE -> SocraticProbeBody(question, onAnswerSocratic)
                    AnswerPhase.MNEMONIC_PROMPT -> MnemonicPromptBody(session, question, onMnemonicDraftChange, onSaveMnemonic, onSkipMnemonic)
                    else -> RevealedKanaLookalikeBody(session, question, slowMode, onContinue, onPlayAudio)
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
    val innerRadius = concentricRadius(24.dp, 12.dp)

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(innerRadius))
                    .background(palette.elevatedL2)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(question.explainJp.ifBlank { question.heroGlyph }, color = palette.inkPrimary, fontFamily = glyphFont, fontWeight = FontWeight.Bold, fontSize = 52.sp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Look closely first", color = palette.vermilion, style = KanaType.footnote)
                Text(probe.question, color = palette.inkPrimary, style = KanaType.headline)
            }
            MarkerAnimalRig(MarkerAnimal.TANUKI, mood = AnimalMood.THINKING, size = 52.dp, contentDescription = "Tanuki thinking")
        }

        ordered.forEach { (label, isCorrectFeature) ->
            val intSrc = remember { MutableInteractionSource() }
            val pressed by intSrc.collectIsPressedAsState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .iosPressScale(pressed = pressed)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.elevatedL2)
                    .clickable(interactionSource = intSrc, indication = null, role = Role.Button) { onAnswerSocratic(isCorrectFeature) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(label, color = palette.inkPrimary, style = KanaType.body, textAlign = TextAlign.Start, modifier = Modifier.weight(1f))
                Icon(KanaIcons.ChevronRight, null, tint = palette.inkMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun RevealedKanaLookalikeBody(
    session: LessonSessionState,
    question: LessonQuestion,
    slowMode: Boolean,
    onContinue: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val expected = cleanPunctuation(question.explainJp.ifBlank { question.heroGlyph })
    val picked = session.pickedCharGlyph?.let(::cleanPunctuation)
    // STRICT P0 GUARD: LookalikeStrokeCanvas renders ONLY for true 1-2 char Kana lookalike misses.
    val canShowStrokeCanvas = question.isKanaLookalike &&
        !picked.isNullOrBlank() &&
        picked.length <= 2 &&
        expected.length <= 2 &&
        picked != expected
    val hookCluster = remember(expected, picked, question.isKanaLookalike) {
        if (!question.isKanaLookalike) null else lookalikeClusterForGlyph(expected) ?: picked?.let(::lookalikeClusterForGlyph)
    }

    val pickedReading = remember(question.options, session.selectedOptionId, picked) {
        val opt = question.options.firstOrNull { it.id == session.selectedOptionId }
        val raw = opt?.subText?.ifBlank { opt.primaryText }.orEmpty()
        if (raw.isNotBlank() && raw != picked) raw else ""
    }
    val readingAns = cleanPunctuation(question.explainReading.ifBlank { question.explainEn.ifBlank { expected } })
    val headline = when {
        canShowStrokeCanvas -> "You picked $picked. This was $expected."
        session.typedInput.isNotBlank() -> "You typed \"${cleanPunctuation(session.typedInput)}\". Answer: $readingAns."
        else -> "Answer: $expected ($readingAns)."
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(headline, color = palette.inkPrimary, style = KanaType.headline, modifier = Modifier.weight(1f).padding(end = 8.dp))
            question.audioKey?.takeIf { it.isNotBlank() }?.let { key ->
                val audioInt = remember { MutableInteractionSource() }
                val audioPressed by audioInt.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .iosPressScale(pressed = audioPressed)
                        .clip(CircleShape)
                        .background(palette.vermilionSoft)
                        .clickable(interactionSource = audioInt, indication = null, role = Role.Button) { onPlayAudio(key, slowMode) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KanaIcons.Speaker, "Play answer audio", tint = palette.vermilion, modifier = Modifier.size(20.dp))
                }
            }
        }

        if (canShowStrokeCanvas) {
            val chosenGlyph = picked.orEmpty()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LookalikeTagPill(
                    text = if (pickedReading.isNotBlank()) "You picked $chosenGlyph ($pickedReading)" else "You picked $chosenGlyph",
                    bg = palette.vermilionSoft,
                    fg = palette.vermilion,
                    modifier = Modifier.weight(1f),
                )
                LookalikeTagPill(
                    text = if (question.explainReading.isNotBlank()) "This was $expected (${question.explainReading})" else "This was $expected",
                    bg = palette.matchaSoft,
                    fg = palette.matcha,
                    modifier = Modifier.weight(1f),
                )
            }
            LookalikeStrokeCanvas(
                leftGlyph = chosenGlyph,
                rightGlyph = expected,
                accentLeft = palette.vermilion,
                accentRight = palette.matcha,
                highlightCue = "",
                height = 144.dp,
            )
        }

        if (hookCluster != null) {
            LookalikeHookArtForGlyph(glyph = expected, compact = true, modifier = Modifier.fillMaxWidth())
        }

        val cue = question.socraticProbe?.visualCue?.ifBlank { null }
            ?: question.nuanceNote.ifBlank { null }
            ?: question.explainNote.ifBlank { null }
        if (cue != null) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.elevatedL2).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MarkerAnimalRig(MarkerAnimal.TANUKI, mood = AnimalMood.THINKING, size = 46.dp, contentDescription = "Tanuki visual hint")
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("What to look for", color = palette.ankiNewBlue, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold))
                    Text(cue, color = palette.inkPrimary, style = KanaType.subhead)
                }
            }
        }
        SheetPillCta("Got it", palette.vermilion, Color.White, onContinue, Modifier.fillMaxWidth())
    }
}

@Composable
private fun LookalikeTagPill(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Box(modifier = modifier.clip(CircleShape).background(bg).padding(horizontal = 10.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
        Text(text, color = fg, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SheetPillCta(
    label: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val intSrc = remember { MutableInteractionSource() }
    val pressed by intSrc.collectIsPressedAsState()
    Box(
        modifier = modifier
            .height(52.dp)
            .iosPressScale(pressed = pressed && enabled)
            .clip(CircleShape)
            .background(if (enabled) bg else bg.copy(alpha = 0.42f))
            .clickable(enabled = enabled, interactionSource = intSrc, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = fg, style = KanaType.headline) }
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
        Text("Missed $glyph three times today", color = palette.vermilion, style = KanaType.headline)
        Text("Write your own memory hook for $glyph (${question.explainReading}). Personal notes stay on this device.", color = palette.inkSecondary, style = KanaType.subhead)
        OutlinedTextField(
            value = session.mnemonicDraft,
            onValueChange = onMnemonicDraftChange,
            maxLines = 3,
            textStyle = KanaType.body.copy(color = palette.inkPrimary),
            placeholder = { Text("What visual detail makes $glyph stick?", color = palette.inkMuted, style = KanaType.subhead) },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = palette.elevatedL2, unfocusedContainerColor = palette.elevatedL2,
                focusedBorderColor = palette.vermilion, unfocusedBorderColor = Color.Transparent,
                focusedTextColor = palette.inkPrimary, unfocusedTextColor = palette.inkPrimary, cursorColor = palette.vermilion,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SheetPillCta("Skip", palette.elevatedL2, palette.inkSecondary, onSkipMnemonic, Modifier.weight(1f))
            SheetPillCta("Save note", palette.vermilion, Color.White, { onSaveMnemonic(charId, session.mnemonicDraft.trim()) }, Modifier.weight(1.4f), enabled = session.mnemonicDraft.isNotBlank() && charId.isNotBlank())
        }
    }
}

private fun cleanPunctuation(raw: String): String = raw.trim().trimEnd('.', '!', '?', '。', '！', '？')
