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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.LessonQuestion
import app.kana.learn.ui.art.AnimalMood
import app.kana.learn.ui.art.LookalikeHookArtForGlyph
import app.kana.learn.ui.art.MarkerAnimal
import app.kana.learn.ui.art.MarkerAnimalRig
import app.kana.learn.ui.art.lookalikeClusterForGlyph
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.CardDealContainer
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily

/**
 * Anki Encoding Card shown BEFORE testing unseen Kana, Kanji, Vocab, or Grammar items.
 * Auto-plays studio Japanese MP3 on appear and pairs a pure OLED/Warm-Paper 20dp plate
 * with concentric 8dp inner hook cards and a subtle living 2D marker companion.
 */
@Composable
internal fun StudyIntroCard(
    question: LessonQuestion,
    slowMode: Boolean,
    audioAutoPlay: Boolean,
    onPlayAudio: (audioKey: String, slow: Boolean) -> Unit,
    onAcknowledgeIntro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val isKana = question.isKanaLookalike || question.targetCharId != null
    val isGrammar = question.grammarBadge.isNotBlank() ||
        question.introHookLabel.contains("Grammar", ignoreCase = true)
    val heroText = question.heroGlyph.ifBlank { question.targetWord }
    val readingText = question.targetReading.ifBlank { question.subPrompt }
    val meaningText = question.targetMeaning.ifBlank { question.explainEn }
    val showMeaning = meaningText.isNotBlank() && !meaningText.trim().equals(readingText.trim(), ignoreCase = true)
    val hookNote = question.nuanceNote.ifBlank {
        question.strokeHookCue.ifBlank {
            question.explainNote.ifBlank { "Encode the shape and sound before your first recall." }
        }
    }
    val hookCluster = remember(heroText, isKana) { if (isKana) lookalikeClusterForGlyph(heroText) else null }
    val formationLines = remember(isGrammar, readingText) { if (isGrammar) splitContrastFormation(readingText) else emptyList() }
    val mascot = if (isKana || isGrammar) MarkerAnimal.TANUKI else MarkerAnimal.SHIBA

    LaunchedEffect(question.id) {
        val key = question.audioKey
        if (audioAutoPlay && !key.isNullOrBlank()) onPlayAudio(key, slowMode)
    }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CardDealContainer(cardKey = question.id, modifier = Modifier.weight(1f).fillMaxWidth()) {
            StudyPlate(
                elevated = false,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IntroHeaderRow(
                        hookLabel = question.introHookLabel.ifBlank { question.promptLabel },
                        audioKey = question.audioKey,
                        slowMode = slowMode,
                        onPlayAudio = onPlayAudio,
                    )

                    IntroHeroBlock(
                        heroText = heroText,
                        readingText = if (isGrammar) "" else readingText,
                        meaningText = if (showMeaning) meaningText else "",
                        isGrammar = isGrammar,
                        glyphFont = glyphFont,
                    )

                    if (formationLines.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.elevatedL2)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("Formation", color = palette.ankiNewBlue, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold))
                            formationLines.forEach { line ->
                                Text(line, color = palette.inkPrimary, style = KanaType.subhead.copy(fontWeight = FontWeight.Medium))
                            }
                        }
                    }

                    if (hookCluster != null) {
                        LookalikeHookArtForGlyph(glyph = heroText, compact = true, modifier = Modifier.fillMaxWidth())
                    }

                    // Concentric 8dp memory hook card with subtle living 48dp companion
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.elevatedL2)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MarkerAnimalRig(animal = mascot, mood = AnimalMood.IDLE, size = 48.dp, contentDescription = "Study companion")
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isKana) "Memory hook" else "Study note",
                                color = palette.vermilion,
                                style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(text = hookNote, color = palette.inkPrimary, style = KanaType.subhead)
                        }
                    }

                    if (question.exampleJp.isNotBlank()) {
                        IntroExampleTile(
                            exampleJp = question.exampleJp,
                            exampleReading = question.exampleReading,
                            exampleEn = question.exampleEn,
                            audioKey = question.sentenceAudio ?: question.exampleJp,
                            slowMode = slowMode,
                            onPlayAudio = onPlayAudio,
                        )
                    }
                }
            }
        }

        val ctaInteraction = remember { MutableInteractionSource() }
        val ctaPressed by ctaInteraction.collectIsPressedAsState()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .iosPressScale(pressed = ctaPressed)
                .clip(CircleShape)
                .background(palette.vermilion)
                .clickable(interactionSource = ctaInteraction, indication = null, role = Role.Button, onClick = onAcknowledgeIntro),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "Got it", color = Color.White, style = KanaType.headline)
        }
    }
}

@Composable
private fun IntroHeaderRow(
    hookLabel: String,
    audioKey: String?,
    slowMode: Boolean,
    onPlayAudio: (String, Boolean) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(palette.vermilionSoft)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(hookLabel, color = palette.vermilion, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
        if (!audioKey.isNullOrBlank()) {
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .iosPressScale(pressed = pressed)
                    .clip(CircleShape)
                    .background(palette.elevatedL2)
                    .clickable(interactionSource = interaction, indication = null, role = Role.Button) { onPlayAudio(audioKey, slowMode) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(KanaIcons.Speaker, contentDescription = "Play pronunciation", tint = palette.inkPrimary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun IntroHeroBlock(
    heroText: String,
    readingText: String,
    meaningText: String,
    isGrammar: Boolean,
    glyphFont: FontFamily,
) {
    val palette = KanaThemeTokens.palette
    val isSingleOrPair = heroText.length <= 2 && !isGrammar
    val heroSize = when {
        isSingleOrPair && heroText.length == 1 -> 98.sp
        isSingleOrPair -> 84.sp
        heroText.length <= 5 -> 46.sp
        else -> 36.sp
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = heroText,
            color = palette.inkPrimary,
            fontFamily = glyphFont,
            fontWeight = FontWeight.Bold,
            fontSize = heroSize,
            lineHeight = (heroSize.value * 1.12f).sp,
            textAlign = TextAlign.Center,
        )
        if (readingText.isNotBlank()) {
            Text(
                text = readingText,
                color = palette.vermilion,
                style = KanaType.title3.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
        }
        if (meaningText.isNotBlank()) {
            Text(text = meaningText, color = palette.inkSecondary, style = KanaType.headline, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun IntroExampleTile(
    exampleJp: String,
    exampleReading: String,
    exampleEn: String,
    audioKey: String,
    slowMode: Boolean,
    onPlayAudio: (String, Boolean) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val rubyRaw = remember(exampleJp, exampleReading) { buildInlineKanjiRuby(exampleJp, exampleReading) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(palette.elevatedL2)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("In context", color = palette.ankiReviewGreen, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold))
                FuriganaText(raw = rubyRaw, showFurigana = true, fontSize = 17.sp, color = palette.inkPrimary)
                if (exampleReading.isNotBlank() && !rubyRaw.contains("[") && exampleReading != exampleJp) {
                    Text(exampleReading, color = palette.inkMuted, style = KanaType.footnote.copy(fontWeight = FontWeight.Normal))
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .iosPressScale(pressed = pressed)
                    .clip(CircleShape)
                    .background(palette.vermilionSoft)
                    .clickable(interactionSource = interaction, indication = null, role = Role.Button) { onPlayAudio(audioKey, slowMode) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(KanaIcons.Speaker, contentDescription = "Play example audio", tint = palette.vermilion, modifier = Modifier.size(20.dp))
            }
        }
        if (exampleEn.isNotBlank()) {
            HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
            Text(text = exampleEn, color = palette.inkSecondary, style = KanaType.subhead)
        }
    }
}
