package app.kana.learn.ui.path

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.ToriiGateBadge
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

@Composable
internal fun ChapterTrailheadBanner(chapter: PathChapterUi) {
    val palette = KanaThemeTokens.palette
    val bannerDrawable = KanaAssets.bannerForChapter(chapter.chapterIndex)
    val companionDrawable = KanaAssets.companionDrawable(chapter.companionId)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StudyPlate(
            modifier = Modifier.fillMaxWidth(),
            elevated = true,
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(0.dp),
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp),
                ) {
                    KanaAssetImage(
                        drawableName = bannerDrawable,
                        contentDescription = chapter.title,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.Center,
                        cornerRadius = 0.dp,
                        fallbackLabel = "Chapter ${chapter.chapterIndex}",
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = chapter.title,
                        color = palette.inkPrimary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.5.sp,
                        lineHeight = 20.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = chapter.subtitle,
                        color = palette.inkSecondary,
                        fontFamily = ZenKakuFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Companion perched purposefully at chapter trailhead with specific Japanese tip
        StudyPlate(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KanaAssetImage(
                    drawableName = companionDrawable,
                    contentDescription = chapter.companionName,
                    contentScale = ContentScale.Fit,
                    cornerRadius = 12.dp,
                    fallbackLabel = chapter.companionName,
                    modifier = Modifier.size(40.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = chapter.companionName,
                        color = palette.vermilion,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                    )
                    Text(
                        text = chapter.trailheadTip,
                        color = palette.inkSecondary,
                        fontFamily = ZenKakuFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ToriiProgressionGateCard(
    gateKind: PathGateKind,
    gateStatus: GateProgressStatus,
    onStartGate: () -> Unit,
    onStartSkipCheck: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val unlocked = when (gateKind) {
        PathGateKind.KATAKANA -> gateStatus.katakanaUnlocked
        PathGateKind.CROSS_SCRIPT -> gateStatus.crossScriptUnlocked
    }
    val title = when (gateKind) {
        PathGateKind.KATAKANA -> "Katakana Torii Gate"
        PathGateKind.CROSS_SCRIPT -> "Cross-Script Torii Gate"
    }
    val requirement = when (gateKind) {
        PathGateKind.KATAKANA ->
            "${gateStatus.hiraganaReadyCount} of ${gateStatus.hiraganaTotalRequired} Hiragana A+B at L4+. Pass 95% under 3.0s shuffled."
        PathGateKind.CROSS_SCRIPT ->
            "Clear Katakana A+B at L4+ and pass the Katakana gate to mix both scripts."
    }

    StudyPlate(
        modifier = Modifier.fillMaxWidth(),
        elevated = !unlocked,
        borderColor = if (unlocked) palette.matcha.copy(alpha = 0.45f) else palette.vermilion.copy(alpha = 0.42f),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KanaAssetImage(
                    drawableName = "badge3d_hiragana_gate",
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    cornerRadius = 12.dp,
                    fallbackLabel = "Gate",
                    modifier = Modifier.size(42.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        color = palette.inkPrimary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.5.sp,
                    )
                    if (gateKind == PathGateKind.KATAKANA && !unlocked) {
                        Text(
                            text = "${gateStatus.hiraganaReadyCount} / ${gateStatus.hiraganaTotalRequired} Hiragana at L4+",
                            color = palette.vermilion,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }
                ToriiGateBadge(
                    unlocked = unlocked,
                    label = if (unlocked) "Open" else "Locked",
                )
            }
            if (gateKind == PathGateKind.KATAKANA && !unlocked) {
                val frac = (gateStatus.hiraganaReadyCount.toFloat() / gateStatus.hiraganaTotalRequired.coerceAtLeast(1).toFloat()).coerceIn(0.05f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.wakeUnlit),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.vermilion),
                    )
                }
            }
            Text(
                text = requirement,
                color = palette.inkSecondary,
                fontFamily = ZenKakuFamily,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
            if (!unlocked) {
                val remaining = (gateStatus.hiraganaTotalRequired - gateStatus.hiraganaReadyCount).coerceAtLeast(0)
                val primaryText = when {
                    gateKind == PathGateKind.KATAKANA && gateStatus.canAttemptGateNow -> "Start Gate"
                    gateKind == PathGateKind.KATAKANA -> "$remaining Hiragana left to unlock"
                    else -> "Finish Katakana gate first"
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpringKeycap(
                        onClick = onStartGate,
                        containerColor = if (gateStatus.canAttemptGateNow) palette.vermilion else palette.canvasAlt,
                        contentColor = if (gateStatus.canAttemptGateNow) Color.White else palette.inkSecondary,
                        borderColor = if (gateStatus.canAttemptGateNow) palette.vermilion else palette.studyPlateBorder,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text(
                            text = primaryText,
                            color = if (gateStatus.canAttemptGateNow) Color.White else palette.inkSecondary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                        )
                    }
                    SpringKeycap(
                        onClick = onStartSkipCheck,
                        containerColor = palette.studyPlate,
                        contentColor = palette.indigo,
                        borderColor = palette.indigo.copy(alpha = 0.42f),
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text(
                            text = "2-min skip check",
                            color = palette.indigo,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
