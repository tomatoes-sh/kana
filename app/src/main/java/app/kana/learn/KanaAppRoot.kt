package app.kana.learn

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kana.learn.audio.FoleySound
import app.kana.learn.audio.HapticCue
import app.kana.learn.model.NavTab
import app.kana.learn.model.StudyTrack
import app.kana.learn.model.ThemeMode
import app.kana.learn.ui.capsules.CapsuleShelfSheet
import app.kana.learn.ui.components.KanaSplashReveal
import app.kana.learn.ui.components.MochiInkLoader
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.glass.LiquidGlassNavPill
import app.kana.learn.ui.home.HomeScreen
import app.kana.learn.ui.home.TrackSwitcherSheet
import app.kana.learn.ui.lesson.GrammarGuideSheet
import app.kana.learn.ui.lesson.LessonScreen
import app.kana.learn.ui.library.KanaDetailSheet
import app.kana.learn.ui.library.KanjiDetailSheet
import app.kana.learn.ui.library.LibraryScreen
import app.kana.learn.ui.onboarding.DiagnosticSummaryView
import app.kana.learn.ui.onboarding.OnboardingScreen
import app.kana.learn.ui.path.MilestoneUnlockDialog
import app.kana.learn.ui.path.PathScreen
import app.kana.learn.ui.review.ReviewScreen
import app.kana.learn.ui.settings.SettingsSheet
import app.kana.learn.ui.theme.KanaTheme

@Composable
fun KanaAppRoot(
    viewModel: KanaViewModel,
    onExportJsonClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    onImportApkgClick: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSplash by remember { mutableStateOf(true) }
    var showTrackSheet by remember { mutableStateOf(false) }

    val darkTheme = when (state.settings.themeMode) {
        ThemeMode.LIGHT.id -> false
        ThemeMode.DARK.id -> true
        else -> isSystemInDarkTheme()
    }

    KanaTheme(
        darkTheme = darkTheme,
        handwritingFont = state.settings.handwritingFont,
        reduceMotion = state.settings.reduceMotion,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.isLoading -> {
                    WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            MochiInkLoader(label = "Preparing study cards...")
                        }
                    }
                }

                state.activeLesson != null -> {
                    BackHandler { viewModel.closeLesson() }
                    val session = state.activeLesson!!
                    LessonScreen(
                        session = session,
                        companion = state.companion,
                        slowAudioDefault = state.settings.slowAudioDefault,
                        audioAutoPlay = state.settings.audioAutoPlay,
                        onClose = viewModel::closeLesson,
                        onSelectOption = viewModel::selectLessonOption,
                        onTypedInputChange = viewModel::updateTypedInput,
                        onSubmitTyped = viewModel::submitTypedInput,
                        onSpeedSwipe = viewModel::handleSpeedSwipe,
                        onAnswerSocratic = viewModel::answerSocratic,
                        onContinueAfterReveal = viewModel::continueAfterReveal,
                        onMnemonicDraftChange = viewModel::updateMnemonicDraft,
                        onSaveMnemonic = viewModel::saveMnemonicInLesson,
                        onSkipMnemonic = viewModel::skipMnemonicInLesson,
                        onPlayAudio = { key, slow -> viewModel.playAudio(key, slow) },
                        onFinishExit = viewModel::closeLesson,
                        onRetrySession = session.unitId?.let { uid -> { viewModel.startUnit(uid) } },
                    )
                }

                state.lastDiagnostic != null -> {
                    BackHandler { viewModel.dismissDiagnosticSummary() }
                    DiagnosticSummaryView(
                        summary = state.lastDiagnostic!!,
                        onContinueToPath = viewModel::dismissDiagnosticSummary,
                    )
                }

                !state.settings.onboardingDone -> {
                    val kanjiCounts = remember(viewModel.repo) {
                        viewModel.repo.jlptBundle.kanji.groupBy { it.level }.mapValues { it.value.size }
                    }
                    OnboardingScreen(
                        jlptTracks = viewModel.repo.jlptBundle.tracks,
                        kanjiCountByLevel = kanjiCounts,
                        onStartDiagnostic = viewModel::startDiagnostic,
                        onSelectTrackDirect = { track -> viewModel.selectTrack(track, finishOnboarding = true) },
                        onPlayAudio = { key -> viewModel.playAudio(key, false) },
                    )
                }

                else -> {
                    MainScaffoldShell(
                        viewModel = viewModel,
                        state = state,
                        onOpenTrackSheet = { showTrackSheet = true },
                    )
                }
            }

            // Modal Sheets & Dialogs
            if (showTrackSheet && !state.isLoading) {
                TrackSwitcherSheet(
                    activeTrackCode = state.settings.activeTrack,
                    jlptTracks = viewModel.repo.jlptBundle.tracks,
                    completedByTrack = viewModel.completedByTrackMap(),
                    onSelectTrack = { track ->
                        showTrackSheet = false
                        viewModel.selectTrack(track)
                    },
                    onDismiss = { showTrackSheet = false },
                )
            }

            if (state.showCapsuleSheet) {
                val track = StudyTrack.entries.firstOrNull { it.code == state.settings.activeTrack } ?: StudyTrack.KANA
                CapsuleShelfSheet(
                    activeTrack = track,
                    streakDays = state.settings.streakDays,
                    completedUnitCount = state.completedUnitIds.size,
                    unlockedBadgeIds = state.unlockedBadgeIds,
                    unlockedStickers = state.unlockedStickers,
                    onDismiss = { viewModel.setShowCapsules(false) },
                )
            }

            if (state.showSettingsSheet) {
                SettingsSheet(
                    settings = state.settings,
                    importInProgress = state.importInProgress,
                    importStatusMessage = state.importStatusMessage,
                    importErrorKind = state.importErrorKind,
                    onDismiss = { viewModel.setShowSettings(false) },
                    onSelectCompanion = { c -> viewModel.updateSettings { it.copy(activeCompanion = c.id) } },
                    onSelectAvatar = { a -> viewModel.updateSettings { it.copy(avatarId = a) } },
                    onSelectThemeMode = { m -> viewModel.updateSettings { it.copy(themeMode = m.id) } },
                    onToggleAudioAutoPlay = { v -> viewModel.updateSettings { it.copy(audioAutoPlay = v) } },
                    onToggleSlowAudioDefault = { v -> viewModel.updateSettings { it.copy(slowAudioDefault = v) } },
                    onToggleSoundFx = { v -> viewModel.updateSettings { it.copy(soundFxEnabled = v) } },
                    onToggleHaptics = { v -> viewModel.updateSettings { it.copy(hapticsEnabled = v) } },
                    onToggleHandwritingFont = { v -> viewModel.updateSettings { it.copy(handwritingFont = v) } },
                    onToggleReduceMotion = { v -> viewModel.updateSettings { it.copy(reduceMotion = v) } },
                    onChangeDailyGoal = { v -> viewModel.updateSettings { it.copy(dailyGoalSessions = v) } },
                    onChangeNewKanaPerDay = { v -> viewModel.updateSettings { it.copy(newKanaPerDay = v) } },
                    onChangeNewDeckCardsPerDay = { v -> viewModel.updateSettings { it.copy(newDeckCardsPerDay = v) } },
                    onTickHaptic = { viewModel.playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK) },
                    onExportJsonBackup = onExportJsonClick,
                    onImportJsonBackup = onImportJsonClick,
                    onImportApkgDeck = onImportApkgClick,
                    onRunDiagnostic = viewModel::startDiagnostic,
                    onResetProgress = viewModel::resetAllProgress,
                )
            }

            state.activeGrammarDetail?.let { g ->
                GrammarGuideSheet(
                    grammar = g,
                    slowAudioDefault = state.settings.slowAudioDefault,
                    inReview = viewModel.db.getSrsCard("grammar_${g.id}") != null,
                    onDismiss = { viewModel.openGrammarDetail(null) },
                    onPlayAudio = { key, slow -> viewModel.playAudio(key, slow) },
                    onAddToReview = viewModel::enrollGrammarToReview,
                    onDrillPattern = { viewModel.startGrammarDrill(it.id) },
                )
            }

            state.activeKanjiDetail?.let { k ->
                KanjiDetailSheet(
                    kanji = k,
                    slowAudioDefault = state.settings.slowAudioDefault,
                    inReview = viewModel.db.getSrsCard("kanji_${k.id}") != null,
                    onDismiss = { viewModel.openKanjiDetail(null) },
                    onPlayAudio = { key, slow -> viewModel.playAudio(key, slow) },
                    onAddToReview = viewModel::enrollKanjiToReview,
                )
            }

            state.activeKanaDetailId?.let { cid ->
                viewModel.repo.kanaById[cid]?.let { kana ->
                    KanaDetailSheet(
                        kana = kana,
                        record = state.masteryByCharId[cid],
                        lookalikes = kana.confusableWith.mapNotNull { viewModel.repo.kanaById[it] },
                        slowAudioDefault = state.settings.slowAudioDefault,
                        onDismiss = { viewModel.openKanaDetail(null) },
                        onPlayAudio = { key, slow -> viewModel.playAudio(key, slow) },
                        onSaveMnemonic = viewModel::saveMnemonic,
                        onDrillLookalikes = { viewModel.startLeechDrill(it) },
                    )
                }
            }

            val unlockImg = state.milestoneUnlockDrawable
            if (unlockImg != null) {
                MilestoneUnlockDialog(
                    drawableName = unlockImg,
                    title = state.milestoneUnlockTitle.orEmpty(),
                    body = state.milestoneUnlockBody.orEmpty(),
                    onDismiss = viewModel::dismissMilestone,
                )
            }

            if (showSplash) {
                KanaSplashReveal(visible = true, onFinished = { showSplash = false })
            }
        }
    }
}

@Composable
private fun MainScaffoldShell(
    viewModel: KanaViewModel,
    state: app.kana.learn.model.AppUiState,
    onOpenTrackSheet: () -> Unit,
) {
    WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (state.activeTab) {
                NavTab.HOME -> {
                    HomeScreen(
                        state = state,
                        todayUnit = viewModel.buildTodayUnitUi(),
                        onOpenTrackSwitcher = onOpenTrackSheet,
                        onOpenCapsules = { viewModel.setShowCapsules(true) },
                        onOpenSettings = { viewModel.setShowSettings(true) },
                        onStartTodayUnit = viewModel::startUnit,
                        onPlayAudio = { key -> viewModel.playAudio(key) },
                        onOpenReview = { viewModel.selectTab(NavTab.REVIEW) },
                        onOpenKanjiLibrary = { viewModel.selectTab(NavTab.LIBRARY) },
                        onOpenGrammarLibrary = { viewModel.selectTab(NavTab.LIBRARY) },
                        onStartSpeedRound = viewModel::startSpeedRound,
                        onStartLeechDrill = { viewModel.startLeechDrill() },
                        onTickHaptic = { viewModel.playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK) },
                    )
                }

                NavTab.PATH -> {
                    val activeTrack = StudyTrack.entries.firstOrNull { it.code == state.settings.activeTrack } ?: StudyTrack.KANA
                    val (chapters, done, total) = viewModel.buildPathChapters()
                    PathScreen(
                        activeTrack = activeTrack,
                        chapters = chapters,
                        completedUnitsInTrack = done,
                        totalUnitsInTrack = total,
                        gateStatus = state.gateStatus,
                        onOpenTrackSwitcher = onOpenTrackSheet,
                        onStartUnit = viewModel::startUnit,
                        onStartKatakanaGate = { viewModel.startKatakanaGate(allowSkip = false) },
                        onStartDiagnosticSkipCheck = viewModel::startDiagnostic,
                        onTickHaptic = { viewModel.playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK) },
                    )
                }

                NavTab.REVIEW -> {
                    ReviewScreen(
                        state = state.reviewState,
                        audioAutoPlay = state.settings.audioAutoPlay,
                        slowAudioDefault = state.settings.slowAudioDefault,
                        onSelectDeck = viewModel::selectReviewDeck,
                        onRevealAnswer = viewModel::revealReviewCard,
                        onGradeCard = viewModel::gradeCurrentReviewCard,
                        onUndo = viewModel::undoLastReview,
                        onBuryCard = viewModel::buryCurrentCard,
                        onSuspendCard = viewModel::suspendCurrentCard,
                        onSetFlag = viewModel::setCurrentCardFlag,
                        onToggleFurigana = viewModel::toggleReviewFurigana,
                        onOpenStats = { viewModel.setShowReviewStats(true) },
                        onDismissStats = { viewModel.setShowReviewStats(false) },
                        onPlayAudio = { key, slow -> viewModel.playAudio(key, slow) },
                        onOpenPath = { viewModel.selectTab(NavTab.PATH) },
                        onStartSpeedRound = viewModel::startSpeedRound,
                    )
                }

                NavTab.LIBRARY -> {
                    LibraryScreen(
                        allKanji = viewModel.repo.jlptBundle.kanji,
                        allGrammar = viewModel.repo.jlptBundle.grammar,
                        clusters = viewModel.repo.kanaCatalog.clusters,
                        kanaById = viewModel.repo.kanaById,
                        hiraganaChars = viewModel.repo.kanaCatalog.hiragana,
                        katakanaChars = viewModel.repo.kanaCatalog.katakana,
                        masteryByCharId = state.masteryByCharId,
                        confusions = state.confusions,
                        katakanaUnlocked = state.settings.katakanaUnlocked,
                        onSelectKanji = viewModel::openKanjiDetail,
                        onSelectGrammar = viewModel::openGrammarDetail,
                        onSelectKana = viewModel::openKanaDetail,
                        onDrillPair = { shownId, _ -> viewModel.startLeechDrill(shownId) },
                    )
                }
            }

            LiquidGlassNavPill(
                activeTab = state.activeTab,
                onSelectTab = viewModel::selectTab,
                reviewBadgeCount = state.dueKanaCount + state.dueDeckCount,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
