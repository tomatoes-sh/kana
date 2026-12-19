package app.kana.learn.ui.capsules

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenMaruFamily

@Composable
internal fun BadgeCapsuleSlot(
    badge: KanaAssets.BadgeSpec,
    unlocked: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val shape = RoundedCornerShape(16.dp)
    val bg = if (unlocked) palette.studyPlate else palette.canvasAlt
    val border = when {
        selected -> palette.vermilion
        unlocked -> palette.studyPlateBorder
        else -> palette.divider
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(width = if (selected) 1.75.dp else 1.dp, color = border, shape = shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(if (unlocked) palette.amberSoft.copy(alpha = 0.55f) else palette.canvas)
                .border(
                    width = 1.dp,
                    color = if (unlocked) palette.amber.copy(alpha = 0.35f) else palette.divider,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            KanaAssetImage(
                drawableName = badge.drawableName,
                contentDescription = badge.title,
                contentScale = ContentScale.Fit,
                cornerRadius = 22.dp,
                lockedSilhouette = !unlocked,
                fallbackLabel = badge.title.take(2),
                modifier = Modifier.size(40.dp),
            )
        }
        Text(
            text = badge.title,
            color = if (unlocked) palette.inkPrimary else palette.inkMuted,
            fontFamily = ZenMaruFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            lineHeight = 13.5.sp,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun ChapterStickerShelfRow(unlockedStickers: Set<String>) {
    val palette = KanaThemeTokens.palette
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Chapter stickers",
                color = palette.inkPrimary,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            )
            Text(
                text = "${unlockedStickers.size} / ${KanaAssets.CHAPTER_STICKERS.size}",
                color = palette.inkMuted,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(KanaAssets.CHAPTER_STICKERS) { idx, stickerName ->
                val unlocked = stickerName in unlockedStickers
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (unlocked) palette.studyPlate else palette.canvasAlt)
                        .border(
                            1.dp,
                            if (unlocked) palette.studyPlateBorder else palette.divider,
                            RoundedCornerShape(16.dp),
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    KanaAssetImage(
                        drawableName = stickerName,
                        contentDescription = "Chapter ${idx + 1} sticker",
                        contentScale = ContentScale.Fit,
                        cornerRadius = 10.dp,
                        lockedSilhouette = !unlocked,
                        fallbackLabel = "Ch ${idx + 1}",
                        modifier = Modifier.size(54.dp),
                    )
                    Text(
                        text = "Ch ${idx + 1}",
                        color = if (unlocked) palette.inkPrimary else palette.inkMuted,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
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
    append("Capsules: $badgeCount/${KanaAssets.BADGES.size} badges, $stickerCount/${KanaAssets.CHAPTER_STICKERS.size} stickers")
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
