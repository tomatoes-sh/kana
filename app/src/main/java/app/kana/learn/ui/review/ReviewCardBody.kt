package app.kana.learn.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.CardFlag
import app.kana.learn.model.SrsCard
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.extractReadingFromRuby
import app.kana.learn.ui.components.stripFuriganaTags
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lesson.buildInlineKanjiRuby
import app.kana.learn.ui.theme.KanaPalette
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily

@Composable
internal fun ReviewFlashcardPlate(
    card: SrsCard,
    isRevealed: Boolean,
    showFurigana: Boolean,
    slowMode: Boolean,
    onTapReveal: () -> Unit,
    onPlayWordAudio: (String) -> Unit,
    onPlaySentenceAudio: (String) -> Unit,
    onToggleSlow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val handwriting = LocalHandwritingFont.current
    val glyphFont = studyGlyphFontFamily(handwriting)
    val flag = CardFlag.entries.firstOrNull { it.code == card.flag } ?: CardFlag.NONE

    val frontRaw = remember(card.frontText, card.readingText) {
        when {
            card.frontText.contains("[") -> card.frontText
            card.readingText.contains("[") -> card.readingText
            card.readingText.isNotBlank() && card.readingText != card.frontText ->
                buildInlineKanjiRuby(card.frontText, card.readingText)
            else -> card.frontText
        }
    }
    val exampleRaw = remember(card.exampleJp, card.exampleReading) {
        when {
            card.exampleJp.contains("[") -> card.exampleJp
            card.exampleReading.contains("[") -> card.exampleReading
            card.exampleReading.isNotBlank() && card.exampleReading != card.exampleJp ->
                buildInlineKanjiRuby(card.exampleJp, card.exampleReading)
            else -> card.exampleJp
        }
    }
    val displayReading = remember(card.readingText) { extractReadingFromRuby(card.readingText) }
    val plainFront = remember(card.frontText) { stripFuriganaTags(card.frontText) }

    val isSingleOrShort = card.frontText.length <= 2

    StudyPlate(
        elevated = true,
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .fillMaxSize()
            .clickable(enabled = !isRevealed, onClick = onTapReveal),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle flag ribbon indicator along top-right edge when flagged
            if (flag != CardFlag.NONE) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 22.dp)
                        .size(width = 16.dp, height = 28.dp)
                        .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                        .background(flagTintColor(flag, palette)),
                )
            }

            // Leech tag in top-left if card has 4+ lapses
            if (card.isLeech) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.vermilionSoft)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Leech",
                        color = palette.vermilion,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (isRevealed) Arrangement.Top else Arrangement.Center,
            ) {
                if (isRevealed) {
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // High-contrast hero kana/kanji/word front
                if (isSingleOrShort && !frontRaw.contains("[")) {
                    Text(
                        text = card.frontText,
                        color = palette.inkPrimary,
                        fontFamily = glyphFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isRevealed) 76.sp else 112.sp,
                        lineHeight = if (isRevealed) 84.sp else 120.sp,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    FuriganaText(
                        raw = frontRaw,
                        showFurigana = showFurigana && isRevealed,
                        fontSize = when {
                            card.frontText.length <= 4 -> if (isRevealed) 44.sp else 54.sp
                            card.frontText.length <= 10 -> 32.sp
                            else -> 24.sp
                        },
                        color = palette.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        centerAligned = true,
                    )
                }

                // Studio word audio orb + 0.75x toggle chip
                if (card.wordAudio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AudioOrbButton(
                            label = "Word",
                            onClick = { onPlayWordAudio(card.wordAudio) },
                        )
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(if (slowMode) palette.vermilionSoft else palette.canvasAlt)
                                .border(
                                    width = 1.dp,
                                    color = if (slowMode) palette.vermilion else palette.studyPlateBorder,
                                    shape = CircleShape,
                                )
                                .clickable(onClick = onToggleSlow)
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "0.75x",
                                color = if (slowMode) palette.vermilion else palette.inkSecondary,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                }

                if (isRevealed) {
                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = palette.divider)
                    Spacer(modifier = Modifier.height(16.dp))

                    if (displayReading.isNotBlank() && displayReading != plainFront) {
                        Text(
                            text = displayReading,
                            color = palette.indigo,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    Text(
                        text = card.backText,
                        color = palette.inkPrimary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        lineHeight = 29.sp,
                        textAlign = TextAlign.Center,
                    )

                    if (card.exampleJp.isNotBlank()) {
                        Spacer(modifier = Modifier.height(18.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.canvasAlt)
                                .border(1.dp, palette.studyPlateBorder, RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    FuriganaText(
                                        raw = exampleRaw,
                                        showFurigana = showFurigana,
                                        fontSize = 16.5.sp,
                                        color = palette.inkPrimary,
                                    )
                                }
                                if (card.sentenceAudio.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(palette.indigoSoft)
                                            .border(1.dp, palette.indigo.copy(alpha = 0.35f), CircleShape)
                                            .clickable { onPlaySentenceAudio(card.sentenceAudio) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = KanaIcons.Speaker,
                                            contentDescription = "Play sentence audio",
                                            tint = palette.indigo,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                            if (card.exampleEn.isNotBlank()) {
                                Text(
                                    text = card.exampleEn,
                                    color = palette.inkSecondary,
                                    fontFamily = ZenKakuFamily,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioOrbButton(
    label: String,
    onClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(palette.vermilionSoft)
            .border(1.dp, palette.vermilion.copy(alpha = 0.4f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(
            imageVector = KanaIcons.Speaker,
            contentDescription = "Play $label audio",
            tint = palette.vermilion,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            color = palette.vermilion,
            fontFamily = ZenMaruFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
        )
    }
}

internal fun flagTintColor(flag: CardFlag, palette: KanaPalette): Color = when (flag) {
    CardFlag.RED -> palette.vermilion
    CardFlag.ORANGE -> palette.amber
    CardFlag.GREEN -> palette.matcha
    CardFlag.BLUE -> palette.indigo
    CardFlag.NONE -> palette.inkMuted.copy(alpha = 0.35f)
}
