package app.kana.learn

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import app.kana.learn.model.UserSettings
import app.kana.learn.sync.CloudSyncUiState
import app.kana.learn.sync.KanaAuthUser
import app.kana.learn.sync.SyncStatus
import app.kana.learn.ui.onboarding.AuthGateScreen
import app.kana.learn.ui.settings.SettingsSheetContent
import app.kana.learn.ui.theme.KanaTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private enum class FirebaseUiScene {
    AUTH_GATE_DEFAULT,
    AUTH_GATE_ERROR,
    SETTINGS_SIGNED_OUT,
    SETTINGS_SIGNED_IN,
}

private data class FirebaseCaptureSpec(
    val scene: FirebaseUiScene,
    val dark: Boolean,
    val fontScale: Float,
    val fileName: String,
)

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-normal-notlong-notround-any-xhdpi-keyshidden-nonav")
class FirebaseAuthUiVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun outputDir(): File {
        val raw = System.getProperty("roboShotDir")
            ?: "build/outputs/roborazzi/task6_firebase"
        return File(raw).apply { mkdirs() }
    }

    @Test
    fun renderAllFirebaseAuthAndSettingsSyncProofs() {
        val outDir = outputDir()
        val nowMs = System.currentTimeMillis()
        val signedInState = CloudSyncUiState(
            user = KanaAuthUser(
                uid = "uid_haruka_01",
                displayName = "Haruka Sato",
                email = "haruka.sato@gmail.com",
            ),
            status = SyncStatus.SYNCED,
            lastSyncedAtMs = nowMs - 120_000L,
            syncedCardCount = 342,
        )
        val authErrorState = CloudSyncUiState(
            status = SyncStatus.OFFLINE_LOCAL,
            errorMessage = "Could not connect to Google. Check internet or continue offline.",
        )

        val specs = listOf(
            FirebaseCaptureSpec(FirebaseUiScene.AUTH_GATE_DEFAULT, false, 1.0f, "auth_gate_light.png"),
            FirebaseCaptureSpec(FirebaseUiScene.AUTH_GATE_DEFAULT, true, 1.0f, "auth_gate_oled_dark.png"),
            FirebaseCaptureSpec(FirebaseUiScene.AUTH_GATE_ERROR, false, 1.35f, "auth_gate_ax3_135.png"),
            FirebaseCaptureSpec(FirebaseUiScene.SETTINGS_SIGNED_OUT, false, 1.0f, "settings_sync_signed_out_light.png"),
            FirebaseCaptureSpec(FirebaseUiScene.SETTINGS_SIGNED_IN, true, 1.0f, "settings_sync_signed_in_oled_dark.png"),
            FirebaseCaptureSpec(FirebaseUiScene.SETTINGS_SIGNED_IN, false, 1.35f, "settings_sync_signed_in_ax3_135.png"),
        )

        val activeSpec = mutableStateOf(specs.first())
        composeRule.setContent {
            val spec = activeSpec.value
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, spec.fontScale)) {
                KanaTheme(darkTheme = spec.dark, reduceMotion = true) {
                    RenderFirebaseScene(
                        scene = spec.scene,
                        signedInState = signedInState,
                        authErrorState = authErrorState,
                    )
                }
            }
        }

        val options = RoborazziOptions(taskType = RoborazziTaskType.Record)
        for (spec in specs) {
            activeSpec.value = spec
            composeRule.waitForIdle()
            val outFile = File(outDir, spec.fileName)
            composeRule.onRoot().captureRoboImage(outFile.absolutePath, roborazziOptions = options)
            assertTrue("Expected PNG ${outFile.absolutePath}", outFile.exists() && outFile.length() > 1000L)
        }
    }

    @Composable
    private fun RenderFirebaseScene(
        scene: FirebaseUiScene,
        signedInState: CloudSyncUiState,
        authErrorState: CloudSyncUiState,
    ) {
        val baseSettings = UserSettings(
            activeTrack = "N5",
            activeCompanion = "hachi",
            streakDays = 7,
            totalXp = 640,
            onboardingDone = true,
            authPromptSeen = true,
        )
        when (scene) {
            FirebaseUiScene.AUTH_GATE_DEFAULT -> AuthGateScreen(
                cloudSync = CloudSyncUiState(),
                onContinueWithGoogle = {},
                onContinueOffline = {},
            )
            FirebaseUiScene.AUTH_GATE_ERROR -> AuthGateScreen(
                cloudSync = authErrorState,
                onContinueWithGoogle = {},
                onContinueOffline = {},
            )
            FirebaseUiScene.SETTINGS_SIGNED_OUT -> SettingsSheetContent(
                settings = baseSettings,
                importInProgress = false,
                importStatusMessage = null,
                importErrorKind = null,
                onDismiss = {},
                onSelectThemeMode = {},
                onToggleAudioAutoPlay = {},
                onToggleSlowAudioDefault = {},
                onToggleSoundFx = {},
                onToggleHaptics = {},
                onToggleHandwritingFont = {},
                onToggleReduceMotion = {},
                onChangeDailyGoal = {},
                onChangeNewKanaPerDay = {},
                onChangeNewDeckCardsPerDay = {},
                onTickHaptic = {},
                onExportJsonBackup = {},
                onImportJsonBackup = {},
                onImportApkgDeck = {},
                onRunDiagnostic = {},
                onResetProgress = {},
                cloudSync = CloudSyncUiState(),
            )
            FirebaseUiScene.SETTINGS_SIGNED_IN -> SettingsSheetContent(
                settings = baseSettings,
                importInProgress = false,
                importStatusMessage = null,
                importErrorKind = null,
                onDismiss = {},
                onSelectThemeMode = {},
                onToggleAudioAutoPlay = {},
                onToggleSlowAudioDefault = {},
                onToggleSoundFx = {},
                onToggleHaptics = {},
                onToggleHandwritingFont = {},
                onToggleReduceMotion = {},
                onChangeDailyGoal = {},
                onChangeNewKanaPerDay = {},
                onChangeNewDeckCardsPerDay = {},
                onTickHaptic = {},
                onExportJsonBackup = {},
                onImportJsonBackup = {},
                onImportApkgDeck = {},
                onRunDiagnostic = {},
                onResetProgress = {},
                cloudSync = signedInState,
            )
        }
    }
}
