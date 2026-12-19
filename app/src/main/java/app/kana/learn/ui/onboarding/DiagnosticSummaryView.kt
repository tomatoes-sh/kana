package app.kana.learn.ui.onboarding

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.DiagnosticSummary
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.HankoStamp
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DiagnosticSummaryView(
    summary: DiagnosticSummary,
    onContinueToPath: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val accuracyPct = if (summary.totalPrompts > 0) {
        ((summary.correctCount * 100.0) / summary.totalPrompts).roundToInt().coerceIn(0, 100)
    } else {
        0
    }
    val medianSec = String.format(Locale.US, "%.1fs", summary.medianMs / 1000.0)

    WashiBackground(modifier = modifier.fillMaxSize(), pattern = WashiPattern.ASANOHA) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                StudyPlate(elevated = true, cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KanaAssetImage(
                            drawableName = KanaAssets.CAST_KOKO_WAVE,
                            contentDescription = "Koko placement guide",
                            contentScale = ContentScale.Fit,
                            cornerRadius = 14.dp,
                            fallbackLabel = "Koko",
                            modifier = Modifier.size(54.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "Placement complete",
                                color = palette.inkPrimary,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.5.sp,
                                maxLines = 1,
                            )
                            Text(
                                text = "Your starting levels are saved and your route opens where you need it.",
                                color = palette.inkSecondary,
                                fontFamily = ZenKakuFamily,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                            )
                        }
                        HankoStamp(text = "済", size = 46.dp, animateIn = true)
                    }
                }

                // Honest core stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricBox(
                        label = "Accuracy",
                        value = "$accuracyPct%",
                        sub = "${summary.correctCount} of ${summary.totalPrompts}",
                        modifier = Modifier.weight(1f),
                    )
                    MetricBox(
                        label = "Median speed",
                        value = medianSec,
                        sub = "per glyph",
                        modifier = Modifier.weight(1f),
                    )
                }

                // Starting level distribution
                StudyPlate(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Starting mastery tiers",
                            color = palette.inkPrimary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            (0..5).forEach { level ->
                                val count = summary.levelCounts[level] ?: 0
                                val (tileBg, tileBorder) = when (level) {
                                    0 -> palette.canvasAlt to palette.studyPlateBorder
                                    1 -> palette.vermilionSoft to palette.vermilion.copy(alpha = 0.50f)
                                    2 -> palette.amberSoft to palette.amber.copy(alpha = 0.55f)
                                    3 -> palette.indigoSoft to palette.indigo.copy(alpha = 0.55f)
                                    4 -> palette.matchaSoft to palette.matcha.copy(alpha = 0.65f)
                                    else -> palette.matchaSoft to palette.matcha
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(tileBg)
                                        .border(1.dp, tileBorder, RoundedCornerShape(14.dp))
                                        .padding(vertical = 8.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    KanaAssetImage(
                                        drawableName = KanaAssets.MASTERY_TOKENS[level],
                                        contentDescription = "Tier L$level token",
                                        contentScale = ContentScale.Fit,
                                        cornerRadius = 6.dp,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    val tierInk = when (level) {
                                        0 -> palette.inkSecondary
                                        1 -> palette.vermilion
                                        2 -> palette.amber
                                        3 -> palette.indigo
                                        else -> palette.matcha
                                    }
                                    Text(
                                        text = "L$level",
                                        color = tierInk,
                                        fontFamily = ZenMaruFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp,
                                    )
                                    Text(
                                        text = count.toString(),
                                        color = palette.inkPrimary,
                                        fontFamily = ZenMaruFamily,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                }
                            }
                        }
                    }
                }

                // Ranked confusion pairs if any
                if (summary.rankedConfusions.isNotEmpty()) {
                    StudyPlate(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Mix-ups to watch first",
                                color = palette.inkPrimary,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            )
                            summary.rankedConfusions.take(5).forEach { (shown, picked, count) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.vermilionSoft)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Shown $shown, picked $picked",
                                        color = palette.inkPrimary,
                                        fontFamily = ZenKakuFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                    )
                                    Text(
                                        text = "${count}x",
                                        color = palette.vermilion,
                                        fontFamily = ZenMaruFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.canvas)
                    .border(1.dp, palette.divider)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                SpringKeycap(
                    onClick = onContinueToPath,
                    containerColor = palette.vermilion,
                    contentColor = Color.White,
                    borderColor = palette.vermilion,
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Text(
                        text = "Open your study path",
                        color = Color.White,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    StudyPlate(modifier = modifier, cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                color = palette.inkMuted,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
            )
            Text(
                text = value,
                color = palette.inkPrimary,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Black,
                fontSize = 24.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
            Text(
                text = sub,
                color = palette.inkSecondary,
                fontFamily = ZenKakuFamily,
                fontSize = 12.sp,
            )
        }
    }
}
