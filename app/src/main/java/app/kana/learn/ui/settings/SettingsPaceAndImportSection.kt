package app.kana.learn.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.InsetGroupedIconBadge
import app.kana.learn.ui.components.InsetGroupedRow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.MochiInkLoader
import app.kana.learn.ui.components.WakeBars
import app.kana.learn.ui.components.WarmShimmerPlate
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

@Composable
internal fun DailyPaceWakeBarsSection(
    dailyGoalSessions: Int,
    newKanaPerDay: Int,
    newDeckCardsPerDay: Int,
    onChangeDailyGoal: (Int) -> Unit,
    onChangeNewKanaPerDay: (Int) -> Unit,
    onChangeNewDeckCardsPerDay: (Int) -> Unit,
    onTickHaptic: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    InsetGroupedSection(
        header = "Daily Pace",
        footer = "Caps only new cards introduced each day. Due reviews always stay available.",
    ) {
        PaceStepperAndWakeRow(
            label = "Daily goal",
            valueText = "$dailyGoalSessions units/day",
            range = 1..5,
            step = 1,
            value = dailyGoalSessions.coerceIn(1, 5),
            accent = palette.vermilion,
            showDivider = true,
            onChange = onChangeDailyGoal,
            onTickHaptic = onTickHaptic,
        )
        PaceStepperAndWakeRow(
            label = "New kana per day",
            valueText = "$newKanaPerDay kana",
            range = 2..15,
            step = 1,
            value = newKanaPerDay.coerceIn(2, 15),
            accent = palette.ankiReviewGreen,
            showDivider = true,
            onChange = onChangeNewKanaPerDay,
            onTickHaptic = onTickHaptic,
        )
        PaceStepperAndWakeRow(
            label = "New deck cards per day",
            valueText = "$newDeckCardsPerDay cards",
            range = 5..50,
            step = 5,
            value = newDeckCardsPerDay.coerceIn(5, 50),
            accent = palette.ankiNewBlue,
            showDivider = false,
            onChange = onChangeNewDeckCardsPerDay,
            onTickHaptic = onTickHaptic,
        )
    }
}

@Composable
private fun PaceStepperAndWakeRow(
    label: String,
    valueText: String,
    range: IntRange,
    step: Int,
    value: Int,
    accent: Color,
    showDivider: Boolean,
    onChange: (Int) -> Unit,
    onTickHaptic: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val canDec = value > range.first
    val canInc = value < range.last

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AdaptiveAccessibilityRow(
                horizontalSpacing = 12.dp,
                verticalSpacing = 8.dp,
                leadingContent = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = label,
                            color = palette.inkPrimary,
                            style = KanaType.body,
                        )
                        Text(
                            text = valueText,
                            color = accent,
                            style = KanaType.subhead.copy(
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                            ).tabular(),
                        )
                    }
                },
                trailingContent = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StepperButton(
                            symbol = "-",
                            description = "Decrease $label",
                            enabled = canDec,
                            onClick = {
                                onTickHaptic()
                                onChange((value - step).coerceIn(range.first, range.last))
                            },
                        )
                        StepperButton(
                            symbol = "+",
                            description = "Increase $label",
                            enabled = canInc,
                            onClick = {
                                onTickHaptic()
                                onChange((value + step).coerceIn(range.first, range.last))
                            },
                        )
                    }
                },
            )

            WakeBars(
                progress = (value - range.first).toFloat() / (range.last - range.first).coerceAtLeast(1),
                bars = 24,
                accentColor = accent,
                height = 24.dp,
                interactiveRange = range,
                interactiveValue = value,
                onInteractiveChange = onChange,
                onTickHaptic = onTickHaptic,
            )
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 16.dp),
                thickness = 0.5.dp,
                color = palette.divider,
            )
        }
    }
}

@Composable
private fun StepperButton(
    symbol: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(palette.canvasAlt)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            color = if (enabled) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.4f),
            style = KanaType.title3,
        )
    }
}

@Composable
internal fun BackupAndApkgSection(
    importInProgress: Boolean,
    importStatusMessage: String?,
    importErrorKind: String?,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onImportApkgDeck: () -> Unit,
    onRunDiagnostic: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val innerRadius = concentricRadius(18.dp, 6.dp)

    InsetGroupedSection(
        header = "Decks & Backup",
        footer = "Standard Anki .apkg decks and JSON snapshots stay completely offline on your device.",
    ) {
        InsetGroupedRow(
            title = if (importInProgress) "Importing .apkg deck..." else "Import .apkg deck",
            subtitle = "Add any Anki deck with media and furigana",
            leading = {
                InsetGroupedIconBadge(
                    icon = KanaIcons.Review,
                    containerColor = palette.ankiNewBlue,
                )
            },
            showChevron = !importInProgress,
            enabled = !importInProgress,
            showDivider = true,
            onClick = onImportApkgDeck,
        )

        InsetGroupedRow(
            title = "Export JSON backup",
            subtitle = "Save cards, FSRS history, and personal notes",
            leading = {
                InsetGroupedIconBadge(
                    icon = KanaIcons.Share,
                    containerColor = palette.ankiReviewGreen,
                )
            },
            showChevron = true,
            showDivider = true,
            onClick = onExportJsonBackup,
        )

        InsetGroupedRow(
            title = "Import JSON backup",
            subtitle = "Restore progress from a local JSON file",
            leading = {
                InsetGroupedIconBadge(
                    icon = KanaIcons.Path,
                    containerColor = palette.amber,
                )
            },
            showChevron = true,
            showDivider = true,
            onClick = onImportJsonBackup,
        )

        InsetGroupedRow(
            title = "Run 2-min kana check",
            subtitle = "Re-measure speed and mix-up clusters",
            leading = {
                InsetGroupedIconBadge(
                    icon = KanaIcons.Flame,
                    containerColor = palette.vermilion,
                )
            },
            showChevron = true,
            showDivider = importInProgress || !importErrorKind.isNullOrBlank() || !importStatusMessage.isNullOrBlank(),
            onClick = onRunDiagnostic,
        )

        if (importInProgress) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MochiInkLoader(label = "Extracting cards & audio...")
                WarmShimmerPlate(height = 64.dp, cornerRadius = innerRadius)
            }
        }

        if (!importErrorKind.isNullOrBlank()) {
            val (drawable, title, body) = when (importErrorKind) {
                "storage_full" -> Triple(
                    KanaAssets.ERR_STORAGE,
                    "Storage full",
                    "Free up a little space on this device before importing media-heavy decks.",
                )
                "empty_deck" -> Triple(
                    KanaAssets.ERR_EMPTY_DECK,
                    "Deck has no cards",
                    "No readable notes were found inside this .apkg archive.",
                )
                else -> Triple(
                    KanaAssets.ERR_APKG,
                    "Could not read .apkg file",
                    "Check that the archive is a valid Anki .apkg export and try again.",
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .clip(RoundedCornerShape(innerRadius))
                    .background(palette.ankiLearnRedSoft)
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KanaAssetImage(
                    drawableName = drawable,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    cornerRadius = concentricRadius(innerRadius, 4.dp),
                    fallbackLabel = title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp),
                )
                Text(
                    text = title,
                    color = palette.ankiLearnRed,
                    style = KanaType.headline,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = body,
                    color = palette.inkSecondary,
                    style = KanaType.subhead,
                    textAlign = TextAlign.Center,
                )
            }
        } else if (!importStatusMessage.isNullOrBlank()) {
            Text(
                text = importStatusMessage,
                color = palette.ankiReviewGreen,
                style = KanaType.subhead.copy(
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}
