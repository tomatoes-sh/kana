package app.kana.learn.ui.lesson

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.components.TactileOptionKeycap
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.CardDealContainer
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tactileColors

/**
 * Interactive word-tile i+1 Sentence Builder stage built on R3.1 tactile pills.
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
    val reduceMotion = rememberEffectiveReduceMotion()
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val isAsking = session.phase == AnswerPhase.ASKING
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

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

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
        CardDealContainer(cardKey = question.id, modifier = Modifier.weight(1f).fillMaxWidth()) {
            StudyPlate(
                elevated = false,
                cornerRadius = KanaRadii.card,
                contentPadding = PaddingValues(KanaSpacing.md),
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PromptHeaderTag(
                            label = question.promptLabel,
                            isReask = question.isReask,
                            isSpiralReview = question.isSpiralReview,
                        )
                        if (question.grammarBadge.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.ankiNewBlueSoft)
                                    .padding(horizontal = KanaSpacing.smPlus, vertical = KanaSpacing.xs),
                            ) {
                                Text(
                                    text = question.grammarBadge,
                                    color = palette.ankiNewBlue,
                                    style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                                    maxLines = if (isAx) Int.MAX_VALUE else 1,
                                )
                            }
                        }
                    }

                    Text(text = question.heroGlyph, color = palette.inkPrimary, style = KanaType.title3)

                    if (question.subPrompt.isNotBlank()) {
                        Text(
                            text = question.subPrompt,
                            color = palette.inkSecondary,
                            style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
                        )
                    }

                    val trayShape = RoundedCornerShape(innerRadius)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = KanaSpacing.castAvatarHero)
                            .clip(trayShape)
                            .background(palette.elevatedL2)
                            .border(
                                width = if (session.assembledTiles.isNotEmpty()) KanaSpacing.strokeStandard else KanaSpacing.hairline,
                                color = if (session.assembledTiles.isNotEmpty()) palette.brandInk else palette.divider,
                                shape = trayShape,
                            )
                            .animateContentSize(animationSpec = KanaSprings.snappyOrFade(reduceMotion))
                            .padding(KanaSpacing.md),
                        contentAlignment = if (session.assembledTiles.isEmpty()) Alignment.Center else Alignment.TopStart,
                    ) {
                        if (session.assembledTiles.isEmpty()) {
                            Text(
                                text = "Tap Japanese tiles below to assemble",
                                color = palette.inkMuted,
                                style = KanaType.subhead,
                                textAlign = TextAlign.Center,
                            )
                        } else {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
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
                                .clip(RoundedCornerShape(innerRadius))
                                .background(palette.indigoSoft)
                                .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.sm),
                        ) {
                            Text(question.hintReading, color = palette.indigo, style = KanaType.footnote)
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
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

            val canClear = isAsking && session.assembledTiles.isNotEmpty()
            val canSubmit = isAsking && session.assembledTiles.isNotEmpty()
            AdaptiveAccessibilityRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = KanaSpacing.smPlus,
                verticalSpacing = KanaSpacing.sm,
                leadingWeight = 0f,
                trailingWeight = 1f,
                leadingContent = {
                    TactileBevelTextButton(
                        text = "Clear",
                        onClick = onClearSentenceTiles,
                        tone = KanaButtonTone.SURFACE_ELEVATED,
                        enabled = canClear,
                        cornerRadius = KanaRadii.control,
                        modifier = Modifier.defaultMinSize(minWidth = KanaSpacing.clearButtonMinWidth),
                    )
                },
                trailingContent = {
                    TactileBevelTextButton(
                        text = "Check sentence",
                        onClick = {
                            (question.sentenceAudio ?: question.audioKey)
                                ?.takeIf { it.isNotBlank() }
                                ?.let { onPlayAudio(it, slowMode) }
                            onSubmitSentenceBuild()
                        },
                        tone = KanaButtonTone.BRAND_YUZU,
                        enabled = canSubmit,
                        cornerRadius = KanaRadii.control,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            )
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
    val tone = if (isPlacedInTray) KanaButtonTone.BRAND_YUZU else KanaButtonTone.SURFACE_NEUTRAL

    TactileOptionKeycap(
        onClick = onClick,
        colors = palette.tactileColors(tone),
        enabled = enabled,
        cornerRadius = KanaRadii.pill,
        lipDepth = KanaSpacing.bevelLipKeycap,
        minHeight = KanaSpacing.minTouchTarget,
        contentPadding = PaddingValues(horizontal = KanaSpacing.lg, vertical = KanaSpacing.smPlus),
    ) { fg ->
        Text(
            text = text,
            color = fg,
            style = KanaType.headline.copy(fontFamily = glyphFont, fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
private fun SentenceTilePlaceholder(text: String, glyphFont: FontFamily) {
    val palette = KanaThemeTokens.palette
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = KanaSpacing.minTouchTarget + KanaSpacing.bevelLipKeycap)
            .clip(CircleShape)
            .background(palette.wakeUnlit.copy(alpha = KanaAlphas.tilePlaceholder))
            .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.smPlus),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.Transparent,
            style = KanaType.headline.copy(fontFamily = glyphFont, fontWeight = FontWeight.Bold),
        )
    }
}
