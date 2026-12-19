package app.kana.learn.ui.library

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.ConfusionCluster
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.model.KanaChar
import app.kana.learn.model.MasteryRecord
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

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
    var activeTab by remember { mutableStateOf(LibraryTab.KANJI) }
    var searchQuery by remember { mutableStateOf("") }
    var levelFilter by remember { mutableStateOf("All") }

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        val placeholder = when (activeTab) {
            LibraryTab.KANJI -> "Search kanji, meaning, or reading"
            LibraryTab.GRAMMAR -> "Search grammar pattern or meaning"
            LibraryTab.KANA_MAP -> "Filter clusters by kana or romaji"
            LibraryTab.MIXUPS -> "Filter mix-up pairs"
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            leadingIcon = {
                Icon(KanaIcons.Search, "Search library", tint = palette.inkMuted, modifier = Modifier.size(18.dp))
            },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).clickable { searchQuery = "" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(KanaIcons.Close, "Clear search", tint = palette.inkMuted, modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                null
            },
            placeholder = {
                Text(placeholder, color = palette.inkMuted, fontFamily = ZenKakuFamily, fontSize = 14.sp)
            },
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = palette.studyPlate,
                unfocusedContainerColor = palette.studyPlate,
                focusedBorderColor = palette.vermilion,
                unfocusedBorderColor = palette.studyPlateBorder,
                focusedTextColor = palette.inkPrimary,
                unfocusedTextColor = palette.inkPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.canvasAlt)
                .border(1.dp, palette.studyPlateBorder, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LibraryTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) {
                                if (palette.isDark) palette.studyPlateElevated else palette.studyPlate
                            } else {
                                Color.Transparent
                            },
                        )
                        .border(
                            width = if (selected) 1.25.dp else 0.dp,
                            color = if (selected) palette.vermilion.copy(alpha = if (palette.isDark) 0.55f else 0.35f) else Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable { activeTab = tab },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.label,
                        color = if (selected) palette.vermilion else palette.inkSecondary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (activeTab == LibraryTab.KANJI || activeTab == LibraryTab.GRAMMAR) {
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                items(listOf("All", "N5", "N4", "N3", "N2")) { level ->
                    val active = levelFilter == level
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) palette.vermilion else palette.studyPlate)
                            .border(1.dp, if (active) palette.vermilion else palette.studyPlateBorder, RoundedCornerShape(999.dp))
                            .clickable { levelFilter = level }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = level,
                            color = if (active) Color.White else palette.inkSecondary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (activeTab) {
            LibraryTab.KANJI -> KanjiBrowseList(
                kanjiList = filteredKanji,
                onSelectKanji = onSelectKanji,
                bottomDockPadding = bottomDockPadding,
                modifier = Modifier.weight(1f),
            )

            LibraryTab.GRAMMAR -> GrammarBrowseList(
                grammarList = filteredGrammar,
                onSelectGrammar = onSelectGrammar,
                bottomDockPadding = bottomDockPadding,
                modifier = Modifier.weight(1f),
            )

            LibraryTab.KANA_MAP -> KanaClusterMapTab(
                clusters = clusters,
                kanaById = kanaById,
                hiraganaChars = hiraganaChars,
                katakanaChars = katakanaChars,
                masteryByCharId = masteryByCharId,
                katakanaUnlocked = katakanaUnlocked,
                searchQuery = searchQuery,
                onSelectKana = onSelectKana,
                bottomDockPadding = bottomDockPadding,
                modifier = Modifier.weight(1f),
            )

            LibraryTab.MIXUPS -> ConfusionHeatmapTab(
                confusions = confusions,
                kanaById = kanaById,
                searchQuery = searchQuery,
                onDrillPair = onDrillPair,
                bottomDockPadding = bottomDockPadding,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
