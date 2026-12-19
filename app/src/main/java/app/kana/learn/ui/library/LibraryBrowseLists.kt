package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

@Composable
internal fun KanjiBrowseList(
    kanjiList: List<JlptKanji>,
    onSelectKanji: (JlptKanji) -> Unit,
    bottomDockPadding: PaddingValues,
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

    val rows = remember(kanjiList) { kanjiList.chunked(2) }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = bottomDockPadding.calculateBottomPadding() + 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = "${kanjiList.size} kanji",
                color = palette.inkMuted,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }
        items(rows) { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { kanji ->
                    StudyPlate(
                        elevated = false,
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.weight(1f).clickable { onSelectKanji(kanji) },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = kanji.kanji,
                                    color = palette.inkPrimary,
                                    fontFamily = ZenKakuFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 32.sp,
                                    lineHeight = 36.sp,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.indigoSoft)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(kanji.level, color = palette.indigo, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                            Text(
                                text = kanji.meaning,
                                color = palette.inkPrimary,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val reading = listOfNotNull(
                                kanji.onyomi.firstOrNull()?.takeIf { it.isNotBlank() },
                                kanji.kunyomi.firstOrNull()?.takeIf { it.isNotBlank() },
                            ).joinToString(" · ")
                            if (reading.isNotBlank()) {
                                Text(reading, color = palette.inkSecondary, fontFamily = ZenKakuFamily, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun GrammarBrowseList(
    grammarList: List<JlptGrammarPoint>,
    onSelectGrammar: (JlptGrammarPoint) -> Unit,
    bottomDockPadding: PaddingValues,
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
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = bottomDockPadding.calculateBottomPadding() + 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = "${grammarList.size} patterns",
                color = palette.inkMuted,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }
        items(grammarList, key = { it.id }) { grammar ->
            StudyPlate(
                elevated = false,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth().clickable { onSelectGrammar(grammar) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.vermilionSoft)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(grammar.level, color = palette.vermilion, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                            Text(
                                text = grammar.pattern,
                                color = palette.inkPrimary,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = grammar.meaning,
                            color = palette.inkSecondary,
                            fontFamily = ZenKakuFamily,
                            fontSize = 13.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(KanaIcons.ChevronRight, "Inspect pattern", tint = palette.inkMuted, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
internal fun EmptySearchCard(
    title: String,
    body: String,
    drawableName: String = KanaAssets.EMPTY_SEARCH,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        StudyPlate(
            elevated = true,
            cornerRadius = 24.dp,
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
                    cornerRadius = 16.dp,
                    fallbackLabel = "Poko",
                    modifier = Modifier.fillMaxWidth().height(156.dp),
                )
                Text(title, color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(body, color = palette.inkSecondary, fontFamily = ZenKakuFamily, fontSize = 13.5.sp, textAlign = TextAlign.Center)
            }
        }
    }
}
