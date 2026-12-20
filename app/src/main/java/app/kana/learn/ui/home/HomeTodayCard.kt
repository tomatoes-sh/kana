package app.kana.learn.ui.home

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.kana.learn.engine.DailyFocusPlan
import app.kana.learn.engine.FocusAction
import app.kana.learn.model.HomeUnitPreviewItem
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.components.WakeBars
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tabular

@Composable
internal fun TodayUnitCard(
    todayUnit: HomeTodayUnitUi,
    activeCompanion: String = "hachi",
    hourOfDay: Int,
    focusPlan: DailyFocusPlan? = null,
    onPlayAudio: (String) -> Unit,
    onPrimaryAction: () -> Unit,
    onTickHaptic: (() -> Unit)?,
) {
    val palette = KanaThemeTokens.palette
    val isAccessibilityScale = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val outerRadius = KanaRadii.card
    val cardPadding = KanaSpacing.md
    // Exact V11 call-site concentric math: r_inner = max(0, 20 - 12) = 8dp
    val chipRadius = KanaRadii.concentric(outerRadius, cardPadding)

    val timeLabel = when (focusPlan?.action) {
        FocusAction.REVIEW_FIRST -> "Priority review"
        FocusAction.TAME_LEECH -> "Tricky pair"
        else -> when (hourOfDay) {
            in 5..11 -> "Morning session"
            in 12..17 -> "Afternoon session"
            else -> "Evening session"
        }
    }
    val castMember = CastMember.fromId(focusPlan?.speakerId ?: activeCompanion)
    val headlineText = focusPlan?.headline ?: todayUnit.title
    val rationaleText = focusPlan?.rationale ?: todayUnit.subtitle
    val ctaLabel = focusPlan?.ctaLabel ?: "Start Unit ${todayUnit.unitNumber}"

    val progress = if (todayUnit.totalUnitsInTrack > 0) {
        todayUnit.completedUnitsInTrack.toFloat() / todayUnit.totalUnitsInTrack.toFloat()
    } else {
        0f
    }

    StudyPlate(
        modifier = Modifier
            .fillMaxWidth()
            .staggeredSpringReveal(index = 0, key = "home_today_${todayUnit.unitId}"),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = outerRadius,
        contentPadding = PaddingValues(cardPadding),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                ) {
                    AdaptiveAccessibilityRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalSpacing = KanaSpacing.sm,
                        verticalSpacing = KanaSpacing.xs,
                        leadingContent = {
                            Text(
                                text = timeLabel,
                                color = palette.brandInk,
                                style = KanaType.footnote,
                                maxLines = if (isAccessibilityScale) Int.MAX_VALUE else 1,
                            )
                        },
                        trailingContent = {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(KanaRadii.pill))
                                    .background(palette.elevatedL2)
                                    .padding(horizontal = KanaSpacing.sm, vertical = KanaSpacing.xxs),
                            ) {
                                Text(
                                    text = "Unit ${todayUnit.unitNumber} · ${todayUnit.estimatedMinutes} min",
                                    color = palette.inkSecondary,
                                    style = KanaType.caption1.tabular(),
                                    maxLines = if (isAccessibilityScale) Int.MAX_VALUE else 1,
                                )
                            }
                        },
                    )

                    Text(
                        text = headlineText,
                        color = palette.inkPrimary,
                        style = KanaType.title2,
                        maxLines = if (isAccessibilityScale) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = rationaleText,
                        color = palette.inkSecondary,
                        style = KanaType.subhead,
                        maxLines = if (isAccessibilityScale) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                CastStageView(
                    member = castMember,
                    reaction = CastReaction.IDLE,
                    modifier = Modifier.size(KanaSpacing.castAvatarCard),
                    contentDescription = "${castMember.displayName} study companion",
                )
            }

            if (todayUnit.previewItems.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                ) {
                    todayUnit.previewItems.take(3).forEach { item ->
                        AudioPreviewChip(
                            item = item,
                            cornerRadius = chipRadius,
                            onClick = { onPlayAudio(item.audioKey ?: item.glyph) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                AdaptiveAccessibilityRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalSpacing = KanaSpacing.sm,
                    verticalSpacing = KanaSpacing.xxs,
                    leadingContent = {
                        Text(
                            text = "Track progress",
                            color = palette.inkMuted,
                            style = KanaType.footnote,
                        )
                    },
                    trailingContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
                        ) {
                            RollingNumberText(
                                value = todayUnit.completedUnitsInTrack,
                                color = palette.inkPrimary,
                                style = KanaType.footnote,
                            )
                            Text(
                                text = " of ${todayUnit.totalUnitsInTrack} units",
                                color = palette.inkSecondary,
                                style = KanaType.footnote.tabular(),
                            )
                        }
                    },
                )
                WakeBars(
                    progress = progress,
                    bars = todayUnit.totalUnitsInTrack.coerceIn(10, 38),
                    accentColor = palette.brandFill,
                    height = KanaSpacing.wakeBarHeightHome,
                    onTickHaptic = onTickHaptic,
                )
            }

            // Strictly ONE filled primary CTA on HomeScreen (A07), concentric with card (20 - 12 = 8dp)
            TactileBevelTextButton(
                text = ctaLabel,
                tone = KanaButtonTone.BRAND_YUZU,
                cornerRadius = chipRadius,
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AudioPreviewChip(
    item: HomeUnitPreviewItem,
    cornerRadius: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val isAccessibilityScale = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val primaryReading = item.reading
        .substringBefore("/")
        .substringBefore("・")
        .substringBefore(",")
        .trim()
    val subLine = primaryReading.ifBlank { item.meaning }
    // Locked strictly to KanaType's 4 UI sizes (title2 22sp for 1-2 glyphs, headline 16sp for longer)
    val glyphStyle = (if (item.glyph.length <= 2) KanaType.title2 else KanaType.headline)
        .copy(fontFamily = glyphFont, fontWeight = FontWeight.Bold)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = KanaSpacing.audioChipMinHeight)
            .iosPressScale(pressed = pressed, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(cornerRadius))
            .background(palette.elevatedL2)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = KanaSpacing.sm, vertical = KanaSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
            ) {
                Text(
                    text = item.glyph,
                    color = palette.inkPrimary,
                    style = glyphStyle,
                    maxLines = if (isAccessibilityScale) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = KanaIcons.Speaker,
                    contentDescription = "Play ${item.glyph}",
                    tint = palette.brandInk,
                    modifier = Modifier.size(KanaSpacing.iconSm),
                )
            }
            if (subLine.isNotBlank()) {
                Text(
                    text = subLine,
                    color = palette.inkSecondary,
                    style = KanaType.caption1,
                    maxLines = if (isAccessibilityScale) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
