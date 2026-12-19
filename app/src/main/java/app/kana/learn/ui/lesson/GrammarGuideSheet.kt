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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

@Composable
fun GrammarGuideSheet(
    grammar: JlptGrammarPoint,
    slowAudioDefault: Boolean,
    inReview: Boolean,
    onDismiss: () -> Unit,
    onPlayAudio: (audioKey: String, slow: Boolean) -> Unit,
    onAddToReview: (JlptGrammarPoint) -> Unit,
    onDrillPattern: (JlptGrammarPoint) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
    ) {
        GrammarGuideContent(
            grammar = grammar,
            slowAudioDefault = slowAudioDefault,
            inReview = inReview,
            onDismiss = onDismiss,
            onPlayAudio = onPlayAudio,
            onAddToReview = onAddToReview,
            onDrillPattern = onDrillPattern,
        )
    }
}

@Composable
internal fun GrammarGuideContent(
    grammar: JlptGrammarPoint,
    slowAudioDefault: Boolean,
    inReview: Boolean,
    onDismiss: () -> Unit,
    onPlayAudio: (audioKey: String, slow: Boolean) -> Unit,
    onAddToReview: (JlptGrammarPoint) -> Unit,
    onDrillPattern: (JlptGrammarPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    var slowMode by remember(slowAudioDefault) { mutableStateOf(slowAudioDefault) }
    var showFurigana by remember { mutableStateOf(true) }
    val formationLines = remember(grammar.formation) { splitContrastFormation(grammar.formation) }
    val tnum = TextStyle(fontFeatureSettings = "tnum")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.canvas)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.indigoSoft)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    val ch = grammar.chapterIndex?.let { " · Ch $it" } ?: ""
                    Text(
                        text = "${grammar.level} grammar$ch",
                        color = palette.indigo,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                LiquidGlassHeaderPill(
                    onClick = { slowMode = !slowMode },
                    tintColor = if (slowMode) palette.vermilionSoft else null,
                    isTinted = slowMode,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = "0.75x",
                        color = if (slowMode) palette.vermilion else palette.inkSecondary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        style = tnum,
                    )
                }
                LiquidGlassHeaderPill(
                    onClick = { showFurigana = !showFurigana },
                    tintColor = if (showFurigana) palette.indigoSoft else null,
                    isTinted = showFurigana,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = "ふ",
                        color = if (showFurigana) palette.indigo else palette.inkMuted,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.5.sp,
                    )
                }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.studyPlate)
                            .border(1.dp, palette.studyPlateBorder, CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(KanaIcons.Close, "Close grammar guide", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                    }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StudyPlate(elevated = true, cornerRadius = 22.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(grammar.pattern, color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black, fontSize = 26.sp, lineHeight = 32.sp)
                        Text(grammar.meaning, color = palette.inkSecondary, fontFamily = ZenKakuFamily, fontSize = 15.sp, lineHeight = 21.sp)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Formation",
                                color = palette.inkMuted,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                            formationLines.forEachIndexed { idx, part ->
                                val tagColor = if (idx % 2 == 0) palette.indigo else palette.vermilion
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.canvasAlt)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(tagColor))
                                    Text(
                                        text = part,
                                        color = palette.inkPrimary,
                                        fontFamily = ZenKakuFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                    )
                                }
                            }
                        }
                    }
                }

                if (grammar.nuanceNote.isNotBlank()) {
                    StudyPlate(elevated = false, cornerRadius = 18.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Usage note",
                                color = palette.matcha,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                            )
                            Text(
                                text = grammar.nuanceNote,
                                color = palette.inkPrimary,
                                fontFamily = ZenKakuFamily,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                            )
                        }
                    }
                }

                if (grammar.examples.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Examples (${grammar.examples.size})",
                            color = palette.inkSecondary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                        )
                        grammar.examples.forEach { example ->
                            val rubyRaw = remember(example.jp, example.kana) {
                                buildInlineKanjiRuby(example.jp, example.kana)
                            }
                            StudyPlate(
                                elevated = false,
                                cornerRadius = 18.dp,
                                contentPadding = PaddingValues(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        FuriganaText(
                                            raw = rubyRaw,
                                            showFurigana = showFurigana,
                                            fontSize = 17.5.sp,
                                            color = palette.inkPrimary,
                                        )
                                        Text(
                                            text = example.en,
                                            color = palette.inkSecondary,
                                            fontFamily = ZenKakuFamily,
                                            fontSize = 13.5.sp,
                                            lineHeight = 19.sp,
                                        )
                                    }
                                    val audioKey = example.audioMp3 ?: example.jp
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(palette.vermilionSoft)
                                            .border(1.dp, palette.vermilion.copy(alpha = 0.35f), CircleShape)
                                            .clickable { onPlayAudio(audioKey, slowMode) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(KanaIcons.Speaker, "Play example audio", tint = palette.vermilion, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SpringKeycap(
                    onClick = { onAddToReview(grammar) },
                    enabled = !inReview,
                    containerColor = if (inReview) palette.matchaSoft else palette.studyPlate,
                    contentColor = if (inReview) palette.matcha else palette.inkPrimary,
                    borderColor = if (inReview) palette.matcha.copy(alpha = 0.45f) else palette.studyPlateBorder,
                    modifier = Modifier.weight(1f).height(54.dp),
                ) {
                    Text(
                        text = if (inReview) "In review" else "Add to review",
                        color = if (inReview) palette.matcha else palette.inkPrimary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }
                SpringKeycap(
                    onClick = { onDrillPattern(grammar) },
                    enabled = grammar.quizPrompts.isNotEmpty(),
                    containerColor = palette.vermilion,
                    contentColor = Color.White,
                    borderColor = palette.vermilion,
                    modifier = Modifier.weight(1.35f).height(54.dp),
                ) {
                    Text(
                        text = "Drill pattern (${grammar.quizPrompts.size})",
                        color = Color.White,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        style = tnum,
                    )
                }
            }
        }
}
