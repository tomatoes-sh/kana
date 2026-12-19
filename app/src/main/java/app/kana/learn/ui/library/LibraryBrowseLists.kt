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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.InsetGroupedRow
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

@Composable
internal fun KanjiBrowseList(
    kanjiList: List<JlptKanji>,
    isSearching: Boolean,
    listState: LazyListState,
    onSelectKanji: (JlptKanji) -> Unit,
    bottomClearance: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    if (kanjiList.isEmpty()) {
        EmptySearchCard(
            title = "No kanji matched",
            body = "Try a shorter meaning or switch the level filter to All.",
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
            LibrarySectionCountHeader(
                title = if (isSearching) "Top Hits" else "JLPT Kanji",
                countLabel = "${kanjiList.size} Found",
            )
        }

        itemsIndexed(
            items = kanjiList,
            key = { _, item -> item.id },
        ) { idx, kanji ->
            val shape = groupedRowShape(idx, kanjiList.lastIndex)
            val reading = listOfNotNull(
                kanji.onyomi.firstOrNull()?.takeIf { it.isNotBlank() },
                kanji.kunyomi.firstOrNull()?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            val subtitle = if (reading.isNotBlank()) reading else "${kanji.strokes} strokes"

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.studyPlate),
            ) {
                InsetGroupedRow(
                    title = kanji.meaning,
                    subtitle = subtitle,
                    leading = {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.canvasAlt),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = kanji.kanji,
                                color = palette.inkPrimary,
                                fontFamily = ZenKakuFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp,
                                lineHeight = 24.sp,
                            )
                        }
                    },
                    trailing = {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.ankiNewBlueSoft)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = kanji.level,
                                color = palette.ankiNewBlue,
                                style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    },
                    showChevron = true,
                    showDivider = idx < kanjiList.lastIndex,
                    dividerLeadingInset = 56.dp,
                    onClick = { onSelectKanji(kanji) },
                )
            }
        }
    }
}

@Composable
internal fun GrammarBrowseList(
    grammarList: List<JlptGrammarPoint>,
    isSearching: Boolean,
    listState: LazyListState,
    onSelectGrammar: (JlptGrammarPoint) -> Unit,
    bottomClearance: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    if (grammarList.isEmpty()) {
        EmptySearchCard(
            title = "No pattern matched",
            body = "Try a shorter word or switch the level filter to All.",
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
            LibrarySectionCountHeader(
                title = if (isSearching) "Top Hits" else "Grammar Patterns",
                countLabel = "${grammarList.size} Found",
            )
        }

        itemsIndexed(
            items = grammarList,
            key = { _, item -> item.id },
        ) { idx, grammar ->
            val shape = groupedRowShape(idx, grammarList.lastIndex)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.studyPlate),
            ) {
                InsetGroupedRow(
                    title = grammar.pattern,
                    subtitle = grammar.meaning,
                    leading = {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.vermilionSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = grammar.level,
                                color = palette.vermilion,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                        }
                    },
                    showChevron = true,
                    showDivider = idx < grammarList.lastIndex,
                    dividerLeadingInset = 56.dp,
                    onClick = { onSelectGrammar(grammar) },
                )
            }
        }
    }
}

@Composable
internal fun LibrarySectionCountHeader(
    title: String,
    countLabel: String,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = palette.inkSecondary,
            style = KanaType.footnote,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = countLabel,
            color = palette.inkMuted,
            style = KanaType.footnote.tabular(),
        )
    }
}

internal fun groupedRowShape(index: Int, lastIndex: Int) = when {
    lastIndex <= 0 -> RoundedCornerShape(18.dp)
    index == 0 -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    index == lastIndex -> RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp)
    else -> RectangleShape
}

@Composable
internal fun EmptySearchCard(
    title: String,
    body: String,
    drawableName: String = KanaAssets.EMPTY_SEARCH,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val imageRadius = concentricRadius(22.dp, 8.dp)
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        StudyPlate(
            elevated = false,
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KanaAssetImage(
                    drawableName = drawableName,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    cornerRadius = imageRadius,
                    fallbackLabel = "No matches",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp),
                )
                Text(
                    text = title,
                    color = palette.inkPrimary,
                    style = KanaType.title3,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = body,
                    color = palette.inkSecondary,
                    style = KanaType.subhead,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
