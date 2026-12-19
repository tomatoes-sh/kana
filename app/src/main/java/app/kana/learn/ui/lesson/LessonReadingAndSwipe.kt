package app.kana.learn.ui.lesson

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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.DraggableCardSwap
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily

@Composable
internal fun SpeedSwipeStage(
    session: LessonSessionState,
    question: LessonQuestion,
    onSpeedSwipe: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    var peeked by remember(question.id) { mutableStateOf(false) }
    val nextQuestion = session.questions.getOrNull(session.currentIndex + 1)

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "${session.correctCount} ok · ${session.wrongCount} miss",
            color = palette.inkSecondary,
            fontFamily = ZenMaruFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )

        DraggableCardSwap(
            cardKey = question.id,
            leftLabel = "Paused",
            rightLabel = "Knew it",
            onSwipeLeft = { onSpeedSwipe(false) },
            onSwipeRight = { onSpeedSwipe(true) },
            peekContent = nextQuestion?.let { next ->
                {
                    StudyPlate(
                        elevated = false,
                        cornerRadius = 26.dp,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = next.heroGlyph,
                                color = palette.inkMuted.copy(alpha = 0.45f),
                                fontFamily = glyphFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 112.sp,
                            )
                        }
                    }
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            StudyPlate(
                elevated = true,
                cornerRadius = 26.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { peeked = !peeked },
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
                        fontSize = 124.sp,
                        lineHeight = 132.sp,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (peeked) {
                            question.explainReading.ifBlank { question.subPrompt }
                        } else {
                            "Swipe right if instant, left if you paused. Tap to peek."
                        },
                        color = if (peeked) palette.vermilion else palette.inkMuted,
                        fontFamily = ZenMaruFamily,
                        fontWeight = if (peeked) FontWeight.Bold else FontWeight.Medium,
                        fontSize = if (peeked) 24.sp else 13.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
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

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (passage != null) {
            StudyPlate(
                elevated = true,
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = passage.title,
                                color = palette.inkPrimary,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.5.sp,
                            )
                            Text(
                                text = passage.setting,
                                color = palette.inkMuted,
                                fontFamily = ZenKakuFamily,
                                fontSize = 12.sp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.canvasAlt)
                                .border(1.dp, palette.studyPlateBorder, RoundedCornerShape(999.dp))
                                .clickable { showEnglish = !showEnglish }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = if (showEnglish) "Hide EN" else "Show EN",
                                color = palette.inkSecondary,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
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
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.canvasAlt.copy(alpha = 0.65f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            if (!line.speaker.isNullOrBlank()) {
                                Text(
                                    text = line.speaker,
                                    color = palette.indigo,
                                    fontFamily = ZenMaruFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                )
                            }
                            FuriganaText(
                                raw = rubyRaw,
                                showFurigana = showFurigana,
                                fontSize = 16.sp,
                                color = palette.inkPrimary,
                            )
                            if (showEnglish && line.en.isNotBlank()) {
                                Text(
                                    text = line.en,
                                    color = palette.inkSecondary,
                                    fontFamily = ZenKakuFamily,
                                    fontSize = 12.5.sp,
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
                    color = palette.inkMuted,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
                Text(
                    text = question.heroGlyph,
                    color = palette.inkPrimary,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                )
                if (question.subPrompt.isNotBlank()) {
                    Text(
                        text = question.subPrompt,
                        color = palette.inkSecondary,
                        fontFamily = ZenKakuFamily,
                        fontSize = 13.5.sp,
                    )
                }
            }
        }
    }
}
