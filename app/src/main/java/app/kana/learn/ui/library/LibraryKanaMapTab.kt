package app.kana.learn.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.ConfusionCluster
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.KanaChar
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.ScriptType
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.theme.KanaPalette
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun KanaClusterMapTab(
    clusters: List<ConfusionCluster>,
    kanaById: Map<String, KanaChar>,
    hiraganaChars: List<KanaChar>,
    katakanaChars: List<KanaChar>,
    masteryByCharId: Map<String, MasteryRecord>,
    katakanaUnlocked: Boolean,
    searchQuery: String,
    onSelectKana: (String) -> Unit,
    bottomDockPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val tnum = TextStyle(fontFeatureSettings = "tnum")
    var script by remember { mutableStateOf(ScriptType.HIRAGANA) }
    var gojuonExpanded by remember { mutableStateOf(false) }

    val filteredClusters = remember(clusters, script, searchQuery, kanaById) {
        val q = searchQuery.trim().lowercase()
        clusters.filter { cluster ->
            val scriptMatch = cluster.script == script.id || (script == ScriptType.KATAKANA && cluster.script == "cross")
            if (!scriptMatch) return@filter false
            if (q.isEmpty()) return@filter true
            cluster.title.lowercase().contains(q) ||
                cluster.charIds.any { id ->
                    val ch = kanaById[id]
                    ch != null && (ch.glyph.contains(q) || ch.romaji.lowercase().contains(q))
                }
        }
    }

    val activeScriptChars = if (script == ScriptType.HIRAGANA) hiraganaChars else katakanaChars
    val base46Gojuon = remember(activeScriptChars) {
        activeScriptChars.filter { it.stage == "A" }.sortedBy { it.gojuonIndex }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = bottomDockPadding.calculateBottomPadding() + 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScriptType.entries.forEach { st ->
                    val selected = st == script
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) palette.vermilion else palette.studyPlate)
                            .border(1.dp, if (selected) palette.vermilion else palette.studyPlateBorder, RoundedCornerShape(999.dp))
                            .clickable { script = st }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (st == ScriptType.HIRAGANA) "Hiragana" else "Katakana",
                            color = if (selected) Color.White else palette.inkSecondary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }

        if (script == ScriptType.KATAKANA && !katakanaUnlocked) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.amberSoft)
                        .border(1.dp, palette.amber.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "Katakana opens after the Hiragana gate. Preview only below.",
                        color = palette.amber,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                    )
                }
            }
        }

        if (filteredClusters.isEmpty()) {
            item {
                EmptySearchCard("No kana cluster matched", "Try another kana glyph or romaji reading.")
            }
        } else {
            items(filteredClusters, key = { it.id }) { cluster ->
                StudyPlate(
                    elevated = false,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(cluster.title, color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                            Text(cluster.shortNote, color = palette.inkSecondary, fontFamily = ZenKakuFamily, fontSize = 12.5.sp)
                        }
                        val rowLimit = when {
                            cluster.charIds.size <= 3 -> cluster.charIds.size.coerceAtLeast(1)
                            else -> 3
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            cluster.charIds.chunked(rowLimit).forEach { rowIds ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowIds.forEach { charId ->
                                        val ch = kanaById[charId] ?: return@forEach
                                        val level = (masteryByCharId[charId]?.level ?: 0).coerceIn(0, 5)
                                        val (tileBg, tileBorder) = masteryTintColors(level, palette)
                                        val tierLabelColor = when (level) {
                                            0 -> palette.inkSecondary
                                            1 -> palette.vermilion
                                            2 -> palette.amber
                                            3 -> palette.indigo
                                            else -> palette.matcha
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(tileBg)
                                                .border(1.25.dp, tileBorder, RoundedCornerShape(16.dp))
                                                .clickable { onSelectKana(charId) }
                                                .padding(vertical = 10.dp, horizontal = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text("L$level", color = tierLabelColor, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, style = tnum)
                                                KanaAssetImage(KanaAssets.MASTERY_TOKENS[level], "Level $level tier", Modifier.size(18.dp), ContentScale.Fit, 6.dp)
                                            }
                                            Text(ch.glyph, color = palette.inkPrimary, fontFamily = glyphFont, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 36.sp)
                                            Text(ch.romaji, color = palette.inkSecondary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp)
                                        }
                                    }
                                    if (rowIds.size < rowLimit) {
                                        repeat(rowLimit - rowIds.size) {
                                            Box(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Optional collapsed Gojuon reference lookup drawer at bottom
        item {
            StudyPlate(
                elevated = false,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { gojuonExpanded = !gojuonExpanded },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gojuon chart", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            Text("Lookup only. Drills never follow chart order.", color = palette.inkMuted, fontFamily = ZenKakuFamily, fontSize = 12.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.canvasAlt)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(if (gojuonExpanded) "Hide" else "Open", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    AnimatedVisibility(visible = gojuonExpanded) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            maxItemsInEachRow = 5,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            base46Gojuon.forEach { ch ->
                                Column(
                                    modifier = Modifier
                                        .width(56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.canvasAlt)
                                        .border(1.dp, palette.studyPlateBorder, RoundedCornerShape(12.dp))
                                        .clickable { onSelectKana(ch.id) }
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(ch.glyph, color = palette.inkPrimary, fontFamily = glyphFont, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                    Text(ch.romaji, color = palette.inkMuted, fontFamily = ZenMaruFamily, fontSize = 10.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun masteryTintColors(level: Int, palette: KanaPalette): Pair<Color, Color> = when (level) {
    0 -> palette.canvasAlt to palette.studyPlateBorder
    1 -> palette.vermilionSoft to palette.vermilion.copy(alpha = 0.55f)
    2 -> palette.amberSoft to palette.amber.copy(alpha = 0.65f)
    3 -> palette.indigoSoft to palette.indigo.copy(alpha = 0.65f)
    4 -> palette.matchaSoft to palette.matcha.copy(alpha = 0.70f)
    else -> palette.matchaSoft to palette.matcha
}
