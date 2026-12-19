package app.kana.learn.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

internal data class PromiseCardSpec(
    val drawableName: String,
    val title: String,
    val body: String,
    val fallbackLabel: String,
)

internal val ONBOARDING_PROMISES = listOf(
    PromiseCardSpec(
        drawableName = KanaAssets.ONBOARD_LOOKALIKE,
        title = "Spot twins early",
        body = "Train ぬ vs め and シ vs ツ side by side before habits set.",
        fallbackLabel = "Lookalikes",
    ),
    PromiseCardSpec(
        drawableName = KanaAssets.ONBOARD_SHUFFLE,
        title = "Never chart order",
        body = "Every drill shuffles glyphs so you read shapes, not row order.",
        fallbackLabel = "Shuffled",
    ),
    PromiseCardSpec(
        drawableName = KanaAssets.ONBOARD_JOURNEY,
        title = "Kana to JLPT N2",
        body = "Studio audio, kanji radicals, grammar guides, and FSRS reviews.",
        fallbackLabel = "Kana to N2",
    ),
)

@Composable
internal fun OnboardingPromiseCard(
    spec: PromiseCardSpec,
) {
    val palette = KanaThemeTokens.palette
    StudyPlate(
        modifier = Modifier.width(254.dp),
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
                    drawableName = spec.drawableName,
                    contentDescription = spec.title,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center,
                    cornerRadius = 0.dp,
                    fallbackLabel = spec.fallbackLabel,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = spec.title,
                    color = palette.inkPrimary,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = spec.body,
                    color = palette.inkSecondary,
                    fontFamily = ZenKakuFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun OnboardingTrackRow(
    title: String,
    countsLine: String,
    badgeText: String,
    emblemDrawable: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val shape = RoundedCornerShape(18.dp)
    val bg = if (selected) palette.studyPlateElevated else palette.studyPlate
    val border = if (selected) palette.vermilion else palette.studyPlateBorder

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(shape)
            .background(bg)
            .border(width = if (selected) 1.75.dp else 1.dp, color = border, shape = shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        if (emblemDrawable != null) {
            KanaAssetImage(
                drawableName = emblemDrawable,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                cornerRadius = 10.dp,
                fallbackLabel = badgeText,
                modifier = Modifier.size(34.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.vermilion.copy(alpha = 0.25f))
                    .padding(bottom = 2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.studyPlateElevated)
                        .border(1.dp, palette.vermilion.copy(alpha = 0.42f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeText,
                        color = palette.vermilion,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp,
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                color = palette.inkPrimary,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = countsLine,
                color = palette.inkSecondary,
                fontFamily = ZenKakuFamily,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }

        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (selected) palette.vermilion else Color.Transparent)
                .border(
                    width = 1.6.dp,
                    color = if (selected) palette.vermilion else palette.studyPlateBorder,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = KanaIcons.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}
