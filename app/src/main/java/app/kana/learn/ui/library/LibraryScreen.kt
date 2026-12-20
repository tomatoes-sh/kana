package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import app.kana.learn.model.ConfusionCluster
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.model.KanaChar
import app.kana.learn.model.MasteryRecord
import app.kana.learn.ui.components.CollapsingLargeTitleHeader
import app.kana.learn.ui.components.IosSegmentedControl
import app.kana.learn.ui.glass.ScrollEdge
import app.kana.learn.ui.glass.ScrollEdgeFadeApron
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType

enum class LibraryTab(val label: String) {
    KANJI("Kanji"),
    GRAMMAR("Grammar"),
    KANA_MAP("Kana map"),
    MIXUPS("Mix-ups"),
}

@Suppress("UNUSED_PARAMETER")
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
    onStartSpeedCheck: () -> Unit = {},
    bottomDockPadding: PaddingValues = PaddingValues(bottom = KanaSpacing.navBottomClearance),
    onOpenGlobalSearch: () -> Unit = {},
    initialTab: LibraryTab = LibraryTab.KANJI,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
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

    val listBottomClearance = bottomDockPadding.calculateBottomPadding() + KanaSpacing.xl

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CollapsingLargeTitleHeader(
                title = "Library",
                listState = activeListState,
                includeStatusBarPadding = true,
            )

            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = KanaSpacing.lg)) {
                IosSegmentedControl(
                    options = remember { LibraryTab.entries.map { it.label } },
                    selectedIndex = LibraryTab.entries.indexOf(activeTab),
                    onSelect = { idx -> LibraryTab.entries.getOrNull(idx)?.let { activeTab = it } },
                )

                if (activeTab == LibraryTab.KANJI || activeTab == LibraryTab.GRAMMAR) {
                    Spacer(Modifier.height(KanaSpacing.xs))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(listOf("All", "N5", "N4", "N3", "N2")) { level ->
                            val active = levelFilter == level
                            val chipInt = remember { MutableInteractionSource() }
                            val chipPressed by chipInt.collectIsPressedAsState()
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = KanaSpacing.minTouchTarget)
                                    .iosPressScale(pressed = chipPressed)
                                    .clickable(interactionSource = chipInt, indication = null, role = Role.Tab) {
                                        levelFilter = level
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = KanaSpacing.chipPillHeight)
                                        .clip(CircleShape)
                                        .background(if (active) palette.brandFill else palette.studyPlate)
                                        .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.xs),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = level,
                                        color = if (active) palette.brandOnFill else palette.inkSecondary,
                                        style = KanaType.footnote.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(KanaSpacing.sm))
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxSize().padding(horizontal = KanaSpacing.lg)) {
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
                            onStartSpeedCheck = onStartSpeedCheck,
                            bottomClearance = listBottomClearance,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                ScrollEdgeFadeApron(
                    edge = ScrollEdge.Top,
                    height = KanaSpacing.scrollEdgeApronSm,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }

        ScrollEdgeFadeApron(
            edge = ScrollEdge.Bottom,
            height = bottomDockPadding.calculateBottomPadding() + KanaSpacing.md,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
