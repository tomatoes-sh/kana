package app.kana.learn.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.HomeUnitPreviewItem
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.WakeBars
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily

@Composable
internal fun TodayUnitCard(
    todayUnit: HomeTodayUnitUi,
    hourOfDay: Int,
    onPlayAudio: (String) -> Unit,
    onStartUnit: () -> Unit,
    onTickHaptic: (() -> Unit)?,
) {
    val palette = KanaThemeTokens.palette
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
        modifier = Modifier.fillMaxWidth(),
        elevated = true,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(0.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp),
            ) {
                KanaAssetImage(
                    drawableName = heroDrawable,
                    contentDescription = timeLabel,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    cornerRadius = 0.dp,
                    fallbackLabel = timeLabel,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = timeLabel,
                        color = palette.vermilion,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                    Text(
                        text = "Unit ${todayUnit.unitNumber} · ${todayUnit.estimatedMinutes} min",
                        color = palette.inkSecondary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.canvasAlt)
                            .border(1.dp, palette.studyPlateBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = todayUnit.title,
                        color = palette.inkPrimary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = todayUnit.subtitle,
                        color = palette.inkSecondary,
                        fontFamily = ZenKakuFamily,
                        fontSize = 12.5.sp,
                        maxLines = 1,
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
                                onClick = { onPlayAudio(item.audioKey ?: item.glyph) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Track progress",
                            color = palette.inkMuted,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                        )
                        Text(
                            text = "${todayUnit.completedUnitsInTrack} of ${todayUnit.totalUnitsInTrack} units",
                            color = palette.inkSecondary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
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
                    borderColor = palette.vermilion,
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text(
                        text = "Start Unit ${todayUnit.unitNumber}",
                        color = Color.White,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioPreviewChip(
    item: HomeUnitPreviewItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val subLine = item.reading.ifBlank { item.meaning }

    SpringKeycap(
        onClick = onClick,
        containerColor = palette.canvasAlt,
        contentColor = palette.inkPrimary,
        borderColor = palette.studyPlateBorder,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
        modifier = modifier.defaultMinSize(minHeight = 56.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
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
                    fontSize = if (item.glyph.length <= 2) 19.sp else 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = KanaIcons.Speaker,
                    contentDescription = "Play ${item.glyph}",
                    tint = palette.vermilion,
                    modifier = Modifier.size(13.dp),
                )
            }
            if (subLine.isNotBlank()) {
                Text(
                    text = subLine,
                    color = palette.inkSecondary,
                    fontFamily = ZenKakuFamily,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
