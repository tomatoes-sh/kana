package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.ui.art.AnimalMood
import app.kana.learn.ui.art.MarkerAnimal
import app.kana.learn.ui.art.MarkerAnimalRig
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*

@Composable
internal fun KanjiBrowseList(
    kanjiList: List<JlptKanji>,
    listState: LazyListState,
    onSelectKanji: (JlptKanji) -> Unit,
    bottomClearance: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    if (kanjiList.isEmpty()) {
        EmptyLibraryView(
            title = "No kanji in this filter",
            body = "Switch the JLPT level filter back to All to browse all kanji.",
            modifier = modifier,
        )
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomClearance),
    ) {
        item(key = "kanji_header") {
            LibrarySectionCountHeader("JLPT Kanji", "${kanjiList.size} Found")
        }
        itemsIndexed(items = kanjiList, key = { _, item -> item.id }) { idx, kanji ->
            val reading = listOfNotNull(
                kanji.onyomi.firstOrNull()?.takeIf { it.isNotBlank() },
                kanji.kunyomi.firstOrNull()?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            LibraryGroupedRow(
                shape = groupedRowShape(idx, kanjiList.lastIndex),
                title = kanji.meaning,
                subtitle = reading.ifBlank { "${kanji.strokes} strokes" },
                showDivider = idx < kanjiList.lastIndex,
                onClick = { onSelectKanji(kanji) },
                leading = {
                    Box(
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(palette.canvasAlt),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(kanji.kanji, color = palette.inkPrimary, fontFamily = ZenKakuFamily, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 24.sp)
                    }
                },
                trailing = {
                    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(palette.ankiNewBlueSoft).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Text(kanji.level, color = palette.ankiNewBlue, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold))
                    }
                },
            )
        }
    }
}

@Composable
internal fun GrammarBrowseList(
    grammarList: List<JlptGrammarPoint>,
    listState: LazyListState,
    onSelectGrammar: (JlptGrammarPoint) -> Unit,
    bottomClearance: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    if (grammarList.isEmpty()) {
        EmptyLibraryView(
            title = "No grammar in this filter",
            body = "Switch the JLPT level filter back to All to see every pattern.",
            modifier = modifier,
        )
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomClearance),
    ) {
        item(key = "grammar_header") {
            LibrarySectionCountHeader("Grammar Patterns", "${grammarList.size} Found")
        }
        itemsIndexed(items = grammarList, key = { _, item -> item.id }) { idx, grammar ->
            LibraryGroupedRow(
                shape = groupedRowShape(idx, grammarList.lastIndex),
                title = grammar.pattern,
                subtitle = grammar.meaning,
                showDivider = idx < grammarList.lastIndex,
                onClick = { onSelectGrammar(grammar) },
                leading = {
                    Box(
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(palette.vermilionSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(grammar.level, color = palette.vermilion, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                },
            )
        }
    }
}

/**
 * Strict iOS .insetGrouped list row with 0.5dp hairline inset 56dp aligned strictly to primary text
 * (12dp start pad + 36dp leading squircle + 8dp gap = 56dp, never under the leading glyph) and GPU iosPressScale.
 */
@Composable
private fun LibraryGroupedRow(
    shape: androidx.compose.ui.graphics.Shape,
    title: String,
    subtitle: String,
    showDivider: Boolean,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val palette = KanaThemeTokens.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.studyPlate)
            .iosPressScale(pressed = pressed, pressedScale = 0.985f)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .background(if (pressed) palette.canvasAlt.copy(alpha = 0.45f) else Color.Transparent)
                .padding(start = 12.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            leading()
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = palette.inkPrimary, style = KanaType.body, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, color = palette.inkSecondary, style = KanaType.subhead, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (trailing != null) trailing()
            Icon(KanaIcons.ChevronRight, contentDescription = null, tint = palette.inkMuted.copy(alpha = 0.72f), modifier = Modifier.size(16.dp))
        }
        if (showDivider) {
            HorizontalDivider(modifier = Modifier.padding(start = 56.dp), thickness = 0.5.dp, color = palette.divider)
        }
    }
}

@Composable
internal fun LibrarySectionCountHeader(title: String, countLabel: String, modifier: Modifier = Modifier) {
    val palette = KanaThemeTokens.palette
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = palette.inkSecondary, style = KanaType.footnote, modifier = Modifier.semantics { heading() })
        Text(countLabel, color = palette.inkMuted, style = KanaType.footnote.tabular())
    }
}

internal fun groupedRowShape(index: Int, lastIndex: Int) = when {
    lastIndex <= 0 -> RoundedCornerShape(18.dp)
    index == 0 -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    index == lastIndex -> RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp)
    else -> RectangleShape
}

@Composable
internal fun EmptyLibraryView(title: String, body: String, modifier: Modifier = Modifier) {
    val palette = KanaThemeTokens.palette
    Box(modifier = modifier.fillMaxSize().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MarkerAnimalRig(MarkerAnimal.TANUKI, mood = AnimalMood.THINKING, size = 116.dp, contentDescription = title)
            Text(title, color = palette.inkPrimary, style = KanaType.title3, textAlign = TextAlign.Center)
            Text(body, color = palette.inkSecondary, style = KanaType.subhead, textAlign = TextAlign.Center)
        }
    }
}
