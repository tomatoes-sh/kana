package app.kana.learn.ui.capsules

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapsuleShelfSheet(
    activeTrack: StudyTrack,
    streakDays: Int,
    completedUnitCount: Int,
    unlockedBadgeIds: Set<String>,
    unlockedStickers: Set<String>,
    onDismiss: () -> Unit,
    onShareProgress: ((String) -> Unit)? = null,
    darumaEyesByTrack: Map<String, Int> = emptyMap(),
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
    ) {
        CapsuleShelfContent(
            activeTrack = activeTrack,
            streakDays = streakDays,
            completedUnitCount = completedUnitCount,
            unlockedBadgeIds = unlockedBadgeIds,
            unlockedStickers = unlockedStickers,
            onDismiss = onDismiss,
            onShareProgress = onShareProgress,
            darumaEyesByTrack = darumaEyesByTrack,
        )
    }
}

@Composable
internal fun CapsuleShelfContent(
    activeTrack: StudyTrack,
    streakDays: Int,
    completedUnitCount: Int,
    unlockedBadgeIds: Set<String>,
    unlockedStickers: Set<String>,
    onDismiss: () -> Unit,
    onShareProgress: ((String) -> Unit)? = null,
    darumaEyesByTrack: Map<String, Int> = emptyMap(),
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val context = LocalContext.current
    var selectedBadge by remember {
        mutableStateOf(
            KanaAssets.BADGES.firstOrNull { it.id in unlockedBadgeIds } ?: KanaAssets.BADGES.first(),
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                IosSheetGrabber()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Craft Keepsakes & Daruma",
                            color = palette.inkPrimary,
                            style = KanaType.title2,
                        )
                        Text(
                            text = "${unlockedBadgeIds.size} of ${KanaAssets.BADGES.size} keepsakes · ${unlockedStickers.size} of ${KanaAssets.CHAPTER_STICKERS.size} stickers",
                            color = palette.inkSecondary,
                            style = KanaType.subhead.tabular(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.studyPlate)
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = KanaIcons.Close,
                            contentDescription = "Close keepsakes shelf",
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Top Goal Daruma Gallery (painted sumi eyes 0/1/2 per study track)
            GoalDarumaGallerySection(
                activeTrack = activeTrack,
                completedUnitCount = completedUnitCount,
                darumaEyesByTrack = darumaEyesByTrack,
            )

            // Selected keepsake inspection plate + 12 Japanese craft keepsakes borderless bento grid
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Milestone keepsakes",
                        color = palette.inkSecondary,
                        style = KanaType.footnote,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "${unlockedBadgeIds.size} / ${KanaAssets.BADGES.size}",
                        color = palette.inkMuted,
                        style = KanaType.footnote.tabular(),
                    )
                }

                SelectedBadgeInspectionPlate(
                    badge = selectedBadge,
                    unlocked = selectedBadge.id in unlockedBadgeIds,
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    KanaAssets.BADGES.chunked(3).forEach { rowBadges ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowBadges.forEach { badge ->
                                BadgeCapsuleSlot(
                                    badge = badge,
                                    unlocked = badge.id in unlockedBadgeIds,
                                    selected = badge.id == selectedBadge.id,
                                    onClick = { selectedBadge = badge },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            ChapterStickerShelfRow(unlockedStickers = unlockedStickers)
        }

        val shareText = remember(activeTrack, streakDays, completedUnitCount, unlockedBadgeIds, unlockedStickers) {
            buildShareableProgressText(
                activeTrack = activeTrack,
                streakDays = streakDays,
                completedUnitCount = completedUnitCount,
                badgeCount = unlockedBadgeIds.size,
                stickerCount = unlockedStickers.size,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.canvas)
                .navigationBarsPadding(),
        ) {
            HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                SpringKeycap(
                    onClick = {
                        if (onShareProgress != null) {
                            onShareProgress(shareText)
                        } else {
                            launchShareProgressIntent(context, shareText)
                        }
                    },
                    containerColor = palette.vermilion,
                    contentColor = Color.White,
                    borderColor = Color.Transparent,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Icon(
                        imageVector = KanaIcons.Share,
                        contentDescription = "Share progress card",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Share progress card",
                        color = Color.White,
                        style = KanaType.headline,
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedBadgeInspectionPlate(
    badge: KanaAssets.BadgeSpec,
    unlocked: Boolean,
) {
    val palette = KanaThemeTokens.palette
    StudyPlate(
        elevated = false,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(if (unlocked) palette.amberSoft else palette.canvasAlt),
                contentAlignment = Alignment.Center,
            ) {
                KanaAssetImage(
                    drawableName = badge.drawableName,
                    contentDescription = badge.title,
                    contentScale = ContentScale.Fit,
                    cornerRadius = 14.dp,
                    lockedSilhouette = !unlocked,
                    fallbackLabel = badge.title.take(2),
                    modifier = Modifier.size(48.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = badge.title,
                        color = palette.inkPrimary,
                        style = KanaType.headline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (unlocked) palette.ankiReviewGreenSoft else palette.canvasAlt)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (unlocked) KanaIcons.Check else KanaIcons.Lock,
                            contentDescription = null,
                            tint = if (unlocked) palette.ankiReviewGreen else palette.inkMuted,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = if (unlocked) "Unlocked" else "Locked",
                            color = if (unlocked) palette.ankiReviewGreen else palette.inkSecondary,
                            style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
                Text(
                    text = badge.requirement,
                    color = palette.inkSecondary,
                    style = KanaType.subhead,
                )
            }
        }
    }
}
