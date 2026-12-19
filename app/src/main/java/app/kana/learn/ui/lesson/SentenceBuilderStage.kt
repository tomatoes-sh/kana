package app.kana.learn.ui.lesson

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.motion.CardDealContainer
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.studyGlyphFontFamily

/**
 * Interactive word-tile i+1 Sentence Builder stage.
 * Displays grammar badge, English prompt, and spring-animated sentence tray above,
 * with shuffled 48dp+ tactile word tiles, Clear, and "Check sentence" CTA in the thumb zone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SentenceBuilderStage(
    session: LessonSessionState,
    question: LessonQuestion,
    furiganaRevealed: Boolean,
    slowMode: Boolean,
    onTapSentenceTile: (String) -> Unit,
    onRemoveSentenceTile: (Int) -> Unit,
    onClearSentenceTiles: () -> Unit,
    onSubmitSentenceBuild: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val isAsking = session.phase == AnswerPhase.ASKING

    val bankUsedFlags = remember(question.sentenceTiles, session.assembledTiles) {
        val counts = HashMap<String, Int>()
        session.assembledTiles.forEach { t -> counts[t] = (counts[t] ?: 0) + 1 }
        question.sentenceTiles.map { tile ->
            val left = counts[tile] ?: 0
            if (left > 0) {
                counts[tile] = left - 1
                true
            } else {
                false
            }
        }
    }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CardDealContainer(cardKey = question.id, modifier = Modifier.weight(1f).fillMaxWidth()) {
            StudyPlate(
                elevated = false,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PromptHeaderTag(label = question.promptLabel, isReask = question.isReask, isSpiralReview = question.isSpiralReview)
                        if (question.grammarBadge.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.ankiNewBlueSoft)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(question.grammarBadge, color = palette.ankiNewBlue, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                            }
                        }
                    }

                    Text(text = question.heroGlyph, color = palette.inkPrimary, style = KanaType.title3)

                    if (question.subPrompt.isNotBlank()) {
                        Text(question.subPrompt, color = palette.inkSecondary, style = KanaType.footnote.copy(fontWeight = FontWeight.Normal))
                    }

                    val trayShape = RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 96.dp)
                            .clip(trayShape)
                            .background(palette.elevatedL2)
                            .border(
                                width = if (session.assembledTiles.isNotEmpty()) 1.dp else 0.5.dp,
                                color = if (session.assembledTiles.isNotEmpty()) palette.vermilion.copy(alpha = 0.35f) else palette.divider,
                                shape = trayShape,
                            )
                            .animateContentSize(animationSpec = KanaSprings.snappyOrFade(reduceMotion))
                            .padding(12.dp),
                        contentAlignment = if (session.assembledTiles.isEmpty()) Alignment.Center else Alignment.TopStart,
                    ) {
                        if (session.assembledTiles.isEmpty()) {
                            Text("Tap Japanese tiles below to assemble", color = palette.inkMuted, style = KanaType.subhead, textAlign = TextAlign.Center)
                        } else {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                session.assembledTiles.forEachIndexed { index, tile ->
                                    SentenceTileChip(
                                        text = tile,
                                        glyphFont = glyphFont,
                                        isPlacedInTray = true,
                                        enabled = isAsking,
                                        onClick = { onRemoveSentenceTile(index) },
                                    )
                                }
                            }
                        }
                    }

                    if (furiganaRevealed && question.hintReading.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.indigoSoft)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(question.hintReading, color = palette.indigo, style = KanaType.footnote)
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                question.sentenceTiles.forEachIndexed { idx, tile ->
                    if (bankUsedFlags.getOrElse(idx) { false }) {
                        SentenceTilePlaceholder(text = tile, glyphFont = glyphFont)
                    } else {
                        SentenceTileChip(
                            text = tile,
                            glyphFont = glyphFont,
                            isPlacedInTray = false,
                            enabled = isAsking,
                            onClick = { onTapSentenceTile(tile) },
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val clearInt = remember { MutableInteractionSource() }
                val clearPressed by clearInt.collectIsPressedAsState()
                val canClear = isAsking && session.assembledTiles.isNotEmpty()
                Box(
                    modifier = Modifier
                        .height(52.dp)
                        .defaultMinSize(minWidth = 88.dp)
                        .iosPressScale(pressed = clearPressed && canClear)
                        .clip(CircleShape)
                        .background(if (canClear) palette.studyPlate else palette.elevatedL2.copy(alpha = 0.6f))
                        .clickable(enabled = canClear, interactionSource = clearInt, indication = null, role = Role.Button, onClick = onClearSentenceTiles)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Clear", color = if (canClear) palette.inkPrimary else palette.inkMuted, style = KanaType.headline)
                }

                val checkInt = remember { MutableInteractionSource() }
                val checkPressed by checkInt.collectIsPressedAsState()
                val canSubmit = isAsking && session.assembledTiles.isNotEmpty()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .iosPressScale(pressed = checkPressed && canSubmit)
                        .clip(CircleShape)
                        .background(if (canSubmit) palette.vermilion else palette.vermilion.copy(alpha = 0.42f))
                        .clickable(enabled = canSubmit, interactionSource = checkInt, indication = null, role = Role.Button) {
                            (question.sentenceAudio ?: question.audioKey)?.takeIf { it.isNotBlank() }?.let { onPlayAudio(it, slowMode) }
                            onSubmitSentenceBuild()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Check sentence", color = Color.White, style = KanaType.headline)
                }
            }
        }
    }
}

@Composable
private fun SentenceTileChip(
    text: String,
    glyphFont: FontFamily,
    isPlacedInTray: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .iosPressScale(pressed = pressed && enabled)
            .clip(shape)
            .background(if (isPlacedInTray) palette.vermilionSoft else palette.studyPlate)
            .border(if (isPlacedInTray) 1.dp else 0.5.dp, if (isPlacedInTray) palette.vermilion else palette.studyPlateBorder, shape)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (isPlacedInTray) palette.vermilion else palette.inkPrimary, fontFamily = glyphFont, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

@Composable
private fun SentenceTilePlaceholder(text: String, glyphFont: FontFamily) {
    val palette = KanaThemeTokens.palette
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.wakeUnlit.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.Transparent, fontFamily = glyphFont, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}
