package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tabular

private val QUICK_SUGGESTIONS = listOf("水", "て-form", "ぬ", "tomorrow")

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchInitialPrompt(onSelectSuggestion: (String) -> Unit) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = KanaSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
    ) {
        CastStageView(
            member = CastMember.POKO,
            reaction = CastReaction.IDLE,
            modifier = Modifier.size(KanaSpacing.castAvatarHero),
            contentDescription = "Poko tea tanuki ready to search",
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
        ) {
            Text("Search all of Kana", color = palette.inkPrimary, style = KanaType.title2, textAlign = TextAlign.Center)
            Text(
                text = "Look up 493 kanji, 124 grammar guides, 208 kana, and 5,999 Core words.",
                color = palette.inkSecondary,
                style = KanaType.subhead,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = KanaSpacing.md),
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
            modifier = Modifier.fillMaxWidth().padding(top = KanaSpacing.xs),
        ) {
            QUICK_SUGGESTIONS.forEach { chip ->
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .iosPressScale(pressed = pressed, reduceMotion = reduceMotion)
                        .defaultMinSize(minWidth = KanaSpacing.quickChipMinWidth, minHeight = KanaSpacing.minTouchTarget)
                        .clip(RoundedCornerShape(KanaRadii.pill))
                        .background(palette.studyPlate)
                        .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                            onSelectSuggestion(chip)
                        }
                        .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(chip, color = palette.inkPrimary, style = KanaType.headline)
                }
            }
        }
    }
}

@Composable
internal fun SearchNoResultsState(query: String, onClearQuery: () -> Unit) {
    val palette = KanaThemeTokens.palette
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = KanaSpacing.section),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
    ) {
        CastStageView(
            member = CastMember.POKO,
            reaction = CastReaction.IDLE,
            modifier = Modifier.size(KanaSpacing.castAvatarHero),
            contentDescription = "No search matches",
        )
        Text("No results for \"$query\"", color = palette.inkPrimary, style = KanaType.title2, textAlign = TextAlign.Center)
        Text(
            text = "Check spelling or try romaji, kana, or English.",
            color = palette.inkSecondary,
            style = KanaType.subhead,
            textAlign = TextAlign.Center,
        )
        TactileBevelTextButton(
            text = "Clear search",
            onClick = onClearQuery,
            tone = KanaButtonTone.SURFACE_ELEVATED,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun SearchCategoryGroup(title: String, count: Int, content: @Composable () -> Unit) {
    val palette = KanaThemeTokens.palette
    val countText = if (count == 1) "1 result" else "$count results"
    InsetGroupedSection(
        header = title,
        headerTrailing = { Text(countText, color = palette.inkMuted, style = KanaType.footnote.tabular()) },
        cornerRadius = KanaRadii.card,
    ) { content() }
}

@Composable
internal fun SearchResultRow(
    badgeText: String?,
    badgeBg: Color,
    badgeInk: Color,
    title: String,
    subtitle: String,
    query: String,
    showChevron: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .iosPressScale(pressed = pressed, reduceMotion = reduceMotion, pressedScale = KanaMotion.SCALE_PRESS_SUBTLE)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = KanaSpacing.topHeaderBarHeight)
                .padding(
                    start = KanaSpacing.md,
                    end = KanaSpacing.lg,
                    top = KanaSpacing.smPlus,
                    bottom = KanaSpacing.smPlus,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(KanaSpacing.searchIconBox)
                    .clip(RoundedCornerShape(KanaRadii.badge))
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                if (badgeText != null) {
                    val baseStyle = if (badgeText.length <= 1) {
                        KanaType.headline.copy(fontFamily = glyphFont)
                    } else {
                        KanaType.caption1.copy(fontWeight = FontWeight.Bold)
                    }
                    Text(text = badgeText, color = badgeInk, style = baseStyle, maxLines = 1)
                } else {
                    Icon(
                        imageVector = KanaIcons.Speaker,
                        contentDescription = "Play audio",
                        tint = badgeInk,
                        modifier = Modifier.size(KanaSpacing.closeGlyphSize),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                Text(
                    text = highlightQueryMatch(title, query, palette.brandInk, palette.brandSoft),
                    color = palette.inkPrimary,
                    style = KanaType.body.copy(fontWeight = FontWeight.Medium),
                    maxLines = if (isAx) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = highlightQueryMatch(subtitle, query, palette.brandInk, palette.brandSoft),
                    color = palette.inkSecondary,
                    style = KanaType.footnote.copy(fontWeight = FontWeight.Normal).tabular(),
                    maxLines = if (isAx) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showChevron) {
                Icon(
                    imageVector = KanaIcons.ChevronRight,
                    contentDescription = null,
                    tint = palette.inkMuted.copy(alpha = KanaAlphas.chevronMuted),
                    modifier = Modifier.size(KanaSpacing.iconSm),
                )
            }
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

private fun highlightQueryMatch(text: String, query: String, highlightInk: Color, highlightBg: Color): AnnotatedString {
    val needle = query.trim()
    if (needle.isEmpty()) return AnnotatedString(text)
    val lowText = text.lowercase()
    val lowNeedle = needle.lowercase()
    return buildAnnotatedString {
        append(text)
        var cursor = 0
        while (cursor < lowText.length) {
            val found = lowText.indexOf(lowNeedle, startIndex = cursor)
            if (found < 0) break
            addStyle(
                SpanStyle(color = highlightInk, background = highlightBg, fontWeight = FontWeight.Bold),
                found,
                (found + needle.length).coerceAtMost(text.length),
            )
            cursor = found + needle.length.coerceAtLeast(1)
        }
    }
}
