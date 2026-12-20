package app.kana.learn.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.kana.learn.model.CardFlag
import app.kana.learn.model.SrsCard
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.FlipCard3D
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.extractReadingFromRuby
import app.kana.learn.ui.components.stripFuriganaTags
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lesson.buildInlineKanjiRuby
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily

@Composable
internal fun ReviewFlashcardPlate(
    card: SrsCard,
    isRevealed: Boolean,
    showFurigana: Boolean,
    slowMode: Boolean,
    stageBadge: String,
    activeQueueBucket: String,
    castReaction: CastReaction = CastReaction.IDLE,
    castReactionKey: Int = 0,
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
    val audioPillLabel = if (card.deckId == "kana" && (card.frontText.trim().length <= 2 || card.backText.trim().length <= 2)) "Play sound" else "Play word"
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
    val chrome = CardFaceChrome(
        card = card,
        plainFront = plainFront,
        isRecall = isRecall,
        glyphFont = glyphFont,
        flag = flag,
        stageBadge = stageBadge,
        badgeBg = badgeBg,
        badgeFg = badgeFg,
        audioPillLabel = audioPillLabel,
        slowMode = slowMode,
        castReaction = castReaction,
        castReactionKey = castReactionKey,
    )

    FlipCard3D(
        flipped = isRevealed,
        cornerRadius = KanaRadii.sheet,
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
    StudyPlate(elevated = false, cornerRadius = KanaRadii.sheet, borderColor = Color.Transparent, contentPadding = PaddingValues(KanaSpacing.none), modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            CardTopChrome(chrome = chrome, palette = palette, showCastCompanion = false)
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = KanaSpacing.xxl, vertical = KanaSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val heroStyle = when {
                    !chrome.isRecall && chrome.plainFront.length <= 2 -> KanaStudyGlyphType.heroXl
                    !chrome.isRecall && chrome.plainFront.length <= 5 -> KanaStudyGlyphType.wordLg
                    !chrome.isRecall && chrome.plainFront.length <= 10 -> KanaStudyGlyphType.preview
                    chrome.isRecall && chrome.plainFront.length <= 10 -> KanaStudyGlyphType.preview
                    chrome.isRecall && chrome.plainFront.length <= 24 -> KanaStudyGlyphType.pair
                    else -> KanaStudyGlyphType.sentencePrompt
                }
                Text(
                    text = chrome.plainFront,
                    color = palette.inkPrimary,
                    style = heroStyle.copy(fontFamily = if (chrome.isRecall) ZenMaruFamily else chrome.glyphFont, fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                )
                if (chrome.card.wordAudio.isNotBlank()) {
                    Spacer(Modifier.height(KanaSpacing.xl))
                    WordAudioControlsRow(chrome.audioPillLabel, chrome.slowMode, { onPlayWordAudio(chrome.card.wordAudio) }, onToggleSlow)
                }
            }
            if (!hideFlipHint) {
                Text(
                    text = "Tap card to flip",
                    color = palette.inkMuted,
                    style = KanaType.footnote,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = KanaSpacing.lg),
                )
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
    val innerRadius = KanaRadii.concentric(KanaRadii.sheet, KanaSpacing.lg)
    val backTrimmed = card.backText.trim()
    val readingMatchesBack = card.readingText.trim().equals(backTrimmed, ignoreCase = true) || displayReading.equals(backTrimmed, ignoreCase = true)
    val showDistinctReading = displayReading.isNotBlank() && !readingMatchesBack && !displayReading.equals(chrome.plainFront, ignoreCase = true)

    StudyPlate(elevated = false, cornerRadius = KanaRadii.sheet, borderColor = Color.Transparent, contentPadding = PaddingValues(KanaSpacing.none), modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            CardTopChrome(chrome = chrome, palette = palette, showCastCompanion = true)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = KanaSpacing.lg, end = KanaSpacing.lg, top = KanaSpacing.smPlus, bottom = KanaSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (chrome.isRecall) {
                    Text(chrome.plainFront, color = palette.inkSecondary, style = KanaType.headline, textAlign = TextAlign.Center)
                } else if (chrome.plainFront.length <= 2 && !frontRaw.contains("[")) {
                    Text(chrome.plainFront, color = palette.inkPrimary, style = KanaStudyGlyphType.heroMd.copy(fontFamily = chrome.glyphFont), textAlign = TextAlign.Center)
                } else {
                    val fSize = when {
                        chrome.plainFront.length <= 4 -> KanaStudyGlyphType.wordMd.fontSize
                        chrome.plainFront.length <= 10 -> KanaStudyGlyphType.tile.fontSize
                        else -> KanaStudyGlyphType.sentencePrompt.fontSize
                    }
                    FuriganaText(frontRaw, showFurigana = showFurigana, fontSize = fSize, color = palette.inkPrimary, fontWeight = FontWeight.Bold, centerAligned = true)
                }

                if (card.wordAudio.isNotBlank()) {
                    Spacer(Modifier.height(KanaSpacing.md))
                    WordAudioControlsRow(chrome.audioPillLabel, chrome.slowMode, { onPlayWordAudio(card.wordAudio) }, onToggleSlow)
                }

                Spacer(Modifier.height(KanaSpacing.lg))
                HorizontalDivider(thickness = KanaSpacing.hairline, color = palette.divider)
                Spacer(Modifier.height(KanaSpacing.lg))

                if (chrome.isRecall) {
                    val targetStyle = when {
                        backTrimmed.length <= 2 -> KanaStudyGlyphType.heroMd
                        backTrimmed.length <= 6 -> KanaStudyGlyphType.wordMd
                        else -> KanaStudyGlyphType.pair
                    }
                    Text(backTrimmed, color = palette.inkPrimary, style = targetStyle.copy(fontFamily = chrome.glyphFont), textAlign = TextAlign.Center)
                    if (showDistinctReading) {
                        Spacer(Modifier.height(KanaSpacing.xs))
                        Text(displayReading, color = palette.ankiNewBlue, style = KanaType.headline.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
                    }
                } else {
                    if (showDistinctReading) {
                        Text(displayReading, color = palette.ankiNewBlue, style = KanaType.headline.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(KanaSpacing.xs))
                    }
                    Text(backTrimmed, color = palette.inkPrimary, style = KanaType.title2, textAlign = TextAlign.Center)
                }

                if (card.exampleJp.isNotBlank()) {
                    Spacer(Modifier.height(KanaSpacing.lg))
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(innerRadius)).background(palette.canvasAlt).padding(KanaSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                    ) {
                        AdaptiveAccessibilityRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = KanaSpacing.md,
                            verticalSpacing = KanaSpacing.sm,
                            leadingContent = {
                                FuriganaText(exampleRaw, showFurigana = showFurigana, fontSize = KanaStudyGlyphType.rubyInline.fontSize, color = palette.inkPrimary)
                            },
                            trailingContent = {
                                if (card.sentenceAudio.isNotBlank()) {
                                    val audioInt = remember { MutableInteractionSource() }
                                    val audioPressed by audioInt.collectIsPressedAsState()
                                    Box(
                                        modifier = Modifier
                                            .size(KanaSpacing.minTouchTarget)
                                            .iosPressScale(pressed = audioPressed)
                                            .clip(CircleShape)
                                            .background(palette.ankiNewBlueSoft)
                                            .clickable(interactionSource = audioInt, indication = null, role = Role.Button) { onPlaySentenceAudio(card.sentenceAudio) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(KanaIcons.Speaker, "Play sentence audio", tint = palette.ankiNewBlue, modifier = Modifier.size(KanaSpacing.inlineIconSize))
                                    }
                                }
                            },
                        )
                        if (card.exampleEn.isNotBlank()) Text(card.exampleEn, color = palette.inkSecondary, style = KanaType.subhead)
                    }
                }
            }
        }
    }
}
