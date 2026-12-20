package app.kana.learn

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import app.kana.learn.engine.SmartStudyPlanner
import app.kana.learn.engine.TestFixtures
import app.kana.learn.model.AppUiState
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.DiagnosticSummary
import app.kana.learn.model.GlobalSearchResult
import app.kana.learn.model.HomeUnitPreviewItem
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.NavTab
import app.kana.learn.model.ReviewUiState
import app.kana.learn.model.UserSettings
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.glass.GlassSearchMorphBar
import app.kana.learn.ui.home.HomeScreen
import app.kana.learn.ui.home.HomeSkeletonView
import app.kana.learn.ui.home.HomeTodayUnitUi
import app.kana.learn.ui.library.GlobalSearchOverlay
import app.kana.learn.ui.library.LibraryScreen
import app.kana.learn.ui.library.LibraryTab
import app.kana.learn.ui.onboarding.DiagnosticSummaryView
import app.kana.learn.ui.onboarding.OnboardingScreen
import app.kana.learn.ui.settings.BackupAndApkgSection
import app.kana.learn.ui.settings.SettingsSheetContent
import app.kana.learn.ui.theme.KanaSpacing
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

private enum class Task4Scene {
    HOME_ACTIVE,
    HOME_SKELETON,
    ONBOARDING,
    DIAGNOSTIC_SUMMARY,
    LIBRARY_KANA_MAP,
    LIBRARY_MIXUPS_EMPTY,
    LIBRARY_MIXUPS_POPULATED,
    SEARCH_ZERO_RESULTS,
    SETTINGS_CAST_PICKER,
    SETTINGS_APKG_DANGER_BANNER,
}

private data class Task4CaptureSpec(
    val scene: Task4Scene,
    val dark: Boolean,
    val fontScale: Float,
    val fileName: String,
    val reduceMotion: Boolean = false,
)

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-normal-notlong-notround-any-xhdpi-keyshidden-nonav")
class Task4BrowseShellVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val repo = TestFixtures.repo

    private fun proofDir(): File {
        val dir = File("""C:\Users\gpart\.gemini\antigravity\brain\7c5c095f-3052-4442-b611-37334b0df60b\critic_proofs\task4""")
        dir.mkdirs()
        return dir
    }

    @Test
    fun captureTask4BrowseShellProofsLightDarkAndAx3() {
        val dir = proofDir()
        val opts = RoborazziOptions(taskType = RoborazziTaskType.Record)
        val specState = mutableStateOf(
            Task4CaptureSpec(Task4Scene.HOME_ACTIVE, dark = false, fontScale = 1.0f, fileName = "home_light.png"),
        )

        val settings = UserSettings(
            onboardingDone = true,
            activeTrack = "N5",
            activeCompanion = "hachi",
            streakDays = 7,
            sessionsToday = 1,
            dailyGoalSessions = 2,
            katakanaUnlocked = false,
        )
        val sampleConfusions = listOf(
            ConfusionEntry(shownId = "h_nu", pickedId = "h_me", count = 4, lastAt = 1_700_000_000_000L),
            ConfusionEntry(shownId = "h_wa", pickedId = "h_re", count = 3, lastAt = 1_700_000_000_000L),
        )
        val uiState = AppUiState(
            isLoading = false,
            activeTab = NavTab.HOME,
            settings = settings,
            companion = repo.resolveCompanion("hachi"),
            dueKanaCount = 4,
            dueDeckCount = 5,
            reviewState = ReviewUiState(
                newCount = 4,
                learningCount = 2,
                reviewCount = 3,
                dueRemaining = 9,
            ),
            completedUnitIds = setOf("n5_u1", "n5_u2", "n5_u3"),
            leechCharIds = emptyList(),
            confusions = sampleConfusions,
            unlockedBadgeIds = setOf("first_hanko", "ember_3", "lantern_7"),
            unlockedStickers = setOf("sticker_ch01", "sticker_ch02"),
        )
        val todayUnit = HomeTodayUnitUi(
            unitId = "n5_u4",
            unitNumber = 4,
            title = "Conbini counter & numbers",
            subtitle = "Count items, pay at the register, and ask for a bag.",
            estimatedMinutes = 4,
            completedUnitsInTrack = 3,
            totalUnitsInTrack = 16,
            previewItems = listOf(
                HomeUnitPreviewItem("水", "みず", "water", "みず"),
                HomeUnitPreviewItem("円", "えん", "yen", "えん"),
                HomeUnitPreviewItem("袋", "ふくろ", "bag", "ふくろ"),
            ),
        )
        val focusPlan = SmartStudyPlanner.buildDailyFocusPlan(
            dueKanaCount = uiState.dueKanaCount,
            dueDeckCount = uiState.dueDeckCount,
            leechCharIds = uiState.leechCharIds,
            confusions = sampleConfusions,
            nextUnitNumber = todayUnit.unitNumber,
            nextUnitTitle = todayUnit.title,
            estimatedMinutes = todayUnit.estimatedMinutes,
            repo = repo,
            preferredSpeakerId = "hachi",
        )
        val kanjiCounts = repo.jlptBundle.kanji.groupBy { it.level }.mapValues { it.value.size }
        val masteryMap = mapOf(
            "h_nu" to MasteryRecord(charId = "h_nu", level = 2),
            "h_me" to MasteryRecord(charId = "h_me", level = 4),
            "h_wa" to MasteryRecord(charId = "h_wa", level = 3),
            "h_re" to MasteryRecord(charId = "h_re", level = 5),
            "h_ne" to MasteryRecord(charId = "h_ne", level = 1),
        )
        val diagnosticSummary = DiagnosticSummary(
            totalPrompts = 30,
            correctCount = 25,
            medianMs = 1840L,
            rankedConfusions = listOf(
                Triple("ぬ", "め", 3),
                Triple("わ", "れ", 2),
            ),
            levelCounts = mapOf(0 to 4, 1 to 6, 2 to 8, 3 to 12, 4 to 11, 5 to 5),
        )

        composeRule.setContent {
            val spec = specState.value
            val baseDensity = LocalDensity.current
            KanaTheme(darkTheme = spec.dark, reduceMotion = spec.reduceMotion) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density = baseDensity.density, fontScale = spec.fontScale),
                ) {
                    Task4SceneHost(
                        scene = spec.scene,
                        uiState = uiState,
                        todayUnit = todayUnit,
                        focusPlan = focusPlan,
                        kanjiCounts = kanjiCounts,
                        masteryMap = masteryMap,
                        diagnosticSummary = diagnosticSummary,
                    )
                }
            }
        }

        val cases = listOf(
            Task4CaptureSpec(Task4Scene.HOME_ACTIVE, dark = false, fontScale = 1.0f, fileName = "home_light.png"),
            Task4CaptureSpec(Task4Scene.HOME_ACTIVE, dark = true, fontScale = 1.0f, fileName = "home_oled_dark.png"),
            Task4CaptureSpec(Task4Scene.HOME_ACTIVE, dark = false, fontScale = 1.35f, fileName = "home_ax3_135.png"),
            Task4CaptureSpec(Task4Scene.HOME_SKELETON, dark = false, fontScale = 1.0f, fileName = "home_skeleton_light.png", reduceMotion = true),
            Task4CaptureSpec(Task4Scene.HOME_SKELETON, dark = true, fontScale = 1.0f, fileName = "home_skeleton_oled_dark.png", reduceMotion = true),
            Task4CaptureSpec(Task4Scene.ONBOARDING, dark = false, fontScale = 1.0f, fileName = "onboarding_light.png"),
            Task4CaptureSpec(Task4Scene.ONBOARDING, dark = true, fontScale = 1.0f, fileName = "onboarding_oled_dark.png"),
            Task4CaptureSpec(Task4Scene.DIAGNOSTIC_SUMMARY, dark = false, fontScale = 1.0f, fileName = "diagnostic_summary_light.png"),
            Task4CaptureSpec(Task4Scene.LIBRARY_KANA_MAP, dark = false, fontScale = 1.0f, fileName = "library_kana_map_light.png"),
            Task4CaptureSpec(Task4Scene.LIBRARY_MIXUPS_EMPTY, dark = true, fontScale = 1.0f, fileName = "library_mixups_empty_oled_dark.png"),
            Task4CaptureSpec(Task4Scene.LIBRARY_MIXUPS_POPULATED, dark = false, fontScale = 1.0f, fileName = "library_mixups_populated_light.png"),
            Task4CaptureSpec(Task4Scene.SEARCH_ZERO_RESULTS, dark = false, fontScale = 1.0f, fileName = "search_zero_results_light.png"),
            Task4CaptureSpec(Task4Scene.SEARCH_ZERO_RESULTS, dark = true, fontScale = 1.0f, fileName = "search_zero_results_oled_dark.png"),
            Task4CaptureSpec(Task4Scene.SETTINGS_CAST_PICKER, dark = false, fontScale = 1.0f, fileName = "settings_cast_picker_light.png"),
            Task4CaptureSpec(Task4Scene.SETTINGS_CAST_PICKER, dark = true, fontScale = 1.0f, fileName = "settings_cast_picker_oled_dark.png"),
            Task4CaptureSpec(Task4Scene.SETTINGS_APKG_DANGER_BANNER, dark = false, fontScale = 1.0f, fileName = "settings_apkg_danger_light.png"),
            Task4CaptureSpec(Task4Scene.SETTINGS_APKG_DANGER_BANNER, dark = true, fontScale = 1.0f, fileName = "settings_apkg_danger_oled_dark.png"),
        )

        for (spec in cases) {
            specState.value = spec
            composeRule.waitForIdle()
            val outFile = File(dir, spec.fileName)
            composeRule.onRoot().captureRoboImage(file = outFile, roborazziOptions = opts)
            assertTrue("Missing Task 4 proof PNG: ${outFile.absolutePath}", outFile.exists() && outFile.length() > 6_000L)
        }
    }

    @Composable
    private fun Task4SceneHost(
        scene: Task4Scene,
        uiState: AppUiState,
        todayUnit: HomeTodayUnitUi,
        focusPlan: app.kana.learn.engine.DailyFocusPlan,
        kanjiCounts: Map<String, Int>,
        masteryMap: Map<String, MasteryRecord>,
        diagnosticSummary: DiagnosticSummary,
    ) {
        when (scene) {
            Task4Scene.HOME_ACTIVE -> WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                Box(Modifier.fillMaxSize()) {
                    HomeScreen(
                        state = uiState,
                        todayUnit = todayUnit,
                        focusPlan = focusPlan,
                        hourOfDay = 9,
                        onOpenTrackSwitcher = {},
                        onOpenCapsules = {},
                        onOpenSettings = {},
                        onStartTodayUnit = {},
                        onPlayAudio = {},
                        onOpenReview = {},
                        onOpenKanjiLibrary = {},
                        onOpenGrammarLibrary = {},
                        onStartSpeedRound = {},
                        onStartLeechDrill = {},
                    )
                    GlassSearchMorphBar(
                        activeTab = NavTab.HOME,
                        onSelectTab = {},
                        isSearchExpanded = false,
                        query = "",
                        onQueryChange = {},
                        onToggleSearch = {},
                        reviewBadgeCount = 9,
                        onClearQuery = {},
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }

            Task4Scene.HOME_SKELETON -> HomeSkeletonView(modifier = Modifier.fillMaxSize())

            Task4Scene.ONBOARDING -> OnboardingScreen(
                jlptTracks = repo.jlptBundle.tracks,
                kanjiCountByLevel = kanjiCounts,
                onStartDiagnostic = {},
                onSelectTrackDirect = {},
                onPlayAudio = {},
            )

            Task4Scene.DIAGNOSTIC_SUMMARY -> DiagnosticSummaryView(
                summary = diagnosticSummary,
                onContinueToPath = {},
            )

            Task4Scene.LIBRARY_KANA_MAP -> WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                Box(Modifier.fillMaxSize()) {
                    LibraryScreen(
                        allKanji = repo.jlptBundle.kanji,
                        allGrammar = repo.jlptBundle.grammar,
                        clusters = repo.kanaCatalog.clusters,
                        kanaById = repo.kanaById,
                        hiraganaChars = repo.kanaCatalog.hiragana,
                        katakanaChars = repo.kanaCatalog.katakana,
                        masteryByCharId = masteryMap,
                        confusions = uiState.confusions,
                        katakanaUnlocked = false,
                        initialTab = LibraryTab.KANA_MAP,
                        onSelectKanji = {},
                        onSelectGrammar = {},
                        onSelectKana = {},
                        onDrillPair = { _, _ -> },
                        onStartSpeedCheck = {},
                    )
                    GlassSearchMorphBar(
                        activeTab = NavTab.LIBRARY,
                        onSelectTab = {},
                        isSearchExpanded = false,
                        query = "",
                        onQueryChange = {},
                        onToggleSearch = {},
                        reviewBadgeCount = 9,
                        onClearQuery = {},
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }

            Task4Scene.LIBRARY_MIXUPS_EMPTY -> WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                Box(Modifier.fillMaxSize()) {
                    LibraryScreen(
                        allKanji = repo.jlptBundle.kanji,
                        allGrammar = repo.jlptBundle.grammar,
                        clusters = repo.kanaCatalog.clusters,
                        kanaById = repo.kanaById,
                        hiraganaChars = repo.kanaCatalog.hiragana,
                        katakanaChars = repo.kanaCatalog.katakana,
                        masteryByCharId = masteryMap,
                        confusions = emptyList(),
                        katakanaUnlocked = false,
                        initialTab = LibraryTab.MIXUPS,
                        onSelectKanji = {},
                        onSelectGrammar = {},
                        onSelectKana = {},
                        onDrillPair = { _, _ -> },
                        onStartSpeedCheck = {},
                    )
                    GlassSearchMorphBar(
                        activeTab = NavTab.LIBRARY,
                        onSelectTab = {},
                        isSearchExpanded = false,
                        query = "",
                        onQueryChange = {},
                        onToggleSearch = {},
                        reviewBadgeCount = 9,
                        onClearQuery = {},
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }

            Task4Scene.LIBRARY_MIXUPS_POPULATED -> WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                Box(Modifier.fillMaxSize()) {
                    LibraryScreen(
                        allKanji = repo.jlptBundle.kanji,
                        allGrammar = repo.jlptBundle.grammar,
                        clusters = repo.kanaCatalog.clusters,
                        kanaById = repo.kanaById,
                        hiraganaChars = repo.kanaCatalog.hiragana,
                        katakanaChars = repo.kanaCatalog.katakana,
                        masteryByCharId = masteryMap,
                        confusions = uiState.confusions,
                        katakanaUnlocked = false,
                        initialTab = LibraryTab.MIXUPS,
                        onSelectKanji = {},
                        onSelectGrammar = {},
                        onSelectKana = {},
                        onDrillPair = { _, _ -> },
                        onStartSpeedCheck = {},
                    )
                    GlassSearchMorphBar(
                        activeTab = NavTab.LIBRARY,
                        onSelectTab = {},
                        isSearchExpanded = false,
                        query = "",
                        onQueryChange = {},
                        onToggleSearch = {},
                        reviewBadgeCount = 9,
                        onClearQuery = {},
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }

            Task4Scene.SEARCH_ZERO_RESULTS -> Box(Modifier.fillMaxSize()) {
                GlobalSearchOverlay(
                    query = "zxyq",
                    result = GlobalSearchResult(query = "zxyq"),
                    onSelectSuggestion = {},
                    onClearQuery = {},
                    onSelectKanji = {},
                    onSelectGrammar = {},
                    onSelectKana = {},
                    onPlayVocabAudio = {},
                )
                GlassSearchMorphBar(
                    activeTab = NavTab.HOME,
                    onSelectTab = {},
                    isSearchExpanded = true,
                    query = "zxyq",
                    onQueryChange = {},
                    onToggleSearch = {},
                    reviewBadgeCount = 9,
                    onClearQuery = {},
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            Task4Scene.SETTINGS_CAST_PICKER -> SettingsSheetContent(
                settings = uiState.settings,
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
            )

            Task4Scene.SETTINGS_APKG_DANGER_BANNER -> WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                Column(modifier = Modifier.fillMaxSize().padding(KanaSpacing.lg)) {
                    BackupAndApkgSection(
                        importInProgress = false,
                        importStatusMessage = null,
                        importErrorKind = "corrupt_apkg",
                        onExportJsonBackup = {},
                        onImportJsonBackup = {},
                        onImportApkgDeck = {},
                        onRunDiagnostic = {},
                    )
                }
            }
        }
    }
}
