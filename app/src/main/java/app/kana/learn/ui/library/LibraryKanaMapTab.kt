package app.kana.learn.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import app.kana.learn.model.ConfusionCluster
import app.kana.learn.model.KanaChar
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.ScriptType
import app.kana.learn.ui.components.IosSegmentedControl
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.CandyEmblem
import app.kana.learn.ui.icons.CandyEmblemKind
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaPalette
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tabular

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
    val reduceMotion = rememberEffectiveReduceMotion()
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
    val tileRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.lg)
    val drawerCellRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = KanaSpacing.xs, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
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
                        .clip(RoundedCornerShape(KanaRadii.control))
                        .background(palette.brandSoft)
                        .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
                ) {
                    Text(
                        text = "Katakana opens after the Hiragana gate. Preview only below.",
                        color = palette.brandInk,
                        style = KanaType.footnote,
                    )
                }
            }
        }

        item(key = "cluster_count_header") {
            val countText = if (filteredClusters.size == 1) "1 group" else "${filteredClusters.size} groups"
            LibrarySectionCountHeader("Lookalike clusters", countText)
        }

        items(filteredClusters, key = { it.id }) { cluster ->
            StudyPlate(
                elevated = false,
                cornerRadius = KanaRadii.card,
                contentPadding = PaddingValues(KanaSpacing.lg),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
                    Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                        Text(cluster.title, color = palette.inkPrimary, style = KanaType.headline)
                        Text(cluster.shortNote, color = palette.inkSecondary, style = KanaType.subhead)
                    }
                    val rowLimit = if (cluster.charIds.size <= 3) cluster.charIds.size.coerceAtLeast(1) else 3
                    Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm)) {
                        cluster.charIds.chunked(rowLimit).forEach { rowIds ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                            ) {
                                rowIds.forEach { charId ->
                                    val ch = kanaById[charId] ?: return@forEach
                                    val level = (masteryByCharId[charId]?.level ?: 0).coerceIn(0, 5)
                                    KanaClusterTile(
                                        ch = ch,
                                        level = level,
                                        glyphFont = glyphFont,
                                        tileRadius = tileRadius,
                                        onClick = { onSelectKana(charId) },
                                        modifier = Modifier.weight(1f),
                                    )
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
            StudyPlate(
                elevated = false,
                cornerRadius = KanaRadii.card,
                contentPadding = PaddingValues(KanaSpacing.md),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = KanaSpacing.minTouchTarget)
                            .iosPressScale(pressed = drawerPressed, pressedScale = KanaMotion.SCALE_PRESS_SUBTLE)
                            .clickable(interactionSource = drawerInt, indication = null, role = Role.Button) {
                                gojuonExpanded = !gojuonExpanded
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = KanaSpacing.smPlus),
                            verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
                        ) {
                            Text("Gojuon chart", color = palette.inkPrimary, style = KanaType.headline)
                            Text(
                                text = "Lookup only. Drills never follow chart order.",
                                color = palette.inkSecondary,
                                style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.canvasAlt)
                                .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.sm),
                        ) {
                            Text(
                                text = if (gojuonExpanded) "Hide" else "Open",
                                color = palette.inkPrimary,
                                style = KanaType.footnote,
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = gojuonExpanded,
                        enter = if (reduceMotion) {
                            fadeIn(tween(KanaMotion.REDUCE_MOTION_FADE_MS))
                        } else {
                            fadeIn(tween(KanaMotion.CROSS_FADE_MS)) + expandVertically()
                        },
                        exit = if (reduceMotion) {
                            fadeOut(tween(KanaMotion.REDUCE_MOTION_FADE_MS))
                        } else {
                            fadeOut(tween(KanaMotion.REDUCE_MOTION_FADE_MS)) + shrinkVertically()
                        },
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                            maxItemsInEachRow = 5,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            base46Gojuon.forEach { ch ->
                                val cellInt = remember { MutableInteractionSource() }
                                val cellPressed by cellInt.collectIsPressedAsState()
                                Column(
                                    modifier = Modifier
                                        .width(KanaSpacing.topHeaderBarHeight)
                                        .defaultMinSize(minHeight = KanaSpacing.gojuonCellMinHeight)
                                        .iosPressScale(pressed = cellPressed)
                                        .clip(RoundedCornerShape(drawerCellRadius))
                                        .background(palette.canvasAlt)
                                        .clickable(interactionSource = cellInt, indication = null, role = Role.Button) {
                                            onSelectKana(ch.id)
                                        }
                                        .padding(vertical = KanaSpacing.xs),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = ch.glyph,
                                        color = palette.inkPrimary,
                                        style = KanaStudyGlyphType.cell.copy(fontFamily = glyphFont),
                                    )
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

@Composable
private fun KanaClusterTile(
    ch: KanaChar,
    level: Int,
    glyphFont: androidx.compose.ui.text.font.FontFamily,
    tileRadius: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val tileInt = remember { MutableInteractionSource() }
    val tilePressed by tileInt.collectIsPressedAsState()
    val tierColor = when (level) {
        0 -> palette.inkSecondary
        1, 2 -> palette.brandInk
        3 -> palette.ankiNewBlue
        else -> palette.ankiReviewGreen
    }
    val emblemKind = when (level) {
        5 -> CandyEmblemKind.CROWN
        4 -> CandyEmblemKind.GEM
        3 -> CandyEmblemKind.FLAME
        1, 2 -> CandyEmblemKind.LOOKALIKE_MIRROR
        else -> null
    }

    Column(
        modifier = modifier
            .iosPressScale(pressed = tilePressed)
            .clip(RoundedCornerShape(tileRadius))
            .background(masteryFillColor(level, palette))
            .clickable(interactionSource = tileInt, indication = null, role = Role.Button, onClick = onClick)
            .padding(vertical = KanaSpacing.smPlus, horizontal = KanaSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "L$level",
                color = tierColor,
                style = KanaType.caption1.copy(fontWeight = FontWeight.Bold).tabular(),
            )
            if (emblemKind != null) {
                CandyEmblem(
                    kind = emblemKind,
                    size = KanaSpacing.closeGlyphSize,
                    contentDescription = "Level $level tier",
                )
            }
        }
        Text(
            text = ch.glyph,
            color = palette.inkPrimary,
            style = KanaStudyGlyphType.tile.copy(fontFamily = glyphFont),
        )
        Text(ch.romaji, color = palette.inkSecondary, style = KanaType.caption1)
    }
}

private fun masteryFillColor(level: Int, palette: KanaPalette): Color = when (level) {
    0 -> palette.canvasAlt
    1, 2 -> palette.brandSoft
    3 -> palette.ankiNewBlueSoft
    else -> palette.ankiReviewGreenSoft
}
