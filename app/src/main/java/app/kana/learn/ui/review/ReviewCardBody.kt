package app.kana.learn.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.CardFlag
import app.kana.learn.model.SrsCard
import app.kana.learn.ui.components.FlipCard3D
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.components.extractReadingFromRuby
import app.kana.learn.ui.components.stripFuriganaTags
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lesson.buildInlineKanjiRuby
import app.kana.learn.ui.theme.KanaPalette
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tabular

@Composable
internal fun ReviewFlashcardPlate(
    card: SrsCard,
    isRevealed: Boolean,
    showFurigana: Boolean,
    slowMode: Boolean,
    stageBadge: String,
    activeQueueBucket: String,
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
    val isSingleOrShort = plainFront.length <= 2

    val (badgeBg, badgeFg) = remember(activeQueueBucket, palette) {
        when (activeQueueBucket) {
            "new" -> palette.ankiNewBlueSoft to palette.ankiNewBlue
            "learning" -> palette.ankiLearnRedSoft to palette.ankiLearnRed
            else -> palette.ankiReviewGreenSoft to palette.ankiReviewGreen
        }
    }

    FlipCard3D(
        flipped = isRevealed,
        cornerRadius = 24.dp,
        onClick = if (!isRevealed) onTapReveal else null,
        modifier = modifier.fillMaxSize(),
        front = {
            FlashcardFrontFace(
                card = card,
                plainFront = plainFront,
                isSingleOrShort = isSingleOrShort,
                glyphFont = glyphFont,
                flag = flag,
                stageBadge = stageBadge,
                badgeBg = badgeBg,
                badgeFg = badgeFg,
                slowMode = slowMode,
                onPlayWordAudio = onPlayWordAudio,
                onToggleSlow = onToggleSlow,
            )
        },
        back = {
            FlashcardBackFace(
                card = card,
                frontRaw = frontRaw,
                exampleRaw = exampleRaw,
                plainFront = plainFront,
                displayReading = displayReading,
                isSingleOrShort = isSingleOrShort,
                showFurigana = showFurigana,
                glyphFont = glyphFont,
                flag = flag,
                stageBadge = stageBadge,
                badgeBg = badgeBg,
                badgeFg = badgeFg,
                slowMode = slowMode,
                onPlayWordAudio = onPlayWordAudio,
                onPlaySentenceAudio = onPlaySentenceAudio,
                onToggleSlow = onToggleSlow,
            )
        },
    )
}

@Composable
private fun FlashcardFrontFace(
    card: SrsCard,
    plainFront: String,
    isSingleOrShort: Boolean,
    glyphFont: androidx.compose.ui.text.font.FontFamily,
    flag: CardFlag,
    stageBadge: String,
    badgeBg: Color,
    badgeFg: Color,
    slowMode: Boolean,
    onPlayWordAudio: (String) -> Unit,
    onToggleSlow: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    StudyPlate(
        elevated = false,
        cornerRadius = 24.dp,
        borderColor = Color.Transparent,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CardTopChrome(
                stageBadge = stageBadge,
                badgeBg = badgeBg,
                badgeFg = badgeFg,
                isLeech = card.isLeech,
                flag = flag,
                palette = palette,
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                // High-contrast 104sp hero kana / 48sp word with zero furigana spoiler
                if (isSingleOrShort) {
                    Text(
                        text = plainFront,
                        color = palette.inkPrimary,
                        fontFamily = glyphFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 104.sp,
                        lineHeight = 114.sp,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Text(
                        text = plainFront,
                        color = palette.inkPrimary,
                        fontFamily = glyphFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = when {
                            plainFront.length <= 5 -> 48.sp
                            plainFront.length <= 10 -> 34.sp
                            else -> 26.sp
                        },
                        lineHeight = when {
                            plainFront.length <= 5 -> 58.sp
                            plainFront.length <= 10 -> 44.sp
                            else -> 34.sp
                        },
                        textAlign = TextAlign.Center,
                    )
                }

                if (card.wordAudio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(20.dp))
                    WordAudioControlsRow(
                        slowMode = slowMode,
                        onPlayWordAudio = { onPlayWordAudio(card.wordAudio) },
                        onToggleSlow = onToggleSlow,
                    )
                }
            }

            Text(
                text = "Tap card to flip",
                color = palette.inkMuted,
                style = KanaType.footnote,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp),
            )
        }
    }
}

@Composable
private fun FlashcardBackFace(
    card: SrsCard,
    frontRaw: String,
    exampleRaw: String,
    plainFront: String,
    displayReading: String,
    isSingleOrShort: Boolean,
    showFurigana: Boolean,
    glyphFont: androidx.compose.ui.text.font.FontFamily,
    flag: CardFlag,
    stageBadge: String,
    badgeBg: Color,
    badgeFg: Color,
    slowMode: Boolean,
    onPlayWordAudio: (String) -> Unit,
    onPlaySentenceAudio: (String) -> Unit,
    onToggleSlow: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val innerRadius = concentricRadius(24.dp, 12.dp)

    StudyPlate(
        elevated = false,
        cornerRadius = 24.dp,
        borderColor = Color.Transparent,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CardTopChrome(
                stageBadge = stageBadge,
                badgeBg = badgeBg,
                badgeFg = badgeFg,
                isLeech = card.isLeech,
                flag = flag,
                palette = palette,
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Textbook kanji-only ruby furigana header
                if (isSingleOrShort && !frontRaw.contains("[")) {
                    Text(
                        text = plainFront,
                        color = palette.inkPrimary,
                        fontFamily = glyphFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 68.sp,
                        lineHeight = 76.sp,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    FuriganaText(
                        raw = frontRaw,
                        showFurigana = showFurigana,
                        fontSize = when {
                            plainFront.length <= 4 -> 42.sp
                            plainFront.length <= 10 -> 30.sp
                            else -> 24.sp
                        },
                        color = palette.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        centerAligned = true,
                    )
                }

                if (card.wordAudio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    WordAudioControlsRow(
                        slowMode = slowMode,
                        onPlayWordAudio = { onPlayWordAudio(card.wordAudio) },
                        onToggleSlow = onToggleSlow,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
                Spacer(modifier = Modifier.height(16.dp))

                if (displayReading.isNotBlank() && displayReading != plainFront) {
                    Text(
                        text = displayReading,
                        color = palette.ankiNewBlue,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Text(
                    text = card.backText,
                    color = palette.inkPrimary,
                    style = KanaType.title2,
                    textAlign = TextAlign.Center,
                )

                if (card.exampleJp.isNotBlank()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(innerRadius))
                            .background(palette.canvasAlt)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                FuriganaText(
                                    raw = exampleRaw,
                                    showFurigana = showFurigana,
                                    fontSize = 17.sp,
                                    color = palette.inkPrimary,
                                )
                            }
                            if (card.sentenceAudio.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(palette.ankiNewBlueSoft)
                                        .clickable(
                                            role = Role.Button,
                                            onClick = { onPlaySentenceAudio(card.sentenceAudio) },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = KanaIcons.Speaker,
                                        contentDescription = "Play sentence audio",
                                        tint = palette.ankiNewBlue,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        if (card.exampleEn.isNotBlank()) {
                            Text(
                                text = card.exampleEn,
                                color = palette.inkSecondary,
                                style = KanaType.subhead,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardTopChrome(
    stageBadge: String,
    badgeBg: Color,
    badgeFg: Color,
    isLeech: Boolean,
    flag: CardFlag,
    palette: KanaPalette,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 20.dp, top = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (stageBadge.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeBg)
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = stageBadge,
                        color = badgeFg,
                        style = KanaType.caption1.copy(fontWeight = FontWeight.Bold).tabular(),
                    )
                }
            }
            if (isLeech) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.ankiLearnRedSoft)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "Leech",
                        color = palette.ankiLearnRed,
                        style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }

        if (flag != CardFlag.NONE) {
            Box(
                modifier = Modifier
                    .size(width = 16.dp, height = 26.dp)
                    .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                    .background(flagTintColor(flag, palette)),
            )
        }
    }
}

@Composable
private fun WordAudioControlsRow(
    slowMode: Boolean,
    onPlayWordAudio: () -> Unit,
    onToggleSlow: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(CircleShape)
                .background(palette.vermilionSoft)
                .clickable(role = Role.Button, onClick = onPlayWordAudio)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = KanaIcons.Speaker,
                contentDescription = "Play word audio",
                tint = palette.vermilion,
                modifier = Modifier.size(19.dp),
            )
            Text(
                text = "Word",
                color = palette.vermilion,
                style = KanaType.footnote.copy(fontWeight = FontWeight.Bold),
            )
        }

        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(CircleShape)
                .background(if (slowMode) palette.vermilionSoft else palette.canvasAlt)
                .clickable(role = Role.Button, onClick = onToggleSlow)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "0.75x",
                color = if (slowMode) palette.vermilion else palette.inkSecondary,
                style = KanaType.footnote.copy(fontWeight = FontWeight.Bold).tabular(),
            )
        }
    }
}

internal fun flagTintColor(flag: CardFlag, palette: KanaPalette): Color = when (flag) {
    CardFlag.RED -> palette.ankiLearnRed
    CardFlag.ORANGE -> palette.amber
    CardFlag.GREEN -> palette.ankiReviewGreen
    CardFlag.BLUE -> palette.ankiNewBlue
    CardFlag.NONE -> palette.inkMuted.copy(alpha = 0.35f)
}
