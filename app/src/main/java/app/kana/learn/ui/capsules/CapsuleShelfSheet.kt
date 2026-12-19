package app.kana.learn.ui.capsules

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

@Composable
fun CapsuleShelfSheet(
    activeTrack: StudyTrack,
    streakDays: Int,
    completedUnitCount: Int,
    unlockedBadgeIds: Set<String>,
    unlockedStickers: Set<String>,
    onDismiss: () -> Unit,
    onShareProgress: ((String) -> Unit)? = null,
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Capsule shelf",
                        color = palette.inkPrimary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                    )
                    Text(
                        text = "${unlockedBadgeIds.size} of ${KanaAssets.BADGES.size} badges · ${unlockedStickers.size} of ${KanaAssets.CHAPTER_STICKERS.size} stickers",
                        color = palette.inkSecondary,
                        fontFamily = ZenKakuFamily,
                        fontSize = 12.5.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.studyPlate)
                        .border(1.dp, palette.studyPlateBorder, CircleShape)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KanaIcons.Close,
                        contentDescription = "Close capsule shelf",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            SelectedBadgeInspectionPlate(
                badge = selectedBadge,
                unlocked = selectedBadge.id in unlockedBadgeIds,
            )

            // 12 Blender 3D Gachapon Badges in 3-column shelf
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KanaAssets.BADGES.chunked(3).forEach { rowBadges ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.canvas)
                .border(1.dp, palette.divider)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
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
                borderColor = palette.vermilion,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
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
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                )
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
        elevated = true,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            KanaAssetImage(
                drawableName = badge.drawableName,
                contentDescription = badge.title,
                contentScale = ContentScale.Fit,
                cornerRadius = 12.dp,
                lockedSilhouette = !unlocked,
                fallbackLabel = badge.title.take(2),
                modifier = Modifier.size(54.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = badge.title,
                        color = palette.inkPrimary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (unlocked) "Unlocked" else "Locked",
                        color = if (unlocked) palette.matcha else palette.inkMuted,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (unlocked) palette.matchaSoft else palette.canvasAlt)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = badge.requirement,
                    color = palette.inkSecondary,
                    fontFamily = ZenKakuFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                )
            }
        }
    }
}
