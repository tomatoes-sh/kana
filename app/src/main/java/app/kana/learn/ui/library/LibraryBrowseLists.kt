package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.tabular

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
            body = "Switch the JLPT level filter back to All to browse every kanji.",
            modifier = modifier,
        )
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = KanaSpacing.xs, bottom = bottomClearance),
    ) {
        item(key = "kanji_header") {
            LibrarySectionCountHeader("JLPT kanji", "${kanjiList.size} kanji")
        }
        itemsIndexed(items = kanjiList, key = { _, item -> item.id }) { idx, kanji ->
            val reading = listOfNotNull(
                kanji.onyomi.firstOrNull()?.takeIf { it.isNotBlank() },
                kanji.kunyomi.firstOrNull()?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            LibraryGroupedRow(
                shape = groupedRowShape(idx, kanjiList.lastIndex),
                title = kanji.meaning,
                subtitle = reading.ifBlank { if (kanji.strokes == 1) "1 stroke" else "${kanji.strokes} strokes" },
                showDivider = idx < kanjiList.lastIndex,
                onClick = { onSelectKanji(kanji) },
                leading = {
                    Box(
                        modifier = Modifier
                            .size(KanaSpacing.searchIconBox)
                            .clip(RoundedCornerShape(KanaRadii.badge))
                            .background(palette.canvasAlt),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = kanji.kanji,
                            color = palette.inkPrimary,
                            style = KanaStudyGlyphType.cell.copy(fontFamily = ZenKakuFamily),
                        )
                    }
                },
                trailing = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(KanaRadii.badge))
                            .background(palette.ankiNewBlueSoft)
                            .padding(horizontal = KanaSpacing.sm, vertical = KanaSpacing.xxs),
                    ) {
                        Text(
                            text = kanji.level,
                            color = palette.ankiNewBlue,
                            style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                        )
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
        contentPadding = PaddingValues(top = KanaSpacing.xs, bottom = bottomClearance),
    ) {
        item(key = "grammar_header") {
            val countText = if (grammarList.size == 1) "1 pattern" else "${grammarList.size} patterns"
            LibrarySectionCountHeader("Grammar patterns", countText)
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
                        modifier = Modifier
                            .size(KanaSpacing.searchIconBox)
                            .clip(RoundedCornerShape(KanaRadii.badge))
                            .background(palette.brandSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = grammar.level,
                            color = palette.brandInk,
                            style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                },
            )
        }
    }
}

/**
 * Strict iOS .insetGrouped row with 0.5dp hairline inset 56dp aligned to primary text.
 */
@Composable
private fun LibraryGroupedRow(
    shape: Shape,
    title: String,
    subtitle: String,
    showDivider: Boolean,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val palette = KanaThemeTokens.palette
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.studyPlate)
            .iosPressScale(pressed = pressed, pressedScale = KanaMotion.SCALE_PRESS_SUBTLE)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = KanaSpacing.topHeaderBarHeight)
                .background(if (pressed) palette.canvasAlt.copy(alpha = KanaAlphas.disabledFill) else Color.Transparent)
                .padding(
                    start = KanaSpacing.md,
                    end = KanaSpacing.lg,
                    top = KanaSpacing.smPlus,
                    bottom = KanaSpacing.smPlus,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
        ) {
            leading()
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                Text(
                    text = title,
                    color = palette.inkPrimary,
                    style = KanaType.body,
                    maxLines = if (isAx) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = palette.inkSecondary,
                        style = KanaType.subhead.tabular(),
                        maxLines = if (isAx) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) trailing()
            Icon(
                imageVector = KanaIcons.ChevronRight,
                contentDescription = null,
                tint = palette.inkMuted.copy(alpha = KanaAlphas.chevronMuted),
                modifier = Modifier.size(KanaSpacing.iconSm),
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = KanaSpacing.hairlineTextInset),
                thickness = KanaSpacing.hairline,
                color = palette.divider,
            )
        }
    }
}

@Composable
internal fun LibrarySectionCountHeader(title: String, countLabel: String, modifier: Modifier = Modifier) {
    val palette = KanaThemeTokens.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = KanaSpacing.md,
                end = KanaSpacing.md,
                top = KanaSpacing.xs,
                bottom = KanaSpacing.sm,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = palette.inkSecondary, style = KanaType.footnote, modifier = Modifier.semantics { heading() })
        Text(countLabel, color = palette.inkMuted, style = KanaType.footnote.tabular())
    }
}

internal fun groupedRowShape(index: Int, lastIndex: Int): Shape = when {
    lastIndex <= 0 -> RoundedCornerShape(KanaRadii.card)
    index == 0 -> RoundedCornerShape(topStart = KanaRadii.card, topEnd = KanaRadii.card)
    index == lastIndex -> RoundedCornerShape(bottomStart = KanaRadii.card, bottomEnd = KanaRadii.card)
    else -> RectangleShape
}

@Composable
internal fun EmptyLibraryView(title: String, body: String, modifier: Modifier = Modifier) {
    val palette = KanaThemeTokens.palette
    Box(
        modifier = modifier.fillMaxSize().padding(horizontal = KanaSpacing.xxl),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
        ) {
            CastStageView(
                member = CastMember.POKO,
                reaction = CastReaction.IDLE,
                modifier = Modifier.size(KanaSpacing.castAvatarEmpty),
                contentDescription = title,
            )
            Text(title, color = palette.inkPrimary, style = KanaType.title2, textAlign = TextAlign.Center)
            Text(body, color = palette.inkSecondary, style = KanaType.subhead, textAlign = TextAlign.Center)
        }
    }
}
