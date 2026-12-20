package app.kana.learn.ui.capsules

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelButton
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
        mutableStateOf(KanaAssets.BADGES.firstOrNull { it.id in unlockedBadgeIds } ?: KanaAssets.BADGES.first())
    }
    val closeInt = remember { MutableInteractionSource() }
    val closePressed by closeInt.collectIsPressedAsState()

    Column(modifier = modifier.fillMaxSize().background(palette.canvas)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KanaSpacing.lg)
                .padding(bottom = KanaSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.xl),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                IosSheetGrabber()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = KanaSpacing.smPlus),
                        verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
                    ) {
                        Text("Keepsakes & Daruma", color = palette.inkPrimary, style = KanaType.title2, modifier = Modifier.semantics { heading() })
                        Text(
                            text = "${unlockedBadgeIds.size} of ${KanaAssets.BADGES.size} stamps · ${unlockedStickers.size} of ${KanaAssets.CHAPTER_STICKERS.size} stickers",
                            color = palette.inkSecondary,
                            style = KanaType.subhead.tabular(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(KanaSpacing.minTouchTarget)
                            .iosPressScale(pressed = closePressed)
                            .clip(CircleShape)
                            .background(palette.studyPlate)
                            .clickable(interactionSource = closeInt, indication = null, role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = KanaIcons.Close,
                            contentDescription = "Close keepsakes shelf",
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(KanaSpacing.closeGlyphSize),
                        )
                    }
                }
            }

            GoalDarumaGallerySection(
                activeTrack = activeTrack,
                completedUnitCount = completedUnitCount,
                darumaEyesByTrack = darumaEyesByTrack,
            )

            Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = KanaSpacing.lg),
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

                Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
                    KanaAssets.BADGES.chunked(3).forEach { rowBadges ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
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

            ChapterStickerShelfGrid(unlockedStickers = unlockedStickers)
        }

        val shareText = remember(activeTrack, streakDays, completedUnitCount, unlockedBadgeIds, unlockedStickers) {
            buildShareableProgressText(activeTrack, streakDays, completedUnitCount, unlockedBadgeIds.size, unlockedStickers.size)
        }

        Column(modifier = Modifier.fillMaxWidth().background(palette.canvas).navigationBarsPadding()) {
            HorizontalDivider(thickness = KanaSpacing.hairline, color = palette.divider)
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md)) {
                TactileBevelButton(
                    onClick = {
                        if (onShareProgress != null) onShareProgress(shareText) else launchShareProgressIntent(context, shareText)
                    },
                    tone = KanaButtonTone.BRAND_YUZU,
                    modifier = Modifier.fillMaxWidth(),
                ) { fg ->
                    Icon(
                        imageVector = KanaIcons.Share,
                        contentDescription = "Share progress card",
                        tint = fg,
                        modifier = Modifier.size(KanaSpacing.closeGlyphSize),
                    )
                    Text("Share progress card", color = fg, style = KanaType.headline)
                }
            }
        }
    }
}

@Composable
private fun SelectedBadgeInspectionPlate(badge: KanaAssets.BadgeSpec, unlocked: Boolean) {
    val palette = KanaThemeTokens.palette
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    StudyPlate(
        elevated = false,
        cornerRadius = KanaRadii.card,
        contentPadding = PaddingValues(KanaSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
        ) {
            Box(
                modifier = Modifier
                    .size(KanaSpacing.badgeHeroWell)
                    .clip(CircleShape)
                    .background(if (unlocked) palette.brandSoft else palette.canvasAlt),
                contentAlignment = Alignment.Center,
            ) {
                KanaAssetImage(
                    drawableName = badge.drawableName,
                    contentDescription = badge.title,
                    contentScale = ContentScale.Fit,
                    cornerRadius = KanaRadii.control,
                    lockedSilhouette = !unlocked,
                    fallbackLabel = badge.title.take(2),
                    modifier = Modifier.size(KanaSpacing.minTouchTarget),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                ) {
                    Text(
                        text = badge.title,
                        color = palette.inkPrimary,
                        style = KanaType.headline,
                        maxLines = if (isAx) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (unlocked) palette.ankiReviewGreenSoft else palette.canvasAlt)
                            .padding(horizontal = KanaSpacing.sm, vertical = KanaSpacing.xxs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                    ) {
                        Icon(
                            imageVector = if (unlocked) KanaIcons.Check else KanaIcons.Lock,
                            contentDescription = null,
                            tint = if (unlocked) palette.ankiReviewGreen else palette.inkMuted,
                            modifier = Modifier.size(KanaSpacing.md),
                        )
                        Text(
                            text = if (unlocked) "Earned" else "Locked",
                            color = if (unlocked) palette.ankiReviewGreen else palette.inkSecondary,
                            style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
                Text(badge.requirement, color = palette.inkSecondary, style = KanaType.subhead)
            }
        }
    }
}
