package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.kana.learn.model.ConfusionCluster
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.model.KanaChar
import app.kana.learn.model.MasteryRecord
import app.kana.learn.ui.components.CollapsingLargeTitleHeader
import app.kana.learn.ui.components.IosSegmentedControl
import app.kana.learn.ui.glass.LiquidGlassSurface
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType

enum class LibraryTab(val label: String) {
    KANJI("Kanji"),
    GRAMMAR("Grammar"),
    KANA_MAP("Kana Map"),
    MIXUPS("Mix-ups"),
}

@Composable
fun LibraryScreen(
    allKanji: List<JlptKanji>,
    allGrammar: List<JlptGrammarPoint>,
    clusters: List<ConfusionCluster>,
    kanaById: Map<String, KanaChar>,
    hiraganaChars: List<KanaChar>,
    katakanaChars: List<KanaChar>,
    masteryByCharId: Map<String, MasteryRecord>,
    confusions: List<ConfusionEntry>,
    katakanaUnlocked: Boolean,
    onSelectKanji: (JlptKanji) -> Unit,
    onSelectGrammar: (JlptGrammarPoint) -> Unit,
    onSelectKana: (String) -> Unit,
    onDrillPair: (shownId: String, pickedId: String) -> Unit,
    bottomDockPadding: PaddingValues = PaddingValues(bottom = 96.dp),
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current

    var activeTab by remember { mutableStateOf(LibraryTab.KANJI) }
    var searchQuery by remember { mutableStateOf("") }
    var levelFilter by remember { mutableStateOf("All") }

    val kanjiListState = rememberLazyListState()
    val grammarListState = rememberLazyListState()
    val kanaListState = rememberLazyListState()
    val mixupsListState = rememberLazyListState()

    val activeListState = when (activeTab) {
        LibraryTab.KANJI -> kanjiListState
        LibraryTab.GRAMMAR -> grammarListState
        LibraryTab.KANA_MAP -> kanaListState
        LibraryTab.MIXUPS -> mixupsListState
    }

    // Dismiss keyboard interactively on scroll (Apple HIG Rule 15)
    val scrollDismissConnection = remember(focusManager) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && kotlin.math.abs(available.y) > 4f) {
                    focusManager.clearFocus()
                }
                return Offset.Zero
            }
        }
    }

    val filteredKanji = remember(allKanji, searchQuery, levelFilter) {
        val q = searchQuery.trim().lowercase()
        allKanji.filter { item ->
            val levelOk = levelFilter == "All" || item.level == levelFilter
            val queryOk = q.isEmpty() ||
                item.kanji.contains(q) ||
                item.meaning.lowercase().contains(q) ||
                item.onyomi.any { it.lowercase().contains(q) } ||
                item.kunyomi.any { it.lowercase().contains(q) }
            levelOk && queryOk
        }
    }

    val filteredGrammar = remember(allGrammar, searchQuery, levelFilter) {
        val q = searchQuery.trim().lowercase()
        allGrammar.filter { item ->
            val levelOk = levelFilter == "All" || item.level == levelFilter
            val queryOk = q.isEmpty() ||
                item.pattern.lowercase().contains(q) ||
                item.meaning.lowercase().contains(q) ||
                item.formation.lowercase().contains(q)
            levelOk && queryOk
        }
    }

    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val searchPillClearance = bottomDockPadding.calculateBottomPadding() + 74.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollDismissConnection),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CollapsingLargeTitleHeader(
                title = "Library",
                listState = activeListState,
                includeStatusBarPadding = true,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                IosSegmentedControl(
                    options = remember { LibraryTab.entries.map { it.label } },
                    selectedIndex = LibraryTab.entries.indexOf(activeTab),
                    onSelect = { idx ->
                        LibraryTab.entries.getOrNull(idx)?.let { activeTab = it }
                    },
                )

                if (activeTab == LibraryTab.KANJI || activeTab == LibraryTab.GRAMMAR) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(listOf("All", "N5", "N4", "N3", "N2")) { level ->
                            val active = levelFilter == level
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clickable(role = Role.Tab) { levelFilter = level },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(CircleShape)
                                        .background(if (active) palette.vermilion else palette.studyPlate)
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = level,
                                        color = if (active) Color.White else palette.inkSecondary,
                                        style = KanaType.footnote.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                when (activeTab) {
                    LibraryTab.KANJI -> KanjiBrowseList(
                        kanjiList = filteredKanji,
                        isSearching = searchQuery.isNotBlank(),
                        listState = kanjiListState,
                        onSelectKanji = onSelectKanji,
                        bottomClearance = searchPillClearance,
                        modifier = Modifier.fillMaxSize(),
                    )

                    LibraryTab.GRAMMAR -> GrammarBrowseList(
                        grammarList = filteredGrammar,
                        isSearching = searchQuery.isNotBlank(),
                        listState = grammarListState,
                        onSelectGrammar = onSelectGrammar,
                        bottomClearance = searchPillClearance,
                        modifier = Modifier.fillMaxSize(),
                    )

                    LibraryTab.KANA_MAP -> KanaClusterMapTab(
                        clusters = clusters,
                        kanaById = kanaById,
                        hiraganaChars = hiraganaChars,
                        katakanaChars = katakanaChars,
                        masteryByCharId = masteryByCharId,
                        katakanaUnlocked = katakanaUnlocked,
                        searchQuery = searchQuery,
                        listState = kanaListState,
                        onSelectKana = onSelectKana,
                        bottomClearance = searchPillClearance,
                        modifier = Modifier.fillMaxSize(),
                    )

                    LibraryTab.MIXUPS -> ConfusionHeatmapTab(
                        confusions = confusions,
                        kanaById = kanaById,
                        searchQuery = searchQuery,
                        listState = mixupsListState,
                        onDrillPair = onDrillPair,
                        bottomClearance = searchPillClearance,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // Thumb-zone bottom search pill docked cleanly above the floating nav pill (or flush above IME)
        val placeholder = when (activeTab) {
            LibraryTab.KANJI -> "Search kanji, reading, or meaning"
            LibraryTab.GRAMMAR -> "Search grammar pattern or meaning"
            LibraryTab.KANA_MAP -> "Filter clusters by kana or romaji"
            LibraryTab.MIXUPS -> "Filter mix-up pairs"
        }

        // Soft bottom scroll-edge backdrop apron behind the search pill down to the nav dock
        // so scrolled list rows dissolve cleanly with zero sheared text peeking in the gap.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .imePadding()
                .height(if (imeVisible) 82.dp else bottomDockPadding.calculateBottomPadding() + 74.dp)
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.22f to palette.canvas.copy(alpha = 0.92f),
                        0.36f to palette.canvas,
                        1.00f to palette.canvas,
                    ),
                ),
        )

        ThumbZoneSearchPill(
            query = searchQuery,
            placeholder = placeholder,
            onQueryChange = { searchQuery = it },
            onSubmit = { focusManager.clearFocus() },
            onClear = { searchQuery = "" },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = if (imeVisible) 10.dp else bottomDockPadding.calculateBottomPadding() + 4.dp),
        )
    }
}

@Composable
private fun ThumbZoneSearchPill(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette

    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 999.dp,
        elevation = 8.dp,
        contentPadding = PaddingValues(start = 16.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 50.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = KanaIcons.Search,
                contentDescription = "Search library",
                tint = palette.inkSecondary,
                modifier = Modifier.size(19.dp),
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = palette.inkMuted,
                        style = KanaType.body,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = KanaType.body.copy(color = palette.inkPrimary),
                    cursorBrush = SolidColor(palette.vermilion),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onClear),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(palette.canvasAlt),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = KanaIcons.Close,
                            contentDescription = "Clear search",
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}
