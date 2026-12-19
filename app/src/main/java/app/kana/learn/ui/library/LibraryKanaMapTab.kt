package app.kana.learn.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.*
import app.kana.learn.ui.components.*
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun KanaClusterMapTab(
    clusters: List<ConfusionCluster>,
    kanaById: Map<String, KanaChar>,
    hiraganaChars: List<KanaChar>,
    katakanaChars: List<KanaChar>,
    masteryByCharId: Map<String, MasteryRecord>,
    katakanaUnlocked: Boolean,
    listState: LazyListState,
    onSelectKana: (String) -> Unit,
    bottomClearance: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    var script by remember { mutableStateOf(ScriptType.HIRAGANA) }
    var gojuonExpanded by remember { mutableStateOf(false) }

    val filteredClusters = remember(clusters, script) {
        clusters.filter { cluster ->
            cluster.script == script.id || (script == ScriptType.KATAKANA && cluster.script == "cross")
        }
    }
    val activeScriptChars = if (script == ScriptType.HIRAGANA) hiraganaChars else katakanaChars
    val base46Gojuon = remember(activeScriptChars) {
        activeScriptChars.filter { it.stage == "A" }.sortedBy { it.gojuonIndex }
    }
    val tileRadius = concentricRadius(20.dp, 8.dp)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "script_toggle") {
            IosSegmentedControl(
                options = listOf("Hiragana", "Katakana"),
                selectedIndex = if (script == ScriptType.HIRAGANA) 0 else 1,
                onSelect = { idx -> script = if (idx == 0) ScriptType.HIRAGANA else ScriptType.KATAKANA },
            )
        }

        if (script == ScriptType.KATAKANA && !katakanaUnlocked) {
            item(key = "katakana_preview_notice") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.amberSoft)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    Text("Katakana opens after the Hiragana gate. Preview only below.", color = palette.amber, style = KanaType.footnote)
                }
            }
        }

        item(key = "cluster_count_header") {
            LibrarySectionCountHeader("Lookalike Clusters", "${filteredClusters.size} Found")
        }

        items(filteredClusters, key = { it.id }) { cluster ->
            StudyPlate(elevated = false, cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(cluster.title, color = palette.inkPrimary, style = KanaType.headline)
                        Text(cluster.shortNote, color = palette.inkSecondary, style = KanaType.subhead)
                    }
                    val rowLimit = if (cluster.charIds.size <= 3) cluster.charIds.size.coerceAtLeast(1) else 3
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        cluster.charIds.chunked(rowLimit).forEach { rowIds ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowIds.forEach { charId ->
                                    val ch = kanaById[charId] ?: return@forEach
                                    val level = (masteryByCharId[charId]?.level ?: 0).coerceIn(0, 5)
                                    val tileInt = remember { MutableInteractionSource() }
                                    val tilePressed by tileInt.collectIsPressedAsState()
                                    val tierColor = when (level) {
                                        0 -> palette.inkSecondary
                                        1 -> palette.vermilion
                                        2 -> palette.amber
                                        3 -> palette.ankiNewBlue
                                        else -> palette.ankiReviewGreen
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .iosPressScale(pressed = tilePressed)
                                            .clip(RoundedCornerShape(tileRadius))
                                            .background(masteryFillColor(level, palette))
                                            .clickable(interactionSource = tileInt, indication = null, role = Role.Button) { onSelectKana(charId) }
                                            .padding(vertical = 10.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("L$level", color = tierColor, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold).tabular())
                                            KanaAssetImage(
                                                drawableName = KanaAssets.MASTERY_TOKENS[level],
                                                contentDescription = "Level $level tier",
                                                modifier = Modifier.size(18.dp),
                                                contentScale = ContentScale.Fit,
                                                cornerRadius = 6.dp,
                                            )
                                        }
                                        Text(ch.glyph, color = palette.inkPrimary, fontFamily = glyphFont, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 36.sp)
                                        Text(ch.romaji, color = palette.inkSecondary, style = KanaType.caption1)
                                    }
                                }
                                if (rowIds.size < rowLimit) {
                                    repeat(rowLimit - rowIds.size) { Box(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "gojuon_drawer") {
            val drawerInt = remember { MutableInteractionSource() }
            val drawerPressed by drawerInt.collectIsPressedAsState()
            StudyPlate(elevated = false, cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .iosPressScale(pressed = drawerPressed, pressedScale = 0.985f)
                            .clickable(interactionSource = drawerInt, indication = null, role = Role.Button) { gojuonExpanded = !gojuonExpanded },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Gojuon chart", color = palette.inkPrimary, style = KanaType.headline)
                            Text("Lookup only. Drills never follow chart order.", color = palette.inkSecondary, style = KanaType.footnote.copy(fontWeight = FontWeight.Normal))
                        }
                        Box(Modifier.clip(CircleShape).background(palette.canvasAlt).padding(horizontal = 14.dp, vertical = 7.dp)) {
                            Text(if (gojuonExpanded) "Hide" else "Open", color = palette.inkPrimary, style = KanaType.footnote)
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
                                val cellInt = remember { MutableInteractionSource() }
                                val cellPressed by cellInt.collectIsPressedAsState()
                                Column(
                                    modifier = Modifier
                                        .width(56.dp)
                                        .defaultMinSize(minHeight = 52.dp)
                                        .iosPressScale(pressed = cellPressed)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.canvasAlt)
                                        .clickable(interactionSource = cellInt, indication = null, role = Role.Button) { onSelectKana(ch.id) }
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(ch.glyph, color = palette.inkPrimary, fontFamily = glyphFont, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                    Text(ch.romaji, color = palette.inkSecondary, style = KanaType.caption1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun masteryFillColor(level: Int, palette: KanaPalette): Color = when (level) {
    0 -> palette.canvasAlt
    1 -> palette.vermilionSoft
    2 -> palette.amberSoft
    3 -> palette.ankiNewBlueSoft
    else -> palette.ankiReviewGreenSoft
}
