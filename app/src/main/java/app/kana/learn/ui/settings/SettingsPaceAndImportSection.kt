package app.kana.learn.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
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
import app.kana.learn.model.CompanionId
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.art.AnimalMood
import app.kana.learn.ui.art.MarkerAnimal
import app.kana.learn.ui.art.MarkerAnimalRig
import app.kana.learn.ui.components.*
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

private data class MarkerCompanionOption(
    val id: String,
    val name: String,
    val trait: String,
    val animal: MarkerAnimal,
    val assetKey: String,
    val legacyId: CompanionId?,
)

private val MARKER_COMPANIONS = listOf(
    MarkerCompanionOption("shiba", "Shiba", "Loyal", MarkerAnimal.SHIBA, KanaAssets.ANIMAL_SHIBA, CompanionId.SHIBA),
    MarkerCompanionOption("kurama", "Kurama", "Clever", MarkerAnimal.KURAMA, KanaAssets.ANIMAL_KURAMA, null),
    MarkerCompanionOption("tanuki", "Tanuki", "Curious", MarkerAnimal.TANUKI, KanaAssets.ANIMAL_TANUKI, CompanionId.TANUKI),
    MarkerCompanionOption("maneki", "Maneki", "Lucky", MarkerAnimal.MANEKI, KanaAssets.ANIMAL_MANEKI, CompanionId.CAT),
    MarkerCompanionOption("tsuru", "Tsuru", "Calm", MarkerAnimal.TSURU, KanaAssets.ANIMAL_TSURU, null),
)

private fun resolveSelectedCompanionId(activeCompanion: String, avatarId: String): String {
    val norm = activeCompanion.lowercase()
    val canonicalAvatar = KanaAssets.canonicalArtKey(avatarId)
    return when {
        norm in setOf("kurama", "fox", "kitsune") || canonicalAvatar == KanaAssets.ANIMAL_KURAMA -> "kurama"
        norm in setOf("tanuki", "poko") || canonicalAvatar == KanaAssets.ANIMAL_TANUKI -> "tanuki"
        norm in setOf("maneki", "cat", "mikan") || canonicalAvatar == KanaAssets.ANIMAL_MANEKI -> "maneki"
        norm in setOf("tsuru", "crane") || canonicalAvatar == KanaAssets.ANIMAL_TSURU -> "tsuru"
        else -> "shiba"
    }
}

@Composable
internal fun StudyCompanionPickerSection(
    activeCompanion: String,
    avatarId: String,
    onPickCompanion: (id: String, assetKey: String, legacy: CompanionId?) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val resolvedInitial = remember(activeCompanion, avatarId) { resolveSelectedCompanionId(activeCompanion, avatarId) }
    var selectedId by remember(resolvedInitial) { mutableStateOf(resolvedInitial) }
    val innerRadius = concentricRadius(18.dp, 6.dp)

    InsetGroupedSection(
        header = "Study Companion",
        footer = "Your chosen marker animal cheers beside your lessons, study desk, and empty queues.",
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(MARKER_COMPANIONS, key = { it.id }) { spec ->
                val selected = spec.id == selectedId
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()

                Column(
                    modifier = Modifier
                        .width(96.dp)
                        .iosPressScale(pressed = pressed)
                        .clip(RoundedCornerShape(innerRadius))
                        .background(if (selected) palette.vermilionSoft else palette.canvasAlt)
                        .clickable(interactionSource = interaction, indication = null, role = Role.Tab) {
                            selectedId = spec.id
                            onPickCompanion(spec.id, spec.assetKey, spec.legacyId)
                        }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MarkerAnimalRig(
                        animal = spec.animal,
                        mood = if (selected) AnimalMood.CHEERING else AnimalMood.IDLE,
                        size = 58.dp,
                        contentDescription = "${spec.name} study companion",
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = spec.name,
                            color = if (selected) palette.vermilion else palette.inkPrimary,
                            style = KanaType.footnote.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                        if (selected) {
                            Icon(KanaIcons.Check, contentDescription = "Selected", tint = palette.vermilion, modifier = Modifier.size(13.dp))
                        }
                    }
                    Text(
                        text = spec.trait,
                        color = if (selected) palette.vermilion.copy(alpha = 0.85f) else palette.inkSecondary,
                        style = KanaType.caption2,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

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
        PaceStepperAndWakeRow("Daily goal", "$dailyGoalSessions units/day", 1..5, 1, dailyGoalSessions.coerceIn(1, 5), palette.vermilion, true, onChangeDailyGoal, onTickHaptic)
        PaceStepperAndWakeRow("New kana per day", "$newKanaPerDay kana", 2..15, 1, newKanaPerDay.coerceIn(2, 15), palette.ankiReviewGreen, true, onChangeNewKanaPerDay, onTickHaptic)
        PaceStepperAndWakeRow("New deck cards per day", "$newDeckCardsPerDay cards", 5..50, 5, newDeckCardsPerDay.coerceIn(5, 50), palette.ankiNewBlue, false, onChangeNewDeckCardsPerDay, onTickHaptic)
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
    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AdaptiveAccessibilityRow(
                horizontalSpacing = 12.dp,
                verticalSpacing = 8.dp,
                leadingContent = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(label, color = palette.inkPrimary, style = KanaType.body)
                        Text(valueText, color = accent, style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold).tabular())
                    }
                },
                trailingContent = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StepperButton("-", "Decrease $label", value > range.first) {
                            onTickHaptic()
                            onChange((value - step).coerceIn(range.first, range.last))
                        }
                        StepperButton("+", "Increase $label", value < range.last) {
                            onTickHaptic()
                            onChange((value + step).coerceIn(range.first, range.last))
                        }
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
        if (showDivider) HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = palette.divider)
    }
}

@Composable
private fun StepperButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val palette = KanaThemeTokens.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .size(48.dp)
            .iosPressScale(pressed = pressed && enabled)
            .clip(CircleShape)
            .background(palette.canvasAlt)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, color = if (enabled) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.4f), style = KanaType.title3)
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
    val hasFooterBlock = importInProgress || !importErrorKind.isNullOrBlank() || !importStatusMessage.isNullOrBlank()

    InsetGroupedSection(
        header = "Decks & Backup",
        footer = "Standard Anki .apkg decks and JSON snapshots stay completely offline on your device.",
    ) {
        InsetGroupedRow(
            title = if (importInProgress) "Importing .apkg deck..." else "Import .apkg deck",
            subtitle = "Add any Anki deck with media and furigana",
            leading = { InsetGroupedIconBadge(KanaIcons.Review, palette.ankiNewBlue) },
            showChevron = !importInProgress,
            enabled = !importInProgress,
            showDivider = true,
            onClick = onImportApkgDeck,
        )
        InsetGroupedRow(
            title = "Export JSON backup",
            subtitle = "Save cards, FSRS history, and personal notes",
            leading = { InsetGroupedIconBadge(KanaIcons.Share, palette.ankiReviewGreen) },
            showChevron = true,
            showDivider = true,
            onClick = onExportJsonBackup,
        )
        InsetGroupedRow(
            title = "Import JSON backup",
            subtitle = "Restore progress from a local JSON file",
            leading = { InsetGroupedIconBadge(KanaIcons.Path, palette.amber) },
            showChevron = true,
            showDivider = true,
            onClick = onImportJsonBackup,
        )
        InsetGroupedRow(
            title = "Run 2-min kana check",
            subtitle = "Re-measure speed and mix-up clusters",
            leading = { InsetGroupedIconBadge(KanaIcons.Flame, palette.vermilion) },
            showChevron = true,
            showDivider = hasFooterBlock,
            onClick = onRunDiagnostic,
        )

        if (importInProgress) {
            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MochiInkLoader(label = "Extracting cards & audio...")
                WarmShimmerPlate(height = 64.dp, cornerRadius = innerRadius)
            }
        }
        if (!importErrorKind.isNullOrBlank()) {
            val (drawable, title, body) = when (importErrorKind) {
                "storage_full" -> Triple(KanaAssets.ERR_STORAGE, "Storage full", "Free up a little space before importing media-heavy decks.")
                "empty_deck" -> Triple(KanaAssets.ERR_EMPTY_DECK, "Deck has no cards", "No readable notes were found inside this .apkg archive.")
                else -> Triple(KanaAssets.ERR_APKG, "Could not read .apkg file", "Check that the archive is a valid Anki .apkg export and try again.")
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp).clip(RoundedCornerShape(innerRadius)).background(palette.ankiLearnRedSoft).padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KanaAssetImage(drawable, title, Modifier.fillMaxWidth().height(120.dp), ContentScale.Crop, concentricRadius(innerRadius, 4.dp), fallbackLabel = title)
                Text(title, color = palette.ankiLearnRed, style = KanaType.headline, textAlign = TextAlign.Center)
                Text(body, color = palette.inkSecondary, style = KanaType.subhead, textAlign = TextAlign.Center)
            }
        } else if (!importStatusMessage.isNullOrBlank()) {
            Text(
                text = importStatusMessage,
                color = palette.ankiReviewGreen,
                style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}
