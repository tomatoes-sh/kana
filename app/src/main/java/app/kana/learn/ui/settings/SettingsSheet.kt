package app.kana.learn.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.CompanionId
import app.kana.learn.model.ThemeMode
import app.kana.learn.model.UserSettings
import app.kana.learn.ui.components.*
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.studyGlyphFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: UserSettings,
    importInProgress: Boolean,
    importStatusMessage: String?,
    importErrorKind: String?,
    onDismiss: () -> Unit,
    onSelectCompanion: (CompanionId) -> Unit = {},
    onSelectAvatar: (String) -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleAudioAutoPlay: (Boolean) -> Unit,
    onToggleSlowAudioDefault: (Boolean) -> Unit,
    onToggleSoundFx: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleHandwritingFont: (Boolean) -> Unit,
    onToggleReduceMotion: (Boolean) -> Unit,
    onChangeDailyGoal: (Int) -> Unit,
    onChangeNewKanaPerDay: (Int) -> Unit,
    onChangeNewDeckCardsPerDay: (Int) -> Unit,
    onTickHaptic: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onImportApkgDeck: () -> Unit,
    onRunDiagnostic: () -> Unit,
    onResetProgress: () -> Unit,
    onSelectCompanionId: (String) -> Unit = {},
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
    ) {
        SettingsSheetContent(
            settings = settings,
            importInProgress = importInProgress,
            importStatusMessage = importStatusMessage,
            importErrorKind = importErrorKind,
            onDismiss = onDismiss,
            onSelectCompanion = onSelectCompanion,
            onSelectAvatar = onSelectAvatar,
            onSelectThemeMode = onSelectThemeMode,
            onToggleAudioAutoPlay = onToggleAudioAutoPlay,
            onToggleSlowAudioDefault = onToggleSlowAudioDefault,
            onToggleSoundFx = onToggleSoundFx,
            onToggleHaptics = onToggleHaptics,
            onToggleHandwritingFont = onToggleHandwritingFont,
            onToggleReduceMotion = onToggleReduceMotion,
            onChangeDailyGoal = onChangeDailyGoal,
            onChangeNewKanaPerDay = onChangeNewKanaPerDay,
            onChangeNewDeckCardsPerDay = onChangeNewDeckCardsPerDay,
            onTickHaptic = onTickHaptic,
            onExportJsonBackup = onExportJsonBackup,
            onImportJsonBackup = onImportJsonBackup,
            onImportApkgDeck = onImportApkgDeck,
            onRunDiagnostic = onRunDiagnostic,
            onResetProgress = onResetProgress,
            onSelectCompanionId = onSelectCompanionId,
        )
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
internal fun SettingsSheetContent(
    settings: UserSettings,
    importInProgress: Boolean,
    importStatusMessage: String?,
    importErrorKind: String?,
    onDismiss: () -> Unit,
    onSelectCompanion: (CompanionId) -> Unit = {},
    onSelectAvatar: (String) -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleAudioAutoPlay: (Boolean) -> Unit,
    onToggleSlowAudioDefault: (Boolean) -> Unit,
    onToggleSoundFx: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleHandwritingFont: (Boolean) -> Unit,
    onToggleReduceMotion: (Boolean) -> Unit,
    onChangeDailyGoal: (Int) -> Unit,
    onChangeNewKanaPerDay: (Int) -> Unit,
    onChangeNewDeckCardsPerDay: (Int) -> Unit,
    onTickHaptic: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onImportApkgDeck: () -> Unit,
    onRunDiagnostic: () -> Unit,
    onResetProgress: () -> Unit,
    onSelectCompanionId: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val themeModes = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)
    val selectedThemeIdx = themeModes.indexOfFirst { it.id == settings.themeMode }.coerceAtLeast(0)
    val previewRadius = concentricRadius(18.dp, 6.dp)
    val closeInt = remember { MutableInteractionSource() }
    val closePressed by closeInt.collectIsPressedAsState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.canvas)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            IosSheetGrabber()
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Settings", color = palette.inkPrimary, style = KanaType.title2)
                    Text("Stored locally on this device", color = palette.inkSecondary, style = KanaType.subhead)
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .iosPressScale(pressed = closePressed)
                        .clip(CircleShape)
                        .background(palette.studyPlate)
                        .clickable(interactionSource = closeInt, indication = null, role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KanaIcons.Close, contentDescription = "Close settings", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Study Companion (5 hand-crafted 2D marker animals rendered live with MarkerAnimalRig)
        StudyCompanionPickerSection(
            activeCompanion = settings.activeCompanion,
            avatarId = settings.avatarId,
            onPickCompanion = { id, _, _ ->
                onTickHaptic()
                onSelectCompanionId(id)
            },
        )

        // Appearance & Typography (.insetGrouped)
        InsetGroupedSection(
            header = "Appearance",
            footer = "Dark mode uses true OLED black with elevated charcoal surfaces.",
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                IosSegmentedControl(
                    options = listOf("Light", "Dark", "System"),
                    selectedIndex = selectedThemeIdx,
                    onSelect = { idx -> onSelectThemeMode(themeModes[idx]) },
                )
            }
            HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = palette.divider)
            InsetGroupedRow(
                title = "Klee One handwriting font",
                subtitle = "Cursive classroom kana shapes",
                leading = { InsetGroupedIconBadge(KanaIcons.Library, palette.indigo) },
                trailing = { LiquidToggle(settings.handwritingFont, onToggleHandwritingFont) },
                showDivider = false,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                    .clip(RoundedCornerShape(previewRadius))
                    .background(palette.canvasAlt)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "き  さ  り  ふ",
                    color = palette.inkPrimary,
                    fontFamily = studyGlyphFontFamily(settings.handwritingFont),
                    fontWeight = FontWeight.Normal,
                    fontSize = 36.sp,
                    lineHeight = 44.sp,
                )
                Text(
                    text = if (settings.handwritingFont) "Klee One active" else "Zen Kaku Gothic active",
                    color = palette.inkSecondary,
                    style = KanaType.footnote,
                )
            }
        }

        // Audio & Haptics (.insetGrouped)
        InsetGroupedSection(header = "Audio & Haptics") {
            InsetGroupedRow(
                title = "Auto-play Japanese audio",
                subtitle = "Plays native studio audio on new cards",
                leading = { InsetGroupedIconBadge(KanaIcons.Speaker, palette.vermilion) },
                trailing = { LiquidToggle(settings.audioAutoPlay, onToggleAudioAutoPlay) },
                showDivider = true,
            )
            InsetGroupedRow(
                title = "0.75x slow audio default",
                subtitle = "Start exercises and flashcards slower",
                leading = { InsetGroupedIconBadge(KanaIcons.Slow075, palette.amber) },
                trailing = { LiquidToggle(settings.slowAudioDefault, onToggleSlowAudioDefault) },
                showDivider = true,
            )
            InsetGroupedRow(
                title = "Sound FX",
                subtitle = "Tactile foley cues for answers and stamps",
                leading = { InsetGroupedIconBadge(KanaIcons.Spark, palette.ankiNewBlue) },
                trailing = { LiquidToggle(settings.soundFxEnabled, onToggleSoundFx) },
                showDivider = true,
            )
            InsetGroupedRow(
                title = "Haptics",
                subtitle = "Crisp mechanical taps on keycaps and scrubbers",
                leading = { InsetGroupedIconBadge(KanaIcons.Check, palette.ankiReviewGreen) },
                trailing = { LiquidToggle(settings.hapticsEnabled, onToggleHaptics) },
                showDivider = false,
            )
        }

        // Accessibility (.insetGrouped)
        InsetGroupedSection(
            header = "Accessibility",
            footer = "Replaces 3D flips, springs, and particle bursts with calm cross-fades and opaque glass chrome.",
        ) {
            InsetGroupedRow(
                title = "Reduce motion",
                subtitle = "Disables springs, confetti, and 3D rotation",
                leading = { InsetGroupedIconBadge(KanaIcons.Settings, palette.plum) },
                trailing = { LiquidToggle(settings.reduceMotion, onToggleReduceMotion) },
                showDivider = false,
            )
        }

        DailyPaceWakeBarsSection(
            dailyGoalSessions = settings.dailyGoalSessions,
            newKanaPerDay = settings.newKanaPerDay,
            newDeckCardsPerDay = settings.newDeckCardsPerDay,
            onChangeDailyGoal = onChangeDailyGoal,
            onChangeNewKanaPerDay = onChangeNewKanaPerDay,
            onChangeNewDeckCardsPerDay = onChangeNewDeckCardsPerDay,
            onTickHaptic = onTickHaptic,
        )

        BackupAndApkgSection(
            importInProgress = importInProgress,
            importStatusMessage = importStatusMessage,
            importErrorKind = importErrorKind,
            onExportJsonBackup = onExportJsonBackup,
            onImportJsonBackup = onImportJsonBackup,
            onImportApkgDeck = onImportApkgDeck,
            onRunDiagnostic = {
                onDismiss()
                onRunDiagnostic()
            },
        )

        InsetGroupedSection(
            header = "Reset",
            footer = "Clears FSRS review history, mastery levels, and mix-up counts on this device. This cannot be undone.",
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Reset progress", color = palette.ankiLearnRed, style = KanaType.headline)
                SlideToConfirm("Slide to reset progress", onResetProgress, confirmedLabel = "Progress cleared", accentColor = palette.ankiLearnRed)
            }
        }

        Text(
            text = "kana v3.0.0 · Local SQLite v2 + FSRS-5",
            color = palette.inkMuted,
            style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
        )
    }
}
