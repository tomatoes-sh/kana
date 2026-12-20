package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.kana.learn.model.GlobalSearchResult
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.ui.glass.ScrollEdge
import app.kana.learn.ui.glass.ScrollEdgeFadeApron
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular
import kotlin.math.abs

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
                if (source == NestedScrollSource.UserInput && abs(available.y) > KanaMotion.SCROLL_DISMISS_DELTA_PX) {
                    focusManager.clearFocus()
                }
                return Offset.Zero
            }
        }
    }
    val trimmed = query.trim()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.searchBackdrop)
            .clickable(interactionSource = blocker, indication = null, onClick = {}),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollDismiss)
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = KanaSpacing.lg,
                end = KanaSpacing.lg,
                top = KanaSpacing.searchTopClearance,
                bottom = KanaSpacing.searchBottomClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.lg),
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
                                val strokeText = if (k.strokes == 1) "1 stroke" else "${k.strokes} strokes"
                                val sub = if (reads.isNotBlank()) "${k.level} · $reads" else "${k.level} · $strokeText"
                                SearchResultRow(k.kanji, palette.brandSoft, palette.brandInk, k.meaning, sub, trimmed, true, idx < result.kanji.lastIndex) {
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
                        SearchCategoryGroup("Core vocab", result.vocab.size) {
                            result.vocab.forEachIndexed { idx, v ->
                                val head = if (v.reading.isNotBlank() && v.reading != v.word) "${v.word}  ${v.reading}" else v.word
                                SearchResultRow(null, palette.brandSoft, palette.brandInk, head, "${v.level} · ${v.meaning}", trimmed, false, idx < result.vocab.lastIndex) {
                                    onPlayVocabAudio(v.audioMp3?.ifBlank { null } ?: v.word)
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)) {
            ScrollEdgeFadeApron(edge = ScrollEdge.Top, height = KanaSpacing.searchHeaderApron)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = KanaSpacing.xl, vertical = KanaSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Search", color = palette.inkPrimary, style = KanaType.title2, modifier = Modifier.semantics { heading() })
                val countText = if (result.totalCount == 1) "1 result" else "${result.totalCount} results"
                Text(
                    text = if (trimmed.isEmpty()) "Kanji · Grammar · Kana · Core" else countText,
                    color = palette.inkSecondary,
                    style = KanaType.footnote.tabular(),
                )
            }
        }
    }
}
