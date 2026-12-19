package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.KanaChar
import app.kana.learn.ui.art.AnimalMood
import app.kana.learn.ui.art.MarkerAnimal
import app.kana.learn.ui.art.MarkerAnimalRig
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*

@Composable
internal fun ConfusionHeatmapTab(
    confusions: List<ConfusionEntry>,
    kanaById: Map<String, KanaChar>,
    listState: LazyListState,
    onDrillPair: (shownId: String, pickedId: String) -> Unit,
    bottomClearance: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val sortedPairs = remember(confusions) {
        confusions.filter { it.count > 0 }.sortedByDescending { it.count }
    }

    if (sortedPairs.isEmpty()) {
        val defaultShownId = if ("h_nu" in kanaById) "h_nu" else kanaById.keys.firstOrNull().orEmpty()
        val defaultPickedId = if ("h_me" in kanaById) "h_me" else defaultShownId
        val ctaInt = remember { MutableInteractionSource() }
        val ctaPressed by ctaInt.collectIsPressedAsState()

        Box(
            modifier = modifier.fillMaxSize().padding(bottom = bottomClearance),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MarkerAnimalRig(
                    animal = MarkerAnimal.TANUKI,
                    mood = AnimalMood.THINKING,
                    size = 132.dp,
                    contentDescription = "Curious Tanuki studying lookalike kana",
                )
                Text(
                    text = "No mix-ups yet",
                    color = palette.inkPrimary,
                    style = KanaType.title2,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "When a lookalike pair trips you up in a lesson, it lands here so you can drill the stroke difference head-to-head.",
                    color = palette.inkSecondary,
                    style = KanaType.subhead,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 180.dp, minHeight = 48.dp)
                        .iosPressScale(pressed = ctaPressed)
                        .clip(CircleShape)
                        .background(palette.vermilion)
                        .clickable(interactionSource = ctaInt, indication = null, role = Role.Button) {
                            onDrillPair(defaultShownId, defaultPickedId)
                        }
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Run twin drill", color = Color.White, style = KanaType.headline)
                }
            }
        }
        return
    }

    val maxCount = sortedPairs.maxOf { it.count }.coerceAtLeast(1)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomClearance),
    ) {
        item(key = "mixups_header") {
            LibrarySectionCountHeader("Frequent Mix-ups", "${sortedPairs.size} Found")
        }

        itemsIndexed(items = sortedPairs, key = { _, it -> "${it.shownId}_${it.pickedId}" }) { idx, entry ->
            val shown = kanaById[entry.shownId]
            val picked = kanaById[entry.pickedId]
            val shownGlyph = shown?.glyph ?: entry.shownId
            val pickedGlyph = picked?.glyph ?: entry.pickedId
            val barFraction = (entry.count.toFloat() / maxCount.toFloat()).coerceIn(0.12f, 1f)
            val shape = groupedRowShape(idx, sortedPairs.lastIndex)
            val drillInt = remember { MutableInteractionSource() }
            val drillPressed by drillInt.collectIsPressedAsState()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.studyPlate),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(palette.canvasAlt).padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(shownGlyph, color = palette.ankiReviewGreen, fontFamily = glyphFont, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 30.sp)
                        Box(Modifier.width(0.5.dp).height(22.dp).background(palette.divider))
                        Text(pickedGlyph, color = palette.vermilion, fontFamily = glyphFont, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 30.sp)
                    }

                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (shown != null && picked != null) "${shown.romaji} vs ${picked.romaji}" else "$shownGlyph vs $pickedGlyph",
                                color = palette.inkPrimary,
                                style = KanaType.headline,
                            )
                            Text(
                                text = "${entry.count}x",
                                color = palette.vermilion,
                                style = KanaType.footnote.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black).tabular(),
                            )
                        }
                        Text("Shown $shownGlyph, picked $pickedGlyph", color = palette.inkSecondary, style = KanaType.subhead)
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(palette.wakeUnlit)) {
                            Box(Modifier.fillMaxWidth(barFraction).height(6.dp).clip(CircleShape).background(palette.vermilion))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 60.dp, minHeight = 48.dp)
                            .iosPressScale(pressed = drillPressed)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.vermilionSoft)
                            .clickable(interactionSource = drillInt, indication = null, role = Role.Button) {
                                onDrillPair(entry.shownId, entry.pickedId)
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Drill", color = palette.vermilion, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold))
                    }
                }

                if (idx < sortedPairs.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(start = 100.dp), thickness = 0.5.dp, color = palette.divider)
                }
            }
        }
    }
}
