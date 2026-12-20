package app.kana.learn.ui.path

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.components.ToriiGateBadge
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.icons.CandyEmblem
import app.kana.learn.ui.icons.CandyEmblemKind
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.lottie.KanaLottieAssets
import app.kana.learn.ui.lottie.KanaLottieView
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular

internal fun chapterCastMemberFor(chapterIndex: Int, companionId: String? = null): CastMember {
    if (!companionId.isNullOrBlank()) return CastMember.fromId(companionId)
    val cast = CastMember.entries
    return cast[(chapterIndex.coerceAtLeast(1) - 1) % cast.size]
}

@Composable
internal fun ChapterCandyBadge(chapterIndex: Int, cornerRadius: Dp) {
    val palette = KanaThemeTokens.palette
    val emblems = listOf(
        CandyEmblemKind.LOOKALIKE_MIRROR,
        CandyEmblemKind.KANJI_BLOCK,
        CandyEmblemKind.GRAMMAR_BRIDGE,
        CandyEmblemKind.SPEED_BELL,
        CandyEmblemKind.DECK_BOX,
        CandyEmblemKind.TORII_GATE,
        CandyEmblemKind.CROWN,
        CandyEmblemKind.GEM,
    )
    val kind = emblems[(chapterIndex.coerceAtLeast(1) - 1) % emblems.size]
    Box(
        modifier = Modifier
            .size(KanaSpacing.stickerThumb)
            .clip(RoundedCornerShape(cornerRadius))
            .background(palette.brandSoft),
        contentAlignment = Alignment.Center,
    ) {
        CandyEmblem(kind = kind, size = KanaSpacing.emblemInlineSize, contentDescription = "Chapter $chapterIndex emblem")
    }
}

@Composable
internal fun ChapterTrailheadBanner(
    chapter: PathChapterUi,
    revealIndex: Int = 0,
    onOpenGuide: () -> Unit = {},
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val member = chapterCastMemberFor(chapter.chapterIndex, chapter.companionId)
    val completedCount = chapter.units.count { it.completed }
    val allDone = chapter.units.isNotEmpty() && completedCount == chapter.units.size
    val guideInteraction = remember { MutableInteractionSource() }
    val guidePressed by guideInteraction.collectIsPressedAsState()
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    StudyPlate(
        modifier = Modifier.fillMaxWidth().staggeredSpringReveal(index = revealIndex, key = "ch_banner_${chapter.id}"),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = KanaRadii.card,
        contentPadding = PaddingValues(KanaSpacing.md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
            ) {
                ChapterCandyBadge(chapterIndex = chapter.chapterIndex, cornerRadius = innerRadius)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                    val cleanTitle = remember(chapter.title) {
                        chapter.title.replace(Regex("^Chapter\\s+\\d+:\\s*", RegexOption.IGNORE_CASE), "")
                    }
                    Text(
                        text = "Chapter ${chapter.chapterIndex} · $completedCount/${chapter.units.size}",
                        color = palette.brandInk,
                        style = KanaType.caption1.copy(fontWeight = FontWeight.Bold).tabular(),
                    )
                    Text(
                        text = cleanTitle,
                        color = palette.inkPrimary,
                        style = KanaType.title2,
                        maxLines = if (isAx) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = chapter.subtitle,
                        color = palette.inkSecondary,
                        style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
                        maxLines = if (isAx) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                CastStageView(
                    member = member,
                    reaction = if (allDone) CastReaction.CELEBRATE else CastReaction.IDLE,
                    modifier = Modifier.size(KanaSpacing.castAvatarCompact),
                    contentDescription = "${member.displayName} chapter guide",
                )
            }

            HorizontalDivider(thickness = KanaSpacing.hairline, color = palette.divider)

            AdaptiveAccessibilityRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = KanaSpacing.smPlus,
                verticalSpacing = KanaSpacing.sm,
                leadingContent = {
                    Text(
                        text = chapter.trailheadTip,
                        color = palette.inkSecondary,
                        style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
                        maxLines = if (isAx) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = KanaSpacing.quickChipMinWidth, minHeight = KanaSpacing.minTouchTarget)
                            .iosPressScale(pressed = guidePressed, reduceMotion = reduceMotion)
                            .clip(RoundedCornerShape(KanaRadii.pill))
                            .background(palette.elevatedL2)
                            .clickable(interactionSource = guideInteraction, indication = null, role = Role.Button, onClick = onOpenGuide)
                            .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.smPlus),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Read guide",
                            color = palette.inkPrimary,
                            style = KanaType.footnote.copy(fontWeight = FontWeight.Bold),
                            maxLines = if (isAx) Int.MAX_VALUE else 1,
                        )
                    }
                },
            )
        }
    }
}

@Composable
internal fun ToriiProgressionGateCard(
    gateKind: PathGateKind,
    gateStatus: GateProgressStatus,
    revealIndex: Int = 0,
    onStartGate: () -> Unit,
    onStartSkipCheck: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val unlocked = when (gateKind) {
        PathGateKind.KATAKANA -> gateStatus.katakanaUnlocked
        PathGateKind.CROSS_SCRIPT -> gateStatus.crossScriptUnlocked
    }
    val title = if (gateKind == PathGateKind.KATAKANA) "Katakana Torii gate" else "Cross-script Torii gate"
    val requirement = if (gateKind == PathGateKind.KATAKANA) {
        "Score 95% or higher under 3.0s across all 71 shuffled Hiragana to open Katakana."
    } else {
        "Clear Katakana A+B at L4+ and pass the Katakana gate to mix both scripts."
    }
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    StudyPlate(
        modifier = Modifier.fillMaxWidth().staggeredSpringReveal(index = revealIndex, key = "torii_gate_${gateKind.name}"),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = KanaRadii.card,
        contentPadding = PaddingValues(KanaSpacing.md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
            AdaptiveAccessibilityRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = KanaSpacing.md,
                verticalSpacing = KanaSpacing.sm,
                leadingContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
                    ) {
                        KanaLottieView(
                            assetName = KanaLottieAssets.REWARD_TREASURE_CHEST,
                            marker = if (unlocked) KanaLottieAssets.MARKER_CELEBRATE else KanaLottieAssets.MARKER_IDLE,
                            reduceMotionProgress = if (unlocked) KanaLottieAssets.REWARD_CHEST_OPEN_PROGRESS else 0f,
                            accessibilityLabel = title,
                            modifier = Modifier.size(KanaSpacing.castAvatarCompact),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                            Text(title, color = palette.inkPrimary, style = KanaType.title2, modifier = Modifier.semantics { heading() })
                            if (gateKind == PathGateKind.KATAKANA) {
                                val c = if (unlocked) palette.matcha else palette.brandInk
                                val rem = (gateStatus.hiraganaTotalRequired - gateStatus.hiraganaReadyCount).coerceAtLeast(0)
                                val suffix = if (unlocked || rem == 0) {
                                    " of ${gateStatus.hiraganaTotalRequired} at L4+"
                                } else {
                                    " of ${gateStatus.hiraganaTotalRequired} at L4+ · $rem left"
                                }
                                RollingNumberText(
                                    value = gateStatus.hiraganaReadyCount,
                                    suffix = suffix,
                                    color = c,
                                    style = KanaType.footnote.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                },
                trailingContent = { ToriiGateBadge(unlocked = unlocked, label = if (unlocked) "Open" else "Locked") },
            )

            if (gateKind == PathGateKind.KATAKANA && !unlocked) {
                val frac = (gateStatus.hiraganaReadyCount.toFloat() / gateStatus.hiraganaTotalRequired.coerceAtLeast(1))
                    .coerceIn(KanaAlphas.gateMinProgress, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(KanaSpacing.pathGateBarHeight)
                        .clip(RoundedCornerShape(KanaRadii.pill))
                        .background(palette.wakeUnlit),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(KanaSpacing.pathGateBarHeight)
                            .clip(RoundedCornerShape(KanaRadii.pill))
                            .background(palette.brandFill),
                    )
                }
            }

            Text(requirement, color = palette.inkSecondary, style = KanaType.subhead.tabular())

            if (!unlocked) {
                val primaryText = when {
                    gateKind == PathGateKind.KATAKANA && gateStatus.canAttemptGateNow -> "Start Katakana gate"
                    gateKind == PathGateKind.KATAKANA -> "View gate rules"
                    else -> "Clear Katakana first"
                }
                Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm)) {
                    TactileBevelTextButton(
                        text = primaryText,
                        onClick = onStartGate,
                        tone = if (gateStatus.canAttemptGateNow) KanaButtonTone.BRAND_YUZU else KanaButtonTone.SURFACE_ELEVATED,
                        cornerRadius = innerRadius,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TactileBevelTextButton(
                        text = "Run skip check",
                        onClick = onStartSkipCheck,
                        tone = KanaButtonTone.SURFACE_NEUTRAL,
                        cornerRadius = innerRadius,
                        lipDepth = KanaSpacing.bevelLipKeycap,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
