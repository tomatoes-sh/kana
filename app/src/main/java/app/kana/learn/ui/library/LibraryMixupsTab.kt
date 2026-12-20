package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.KanaChar
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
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
    listState: LazyListState,
    onDrillPair: (shownId: String, pickedId: String) -> Unit,
    onStartSpeedCheck: () -> Unit = {},
    bottomClearance: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val sortedPairs = remember(confusions) {
        confusions.filter { it.count > 0 }.sortedByDescending { it.count }
    }

    if (sortedPairs.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().padding(bottom = bottomClearance),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = KanaSpacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
            ) {
                CastStageView(
                    member = CastMember.POKO,
                    reaction = CastReaction.IDLE,
                    modifier = Modifier.size(KanaSpacing.castAvatarEmpty),
                    contentDescription = "Poko tea tanuki waiting for kana mix-ups",
                )
                Text(
                    text = "No kana mix-ups logged yet",
                    color = palette.inkPrimary,
                    style = KanaType.title2,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Finish the 2-minute speed check or a unit to map your lookalike traps.",
                    color = palette.inkSecondary,
                    style = KanaType.subhead,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(KanaSpacing.xs))
                TactileBevelTextButton(
                    text = "Test kana speed",
                    onClick = onStartSpeedCheck,
                    tone = KanaButtonTone.BRAND_YUZU,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        return
    }

    val maxCount = sortedPairs.maxOf { it.count }.coerceAtLeast(1)
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = KanaSpacing.xs, bottom = bottomClearance),
    ) {
        item(key = "mixups_header") {
            val pairLabel = if (sortedPairs.size == 1) "1 pair" else "${sortedPairs.size} pairs"
            LibrarySectionCountHeader("Frequent mix-ups", pairLabel)
        }

        itemsIndexed(items = sortedPairs, key = { _, it -> "${it.shownId}_${it.pickedId}" }) { idx, entry ->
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
                AdaptiveAccessibilityRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(KanaSpacing.md),
                    horizontalSpacing = KanaSpacing.md,
                    verticalSpacing = KanaSpacing.smPlus,
                    leadingContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(innerRadius))
                                    .background(palette.canvasAlt)
                                    .padding(horizontal = KanaSpacing.smPlus, vertical = KanaSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                            ) {
                                Text(
                                    text = shownGlyph,
                                    color = palette.ankiReviewGreen,
                                    style = KanaStudyGlyphType.pair.copy(fontFamily = glyphFont),
                                )
                                Box(
                                    modifier = Modifier
                                        .width(KanaSpacing.hairline)
                                        .height(KanaSpacing.iconNav)
                                        .background(palette.divider),
                                )
                                Text(
                                    text = pickedGlyph,
                                    color = palette.ankiLearnRed,
                                    style = KanaStudyGlyphType.pair.copy(fontFamily = glyphFont),
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f, fill = false),
                                verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                                ) {
                                    Text(
                                        text = if (shown != null && picked != null) "${shown.romaji} vs ${picked.romaji}" else "$shownGlyph vs $pickedGlyph",
                                        color = palette.inkPrimary,
                                        style = KanaType.headline,
                                    )
                                    Text(
                                        text = "${entry.count}x",
                                        color = palette.ankiLearnRed,
                                        style = KanaType.footnote.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black).tabular(),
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
                                        .height(KanaSpacing.progressBarThin)
                                        .clip(CircleShape)
                                        .background(palette.wakeUnlit),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(barFraction)
                                            .height(KanaSpacing.progressBarThin)
                                            .clip(CircleShape)
                                            .background(palette.ankiLearnRed),
                                    )
                                }
                            }
                        }
                    },
                    trailingContent = {
                        TactileBevelTextButton(
                            text = "Drill",
                            onClick = { onDrillPair(entry.shownId, entry.pickedId) },
                            tone = KanaButtonTone.SURFACE_ELEVATED,
                            cornerRadius = innerRadius,
                            lipDepth = KanaSpacing.bevelLipKeycap,
                            modifier = Modifier.width(KanaSpacing.companionCardWidth),
                        )
                    },
                )

                if (idx < sortedPairs.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = KanaSpacing.mixupDividerInset),
                        thickness = KanaSpacing.hairline,
                        color = palette.divider,
                    )
                }
            }
        }
    }
}
