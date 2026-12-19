package app.kana.learn.ui.home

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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.HomeUnitPreviewItem
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.art.AnimalMood
import app.kana.learn.ui.art.MarkerAnimal
import app.kana.learn.ui.art.MarkerAnimalRig
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.WakeBars
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tabular

@Composable
internal fun TodayUnitCard(
    todayUnit: HomeTodayUnitUi,
    activeTrack: StudyTrack,
    activeCompanion: String = "shiba",
    hourOfDay: Int,
    onPlayAudio: (String) -> Unit,
    onStartUnit: () -> Unit,
    onTickHaptic: (() -> Unit)?,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val outerRadius = 20.dp
    val innerPad = 12.dp
    val chipRadius = concentricRadius(outerRadius, innerPad)

    val timeLabel = when (hourOfDay) {
        in 5..11 -> "Morning session"
        in 12..17 -> "Afternoon session"
        else -> "Evening session"
    }
    val heroAnimal = when (activeCompanion.lowercase()) {
        "kurama" -> MarkerAnimal.KURAMA
        "tanuki", "poko" -> MarkerAnimal.TANUKI
        "maneki", "mikan" -> MarkerAnimal.MANEKI
        "tsuru" -> MarkerAnimal.TSURU
        "shiba", "hachi", "koko" -> MarkerAnimal.SHIBA
        else -> when (activeTrack) {
            StudyTrack.KANA, StudyTrack.N5 -> MarkerAnimal.SHIBA
            StudyTrack.N4 -> MarkerAnimal.TANUKI
            StudyTrack.N3, StudyTrack.N2 -> MarkerAnimal.KURAMA
        }
    }
    val progress = if (todayUnit.totalUnitsInTrack > 0) {
        todayUnit.completedUnitsInTrack.toFloat() / todayUnit.totalUnitsInTrack.toFloat()
    } else {
        0f
    }

    val ctaInteraction = remember { MutableInteractionSource() }
    val ctaPressed by ctaInteraction.collectIsPressedAsState()

    StudyPlate(
        modifier = Modifier
            .fillMaxWidth()
            .staggeredSpringReveal(index = 0, key = "home_today_${todayUnit.unitId}"),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = outerRadius,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Refined Apple Fitness / N26-caliber header with living 2D marker animal companion
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = timeLabel,
                            color = palette.vermilion,
                            style = KanaType.footnote,
                            maxLines = 1,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.elevatedL2)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = "Unit ${todayUnit.unitNumber} · ${todayUnit.estimatedMinutes} min",
                                color = palette.inkSecondary,
                                style = KanaType.caption1.tabular(),
                                maxLines = 1,
                            )
                        }
                    }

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

                MarkerAnimalRig(
                    animal = heroAnimal,
                    mood = AnimalMood.IDLE,
                    size = 72.dp,
                    contentDescription = "${heroAnimal.name.lowercase().replaceFirstChar { it.uppercase() }} study companion",
                )
            }

            // Concentric inner audio preview row (r_in = 8dp inside 12dp pad)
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

            // Track progress bar + tabular RollingNumberText
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            RollingNumberText(
                                value = todayUnit.completedUnitsInTrack,
                                color = palette.inkPrimary,
                                style = KanaType.footnote,
                            )
                            Text(
                                text = " of ${todayUnit.totalUnitsInTrack} units",
                                color = palette.inkSecondary,
                                style = KanaType.footnote.tabular(),
                            )
                        }
                    },
                )
                WakeBars(
                    progress = progress,
                    bars = todayUnit.totalUnitsInTrack.coerceIn(10, 38),
                    height = 18.dp,
                    onTickHaptic = onTickHaptic,
                )
            }

            // Single primary full-width 52dp Vermilion pill CTA
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .iosPressScale(pressed = ctaPressed, reduceMotion = reduceMotion)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.vermilion)
                    .clickable(
                        interactionSource = ctaInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onStartUnit,
                    ),
                contentAlignment = Alignment.Center,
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

@Composable
private fun AudioPreviewChip(
    item: HomeUnitPreviewItem,
    cornerRadius: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val primaryReading = item.reading
        .substringBefore("/")
        .substringBefore("・")
        .substringBefore(",")
        .trim()
    val subLine = primaryReading.ifBlank { item.meaning }
    val glyphSize = when {
        item.glyph.length <= 1 -> 26.sp
        item.glyph.length == 2 -> 20.sp
        else -> 16.sp
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 60.dp)
            .iosPressScale(pressed = pressed, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(cornerRadius))
            .background(palette.elevatedL2)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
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
                    modifier = Modifier.size(13.dp),
                )
            }
            if (subLine.isNotBlank()) {
                Text(
                    text = subLine,
                    color = palette.inkSecondary,
                    style = KanaType.caption1.copy(
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
