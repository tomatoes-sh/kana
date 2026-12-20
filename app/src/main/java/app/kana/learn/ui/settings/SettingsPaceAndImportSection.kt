package app.kana.learn.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import app.kana.learn.model.CompanionId
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.InsetGroupedIconBadge
import app.kana.learn.ui.components.InsetGroupedRow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.KanaDangerBanner
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.components.WakeBars
import app.kana.learn.ui.components.WarmShimmerPlate
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

private data class CastCompanionOption(
    val member: CastMember,
    val trait: String,
    val companionId: CompanionId,
)

private val CAST_COMPANIONS = listOf(
    CastCompanionOption(CastMember.HACHI, "Loyal", CompanionId.HACHI),
    CastCompanionOption(CastMember.REI, "Dry", CompanionId.REI),
    CastCompanionOption(CastMember.MINA, "Quick", CompanionId.MINA),
    CastCompanionOption(CastMember.KENJI, "Craft", CompanionId.KENJI),
    CastCompanionOption(CastMember.POKO, "Calm", CompanionId.POKO),
)

@Composable
internal fun StudyCompanionPickerSection(
    activeCompanion: String,
    avatarId: String,
    onPickCompanion: (id: String, assetKey: String, legacy: CompanionId?) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val resolvedInitial = remember(activeCompanion, avatarId) {
        CastMember.fromId(activeCompanion.ifBlank { avatarId }).id
    }
    var selectedId by remember(resolvedInitial) { mutableStateOf(resolvedInitial) }
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    InsetGroupedSection(
        header = "Study companion",
        cornerRadius = KanaRadii.card,
        footer = "Your chosen cast member guides daily focus cards, feedback, and celebrations.",
    ) {
        LazyRow(
            contentPadding = PaddingValues(KanaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(CAST_COMPANIONS, key = { it.member.id }) { spec ->
                val selected = spec.member.id == selectedId
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val tileShape = RoundedCornerShape(innerRadius)
                val borderMod = if (selected) {
                    Modifier.border(KanaSpacing.strokeActive, palette.brandFill, tileShape)
                } else {
                    Modifier
                }

                Column(
                    modifier = Modifier
                        .width(KanaSpacing.companionCardWidth)
                        .iosPressScale(pressed = pressed)
                        .clip(tileShape)
                        .background(if (selected) palette.brandSoft else palette.canvasAlt)
                        .then(borderMod)
                        .clickable(interactionSource = interaction, indication = null, role = Role.Tab) {
                            selectedId = spec.member.id
                            onPickCompanion(spec.member.id, KanaAssets.companionDrawable(spec.member.id), spec.companionId)
                        }
                        .padding(horizontal = KanaSpacing.sm, vertical = KanaSpacing.smPlus),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                ) {
                    CastStageView(
                        member = spec.member,
                        reaction = if (selected) CastReaction.CELEBRATE else CastReaction.IDLE,
                        modifier = Modifier.size(KanaSpacing.castAvatarCompact),
                        contentDescription = "${spec.member.displayName} study companion",
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
                    ) {
                        Text(
                            text = spec.member.displayName,
                            color = if (selected) palette.brandInk else palette.inkPrimary,
                            style = KanaType.footnote.copy(fontWeight = FontWeight.Bold),
                            maxLines = if (isAx) Int.MAX_VALUE else 1,
                        )
                        if (selected) {
                            Icon(
                                imageVector = KanaIcons.Check,
                                contentDescription = "Selected",
                                tint = palette.brandInk,
                                modifier = Modifier.size(KanaSpacing.md),
                            )
                        }
                    }
                    Text(
                        text = spec.trait,
                        color = if (selected) palette.brandInk else palette.inkSecondary,
                        style = KanaType.caption1,
                        maxLines = if (isAx) Int.MAX_VALUE else 1,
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
        header = "Daily pace",
        cornerRadius = KanaRadii.card,
        footer = "Caps only new cards introduced each day. Due reviews always stay available.",
    ) {
        val goalLabel = if (dailyGoalSessions == 1) "1 unit/day" else "$dailyGoalSessions units/day"
        PaceStepperAndWakeRow("Daily goal", goalLabel, 1..5, 1, dailyGoalSessions.coerceIn(1, 5), palette.brandInk, true, onChangeDailyGoal, onTickHaptic)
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
        ) {
            AdaptiveAccessibilityRow(
                horizontalSpacing = KanaSpacing.md,
                verticalSpacing = KanaSpacing.sm,
                leadingContent = {
                    Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                        Text(label, color = palette.inkPrimary, style = KanaType.body)
                        Text(valueText, color = accent, style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold).tabular())
                    }
                },
                trailingContent = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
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
                bars = 24, accentColor = accent, height = KanaSpacing.wakeBarHeightSettings,
                interactiveRange = range, interactiveValue = value,
                onInteractiveChange = onChange, onTickHaptic = onTickHaptic,
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = KanaSpacing.lg),
                thickness = KanaSpacing.hairline,
                color = palette.divider,
            )
        }
    }
}

@Composable
private fun StepperButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val palette = KanaThemeTokens.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .size(KanaSpacing.minTouchTarget)
            .iosPressScale(pressed = pressed && enabled)
            .clip(CircleShape)
            .background(palette.canvasAlt)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            color = if (enabled) palette.inkPrimary else palette.inkMuted.copy(alpha = KanaAlphas.disabledFill),
            style = KanaType.title2,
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
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)
    val badgeIconTint = if (palette.isDark) palette.brandOnFill else palette.studyPlate
    val hasFooterBlock = importInProgress || !importErrorKind.isNullOrBlank() || !importStatusMessage.isNullOrBlank()

    InsetGroupedSection(
        header = "Decks & backup",
        cornerRadius = KanaRadii.card,
        footer = "Standard Anki .apkg decks and JSON snapshots stay completely offline on this phone.",
    ) {
        InsetGroupedRow(
            title = if (importInProgress) "Importing .apkg deck..." else "Import .apkg deck",
            subtitle = "Add any Anki deck with media and furigana",
            leading = { InsetGroupedIconBadge(KanaIcons.Review, palette.ankiNewBlue, iconTint = badgeIconTint) },
            showChevron = !importInProgress, enabled = !importInProgress, showDivider = true, onClick = onImportApkgDeck,
        )
        InsetGroupedRow(
            title = "Export JSON backup", subtitle = "Save cards, FSRS history, and personal notes",
            leading = { InsetGroupedIconBadge(KanaIcons.Share, palette.ankiReviewGreen, iconTint = badgeIconTint) },
            showChevron = true, showDivider = true, onClick = onExportJsonBackup,
        )
        InsetGroupedRow(
            title = "Import JSON backup", subtitle = "Restore progress from a local JSON file",
            leading = { InsetGroupedIconBadge(KanaIcons.Path, palette.amber, iconTint = badgeIconTint) },
            showChevron = true, showDivider = true, onClick = onImportJsonBackup,
        )
        InsetGroupedRow(
            title = "Run 2-min kana check", subtitle = "Re-measure speed and mix-up clusters",
            leading = { InsetGroupedIconBadge(KanaIcons.Flame, palette.brandInk, iconTint = badgeIconTint) },
            showChevron = true, showDivider = hasFooterBlock, onClick = onRunDiagnostic,
        )

        if (importInProgress) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(KanaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
            ) {
                Text("Extracting cards and audio...", color = palette.inkSecondary, style = KanaType.footnote)
                WarmShimmerPlate(height = KanaSpacing.skeletonBarHeight, cornerRadius = KanaRadii.badge)
                WarmShimmerPlate(height = KanaSpacing.importShimmerHeight, cornerRadius = innerRadius)
            }
        }
        if (!importErrorKind.isNullOrBlank()) {
            val message = when (importErrorKind) {
                "storage_full" -> "Storage is full. Free space and try importing again."
                "empty_deck" -> "No readable cards in that file. Pick another .apkg."
                else -> "Could not read that deck file. Pick a standard .apkg or Kana JSON backup."
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(KanaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
            ) {
                KanaDangerBanner(message = message, cornerRadius = innerRadius)
                TactileBevelTextButton(
                    text = "Try file again", onClick = onImportApkgDeck,
                    tone = KanaButtonTone.SURFACE_ELEVATED, cornerRadius = innerRadius,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else if (!importStatusMessage.isNullOrBlank()) {
            Text(
                text = importStatusMessage,
                color = palette.ankiReviewGreen,
                style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
            )
        }
    }
}
