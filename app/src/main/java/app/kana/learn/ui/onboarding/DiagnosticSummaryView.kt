package app.kana.learn.ui.onboarding

import androidx.compose.foundation.background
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import app.kana.learn.model.DiagnosticSummary
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.HankoStamp
import app.kana.learn.ui.components.InsetGroupedRow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.RollingCounterText
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular
import java.util.Locale
import kotlin.math.roundToInt

private val TIER_NAMES = listOf("New", "Seen", "Warm", "Steady", "Ready", "Master")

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
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Left-aligned 34.sp Large Title + spring Hanko stamp
                AdaptiveAccessibilityRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredSpringReveal(index = 0, key = "diag_header"),
                    horizontalSpacing = 12.dp,
                    verticalSpacing = 10.dp,
                    leadingContent = {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Placement complete",
                                color = palette.inkPrimary,
                                style = KanaType.largeTitle,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                text = "Your starting tiers are saved and your path opens where you need it.",
                                color = palette.inkSecondary,
                                style = KanaType.subhead,
                            )
                        }
                    },
                    trailingContent = {
                        HankoStamp(text = "済", size = 50.dp, animateIn = true)
                    },
                )

                // 2-column Bento metrics (borderless tonal elevation + tabular numerals)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredSpringReveal(index = 1, key = "diag_metrics"),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DiagnosticMetricPlate(
                        label = "Accuracy",
                        value = "$accuracyPct%",
                        sub = "${summary.correctCount} of ${summary.totalPrompts}",
                        accent = palette.matcha,
                        modifier = Modifier.weight(1f),
                    )
                    DiagnosticMetricPlate(
                        label = "Median speed",
                        value = medianSec,
                        sub = "per glyph",
                        accent = palette.ankiNewBlue,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Starting mastery tiers (spacious 3x2 grid with craft rank3d_l0..l5 tokens)
                StudyPlate(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredSpringReveal(index = 2, key = "diag_tiers"),
                    elevated = false,
                    borderColor = Color.Transparent,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Starting mastery tiers",
                            color = palette.inkPrimary,
                            style = KanaType.headline,
                            modifier = Modifier.semantics { heading() },
                        )

                        listOf(0..2, 3..5).forEach { range ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                range.forEach { level ->
                                    val count = summary.levelCounts[level] ?: 0
                                    val tileBg = when (level) {
                                        0 -> palette.canvasAlt
                                        1 -> palette.vermilionSoft
                                        2 -> palette.amberSoft
                                        3 -> palette.indigoSoft
                                        else -> palette.matchaSoft
                                    }
                                    val tierInk = when (level) {
                                        0 -> palette.inkSecondary
                                        1 -> palette.vermilion
                                        2 -> palette.amber
                                        3 -> palette.indigo
                                        else -> palette.matcha
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(concentricRadius(22.dp, 10.dp)))
                                            .background(tileBg)
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        KanaAssetImage(
                                            drawableName = KanaAssets.MASTERY_TOKENS[level],
                                            contentDescription = "Tier L$level token",
                                            contentScale = ContentScale.Fit,
                                            cornerRadius = 8.dp,
                                            modifier = Modifier.size(28.dp),
                                        )
                                        Text(
                                            text = "L$level ${TIER_NAMES[level]}",
                                            color = tierInk,
                                            style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                        )
                                        RollingCounterText(
                                            count = count,
                                            color = palette.inkPrimary,
                                            style = KanaType.title3,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Ranked confusion pairs in .insetGrouped format (text-aligned 0.5dp hairlines)
                if (summary.rankedConfusions.isNotEmpty()) {
                    val topConfusions = summary.rankedConfusions.take(5)
                    InsetGroupedSection(
                        modifier = Modifier.staggeredSpringReveal(index = 3, key = "diag_mixups"),
                        header = "Mix-ups to watch first",
                        cornerRadius = 20.dp,
                    ) {
                        topConfusions.forEachIndexed { idx, (shown, picked, count) ->
                            InsetGroupedRow(
                                title = "Shown $shown, picked $picked",
                                showDivider = idx < topConfusions.lastIndex,
                                trailing = {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.vermilionSoft)
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = "${count}x",
                                            color = palette.vermilion,
                                            style = KanaType.footnote.tabular(),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // Anchored bottom 52dp pill CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.canvas)
                    .navigationBarsPadding(),
            ) {
                HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    SpringKeycap(
                        onClick = onContinueToPath,
                        containerColor = palette.vermilion,
                        contentColor = Color.White,
                        borderColor = Color.Transparent,
                        cornerRadius = 999.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text(
                            text = "Open your study path",
                            color = Color.White,
                            style = KanaType.headline,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticMetricPlate(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    StudyPlate(
        modifier = modifier,
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = label,
                color = palette.inkSecondary,
                style = KanaType.footnote,
            )
            Text(
                text = value,
                color = accent,
                style = KanaType.title1.tabular(),
            )
            Text(
                text = sub,
                color = palette.inkMuted,
                style = KanaType.subhead.tabular(),
            )
        }
    }
}
