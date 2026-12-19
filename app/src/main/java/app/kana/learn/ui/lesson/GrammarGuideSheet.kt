package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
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
    val innerRadius = concentricRadius(20.dp, 8.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.canvas)
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            IosSheetGrabber()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.ankiNewBlueSoft)
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    val ch = grammar.chapterIndex?.let { " · Ch $it" } ?: ""
                    Text(
                        text = "${grammar.level} grammar$ch",
                        color = palette.ankiNewBlue,
                        style = KanaType.footnote.tabular(),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                LiquidGlassHeaderPill(
                    onClick = { slowMode = !slowMode },
                    tintColor = if (slowMode) palette.vermilionSoft else null,
                    isTinted = slowMode,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "0.75x",
                        color = if (slowMode) palette.vermilion else palette.inkSecondary,
                        style = KanaType.footnote.tabular(),
                    )
                }
                LiquidGlassHeaderPill(
                    onClick = { showFurigana = !showFurigana },
                    tintColor = if (showFurigana) palette.ankiNewBlueSoft else null,
                    isTinted = showFurigana,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "ふ",
                        color = if (showFurigana) palette.ankiNewBlue else palette.inkMuted,
                        style = KanaType.subhead.copy(
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Black,
                        ),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.studyPlate)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KanaIcons.Close,
                        contentDescription = "Close grammar guide",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StudyPlate(elevated = false, cornerRadius = 20.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = grammar.pattern,
                        color = palette.inkPrimary,
                        style = KanaType.title1,
                    )
                    Text(
                        text = grammar.meaning,
                        color = palette.inkSecondary,
                        style = KanaType.body,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Formation",
                            color = palette.inkSecondary,
                            style = KanaType.footnote,
                        )
                        formationLines.forEachIndexed { idx, part ->
                            val tagColor = if (idx % 2 == 0) palette.ankiNewBlue else palette.vermilion
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(innerRadius))
                                    .background(palette.canvasAlt)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(tagColor),
                                )
                                Text(
                                    text = part,
                                    color = palette.inkPrimary,
                                    style = KanaType.subhead.copy(fontWeight = FontWeight.Medium),
                                )
                            }
                        }
                    }
                }
            }

            if (grammar.nuanceNote.isNotBlank()) {
                StudyPlate(elevated = false, cornerRadius = 20.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Usage note",
                            color = palette.ankiReviewGreen,
                            style = KanaType.footnote,
                        )
                        Text(
                            text = grammar.nuanceNote,
                            color = palette.inkPrimary,
                            style = KanaType.body,
                        )
                    }
                }
            }

            if (grammar.examples.isNotEmpty()) {
                InsetGroupedSection(
                    header = "Examples (${grammar.examples.size})",
                ) {
                    grammar.examples.forEachIndexed { idx, example ->
                        val rubyRaw = remember(example.jp, example.kana) {
                            buildInlineKanjiRuby(example.jp, example.kana)
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                        fontSize = 17.sp,
                                        color = palette.inkPrimary,
                                    )
                                    Text(
                                        text = example.en,
                                        color = palette.inkSecondary,
                                        style = KanaType.subhead,
                                    )
                                }
                                val audioKey = example.audioMp3 ?: example.jp
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(palette.vermilionSoft)
                                        .clickable(role = Role.Button) { onPlayAudio(audioKey, slowMode) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = KanaIcons.Speaker,
                                        contentDescription = "Play example audio",
                                        tint = palette.vermilion,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            if (idx < grammar.examples.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 16.dp),
                                    thickness = 0.5.dp,
                                    color = palette.divider,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.canvas),
        ) {
            HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SpringKeycap(
                    onClick = { onAddToReview(grammar) },
                    enabled = !inReview,
                    containerColor = if (inReview) palette.ankiReviewGreenSoft else palette.studyPlate,
                    contentColor = if (inReview) palette.ankiReviewGreen else palette.inkPrimary,
                    borderColor = Color.Transparent,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                ) {
                    Text(
                        text = if (inReview) "In review" else "Add to review",
                        color = if (inReview) palette.ankiReviewGreen else palette.inkPrimary,
                        style = KanaType.subhead.copy(
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
                SpringKeycap(
                    onClick = { onDrillPattern(grammar) },
                    enabled = grammar.quizPrompts.isNotEmpty(),
                    containerColor = palette.vermilion,
                    contentColor = Color.White,
                    borderColor = Color.Transparent,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .weight(1.35f)
                        .height(54.dp),
                ) {
                    Text(
                        text = "Drill pattern (${grammar.quizPrompts.size})",
                        color = Color.White,
                        style = KanaType.subhead.copy(
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                        ).tabular(),
                    )
                }
            }
        }
    }
}
