package app.kana.learn.ui.capsules

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.DarumaEyeCanvas
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular

@Composable
internal fun GoalDarumaGallerySection(
    activeTrack: StudyTrack,
    completedUnitCount: Int,
    darumaEyesByTrack: Map<String, Int>,
) {
    val palette = KanaThemeTokens.palette
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val resolvedEyes: Map<String, Int> = StudyTrack.entries.associate { track ->
        val explicit = darumaEyesByTrack[track.code]
        val inferred = when {
            explicit != null -> explicit.coerceIn(0, 2)
            track == activeTrack && completedUnitCount > 0 -> 1
            else -> 0
        }
        track.code to inferred
    }
    val completedDarumas = resolvedEyes.values.count { it >= 2 }
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    InsetGroupedSection(
        header = "Goal Daruma",
        cornerRadius = KanaRadii.card,
        headerTrailing = {
            RollingNumberText(
                value = completedDarumas,
                color = palette.inkMuted,
                style = KanaType.footnote,
                suffix = " / ${StudyTrack.entries.size} finished",
            )
        },
        footer = "Start a study track to brush the left matte sumi eye. Complete every unit in that track to paint both eyes.",
    ) {
        LazyRow(
            contentPadding = PaddingValues(KanaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(StudyTrack.entries, key = { it.code }) { track ->
                val eyes = resolvedEyes[track.code] ?: 0
                val isCurrent = track == activeTrack
                val tileBg = when {
                    eyes >= 2 -> palette.matchaSoft
                    isCurrent -> palette.brandSoft
                    else -> palette.canvasAlt
                }
                val eyeLabel = when (eyes) {
                    2 -> "2/2 · Done"
                    1 -> "1/2 · Active"
                    else -> "0/2 · Blank"
                }
                val eyeColor = when {
                    eyes >= 2 -> palette.matcha
                    isCurrent -> palette.brandInk
                    else -> palette.inkSecondary
                }

                Column(
                    modifier = Modifier
                        .width(KanaSpacing.darumaCardWidth)
                        .clip(RoundedCornerShape(innerRadius))
                        .background(tileBg)
                        .padding(horizontal = KanaSpacing.sm, vertical = KanaSpacing.smPlus),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                ) {
                    DarumaEyeCanvas(
                        eyesPainted = eyes,
                        trackLabel = track.label,
                        size = KanaSpacing.puckDiameter,
                        animateLatestEye = true,
                    )
                    Text(
                        text = eyeLabel,
                        color = eyeColor,
                        style = KanaType.caption1.copy(fontWeight = FontWeight.Bold).tabular(),
                        maxLines = if (isAx) Int.MAX_VALUE else 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun BadgeCapsuleSlot(
    badge: KanaAssets.BadgeSpec,
    unlocked: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(KanaRadii.card)
    val bg = when {
        selected -> palette.brandSoft
        unlocked -> palette.studyPlate
        palette.isDark -> palette.studyPlate
        else -> palette.canvasAlt
    }
    val wellBg = when {
        selected -> palette.studyPlate
        unlocked -> palette.brandSoft.copy(alpha = KanaAlphas.softBadgeWell)
        palette.isDark -> palette.canvasAlt
        else -> palette.studyPlate
    }
    val borderMod = if (selected) {
        Modifier.border(KanaSpacing.strokeActive, palette.brandFill, shape)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = KanaSpacing.badgeTileMinHeight)
            .iosPressScale(pressed = pressed)
            .clip(shape)
            .background(bg)
            .then(borderMod)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = KanaSpacing.sm, vertical = KanaSpacing.smPlus),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
    ) {
        Box(
            modifier = Modifier
                .size(KanaSpacing.castAvatarCompact)
                .clip(CircleShape)
                .background(wellBg),
            contentAlignment = Alignment.Center,
        ) {
            KanaAssetImage(
                drawableName = badge.drawableName,
                contentDescription = badge.title,
                contentScale = ContentScale.Fit,
                cornerRadius = KanaRadii.card,
                lockedSilhouette = !unlocked,
                fallbackLabel = badge.title.take(2),
                modifier = Modifier.size(KanaSpacing.badgeSlotThumb),
            )
        }
        Text(
            text = badge.title,
            color = when {
                selected -> palette.brandInk
                unlocked -> palette.inkPrimary
                else -> palette.inkSecondary
            },
            style = KanaType.caption1.copy(fontWeight = if (selected || unlocked) FontWeight.Bold else FontWeight.Medium),
            minLines = if (isAx) 1 else 2,
            maxLines = if (isAx) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun ChapterStickerShelfGrid(unlockedStickers: Set<String>) {
    val palette = KanaThemeTokens.palette
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    InsetGroupedSection(
        header = "Chapter stickers",
        cornerRadius = KanaRadii.card,
        headerTrailing = {
            RollingNumberText(
                value = unlockedStickers.size,
                color = palette.inkMuted,
                style = KanaType.footnote,
                suffix = " / ${KanaAssets.CHAPTER_STICKERS.size}",
            )
        },
        footer = "Complete chapters on Path to peel off each die-cut stamp in full risograph color.",
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(KanaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
        ) {
            KanaAssets.CHAPTER_STICKERS.chunked(4).forEachIndexed { rowIdx, rowStickers ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                ) {
                    rowStickers.forEachIndexed { colIdx, stickerName ->
                        val chapterNum = rowIdx * 4 + colIdx + 1
                        val unlocked = stickerName in unlockedStickers
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(innerRadius))
                                .background(
                                    if (unlocked) palette.brandSoft.copy(alpha = KanaAlphas.disabledFill) else palette.canvasAlt,
                                )
                                .padding(horizontal = KanaSpacing.xs, vertical = KanaSpacing.sm),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                        ) {
                            KanaAssetImage(
                                drawableName = stickerName,
                                contentDescription = "Chapter $chapterNum sticker",
                                contentScale = ContentScale.Fit,
                                cornerRadius = KanaRadii.badge,
                                lockedSilhouette = !unlocked,
                                fallbackLabel = "Ch $chapterNum",
                                modifier = Modifier.size(KanaSpacing.stickerThumb),
                            )
                            Text(
                                text = "Ch $chapterNum",
                                color = if (unlocked) palette.inkPrimary else palette.inkMuted,
                                style = KanaType.caption1.copy(fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Medium).tabular(),
                                maxLines = if (isAx) Int.MAX_VALUE else 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

fun buildShareableProgressText(
    activeTrack: StudyTrack,
    streakDays: Int,
    completedUnitCount: Int,
    badgeCount: Int,
    stickerCount: Int,
): String = buildString {
    append("かな · Kana Study Card\n")
    append("Track: ${activeTrack.label}\n")
    append("Units stamped: $completedUnitCount\n")
    append("Streak: $streakDays day")
    if (streakDays != 1) append("s")
    append("\n")
    append("Keepsakes: $badgeCount/${KanaAssets.BADGES.size} stamps, $stickerCount/${KanaAssets.CHAPTER_STICKERS.size} stickers")
}

internal fun launchShareProgressIntent(context: Context, shareText: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Kana study progress")
        putExtra(Intent.EXTRA_TEXT, shareText)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, "Share progress card"))
    }
}
