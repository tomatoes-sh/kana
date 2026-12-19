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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.DraggableCardSwap
import app.kana.learn.ui.components.FlipCard3D
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.motion.iosPressScale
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
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = next.heroGlyph,
                                color = palette.inkMuted.copy(alpha = 0.36f),
                                fontFamily = glyphFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 108.sp,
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
                cornerRadius = 20.dp,
                onClick = { flipped = !flipped },
                modifier = Modifier.fillMaxSize(),
                front = {
                    StudyPlate(
                        elevated = false,
                        cornerRadius = 20.dp,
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
                                fontFamily = glyphFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 116.sp,
                                lineHeight = 124.sp,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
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
                        cornerRadius = 20.dp,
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
                                fontFamily = glyphFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 64.sp,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = revealedReading,
                                color = palette.vermilion,
                                style = KanaType.largeTitle.copy(
                                    fontFamily = ZenMaruFamily,
                                    fontWeight = FontWeight.Black,
                                ),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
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
    val innerRadius = concentricRadius(20.dp, 10.dp)

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (passage != null) {
            StudyPlate(
                elevated = false,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = passage.title,
                                color = palette.inkPrimary,
                                style = KanaType.headline,
                            )
                            Text(
                                text = passage.setting,
                                color = palette.inkSecondary,
                                style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
                            )
                        }
                        val enInteraction = remember { MutableInteractionSource() }
                        val enPressed by enInteraction.collectIsPressedAsState()
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .iosPressScale(pressed = enPressed)
                                .clip(CircleShape)
                                .background(if (showEnglish) palette.indigoSoft else palette.elevatedL2)
                                .clickable(
                                    interactionSource = enInteraction,
                                    indication = null,
                                    role = Role.Button,
                                ) { showEnglish = !showEnglish }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (showEnglish) "Hide EN" else "Show EN",
                                color = if (showEnglish) palette.indigo else palette.inkSecondary,
                                style = KanaType.footnote,
                            )
                        }
                    }

                    passage.lines.forEach { line ->
                        val rubyRaw = remember(line.jp, line.kana) {
                            buildInlineKanjiRuby(line.jp, line.kana)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(innerRadius))
                                .background(palette.elevatedL2)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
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
                                fontSize = 17.sp,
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
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
