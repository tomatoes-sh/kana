package app.kana.learn.ui.path

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.ToriiGateBadge
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular

@Composable
internal fun ChapterTrailheadBanner(
    chapter: PathChapterUi,
    revealIndex: Int = 0,
) {
    val palette = KanaThemeTokens.palette
    val outerRadius = 22.dp
    val mediaInset = 8.dp
    val mediaRadius = concentricRadius(outerRadius, mediaInset)
    val noteRadius = concentricRadius(outerRadius, 10.dp)
    val bannerDrawable = KanaAssets.bannerForChapter(chapter.chapterIndex)
    val noteEmblem = KanaAssets.companionDrawable(chapter.companionId)

    StudyPlate(
        modifier = Modifier
            .fillMaxWidth()
            .staggeredSpringReveal(index = revealIndex, key = "ch_banner_${chapter.id}"),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = outerRadius,
        contentPadding = PaddingValues(0.dp),
    ) {
        Column {
            // Animal-free illustrated Japanese place vignette with concentric inset corners
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = mediaInset, end = mediaInset, top = mediaInset)
                    .height(132.dp)
                    .clip(RoundedCornerShape(mediaRadius)),
            ) {
                KanaAssetImage(
                    drawableName = bannerDrawable,
                    contentDescription = chapter.title,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center,
                    cornerRadius = mediaRadius,
                    fallbackLabel = "Chapter ${chapter.chapterIndex}",
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = chapter.title,
                        color = palette.inkPrimary,
                        style = KanaType.title3,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = chapter.subtitle,
                        color = palette.inkSecondary,
                        style = KanaType.subhead,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Integrated borderless tonal study note strip (concentric radius, zero card-in-card borders)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(noteRadius))
                        .background(palette.canvasAlt)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KanaAssetImage(
                        drawableName = noteEmblem,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        cornerRadius = 8.dp,
                        fallbackLabel = chapter.companionName.take(1),
                        modifier = Modifier.size(36.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = chapter.companionName,
                            color = palette.vermilion,
                            style = KanaType.footnote,
                        )
                        Text(
                            text = chapter.trailheadTip,
                            color = palette.inkSecondary,
                            style = KanaType.subhead,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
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
    val title = when (gateKind) {
        PathGateKind.KATAKANA -> "Katakana Torii Gate"
        PathGateKind.CROSS_SCRIPT -> "Cross-Script Torii Gate"
    }
    val requirement = when (gateKind) {
        PathGateKind.KATAKANA ->
            "Pass 95% or higher under 3.0s across shuffled Hiragana A+B to open Katakana."
        PathGateKind.CROSS_SCRIPT ->
            "Clear Katakana A+B at L4+ and pass the Katakana gate to mix both scripts."
    }

    StudyPlate(
        modifier = Modifier
            .fillMaxWidth()
            .staggeredSpringReveal(index = revealIndex, key = "torii_gate_${gateKind.name}"),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AdaptiveAccessibilityRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = 12.dp,
                verticalSpacing = 8.dp,
                leadingContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KanaAssetImage(
                            drawableName = "badge3d_hiragana_gate",
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            cornerRadius = 10.dp,
                            fallbackLabel = "Gate",
                            modifier = Modifier.size(44.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = title,
                                color = palette.inkPrimary,
                                style = KanaType.title3,
                                modifier = Modifier.semantics { heading() },
                            )
                            if (gateKind == PathGateKind.KATAKANA) {
                                Text(
                                    text = "${gateStatus.hiraganaReadyCount} of ${gateStatus.hiraganaTotalRequired} Hiragana at L4+",
                                    color = if (unlocked) palette.matcha else palette.vermilion,
                                    style = KanaType.subhead.copy(fontWeight = FontWeight.Bold).tabular(),
                                )
                            }
                        }
                    }
                },
                trailingContent = {
                    ToriiGateBadge(
                        unlocked = unlocked,
                        label = if (unlocked) "Open" else "Locked",
                    )
                },
            )

            if (gateKind == PathGateKind.KATAKANA && !unlocked) {
                val frac = (gateStatus.hiraganaReadyCount.toFloat() / gateStatus.hiraganaTotalRequired.coerceAtLeast(1).toFloat())
                    .coerceIn(0.05f, 1f)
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
                style = KanaType.subhead.tabular(),
            )

            if (!unlocked) {
                val remaining = (gateStatus.hiraganaTotalRequired - gateStatus.hiraganaReadyCount).coerceAtLeast(0)
                val primaryText = when {
                    gateKind == PathGateKind.KATAKANA && gateStatus.canAttemptGateNow -> "Start Katakana Gate"
                    gateKind == PathGateKind.KATAKANA -> "$remaining Hiragana left to unlock"
                    else -> "Finish Katakana gate first"
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpringKeycap(
                        onClick = onStartGate,
                        containerColor = if (gateStatus.canAttemptGateNow) palette.vermilion else palette.canvasAlt,
                        contentColor = if (gateStatus.canAttemptGateNow) Color.White else palette.inkPrimary,
                        borderColor = Color.Transparent,
                        cornerRadius = 999.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text(
                            text = primaryText,
                            color = if (gateStatus.canAttemptGateNow) Color.White else palette.inkPrimary,
                            style = KanaType.headline.tabular(),
                            maxLines = 1,
                        )
                    }
                    SpringKeycap(
                        onClick = onStartSkipCheck,
                        containerColor = palette.canvasAlt,
                        contentColor = palette.indigo,
                        borderColor = Color.Transparent,
                        cornerRadius = 999.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text(
                            text = "2-min skip check",
                            color = palette.indigo,
                            style = KanaType.subhead.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
