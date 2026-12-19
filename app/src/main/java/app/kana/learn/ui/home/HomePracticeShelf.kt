package app.kana.learn.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.DuePulseGem
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

@Composable
internal fun DueReviewsStrip(
    dueKanaCount: Int,
    dueDeckCount: Int,
    totalDue: Int,
    onOpenReview: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    StudyPlate(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpenReview),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (totalDue > 0) {
            val detail = when {
                dueKanaCount > 0 && dueDeckCount > 0 -> "$dueKanaCount kana · $dueDeckCount cards"
                dueKanaCount > 0 -> "$dueKanaCount kana waiting"
                else -> "$dueDeckCount cards waiting"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DuePulseGem(count = totalDue)
                    Text(
                        text = detail,
                        color = palette.inkSecondary,
                        fontFamily = ZenKakuFamily,
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
                Spacer(modifier = Modifier.size(8.dp))
                SpringKeycap(
                    onClick = onOpenReview,
                    containerColor = palette.vermilionSoft,
                    contentColor = palette.vermilion,
                    borderColor = palette.vermilion.copy(alpha = 0.36f),
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "Review",
                        color = palette.vermilion,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KanaAssetImage(
                    drawableName = KanaAssets.CAST_KOKO_SLEEP,
                    contentDescription = "Sleeping Koko",
                    contentScale = ContentScale.Fit,
                    cornerRadius = 12.dp,
                    fallbackLabel = "Koko",
                    modifier = Modifier.size(44.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = "Reviews caught up",
                        color = palette.inkPrimary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                    Text(
                        text = "Zero overdue cards right now.",
                        color = palette.inkSecondary,
                        fontFamily = ZenKakuFamily,
                        fontSize = 12.sp,
                    )
                }
                Icon(
                    imageVector = KanaIcons.ChevronRight,
                    contentDescription = "Open review studio",
                    tint = palette.inkMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
internal fun QuickPracticeShelf(
    leechCount: Int,
    onOpenKanjiLibrary: () -> Unit,
    onOpenGrammarLibrary: () -> Unit,
    onStartSpeedRound: () -> Unit,
    onStartLeechDrill: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickShelfTile(
                drawableName = KanaAssets.FEAT_KANJI_BLOCK,
                title = "Kanji",
                subtitle = "Radicals & words",
                onClick = onOpenKanjiLibrary,
                modifier = Modifier.weight(1f),
            )
            QuickShelfTile(
                drawableName = KanaAssets.FEAT_GRAMMAR_BRIDGE,
                title = "Grammar",
                subtitle = "Pattern guides",
                onClick = onOpenGrammarLibrary,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickShelfTile(
                drawableName = KanaAssets.FEAT_SPEED_BELL,
                title = "60s Sprint",
                subtitle = "Timed recall",
                onClick = onStartSpeedRound,
                modifier = Modifier.weight(1f),
            )
            QuickShelfTile(
                drawableName = KanaAssets.FEAT_LOOKALIKE_MIRROR,
                title = "Mix-ups",
                subtitle = if (leechCount > 0) "$leechCount tricky" else "Twin contrast",
                onClick = onStartLeechDrill,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickShelfTile(
    drawableName: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    SpringKeycap(
        onClick = onClick,
        containerColor = palette.studyPlate,
        contentColor = palette.inkPrimary,
        borderColor = palette.studyPlateBorder,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
        modifier = modifier.height(62.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            KanaAssetImage(
                drawableName = drawableName,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                cornerRadius = 10.dp,
                fallbackLabel = title.take(1),
                modifier = Modifier.size(36.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = title,
                    color = palette.inkPrimary,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    color = palette.inkMuted,
                    fontFamily = ZenKakuFamily,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
