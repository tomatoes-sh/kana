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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.kana.learn.model.CompanionId
import app.kana.learn.model.ThemeMode
import app.kana.learn.model.UserSettings
import app.kana.learn.sync.CloudSyncUiState
import app.kana.learn.ui.components.*
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: UserSettings, importInProgress: Boolean, importStatusMessage: String?, importErrorKind: String?,
    onDismiss: () -> Unit, onSelectCompanion: (CompanionId) -> Unit = {}, onSelectAvatar: (String) -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit, onToggleAudioAutoPlay: (Boolean) -> Unit,
    onToggleSlowAudioDefault: (Boolean) -> Unit, onToggleSoundFx: (Boolean) -> Unit, onToggleHaptics: (Boolean) -> Unit,
    onToggleHandwritingFont: (Boolean) -> Unit, onToggleReduceMotion: (Boolean) -> Unit,
    onChangeDailyGoal: (Int) -> Unit, onChangeNewKanaPerDay: (Int) -> Unit, onChangeNewDeckCardsPerDay: (Int) -> Unit,
    onTickHaptic: () -> Unit, onExportJsonBackup: () -> Unit, onImportJsonBackup: () -> Unit,
    onImportApkgDeck: () -> Unit, onRunDiagnostic: () -> Unit, onResetProgress: () -> Unit,
    onSelectCompanionId: (String) -> Unit = {}, cloudSync: CloudSyncUiState = CloudSyncUiState(),
    onSignInWithGoogle: () -> Unit = {}, onSyncNow: () -> Unit = {}, onSignOut: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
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
            settings = settings, importInProgress = importInProgress, importStatusMessage = importStatusMessage,
            importErrorKind = importErrorKind, onDismiss = onDismiss, onSelectCompanion = onSelectCompanion,
            onSelectAvatar = onSelectAvatar, onSelectThemeMode = onSelectThemeMode,
            onToggleAudioAutoPlay = onToggleAudioAutoPlay, onToggleSlowAudioDefault = onToggleSlowAudioDefault,
            onToggleSoundFx = onToggleSoundFx, onToggleHaptics = onToggleHaptics,
            onToggleHandwritingFont = onToggleHandwritingFont, onToggleReduceMotion = onToggleReduceMotion,
            onChangeDailyGoal = onChangeDailyGoal, onChangeNewKanaPerDay = onChangeNewKanaPerDay,
            onChangeNewDeckCardsPerDay = onChangeNewDeckCardsPerDay, onTickHaptic = onTickHaptic,
            onExportJsonBackup = onExportJsonBackup, onImportJsonBackup = onImportJsonBackup,
            onImportApkgDeck = onImportApkgDeck, onRunDiagnostic = onRunDiagnostic,
            onResetProgress = onResetProgress, onSelectCompanionId = onSelectCompanionId,
            cloudSync = cloudSync, onSignInWithGoogle = onSignInWithGoogle,
            onSyncNow = onSyncNow, onSignOut = onSignOut, onDeleteAccount = onDeleteAccount,
        )
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
internal fun SettingsSheetContent(
    settings: UserSettings, importInProgress: Boolean, importStatusMessage: String?, importErrorKind: String?,
    onDismiss: () -> Unit, onSelectCompanion: (CompanionId) -> Unit = {}, onSelectAvatar: (String) -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit, onToggleAudioAutoPlay: (Boolean) -> Unit,
    onToggleSlowAudioDefault: (Boolean) -> Unit, onToggleSoundFx: (Boolean) -> Unit, onToggleHaptics: (Boolean) -> Unit,
    onToggleHandwritingFont: (Boolean) -> Unit, onToggleReduceMotion: (Boolean) -> Unit,
    onChangeDailyGoal: (Int) -> Unit, onChangeNewKanaPerDay: (Int) -> Unit, onChangeNewDeckCardsPerDay: (Int) -> Unit,
    onTickHaptic: () -> Unit, onExportJsonBackup: () -> Unit, onImportJsonBackup: () -> Unit,
    onImportApkgDeck: () -> Unit, onRunDiagnostic: () -> Unit, onResetProgress: () -> Unit,
    onSelectCompanionId: (String) -> Unit = {}, cloudSync: CloudSyncUiState = CloudSyncUiState(),
    onSignInWithGoogle: () -> Unit = {}, onSyncNow: () -> Unit = {}, onSignOut: () -> Unit = {},
    onDeleteAccount: () -> Unit = {}, modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val themeModes = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)
    val selectedThemeIdx = themeModes.indexOfFirst { it.id == settings.themeMode }.coerceAtLeast(0)
    val previewRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)
    val toggleActive = if (palette.isDark) palette.gameGoodLip else palette.matcha
    val badgeIconTint = if (palette.isDark) palette.brandOnFill else palette.studyPlate
    var showResetDialog by remember { mutableStateOf(false) }
    val closeInt = remember { MutableInteractionSource() }
    val closePressed by closeInt.collectIsPressedAsState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.canvas)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = KanaSpacing.lg)
            .padding(bottom = KanaSpacing.section),
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.xl),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
            IosSheetGrabber()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                    Text("Settings", color = palette.inkPrimary, style = KanaType.title2, modifier = Modifier.semantics { heading() })
                    Text(
                        text = if (cloudSync.isSignedIn) "Synced with Google · Offline ready" else "Stored locally on this phone",
                        color = palette.inkSecondary,
                        style = KanaType.subhead,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(KanaSpacing.minTouchTarget)
                        .iosPressScale(pressed = closePressed)
                        .clip(CircleShape)
                        .background(palette.studyPlate)
                        .clickable(interactionSource = closeInt, indication = null, role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KanaIcons.Close,
                        contentDescription = "Close settings",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(KanaSpacing.closeGlyphSize),
                    )
                }
            }
        }

        SettingsAccountSection(
            cloudSync = cloudSync,
            onSignInWithGoogle = onSignInWithGoogle,
            onSyncNow = onSyncNow,
            onSignOut = onSignOut,
            onDeleteAccount = onDeleteAccount,
        )

        StudyCompanionPickerSection(
            activeCompanion = settings.activeCompanion,
            avatarId = settings.avatarId,
            onPickCompanion = { id, _, _ ->
                onTickHaptic()
                onSelectCompanionId(id)
            },
        )

        InsetGroupedSection(
            header = "Appearance",
            cornerRadius = KanaRadii.card,
            footer = "Dark mode uses true OLED black with elevated charcoal surfaces.",
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.md),
            ) {
                IosSegmentedControl(
                    options = listOf("Light", "Dark", "System"),
                    selectedIndex = selectedThemeIdx,
                    onSelect = { idx -> onSelectThemeMode(themeModes[idx]) },
                    cornerRadius = KanaRadii.pill,
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(start = KanaSpacing.lg),
                thickness = KanaSpacing.hairline,
                color = palette.divider,
            )
            InsetGroupedRow(
                title = "Klee One handwriting font",
                subtitle = "Cursive classroom kana shapes",
                leading = { InsetGroupedIconBadge(KanaIcons.Library, palette.indigo, iconTint = badgeIconTint) },
                trailing = { LiquidToggle(settings.handwritingFont, onToggleHandwritingFont, activeColor = toggleActive) },
                showDivider = false,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = KanaSpacing.md, end = KanaSpacing.md, bottom = KanaSpacing.md)
                    .clip(RoundedCornerShape(previewRadius))
                    .background(palette.canvasAlt)
                    .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
            ) {
                Text(
                    text = "き  さ  り  ふ",
                    color = palette.inkPrimary,
                    style = KanaStudyGlyphType.preview.copy(fontFamily = studyGlyphFontFamily(settings.handwritingFont)),
                )
                Text(
                    text = if (settings.handwritingFont) "Klee One active" else "Zen Kaku Gothic active",
                    color = palette.inkSecondary,
                    style = KanaType.footnote,
                )
            }
        }

        InsetGroupedSection(
            header = "Audio & haptics", cornerRadius = KanaRadii.card,
        ) {
            InsetGroupedRow(
                title = "Auto-play Japanese audio", subtitle = "Plays native studio audio on new cards",
                leading = { InsetGroupedIconBadge(KanaIcons.Speaker, palette.brandInk, iconTint = badgeIconTint) },
                trailing = { LiquidToggle(settings.audioAutoPlay, onToggleAudioAutoPlay, activeColor = toggleActive) },
                showDivider = true,
            )
            InsetGroupedRow(
                title = "0.75x slow audio default", subtitle = "Start exercises and flashcards slower",
                leading = { InsetGroupedIconBadge(KanaIcons.Slow075, palette.amber, iconTint = badgeIconTint) },
                trailing = { LiquidToggle(settings.slowAudioDefault, onToggleSlowAudioDefault, activeColor = toggleActive) },
                showDivider = true,
            )
            InsetGroupedRow(
                title = "Sound FX", subtitle = "Tactile foley cues for answers and stamps",
                leading = { InsetGroupedIconBadge(KanaIcons.Spark, palette.ankiNewBlue, iconTint = badgeIconTint) },
                trailing = { LiquidToggle(settings.soundFxEnabled, onToggleSoundFx, activeColor = toggleActive) },
                showDivider = true,
            )
            InsetGroupedRow(
                title = "Haptics", subtitle = "Crisp mechanical taps on keycaps and scrubbers",
                leading = { InsetGroupedIconBadge(KanaIcons.Check, palette.ankiReviewGreen, iconTint = badgeIconTint) },
                trailing = { LiquidToggle(settings.hapticsEnabled, onToggleHaptics, activeColor = toggleActive) },
                showDivider = false,
            )
        }

        InsetGroupedSection(
            header = "Accessibility",
            cornerRadius = KanaRadii.card,
            footer = "Replaces 3D flips, springs, and particle bursts with calm cross-fades and opaque glass chrome.",
        ) {
            InsetGroupedRow(
                title = "Reduce motion",
                subtitle = "Disables springs, confetti, and 3D rotation",
                leading = { InsetGroupedIconBadge(KanaIcons.Settings, palette.plum, iconTint = badgeIconTint) },
                trailing = { LiquidToggle(settings.reduceMotion, onToggleReduceMotion, activeColor = toggleActive) },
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
            cornerRadius = KanaRadii.card,
            footer = "Clears FSRS review history, mastery levels, and mix-up counts on this phone. This cannot be undone.",
        ) {
            Box(modifier = Modifier.fillMaxWidth().padding(KanaSpacing.md)) {
                TactileBevelTextButton(
                    text = "Reset progress",
                    onClick = { showResetDialog = true },
                    tone = KanaButtonTone.AGAIN_CORAL,
                    cornerRadius = previewRadius,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Text(
            text = if (cloudSync.isSignedIn) "kana v4.1.0 · Cloud synced & offline ready" else "kana v4.1.0 · Offline on this phone",
            color = palette.inkMuted,
            style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = KanaSpacing.xs, bottom = KanaSpacing.sm),
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = palette.studyPlateElevated,
            titleContentColor = palette.inkPrimary,
            textContentColor = palette.inkSecondary,
            title = { Text("Reset all local progress?", style = KanaType.headline) },
            text = { Text("Clears mastery levels, FSRS history, streak, and personal mnemonics on this device.", style = KanaType.subhead) },
            confirmButton = {
                TextButton(onClick = { showResetDialog = false; onResetProgress() }) {
                    Text("Reset progress", color = palette.ankiLearnRed, style = KanaType.headline)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = palette.ankiNewBlue, style = KanaType.headline)
                }
            },
        )
    }
}
