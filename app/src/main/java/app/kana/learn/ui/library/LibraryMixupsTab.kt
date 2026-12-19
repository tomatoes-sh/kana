package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.KanaChar
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily

@Composable
internal fun ConfusionHeatmapTab(
    confusions: List<ConfusionEntry>,
    kanaById: Map<String, KanaChar>,
    searchQuery: String,
    onDrillPair: (shownId: String, pickedId: String) -> Unit,
    bottomDockPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val tnum = TextStyle(fontFeatureSettings = "tnum")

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
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = bottomDockPadding.calculateBottomPadding() + 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = "Top mix-ups (${sortedPairs.size})",
                color = palette.inkMuted,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                style = tnum,
            )
        }

        items(sortedPairs, key = { "${it.shownId}_${it.pickedId}" }) { entry ->
            val shown = kanaById[entry.shownId]
            val picked = kanaById[entry.pickedId]
            val shownGlyph = shown?.glyph ?: entry.shownId
            val pickedGlyph = picked?.glyph ?: entry.pickedId
            val barFraction = (entry.count.toFloat() / maxCount.toFloat()).coerceIn(0.12f, 1f)

            StudyPlate(
                elevated = false,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.canvasAlt)
                            .border(1.dp, palette.studyPlateBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = shownGlyph,
                            color = palette.matcha,
                            fontFamily = glyphFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            lineHeight = 30.sp,
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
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

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (shown != null && picked != null) "${shown.romaji} vs ${picked.romaji}" else "$shownGlyph vs $pickedGlyph",
                                color = palette.inkPrimary,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            )
                            Text(
                                text = "${entry.count}x",
                                color = palette.vermilion,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                style = tnum,
                            )
                        }
                        Text(
                            text = "Shown $shownGlyph, picked $pickedGlyph",
                            color = palette.inkSecondary,
                            fontFamily = ZenKakuFamily,
                            fontSize = 12.sp,
                        )
                        Box(modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(palette.wakeUnlit)) {
                            Box(modifier = Modifier.fillMaxWidth(barFraction).height(7.dp).clip(CircleShape).background(palette.vermilion))
                        }
                    }

                    SpringKeycap(
                        onClick = { onDrillPair(entry.shownId, entry.pickedId) },
                        containerColor = palette.vermilionSoft,
                        contentColor = palette.vermilion,
                        borderColor = palette.vermilion.copy(alpha = 0.42f),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text("Drill", color = palette.vermilion, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
