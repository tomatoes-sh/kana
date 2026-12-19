package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.KanaChar
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tabular

@Composable
internal fun ConfusionHeatmapTab(
    confusions: List<ConfusionEntry>,
    kanaById: Map<String, KanaChar>,
    searchQuery: String,
    listState: LazyListState,
    onDrillPair: (shownId: String, pickedId: String) -> Unit,
    bottomClearance: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)

    val sortedPairs = remember(confusions, searchQuery, kanaById) {
        val q = searchQuery.trim().lowercase()
        confusions
            .filter { it.count > 0 }
            .sortedByDescending { it.count }
            .filter { entry ->
                if (q.isEmpty()) return@filter true
                val shown = kanaById[entry.shownId]
                val picked = kanaById[entry.pickedId]
                (shown != null && (shown.glyph.contains(q) || shown.romaji.lowercase().contains(q))) ||
                    (picked != null && (picked.glyph.contains(q) || picked.romaji.lowercase().contains(q)))
            }
    }

    if (sortedPairs.isEmpty()) {
        EmptySearchCard(
            title = "No mix-ups yet",
            body = "Once a lookalike pair trips you up in a lesson, it shows up here for targeted drills.",
            drawableName = KanaAssets.EMPTY_HEATMAP,
            modifier = modifier,
        )
        return
    }

    val maxCount = sortedPairs.maxOf { it.count }.coerceAtLeast(1)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomClearance),
    ) {
        item(key = "mixups_header") {
            LibrarySectionCountHeader(
                title = if (searchQuery.isNotBlank()) "Top Hits" else "Frequent Mix-ups",
                countLabel = "${sortedPairs.size} Found",
            )
        }

        itemsIndexed(
            items = sortedPairs,
            key = { _, it -> "${it.shownId}_${it.pickedId}" },
        ) { idx, entry ->
            val shown = kanaById[entry.shownId]
            val picked = kanaById[entry.pickedId]
            val shownGlyph = shown?.glyph ?: entry.shownId
            val pickedGlyph = picked?.glyph ?: entry.pickedId
            val barFraction = (entry.count.toFloat() / maxCount.toFloat()).coerceIn(0.12f, 1f)
            val shape = groupedRowShape(idx, sortedPairs.lastIndex)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.studyPlate),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.canvasAlt)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(
                            text = shownGlyph,
                            color = palette.ankiReviewGreen,
                            fontFamily = glyphFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            lineHeight = 30.sp,
                        )
                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .height(22.dp)
                                .background(palette.divider),
                        )
                        Text(
                            text = pickedGlyph,
                            color = palette.vermilion,
                            fontFamily = glyphFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            lineHeight = 30.sp,
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (shown != null && picked != null) {
                                    "${shown.romaji} vs ${picked.romaji}"
                                } else {
                                    "$shownGlyph vs $pickedGlyph"
                                },
                                color = palette.inkPrimary,
                                style = KanaType.headline,
                            )
                            Text(
                                text = "${entry.count}x",
                                color = palette.vermilion,
                                style = KanaType.footnote.copy(
                                    fontFamily = ZenMaruFamily,
                                    fontWeight = FontWeight.Black,
                                ).tabular(),
                            )
                        }
                        Text(
                            text = "Shown $shownGlyph, picked $pickedGlyph",
                            color = palette.inkSecondary,
                            style = KanaType.subhead,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(palette.wakeUnlit),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(barFraction)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(palette.vermilion),
                            )
                        }
                    }

                    SpringKeycap(
                        onClick = { onDrillPair(entry.shownId, entry.pickedId) },
                        containerColor = palette.vermilionSoft,
                        contentColor = palette.vermilion,
                        borderColor = Color.Transparent,
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "Drill",
                            color = palette.vermilion,
                            style = KanaType.footnote.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                if (idx < sortedPairs.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 100.dp),
                        thickness = 0.5.dp,
                        color = palette.divider,
                    )
                }
            }
        }
    }
}
