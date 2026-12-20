package app.kana.learn.ui.lesson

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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.DraggableCardSwap
import app.kana.learn.ui.components.FlipCard3D
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tabular

/**
 * 60s Sprint Swipe stage: uses "Missed" on left swipe and NEVER displays romaji
 * until the learner intentionally flips the card or swipes.
 */
@Composable
internal fun SpeedSwipeStage(
    session: LessonSessionState,
    question: LessonQuestion,
    onSpeedSwipe: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    var flipped by remember(question.id) { mutableStateOf(false) }
    val nextQuestion = session.questions.getOrNull(session.currentIndex + 1)
    val revealedReading = question.explainReading.ifBlank { question.hintReading }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
    ) {
        Text(
            text = "${session.correctCount} ok · ${session.wrongCount} missed",
            color = palette.inkSecondary,
            style = KanaType.footnote.tabular(),
        )

        DraggableCardSwap(
            cardKey = question.id,
            leftLabel = "Missed",
            rightLabel = "Knew it",
            onSwipeLeft = { onSpeedSwipe(false) },
            onSwipeRight = { onSpeedSwipe(true) },
            peekContent = nextQuestion?.let { next ->
                {
                    StudyPlate(
                        elevated = false,
                        cornerRadius = KanaRadii.card,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = next.heroGlyph,
                                color = palette.inkMuted.copy(alpha = KanaAlphas.peekCardText),
                                style = KanaStudyGlyphType.heroXl.copy(fontFamily = glyphFont),
                            )
                        }
                    }
                }
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            FlipCard3D(
                flipped = flipped,
                cornerRadius = KanaRadii.card,
                onClick = { flipped = !flipped },
                modifier = Modifier.fillMaxSize(),
                front = {
                    StudyPlate(
                        elevated = false,
                        cornerRadius = KanaRadii.card,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = question.heroGlyph,
                                color = palette.inkPrimary,
                                style = KanaStudyGlyphType.heroXl.copy(fontFamily = glyphFont),
                            )
                            Spacer(modifier = Modifier.height(KanaSpacing.lg))
                            Text(
                                text = "Swipe right if instant, left if missed. Tap to flip.",
                                color = palette.inkSecondary,
                                style = KanaType.subhead,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                },
                back = {
                    StudyPlate(
                        elevated = true,
                        cornerRadius = KanaRadii.card,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = question.heroGlyph,
                                color = palette.inkSecondary,
                                style = KanaStudyGlyphType.heroMd.copy(fontFamily = glyphFont),
                            )
                            Spacer(modifier = Modifier.height(KanaSpacing.smPlus))
                            Text(
                                text = revealedReading,
                                color = palette.brandInk,
                                style = KanaType.largeTitle.copy(
                                    fontFamily = ZenMaruFamily,
                                    fontWeight = FontWeight.Black,
                                ),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(KanaSpacing.md))
                            Text(
                                text = "Swipe left for Missed or right for Knew it",
                                color = palette.inkMuted,
                                style = KanaType.footnote,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                },
            )
        }
    }
}

@Composable
internal fun ReadingPassageStage(
    question: LessonQuestion,
    showFurigana: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val passage = question.passage
    var showEnglish by remember(passage?.id) { mutableStateOf(false) }
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
    ) {
        if (passage != null) {
            StudyPlate(
                elevated = false,
                cornerRadius = KanaRadii.card,
                contentPadding = PaddingValues(KanaSpacing.md),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
                ) {
                    AdaptiveAccessibilityRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalSpacing = KanaSpacing.sm,
                        verticalSpacing = KanaSpacing.sm,
                        leadingContent = {
                            Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                                Text(text = passage.title, color = palette.inkPrimary, style = KanaType.headline)
                                Text(
                                    text = passage.setting,
                                    color = palette.inkSecondary,
                                    style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
                                )
                            }
                        },
                        trailingContent = {
                            val enInteraction = remember { MutableInteractionSource() }
                            val enPressed by enInteraction.collectIsPressedAsState()
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = KanaSpacing.minTouchTarget)
                                    .iosPressScale(pressed = enPressed)
                                    .clip(CircleShape)
                                    .background(if (showEnglish) palette.indigoSoft else palette.elevatedL2)
                                    .clickable(
                                        interactionSource = enInteraction,
                                        indication = null,
                                        role = Role.Button,
                                    ) { showEnglish = !showEnglish }
                                    .padding(horizontal = KanaSpacing.md),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (showEnglish) "Hide EN" else "Show EN",
                                    color = if (showEnglish) palette.indigo else palette.inkSecondary,
                                    style = KanaType.footnote,
                                )
                            }
                        },
                    )

                    passage.lines.forEach { line ->
                        val rubyRaw = remember(line.jp, line.kana) {
                            buildInlineKanjiRuby(line.jp, line.kana)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(innerRadius))
                                .background(palette.elevatedL2)
                                .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.smPlus),
                            verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                        ) {
                            if (!line.speaker.isNullOrBlank()) {
                                Text(
                                    text = line.speaker,
                                    color = palette.indigo,
                                    style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            FuriganaText(
                                raw = rubyRaw,
                                showFurigana = showFurigana,
                                fontSize = KanaStudyGlyphType.rubyInline.fontSize,
                                color = palette.inkPrimary,
                            )
                            if (showEnglish && line.en.isNotBlank()) {
                                Text(
                                    text = line.en,
                                    color = palette.inkSecondary,
                                    style = KanaType.subhead,
                                )
                            }
                        }
                    }
                }
            }
        }

        StudyPlate(
            elevated = false,
            cornerRadius = KanaRadii.card,
            contentPadding = PaddingValues(KanaSpacing.md),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                Text(
                    text = question.promptLabel,
                    color = palette.inkSecondary,
                    style = KanaType.footnote,
                )
                Text(
                    text = question.heroGlyph,
                    color = palette.inkPrimary,
                    style = KanaType.headline,
                )
                if (question.subPrompt.isNotBlank()) {
                    Text(
                        text = question.subPrompt,
                        color = palette.inkSecondary,
                        style = KanaType.subhead,
                    )
                }
            }
        }
    }
}
