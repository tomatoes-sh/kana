package app.kana.learn.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.CompanionId
import app.kana.learn.model.ThemeMode
import app.kana.learn.model.UserSettings
import app.kana.learn.ui.components.LiquidToggle
import app.kana.learn.ui.components.SlideToConfirm
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily

@Composable
fun SettingsSheet(
    settings: UserSettings,
    importInProgress: Boolean,
    importStatusMessage: String?,
    importErrorKind: String?,
    onDismiss: () -> Unit,
    onSelectCompanion: (CompanionId) -> Unit,
    onSelectAvatar: (String) -> Unit,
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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

@Composable
internal fun SettingsSheetContent(
    settings: UserSettings,
    importInProgress: Boolean,
    importStatusMessage: String?,
    importErrorKind: String?,
    onDismiss: () -> Unit,
    onSelectCompanion: (CompanionId) -> Unit,
    onSelectAvatar: (String) -> Unit,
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.canvas)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Settings", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black, fontSize = 22.sp)
                    Text("Stored locally on this device", color = palette.inkMuted, fontFamily = ZenKakuFamily, fontSize = 12.5.sp)
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.studyPlate)
                        .border(1.dp, palette.studyPlateBorder, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KanaIcons.Close, "Close settings", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                }
            }

            CompanionAndAvatarSection(
                activeCompanionId = settings.activeCompanion,
                activeAvatarId = settings.avatarId,
                onSelectCompanion = onSelectCompanion,
                onSelectAvatar = onSelectAvatar,
            )

            StudyPlate(elevated = false, cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Appearance", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.canvasAlt)
                            .border(1.dp, palette.studyPlateBorder, RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark", ThemeMode.SYSTEM to "System").forEach { (mode, label) ->
                            val selected = settings.themeMode == mode.id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) palette.studyPlateElevated else Color.Transparent)
                                    .border(
                                        width = if (selected) 1.25.dp else 0.dp,
                                        color = if (selected) palette.vermilion.copy(alpha = if (palette.isDark) 0.55f else 0.35f) else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable { onSelectThemeMode(mode) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) palette.vermilion else palette.inkSecondary,
                                    fontFamily = ZenMaruFamily,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                }
            }

            StudyPlate(elevated = false, cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Study feel & typography", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    SettingsToggleRow("Auto-play Japanese audio", "Plays native studio audio on new cards", settings.audioAutoPlay, onToggleAudioAutoPlay)
                    SettingsToggleRow("0.75x slow audio default", "Start exercises and flashcards at 0.75x speed", settings.slowAudioDefault, onToggleSlowAudioDefault)
                    SettingsToggleRow("Sound FX", "Tactile foley cues for answers and stamps", settings.soundFxEnabled, onToggleSoundFx)
                    SettingsToggleRow("Haptics", "Crisp mechanical taps on keycaps and scrubbers", settings.hapticsEnabled, onToggleHaptics)
                    SettingsToggleRow("Klee One handwriting font", "Cursive classroom kana shapes", settings.handwritingFont, onToggleHandwritingFont)

                    StudyPlate(
                        elevated = true,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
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
                                color = palette.inkMuted,
                                fontFamily = ZenMaruFamily,
                                fontSize = 11.5.sp,
                            )
                        }
                    }

                    SettingsToggleRow("Reduce motion", "Disables confetti, shader drift, and video loops", settings.reduceMotion, onToggleReduceMotion)
                }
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
            )

            StudyPlate(elevated = false, cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SpringKeycap(
                        onClick = { onDismiss(); onRunDiagnostic() },
                        containerColor = palette.canvasAlt,
                        contentColor = palette.inkPrimary,
                        borderColor = palette.studyPlateBorder,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        Text("Run 2-min kana check", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Reset progress", color = palette.vermilion, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    Text("Clears FSRS review history, mastery levels, and mix-up counts on this device.", color = palette.inkSecondary, fontFamily = ZenKakuFamily, fontSize = 12.5.sp)
                    SlideToConfirm("Slide to reset progress", onResetProgress, confirmedLabel = "Progress cleared")
                }
            }
        }
}

@Composable
private fun SettingsToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = KanaThemeTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(subtitle, color = palette.inkMuted, fontFamily = ZenKakuFamily, fontSize = 12.sp, lineHeight = 16.sp)
        }
        LiquidToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}
