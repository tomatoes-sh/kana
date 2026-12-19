package app.kana.learn.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.MochiInkLoader
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.WakeBars
import app.kana.learn.ui.components.WarmShimmerPlate
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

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
    StudyPlate(elevated = false, cornerRadius = 22.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Daily pace", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            PaceScrubberRow("Daily goal", "$dailyGoalSessions units/day", 1..5, dailyGoalSessions.coerceIn(1, 5), palette.vermilion, onChangeDailyGoal, onTickHaptic)
            PaceScrubberRow("New kana/day", "$newKanaPerDay kana", 2..15, newKanaPerDay.coerceIn(2, 15), palette.matcha, onChangeNewKanaPerDay, onTickHaptic)
            PaceScrubberRow("New deck cards/day", "$newDeckCardsPerDay cards", 5..50, newDeckCardsPerDay.coerceIn(5, 50), palette.indigo, onChangeNewDeckCardsPerDay, onTickHaptic)
        }
    }
}

@Composable
private fun PaceScrubberRow(
    label: String,
    valueText: String,
    range: IntRange,
    value: Int,
    accent: Color,
    onChange: (Int) -> Unit,
    onTickHaptic: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Text(
                text = valueText,
                color = accent,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }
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
}

@Composable
internal fun BackupAndApkgSection(
    importInProgress: Boolean,
    importStatusMessage: String?,
    importErrorKind: String?,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onImportApkgDeck: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    StudyPlate(elevated = false, cornerRadius = 22.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Decks & backup", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SpringKeycap(
                    onClick = onExportJsonBackup,
                    containerColor = palette.canvasAlt,
                    contentColor = palette.inkPrimary,
                    borderColor = palette.studyPlateBorder,
                    modifier = Modifier.weight(1f).height(50.dp),
                ) {
                    Text("Export JSON", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
                SpringKeycap(
                    onClick = onImportJsonBackup,
                    containerColor = palette.canvasAlt,
                    contentColor = palette.inkPrimary,
                    borderColor = palette.studyPlateBorder,
                    modifier = Modifier.weight(1f).height(50.dp),
                ) {
                    Text("Import JSON", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
            }

            SpringKeycap(
                onClick = onImportApkgDeck,
                enabled = !importInProgress,
                containerColor = palette.indigoSoft,
                contentColor = palette.indigo,
                borderColor = palette.indigo.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(
                    text = if (importInProgress) "Importing .apkg deck..." else "Import .apkg deck",
                    color = palette.indigo,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                )
            }

            if (importInProgress) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MochiInkLoader(label = "Extracting cards & audio...")
                    WarmShimmerPlate(height = 64.dp)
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
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.vermilionSoft)
                        .border(1.dp, palette.vermilion.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KanaAssetImage(
                        drawableName = drawable,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        cornerRadius = 12.dp,
                        fallbackLabel = title,
                        modifier = Modifier.fillMaxWidth().height(124.dp),
                    )
                    Text(title, color = palette.vermilion, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(body, color = palette.inkSecondary, fontFamily = ZenKakuFamily, fontSize = 12.5.sp, textAlign = TextAlign.Center)
                }
            } else if (!importStatusMessage.isNullOrBlank()) {
                Text(importStatusMessage, color = palette.matcha, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}
