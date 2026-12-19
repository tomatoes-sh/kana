package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.kana.learn.model.*
import app.kana.learn.ui.components.CollapsingLargeTitleHeader
import app.kana.learn.ui.components.IosSegmentedControl
import app.kana.learn.ui.glass.ScrollEdge
import app.kana.learn.ui.glass.ScrollEdgeFadeApron
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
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
    onOpenGlobalSearch: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    var activeTab by remember { mutableStateOf(LibraryTab.KANJI) }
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

    val filteredKanji = remember(allKanji, levelFilter) {
        if (levelFilter == "All") allKanji else allKanji.filter { it.level == levelFilter }
    }
    val filteredGrammar = remember(allGrammar, levelFilter) {
        if (levelFilter == "All") allGrammar else allGrammar.filter { it.level == levelFilter }
    }

    val listBottomClearance = bottomDockPadding.calculateBottomPadding() + 18.dp

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CollapsingLargeTitleHeader(
                title = "Library",
                listState = activeListState,
                includeStatusBarPadding = true,
            )

            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                IosSegmentedControl(
                    options = remember { LibraryTab.entries.map { it.label } },
                    selectedIndex = LibraryTab.entries.indexOf(activeTab),
                    onSelect = { idx -> LibraryTab.entries.getOrNull(idx)?.let { activeTab = it } },
                )

                if (activeTab == LibraryTab.KANJI || activeTab == LibraryTab.GRAMMAR) {
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        items(listOf("All", "N5", "N4", "N3", "N2")) { level ->
                            val active = levelFilter == level
                            val chipInt = remember { MutableInteractionSource() }
                            val chipPressed by chipInt.collectIsPressedAsState()
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .iosPressScale(pressed = chipPressed)
                                    .clickable(interactionSource = chipInt, indication = null, role = Role.Tab) { levelFilter = level },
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
                                    Text(level, color = if (active) Color.White else palette.inkSecondary, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(8.dp))
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    when (activeTab) {
                        LibraryTab.KANJI -> KanjiBrowseList(
                            kanjiList = filteredKanji,
                            listState = kanjiListState,
                            onSelectKanji = onSelectKanji,
                            bottomClearance = listBottomClearance,
                            modifier = Modifier.fillMaxSize(),
                        )
                        LibraryTab.GRAMMAR -> GrammarBrowseList(
                            grammarList = filteredGrammar,
                            listState = grammarListState,
                            onSelectGrammar = onSelectGrammar,
                            bottomClearance = listBottomClearance,
                            modifier = Modifier.fillMaxSize(),
                        )
                        LibraryTab.KANA_MAP -> KanaClusterMapTab(
                            clusters = clusters,
                            kanaById = kanaById,
                            hiraganaChars = hiraganaChars,
                            katakanaChars = katakanaChars,
                            masteryByCharId = masteryByCharId,
                            katakanaUnlocked = katakanaUnlocked,
                            listState = kanaListState,
                            onSelectKana = onSelectKana,
                            bottomClearance = listBottomClearance,
                            modifier = Modifier.fillMaxSize(),
                        )
                        LibraryTab.MIXUPS -> ConfusionHeatmapTab(
                            confusions = confusions,
                            kanaById = kanaById,
                            listState = mixupsListState,
                            onDrillPair = onDrillPair,
                            bottomClearance = listBottomClearance,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                ScrollEdgeFadeApron(
                    edge = ScrollEdge.Top,
                    height = 14.dp,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }

        ScrollEdgeFadeApron(
            edge = ScrollEdge.Bottom,
            height = bottomDockPadding.calculateBottomPadding() + 12.dp,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
