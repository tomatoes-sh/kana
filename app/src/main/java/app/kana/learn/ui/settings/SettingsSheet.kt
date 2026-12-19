package app.kana.learn.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import app.kana.learn.ui.components.InsetGroupedIconBadge
import app.kana.learn.ui.components.InsetGroupedRow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.IosSegmentedControl
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.LiquidToggle
import app.kana.learn.ui.components.SlideToConfirm
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.icons.KanaIcons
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
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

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
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val themeModes = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)
    val selectedThemeIdx = themeModes.indexOfFirst { it.id == settings.themeMode }.coerceAtLeast(0)
    val previewRadius = concentricRadius(18.dp, 6.dp)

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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Settings",
                        color = palette.inkPrimary,
                        style = KanaType.title2,
                    )
                    Text(
                        text = "Stored locally on this device",
                        color = palette.inkSecondary,
                        style = KanaType.subhead,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.studyPlate)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KanaIcons.Close,
                        contentDescription = "Close settings",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Appearance & Typography (.insetGrouped)
        InsetGroupedSection(
            header = "Appearance",
            footer = "Dark mode uses true OLED black with elevated charcoal surfaces.",
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IosSegmentedControl(
                    options = listOf("Light", "Dark", "System"),
                    selectedIndex = selectedThemeIdx,
                    onSelect = { idx -> onSelectThemeMode(themeModes[idx]) },
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(start = 16.dp),
                thickness = 0.5.dp,
                color = palette.divider,
            )

            InsetGroupedRow(
                title = "Klee One handwriting font",
                subtitle = "Cursive classroom kana shapes",
                leading = {
                    InsetGroupedIconBadge(
                        icon = KanaIcons.Library,
                        containerColor = palette.indigo,
                    )
                },
                trailing = {
                    LiquidToggle(
                        checked = settings.handwritingFont,
                        onCheckedChange = onToggleHandwritingFont,
                    )
                },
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
        InsetGroupedSection(
            header = "Audio & Haptics",
        ) {
            InsetGroupedRow(
                title = "Auto-play Japanese audio",
                subtitle = "Plays native studio audio on new cards",
                leading = {
                    InsetGroupedIconBadge(
                        icon = KanaIcons.Speaker,
                        containerColor = palette.vermilion,
                    )
                },
                trailing = {
                    LiquidToggle(
                        checked = settings.audioAutoPlay,
                        onCheckedChange = onToggleAudioAutoPlay,
                    )
                },
                showDivider = true,
            )
            InsetGroupedRow(
                title = "0.75x slow audio default",
                subtitle = "Start exercises and flashcards slower",
                leading = {
                    InsetGroupedIconBadge(
                        icon = KanaIcons.Slow075,
                        containerColor = palette.amber,
                    )
                },
                trailing = {
                    LiquidToggle(
                        checked = settings.slowAudioDefault,
                        onCheckedChange = onToggleSlowAudioDefault,
                    )
                },
                showDivider = true,
            )
            InsetGroupedRow(
                title = "Sound FX",
                subtitle = "Tactile foley cues for answers and stamps",
                leading = {
                    InsetGroupedIconBadge(
                        icon = KanaIcons.Spark,
                        containerColor = palette.ankiNewBlue,
                    )
                },
                trailing = {
                    LiquidToggle(
                        checked = settings.soundFxEnabled,
                        onCheckedChange = onToggleSoundFx,
                    )
                },
                showDivider = true,
            )
            InsetGroupedRow(
                title = "Haptics",
                subtitle = "Crisp mechanical taps on keycaps and scrubbers",
                leading = {
                    InsetGroupedIconBadge(
                        icon = KanaIcons.Check,
                        containerColor = palette.ankiReviewGreen,
                    )
                },
                trailing = {
                    LiquidToggle(
                        checked = settings.hapticsEnabled,
                        onCheckedChange = onToggleHaptics,
                    )
                },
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
                leading = {
                    InsetGroupedIconBadge(
                        icon = KanaIcons.Settings,
                        containerColor = palette.plum,
                    )
                },
                trailing = {
                    LiquidToggle(
                        checked = settings.reduceMotion,
                        onCheckedChange = onToggleReduceMotion,
                    )
                },
                showDivider = false,
            )
        }

        // Daily Pace (countable stepper + WakeBars scrubber rows)
        DailyPaceWakeBarsSection(
            dailyGoalSessions = settings.dailyGoalSessions,
            newKanaPerDay = settings.newKanaPerDay,
            newDeckCardsPerDay = settings.newDeckCardsPerDay,
            onChangeDailyGoal = onChangeDailyGoal,
            onChangeNewKanaPerDay = onChangeNewKanaPerDay,
            onChangeNewDeckCardsPerDay = onChangeNewDeckCardsPerDay,
            onTickHaptic = onTickHaptic,
        )

        // Decks, Backup & Diagnostic (.insetGrouped)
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

        // Isolated bottom destructive section (HIG Rule 14)
        InsetGroupedSection(
            header = "Reset",
            footer = "Clears FSRS review history, mastery levels, and mix-up counts on this device. This cannot be undone.",
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Reset progress",
                    color = palette.ankiLearnRed,
                    style = KanaType.headline,
                )
                SlideToConfirm(
                    label = "Slide to reset progress",
                    onConfirm = onResetProgress,
                    confirmedLabel = "Progress cleared",
                    accentColor = palette.ankiLearnRed,
                )
            }
        }

        // Muted app provenance footer (Linear / N26 standard)
        Text(
            text = "kana v2.0 · Local SQLite v2 + FSRS-5",
            color = palette.inkMuted,
            style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
        )
    }
}
