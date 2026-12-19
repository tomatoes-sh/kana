package app.kana.learn.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.HomeUnitPreviewItem
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.WakeBars
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tabular

@Composable
internal fun TodayUnitCard(
    todayUnit: HomeTodayUnitUi,
    hourOfDay: Int,
    onPlayAudio: (String) -> Unit,
    onStartUnit: () -> Unit,
    onTickHaptic: (() -> Unit)?,
) {
    val palette = KanaThemeTokens.palette
    val outerRadius = 22.dp
    val heroInset = 6.dp
    val heroRadius = concentricRadius(outerRadius, heroInset)
    val chipRadius = concentricRadius(outerRadius, 10.dp)

    val (heroDrawable, timeLabel) = when (hourOfDay) {
        in 5..11 -> KanaAssets.HERO_MORNING to "Morning session"
        in 12..17 -> KanaAssets.HERO_AFTERNOON to "Afternoon session"
        else -> KanaAssets.HERO_EVENING to "Evening session"
    }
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
        contentPadding = PaddingValues(0.dp),
    ) {
        Column {
            // Uncropped time-of-day Japanese craft desk hero with concentric corners
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = heroInset, end = heroInset, top = heroInset)
                    .height(104.dp)
                    .clip(RoundedCornerShape(heroRadius)),
            ) {
                KanaAssetImage(
                    drawableName = heroDrawable,
                    contentDescription = timeLabel,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center,
                    cornerRadius = heroRadius,
                    fallbackLabel = timeLabel,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                AdaptiveAccessibilityRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalSpacing = 8.dp,
                    verticalSpacing = 4.dp,
                    leadingContent = {
                        Text(
                            text = timeLabel,
                            color = palette.vermilion,
                            style = KanaType.footnote,
                        )
                    },
                    trailingContent = {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.canvasAlt)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "Unit ${todayUnit.unitNumber} · ${todayUnit.estimatedMinutes} min",
                                color = palette.inkSecondary,
                                style = KanaType.footnote.tabular(),
                                maxLines = 1,
                            )
                        }
                    },
                )

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = todayUnit.title,
                        color = palette.inkPrimary,
                        style = KanaType.title2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = todayUnit.subtitle,
                        color = palette.inkSecondary,
                        style = KanaType.subhead,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (todayUnit.previewItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AdaptiveAccessibilityRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalSpacing = 8.dp,
                        verticalSpacing = 2.dp,
                        leadingContent = {
                            Text(
                                text = "Track progress",
                                color = palette.inkMuted,
                                style = KanaType.footnote,
                            )
                        },
                        trailingContent = {
                            Text(
                                text = "${todayUnit.completedUnitsInTrack} of ${todayUnit.totalUnitsInTrack} units",
                                color = palette.inkSecondary,
                                style = KanaType.footnote.tabular(),
                            )
                        },
                    )
                    WakeBars(
                        progress = progress,
                        bars = todayUnit.totalUnitsInTrack.coerceIn(10, 38),
                        height = 18.dp,
                        onTickHaptic = onTickHaptic,
                    )
                }

                SpringKeycap(
                    onClick = onStartUnit,
                    containerColor = palette.vermilion,
                    contentColor = Color.White,
                    borderColor = Color.Transparent,
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        text = "Start Unit ${todayUnit.unitNumber}",
                        color = Color.White,
                        style = KanaType.headline,
                    )
                }
            }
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
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val primaryReading = item.reading
        .substringBefore("/")
        .substringBefore("・")
        .substringBefore(",")
        .trim()
    val subLine = primaryReading.ifBlank { item.meaning }
    val glyphSize = when {
        item.glyph.length <= 1 -> 28.sp
        item.glyph.length == 2 -> 21.sp
        else -> 17.sp
    }

    SpringKeycap(
        onClick = onClick,
        containerColor = palette.canvasAlt,
        contentColor = palette.inkPrimary,
        borderColor = Color.Transparent,
        cornerRadius = cornerRadius,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        modifier = modifier.defaultMinSize(minHeight = 60.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = item.glyph,
                    color = palette.inkPrimary,
                    fontFamily = glyphFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = glyphSize,
                    lineHeight = (glyphSize.value + 4f).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = KanaIcons.Speaker,
                    contentDescription = "Play ${item.glyph}",
                    tint = palette.vermilion,
                    modifier = Modifier.size(14.dp),
                )
            }
            if (subLine.isNotBlank()) {
                Text(
                    text = subLine,
                    color = palette.inkSecondary,
                    style = KanaType.subhead.copy(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
