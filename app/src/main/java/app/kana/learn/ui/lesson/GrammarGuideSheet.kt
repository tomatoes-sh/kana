package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.ui.components.*
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.*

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
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.canvas)
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = KanaSpacing.lg)) {
            IosSheetGrabber()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.ankiNewBlueSoft)
                        .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.xs),
                ) {
                    val ch = grammar.chapterIndex?.let { " · Ch $it" } ?: ""
                    Text("${grammar.level} grammar$ch", color = palette.ankiNewBlue, style = KanaType.footnote.tabular())
                }
                Spacer(modifier = Modifier.weight(1f))
                LiquidGlassHeaderPill(
                    onClick = { slowMode = !slowMode },
                    tintColor = if (slowMode) palette.brandSoft else null,
                    isTinted = slowMode,
                    contentPadding = PaddingValues(horizontal = KanaSpacing.md, vertical = KanaSpacing.sm),
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription = if (slowMode) "Slow audio 0.75x, on" else "Slow audio 0.75x, off"
                    },
                ) {
                    Text(
                        text = "0.75x",
                        color = if (slowMode) palette.brandInk else palette.inkSecondary,
                        style = KanaType.footnote.tabular(),
                    )
                }
                LiquidGlassHeaderPill(
                    onClick = { showFurigana = !showFurigana },
                    tintColor = if (showFurigana) palette.ankiNewBlueSoft else null,
                    isTinted = showFurigana,
                    contentPadding = PaddingValues(horizontal = KanaSpacing.md, vertical = KanaSpacing.sm),
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription = if (showFurigana) "Hide reading hint" else "Show reading hint"
                    },
                ) {
                    Text(
                        text = "ふ",
                        color = if (showFurigana) palette.ankiNewBlue else palette.inkMuted,
                        style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(KanaSpacing.minTouchTarget)
                        .clip(CircleShape)
                        .background(palette.studyPlate)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KanaIcons.Close, "Close grammar guide", tint = palette.inkPrimary, modifier = Modifier.size(KanaSpacing.closeGlyphSize))
                }
            }
        }

        Spacer(modifier = Modifier.height(KanaSpacing.md))

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KanaSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
        ) {
            StudyPlate(elevated = false, cornerRadius = KanaRadii.card, contentPadding = PaddingValues(KanaSpacing.md)) {
                Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
                    Text(grammar.pattern, color = palette.inkPrimary, style = KanaType.largeTitle, modifier = Modifier.semantics { heading() })
                    Text(grammar.meaning, color = palette.inkSecondary, style = KanaType.body)
                    Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm)) {
                        Text("Formation", color = palette.inkSecondary, style = KanaType.footnote)
                        formationLines.forEachIndexed { idx, part ->
                            val tagColor = if (idx % 2 == 0) palette.ankiNewBlue else palette.brandInk
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(innerRadius))
                                    .background(palette.canvasAlt)
                                    .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.smPlus),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
                            ) {
                                Box(Modifier.size(KanaSpacing.sm).clip(CircleShape).background(tagColor))
                                Text(part, color = palette.inkPrimary, style = KanaType.subhead.copy(fontWeight = FontWeight.Medium))
                            }
                        }
                    }
                }
            }

            if (grammar.nuanceNote.isNotBlank()) {
                StudyPlate(elevated = false, cornerRadius = KanaRadii.card, contentPadding = PaddingValues(KanaSpacing.md)) {
                    Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                        Text("Usage note", color = palette.ankiReviewGreen, style = KanaType.footnote)
                        Text(grammar.nuanceNote, color = palette.inkPrimary, style = KanaType.body)
                    }
                }
            }

            if (grammar.examples.isNotEmpty()) {
                InsetGroupedSection(
                    header = "Examples",
                    cornerRadius = KanaRadii.card,
                    headerTrailing = {
                        Text("${grammar.examples.size}", color = palette.inkMuted, style = KanaType.footnote.tabular())
                    },
                ) {
                    grammar.examples.forEachIndexed { idx, example ->
                        val rubyRaw = remember(example.jp, example.kana) { buildInlineKanjiRuby(example.jp, example.kana) }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AdaptiveAccessibilityRow(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
                                horizontalSpacing = KanaSpacing.md,
                                verticalSpacing = KanaSpacing.sm,
                                leadingContent = {
                                    Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                                        FuriganaText(
                                            raw = rubyRaw,
                                            showFurigana = showFurigana,
                                            fontSize = KanaStudyGlyphType.rubyInline.fontSize,
                                            color = palette.inkPrimary,
                                        )
                                        Text(example.en, color = palette.inkSecondary, style = KanaType.subhead)
                                    }
                                },
                                trailingContent = {
                                    val audioKey = example.audioMp3 ?: example.jp
                                    Box(
                                        modifier = Modifier
                                            .size(KanaSpacing.minTouchTarget)
                                            .clip(CircleShape)
                                            .background(palette.brandSoft)
                                            .clickable(role = Role.Button) { onPlayAudio(audioKey, slowMode) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(KanaIcons.Speaker, "Play example audio", tint = palette.brandInk, modifier = Modifier.size(KanaSpacing.inlineIconSize))
                                    }
                                },
                            )
                            if (idx < grammar.examples.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = KanaSpacing.lg),
                                    thickness = KanaSpacing.hairline,
                                    color = palette.divider,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(KanaSpacing.xs))
        }

        Column(modifier = Modifier.fillMaxWidth().background(palette.canvas)) {
            HorizontalDivider(thickness = KanaSpacing.hairline, color = palette.divider)
            AdaptiveAccessibilityRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
                horizontalSpacing = KanaSpacing.smPlus,
                verticalSpacing = KanaSpacing.sm,
                leadingWeight = 1f,
                trailingWeight = 1.3f,
                leadingContent = {
                    TactileBevelTextButton(
                        text = if (inReview) "In review" else "Add to review",
                        onClick = { onAddToReview(grammar) },
                        tone = if (inReview) KanaButtonTone.GOOD_GREEN else KanaButtonTone.SURFACE_ELEVATED,
                        enabled = !inReview,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                trailingContent = {
                    TactileBevelTextButton(
                        text = "Drill pattern",
                        onClick = { onDrillPattern(grammar) },
                        tone = KanaButtonTone.BRAND_YUZU,
                        enabled = grammar.quizPrompts.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            )
        }
    }
}
