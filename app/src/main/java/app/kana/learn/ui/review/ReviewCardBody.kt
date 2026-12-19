package app.kana.learn.ui.review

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.CardFlag
import app.kana.learn.model.SrsCard
import app.kana.learn.ui.components.*
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lesson.buildInlineKanjiRuby
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*

private data class CardFaceChrome(
    val card: SrsCard,
    val plainFront: String,
    val isRecall: Boolean,
    val glyphFont: FontFamily,
    val flag: CardFlag,
    val stageBadge: String,
    val badgeBg: Color,
    val badgeFg: Color,
    val audioPillLabel: String,
    val slowMode: Boolean,
)

@Composable
internal fun ReviewFlashcardPlate(
    card: SrsCard,
    isRevealed: Boolean,
    showFurigana: Boolean,
    slowMode: Boolean,
    stageBadge: String,
    activeQueueBucket: String,
    hideFlipHint: Boolean = false,
    onTapReveal: () -> Unit,
    onPlayWordAudio: (String) -> Unit,
    onPlaySentenceAudio: (String) -> Unit,
    onToggleSlow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val flag = CardFlag.entries.firstOrNull { it.code == card.flag } ?: CardFlag.NONE
    val isRecall = card.isProductionCard || card.cardDirection == SrsCard.DIRECTION_RECALL
    val plainFront = remember(card.frontText) { stripFuriganaTags(card.frontText).trim() }
    val displayReading = remember(card.readingText) { extractReadingFromRuby(card.readingText).trim() }
    val audioPillLabel = if (card.deckId == "kana" && (card.frontText.trim().length <= 2 || card.backText.trim().length <= 2)) "Sound" else "Word"
    val frontRaw = remember(card.frontText, card.readingText, isRecall) {
        when {
            isRecall -> plainFront
            card.frontText.contains("[") -> card.frontText
            card.readingText.contains("[") -> card.readingText
            card.readingText.isNotBlank() && card.readingText != card.frontText -> buildInlineKanjiRuby(card.frontText, card.readingText)
            else -> card.frontText
        }
    }
    val exampleRaw = remember(card.exampleJp, card.exampleReading) {
        when {
            card.exampleJp.contains("[") -> card.exampleJp
            card.exampleReading.contains("[") -> card.exampleReading
            card.exampleReading.isNotBlank() && card.exampleReading != card.exampleJp -> buildInlineKanjiRuby(card.exampleJp, card.exampleReading)
            else -> card.exampleJp
        }
    }
    val (badgeBg, badgeFg) = remember(activeQueueBucket, palette) {
        when (activeQueueBucket) {
            "new" -> palette.ankiNewBlueSoft to palette.ankiNewBlue
            "learning" -> palette.ankiLearnRedSoft to palette.ankiLearnRed
            else -> palette.ankiReviewGreenSoft to palette.ankiReviewGreen
        }
    }
    val chrome = CardFaceChrome(card, plainFront, isRecall, glyphFont, flag, stageBadge, badgeBg, badgeFg, audioPillLabel, slowMode)

    FlipCard3D(
        flipped = isRevealed,
        cornerRadius = 24.dp,
        onClick = if (!isRevealed) onTapReveal else null,
        modifier = modifier.fillMaxSize(),
        front = { FlashcardFrontFace(chrome, hideFlipHint, onPlayWordAudio, onToggleSlow) },
        back = { FlashcardBackFace(chrome, frontRaw, exampleRaw, displayReading, showFurigana, onPlayWordAudio, onPlaySentenceAudio, onToggleSlow) },
    )
}

@Composable
private fun FlashcardFrontFace(
    chrome: CardFaceChrome,
    hideFlipHint: Boolean,
    onPlayWordAudio: (String) -> Unit,
    onToggleSlow: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    StudyPlate(elevated = false, cornerRadius = 24.dp, borderColor = Color.Transparent, contentPadding = PaddingValues(0.dp), modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            CardTopChrome(chrome, palette)
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 62.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val heroSize = when {
                    !chrome.isRecall && chrome.plainFront.length <= 2 -> 104.sp
                    !chrome.isRecall && chrome.plainFront.length <= 5 -> 48.sp
                    !chrome.isRecall && chrome.plainFront.length <= 10 -> 34.sp
                    chrome.isRecall && chrome.plainFront.length <= 10 -> 38.sp
                    chrome.isRecall && chrome.plainFront.length <= 24 -> 28.sp
                    else -> 24.sp
                }
                Text(
                    text = chrome.plainFront,
                    color = palette.inkPrimary,
                    fontFamily = if (chrome.isRecall) ZenMaruFamily else chrome.glyphFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = heroSize,
                    lineHeight = (heroSize.value + 10f).sp,
                    textAlign = TextAlign.Center,
                )
                if (chrome.card.wordAudio.isNotBlank()) {
                    Spacer(Modifier.height(20.dp))
                    WordAudioControlsRow(chrome.audioPillLabel, chrome.slowMode, { onPlayWordAudio(chrome.card.wordAudio) }, onToggleSlow)
                }
            }
            if (!hideFlipHint) {
                Text("Tap card to flip", color = palette.inkMuted, style = KanaType.footnote, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp))
            }
        }
    }
}

@Composable
private fun FlashcardBackFace(
    chrome: CardFaceChrome,
    frontRaw: String,
    exampleRaw: String,
    displayReading: String,
    showFurigana: Boolean,
    onPlayWordAudio: (String) -> Unit,
    onPlaySentenceAudio: (String) -> Unit,
    onToggleSlow: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val card = chrome.card
    val innerRadius = concentricRadius(24.dp, 12.dp)
    val backTrimmed = card.backText.trim()
    val readingMatchesBack = card.readingText.trim().equals(backTrimmed, ignoreCase = true) ||
        displayReading.equals(backTrimmed, ignoreCase = true)
    val showDistinctReading = displayReading.isNotBlank() && !readingMatchesBack && !displayReading.equals(chrome.plainFront, ignoreCase = true)

    StudyPlate(elevated = false, cornerRadius = 24.dp, borderColor = Color.Transparent, contentPadding = PaddingValues(0.dp), modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            CardTopChrome(chrome, palette)
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 62.dp, bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (chrome.isRecall) {
                    Text(chrome.plainFront, color = palette.inkSecondary, style = KanaType.headline, textAlign = TextAlign.Center)
                } else if (chrome.plainFront.length <= 2 && !frontRaw.contains("[")) {
                    Text(chrome.plainFront, color = palette.inkPrimary, fontFamily = chrome.glyphFont, fontWeight = FontWeight.Bold, fontSize = 68.sp, lineHeight = 76.sp, textAlign = TextAlign.Center)
                } else {
                    val fSize = when {
                        chrome.plainFront.length <= 4 -> 42.sp
                        chrome.plainFront.length <= 10 -> 30.sp
                        else -> 24.sp
                    }
                    FuriganaText(raw = frontRaw, showFurigana = showFurigana, fontSize = fSize, color = palette.inkPrimary, fontWeight = FontWeight.Bold, centerAligned = true)
                }

                if (card.wordAudio.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    WordAudioControlsRow(chrome.audioPillLabel, chrome.slowMode, { onPlayWordAudio(card.wordAudio) }, onToggleSlow)
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
                Spacer(Modifier.height(16.dp))

                if (chrome.isRecall) {
                    val targetSize = when {
                        backTrimmed.length <= 2 -> 76.sp
                        backTrimmed.length <= 6 -> 40.sp
                        else -> 28.sp
                    }
                    Text(backTrimmed, color = palette.inkPrimary, fontFamily = chrome.glyphFont, fontWeight = FontWeight.Bold, fontSize = targetSize, lineHeight = (targetSize.value + 10f).sp, textAlign = TextAlign.Center)
                    if (showDistinctReading) {
                        Spacer(Modifier.height(6.dp))
                        Text(displayReading, color = palette.ankiNewBlue, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp, textAlign = TextAlign.Center)
                    }
                } else {
                    if (showDistinctReading) {
                        Text(displayReading, color = palette.ankiNewBlue, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(backTrimmed, color = palette.inkPrimary, style = KanaType.title2, textAlign = TextAlign.Center)
                }

                if (card.exampleJp.isNotBlank()) {
                    Spacer(Modifier.height(18.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(innerRadius)).background(palette.canvasAlt).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.weight(1f)) { FuriganaText(raw = exampleRaw, showFurigana = showFurigana, fontSize = 17.sp, color = palette.inkPrimary) }
                            if (card.sentenceAudio.isNotBlank()) {
                                val audioInt = remember { MutableInteractionSource() }
                                val audioPressed by audioInt.collectIsPressedAsState()
                                Box(
                                    modifier = Modifier.size(48.dp).iosPressScale(pressed = audioPressed).clip(CircleShape).background(palette.ankiNewBlueSoft)
                                        .clickable(interactionSource = audioInt, indication = null, role = Role.Button) { onPlaySentenceAudio(card.sentenceAudio) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(KanaIcons.Speaker, contentDescription = "Play sentence audio", tint = palette.ankiNewBlue, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        if (card.exampleEn.isNotBlank()) Text(card.exampleEn, color = palette.inkSecondary, style = KanaType.subhead)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardTopChrome(chrome: CardFaceChrome, palette: KanaPalette) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 18.dp, top = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        FlowRow(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (chrome.stageBadge.isNotBlank()) MetaPill(chrome.stageBadge, chrome.badgeBg, chrome.badgeFg)
            MetaPill(
                text = if (chrome.isRecall) "Recall · EN->JP" else "Recognition · JP->EN",
                bg = if (chrome.isRecall) palette.indigoSoft else palette.canvasAlt,
                fg = if (chrome.isRecall) palette.indigo else palette.inkSecondary,
            )
            if (chrome.card.isLeech) MetaPill("Leech", palette.ankiLearnRedSoft, palette.ankiLearnRed)
        }
        if (chrome.flag != CardFlag.NONE) {
            Box(Modifier.size(width = 16.dp, height = 26.dp).clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)).background(flagTintColor(chrome.flag, palette)))
        }
    }
}

@Composable
private fun MetaPill(text: String, bg: Color, fg: Color) {
    Box(Modifier.clip(CircleShape).background(bg).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(text, color = fg, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold).tabular(), maxLines = 1)
    }
}

@Composable
private fun WordAudioControlsRow(pillLabel: String, slowMode: Boolean, onPlayWordAudio: () -> Unit, onToggleSlow: () -> Unit) {
    val palette = KanaThemeTokens.palette
    val playInt = remember { MutableInteractionSource() }
    val playPressed by playInt.collectIsPressedAsState()
    val slowInt = remember { MutableInteractionSource() }
    val slowPressed by slowInt.collectIsPressedAsState()

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .iosPressScale(pressed = playPressed)
                .clip(CircleShape)
                .background(palette.vermilionSoft)
                .clickable(interactionSource = playInt, indication = null, role = Role.Button, onClick = onPlayWordAudio)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(KanaIcons.Speaker, contentDescription = "Play $pillLabel audio", tint = palette.vermilion, modifier = Modifier.size(19.dp))
            Text(pillLabel, color = palette.vermilion, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold))
        }
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .iosPressScale(pressed = slowPressed)
                .clip(CircleShape)
                .background(if (slowMode) palette.vermilionSoft else palette.canvasAlt)
                .clickable(interactionSource = slowInt, indication = null, role = Role.Button, onClick = onToggleSlow)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("0.75x", color = if (slowMode) palette.vermilion else palette.inkSecondary, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold).tabular())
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
