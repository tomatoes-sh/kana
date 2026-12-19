package app.kana.learn.ui.lesson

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
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tabular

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
            style = KanaType.footnote.tabular(),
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
                        cornerRadius = 24.dp,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = next.heroGlyph,
                                color = palette.inkMuted.copy(alpha = 0.42f),
                                fontFamily = glyphFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 112.sp,
                            )
                        }
                    }
                }
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            StudyPlate(
                elevated = false,
                cornerRadius = 24.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(role = Role.Button) { peeked = !peeked },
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
                        fontSize = 120.sp,
                        lineHeight = 128.sp,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (peeked) {
                            question.explainReading.ifBlank { question.subPrompt }
                        } else {
                            "Swipe right if instant, left if you paused. Tap to peek."
                        },
                        color = if (peeked) palette.vermilion else palette.inkSecondary,
                        style = if (peeked) {
                            KanaType.title2.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold)
                        } else {
                            KanaType.subhead
                        },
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
    val innerRadius = concentricRadius(22.dp, 10.dp)

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (passage != null) {
            StudyPlate(
                elevated = false,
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
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(CircleShape)
                                .background(if (showEnglish) palette.indigoSoft else palette.canvasAlt)
                                .clickable(role = Role.Button) { showEnglish = !showEnglish }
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
                                .background(palette.canvasAlt)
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
