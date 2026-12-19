package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.GlobalSearchResult
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.ui.art.AnimalMood
import app.kana.learn.ui.art.MarkerAnimal
import app.kana.learn.ui.art.MarkerAnimalRig
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.glass.ScrollEdge
import app.kana.learn.ui.glass.ScrollEdgeFadeApron
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*
import kotlin.math.abs

private val QUICK_SUGGESTIONS = listOf("水", "て-form", "ぬ", "tomorrow")

@Composable
fun GlobalSearchOverlay(
    query: String,
    result: GlobalSearchResult,
    onSelectSuggestion: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSelectKanji: (JlptKanji) -> Unit,
    onSelectGrammar: (JlptGrammarPoint) -> Unit,
    onSelectKana: (String) -> Unit,
    onPlayVocabAudio: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val focusManager = LocalFocusManager.current
    val blocker = remember { MutableInteractionSource() }
    val scrollDismiss = remember(focusManager) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && abs(available.y) > 4f) focusManager.clearFocus()
                return Offset.Zero
            }
        }
    }
    val trimmed = query.trim()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas.copy(alpha = if (palette.isDark) 0.97f else 0.98f))
            .clickable(interactionSource = blocker, indication = null, onClick = {}),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollDismiss)
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 64.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (trimmed.isEmpty()) {
                item(key = "search_initial") { SearchInitialPrompt(onSelectSuggestion) }
            } else if (result.isEmpty) {
                item(key = "search_none") { SearchNoResultsState(trimmed, onClearQuery) }
            } else {
                if (result.kanji.isNotEmpty()) {
                    item(key = "sec_kanji") {
                        SearchCategoryGroup("Kanji", result.kanji.size) {
                            result.kanji.forEachIndexed { idx, k ->
                                val reads = (k.kunyomi.take(2) + k.onyomi.take(1)).joinToString(" · ")
                                val sub = if (reads.isNotBlank()) "${k.level} · $reads" else "${k.level} · ${k.strokes} strokes"
                                SearchResultRow(k.kanji, palette.vermilionSoft, palette.vermilion, k.meaning, sub, trimmed, true, idx < result.kanji.lastIndex) {
                                    focusManager.clearFocus()
                                    onSelectKanji(k)
                                }
                            }
                        }
                    }
                }
                if (result.grammar.isNotEmpty()) {
                    item(key = "sec_grammar") {
                        SearchCategoryGroup("Grammar", result.grammar.size) {
                            result.grammar.forEachIndexed { idx, g ->
                                SearchResultRow(g.level, palette.indigoSoft, palette.indigo, g.pattern, g.meaning, trimmed, true, idx < result.grammar.lastIndex) {
                                    focusManager.clearFocus()
                                    onSelectGrammar(g)
                                }
                            }
                        }
                    }
                }
                if (result.kana.isNotEmpty()) {
                    item(key = "sec_kana") {
                        SearchCategoryGroup("Kana", result.kana.size) {
                            result.kana.forEachIndexed { idx, ch ->
                                val sub = "${ch.script.replaceFirstChar { it.uppercase() }} · ${ch.socratic.featureTag}"
                                SearchResultRow(ch.glyph, palette.matchaSoft, palette.matcha, ch.romaji, sub, trimmed, true, idx < result.kana.lastIndex) {
                                    focusManager.clearFocus()
                                    onSelectKana(ch.id)
                                }
                            }
                        }
                    }
                }
                if (result.vocab.isNotEmpty()) {
                    item(key = "sec_vocab") {
                        SearchCategoryGroup("Core Vocab", result.vocab.size) {
                            result.vocab.forEachIndexed { idx, v ->
                                val head = if (v.reading.isNotBlank() && v.reading != v.word) "${v.word}  ${v.reading}" else v.word
                                SearchResultRow(null, palette.amberSoft, palette.amber, head, "${v.level} · ${v.meaning}", trimmed, false, idx < result.vocab.lastIndex) {
                                    onPlayVocabAudio(v.audioMp3?.ifBlank { null } ?: v.word)
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)) {
            ScrollEdgeFadeApron(edge = ScrollEdge.Top, height = 98.dp)
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Search", color = palette.inkPrimary, style = KanaType.title2, modifier = Modifier.semantics { heading() })
                Text(
                    text = if (trimmed.isEmpty()) "Kanji · Grammar · Kana · Core" else "${result.totalCount} Found",
                    color = palette.inkSecondary,
                    style = KanaType.footnote.tabular(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchInitialPrompt(onSelectSuggestion: (String) -> Unit) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        MarkerAnimalRig(MarkerAnimal.TANUKI, mood = AnimalMood.THINKING, size = 94.dp, contentDescription = "Curious Tanuki")
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Search everything in kana", color = palette.inkPrimary, style = KanaType.title3, textAlign = TextAlign.Center)
            Text(
                text = "Look up 493 kanji, 124 grammar guides, 208 kana, and 5,999 Core words.",
                color = palette.inkSecondary,
                style = KanaType.subhead,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        ) {
            QUICK_SUGGESTIONS.forEach { chip ->
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .iosPressScale(pressed = pressed, reduceMotion = reduceMotion)
                        .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.studyPlate)
                        .clickable(interactionSource = interaction, indication = null, role = Role.Button) { onSelectSuggestion(chip) }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(chip, color = palette.inkPrimary, style = KanaType.subhead.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun SearchNoResultsState(query: String, onClearQuery: () -> Unit) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MarkerAnimalRig(MarkerAnimal.TANUKI, mood = AnimalMood.THINKING, size = 86.dp, contentDescription = "No matches")
        Text("No results for \"$query\"", color = palette.inkPrimary, style = KanaType.title3, textAlign = TextAlign.Center)
        Text("Try Japanese kana, kanji, romaji, or an English meaning.", color = palette.inkSecondary, style = KanaType.subhead, textAlign = TextAlign.Center)
        Box(
            modifier = Modifier
                .iosPressScale(pressed = pressed, reduceMotion = reduceMotion)
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(palette.studyPlate)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClearQuery)
                .padding(horizontal = 22.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Clear search", color = palette.vermilion, style = KanaType.subhead.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun SearchCategoryGroup(title: String, count: Int, content: @Composable () -> Unit) {
    val palette = KanaThemeTokens.palette
    InsetGroupedSection(
        header = title,
        headerTrailing = { Text("$count Found", color = palette.inkMuted, style = KanaType.footnote.tabular()) },
        cornerRadius = 20.dp,
    ) { content() }
}

@Composable
private fun SearchResultRow(
    badgeText: String?,
    badgeBg: Color,
    badgeInk: Color,
    title: String,
    subtitle: String,
    query: String,
    showChevron: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .iosPressScale(pressed = pressed, reduceMotion = reduceMotion, pressedScale = 0.985f)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).padding(start = 12.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                if (badgeText != null) {
                    Text(
                        text = badgeText,
                        color = badgeInk,
                        fontFamily = if (badgeText.length <= 2) glyphFont else KanaType.footnote.fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (badgeText.length <= 1) 19.sp else 12.sp,
                        maxLines = 1,
                    )
                } else {
                    Icon(KanaIcons.Speaker, contentDescription = "Play audio", tint = badgeInk, modifier = Modifier.size(18.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(highlightQueryMatch(title, query, palette.amber, palette.amberSoft), color = palette.inkPrimary, style = KanaType.body.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(highlightQueryMatch(subtitle, query, palette.amber, palette.amberSoft), color = palette.inkSecondary, style = KanaType.footnote.copy(fontWeight = FontWeight.Normal), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (showChevron) Icon(KanaIcons.ChevronRight, contentDescription = null, tint = palette.inkMuted.copy(alpha = 0.72f), modifier = Modifier.size(16.dp))
        }
        if (showDivider) HorizontalDivider(modifier = Modifier.padding(start = 56.dp), thickness = 0.5.dp, color = palette.divider)
    }
}

private fun highlightQueryMatch(text: String, query: String, highlightInk: Color, highlightBg: Color): AnnotatedString {
    val needle = query.trim()
    if (needle.isEmpty()) return AnnotatedString(text)
    val lowText = text.lowercase()
    val lowNeedle = needle.lowercase()
    return buildAnnotatedString {
        append(text)
        var cursor = 0
        while (cursor < lowText.length) {
            val found = lowText.indexOf(lowNeedle, startIndex = cursor)
            if (found < 0) break
            addStyle(SpanStyle(color = highlightInk, background = highlightBg, fontWeight = FontWeight.Bold), found, (found + needle.length).coerceAtMost(text.length))
            cursor = found + needle.length.coerceAtLeast(1)
        }
    }
}
