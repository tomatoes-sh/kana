package app.kana.learn

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kana.learn.audio.FoleySound
import app.kana.learn.audio.HapticCue
import app.kana.learn.model.*
import app.kana.learn.ui.capsules.CapsuleShelfSheet
import app.kana.learn.ui.components.*
import app.kana.learn.ui.glass.GlassSearchMorphBar
import app.kana.learn.ui.home.HomeScreen
import app.kana.learn.ui.home.TrackSwitcherSheet
import app.kana.learn.ui.lesson.GrammarGuideSheet
import app.kana.learn.ui.lesson.LessonScreen
import app.kana.learn.ui.library.*
import app.kana.learn.ui.onboarding.DiagnosticSummaryView
import app.kana.learn.ui.onboarding.OnboardingScreen
import app.kana.learn.ui.path.MilestoneUnlockDialog
import app.kana.learn.ui.path.PathScreen
import app.kana.learn.ui.review.ReviewScreen
import app.kana.learn.ui.settings.SettingsSheet
import app.kana.learn.ui.theme.KanaTheme
import app.kana.learn.ui.theme.LocalReduceMotion

private enum class RootDestination { LOADING, ONBOARDING, DIAGNOSTIC, MAIN, LESSON }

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

    var retainedLesson by remember { mutableStateOf(state.activeLesson) }
    if (state.activeLesson != null) retainedLesson = state.activeLesson
    var retainedDiagnostic by remember { mutableStateOf(state.lastDiagnostic) }
    if (state.lastDiagnostic != null) retainedDiagnostic = state.lastDiagnostic

    val destination = when {
        state.isLoading -> RootDestination.LOADING
        state.activeLesson != null -> RootDestination.LESSON
        state.lastDiagnostic != null -> RootDestination.DIAGNOSTIC
        !state.settings.onboardingDone -> RootDestination.ONBOARDING
        else -> RootDestination.MAIN
    }
    val darkTheme = when (state.settings.themeMode) {
        ThemeMode.LIGHT.id -> false
        ThemeMode.DARK.id -> true
        else -> isSystemInDarkTheme()
    }

    KanaTheme(darkTheme = darkTheme, handwritingFont = state.settings.handwritingFont, reduceMotion = state.settings.reduceMotion) {
        val reduceMotion = LocalReduceMotion.current

        BackHandler(enabled = state.activeLesson != null) { viewModel.closeLesson() }
        BackHandler(enabled = state.activeLesson == null && state.lastDiagnostic != null) { viewModel.dismissDiagnosticSummary() }
        BackHandler(enabled = state.activeLesson == null && state.showGlobalSearchSheet) { viewModel.setShowGlobalSearch(false) }

        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = destination,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(160))
                    } else when {
                        targetState == RootDestination.LESSON ->
                            (scaleIn(animationSpec = KanaSprings.snappySpec(), initialScale = 0.92f) + fadeIn(tween(180))) togetherWith
                                (scaleOut(animationSpec = KanaSprings.smoothSpec(), targetScale = 0.97f) + fadeOut(tween(150)))
                        initialState == RootDestination.LESSON ->
                            (scaleIn(animationSpec = KanaSprings.smoothSpec(), initialScale = 0.96f) + fadeIn(tween(180))) togetherWith
                                (scaleOut(animationSpec = KanaSprings.snappySpec(), targetScale = 0.94f) + fadeOut(tween(160)))
                        else ->
                            (scaleIn(animationSpec = KanaSprings.smoothSpec(), initialScale = 0.97f) + fadeIn(tween(200))) togetherWith fadeOut(tween(150))
                    }
                },
                label = "rootRouteTransition",
            ) { target ->
                when (target) {
                    RootDestination.LOADING -> WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            MochiInkLoader(label = "Preparing study cards...")
                        }
                    }
                    RootDestination.LESSON -> (state.activeLesson ?: retainedLesson)?.let { session ->
                        LessonScreen(
                            session = session, companion = state.companion,
                            slowAudioDefault = state.settings.slowAudioDefault, audioAutoPlay = state.settings.audioAutoPlay,
                            onClose = viewModel::closeLesson, onSelectOption = viewModel::selectLessonOption,
                            onTypedInputChange = viewModel::updateTypedInput, onSubmitTyped = viewModel::submitTypedInput,
                            onSpeedSwipe = viewModel::handleSpeedSwipe, onAnswerSocratic = viewModel::answerSocratic,
                            onContinueAfterReveal = viewModel::continueAfterReveal, onMnemonicDraftChange = viewModel::updateMnemonicDraft,
                            onSaveMnemonic = viewModel::saveMnemonicInLesson, onSkipMnemonic = viewModel::skipMnemonicInLesson,
                            onPlayAudio = { key, slow -> viewModel.playAudio(key, slow) }, onFinishExit = viewModel::closeLesson,
                            onRetrySession = session.unitId?.let { uid -> { viewModel.startUnit(uid) } },
                            soundFxEnabled = state.settings.soundFxEnabled, hapticsEnabled = state.settings.hapticsEnabled,
                            onAcknowledgeIntro = viewModel::acknowledgeStudyIntro, onMarkHintUsed = viewModel::markLessonHintUsed,
                            onCompletePairMatch = viewModel::completePairMatch, onTapSentenceTile = viewModel::tapSentenceTile,
                            onRemoveSentenceTile = viewModel::removeSentenceTile, onClearSentenceTiles = viewModel::clearSentenceTiles,
                            onSubmitSentenceBuild = viewModel::submitSentenceBuild, onCompleteStrokeTrace = viewModel::completeStrokeTrace,
                        )
                    }
                    RootDestination.DIAGNOSTIC -> (state.lastDiagnostic ?: retainedDiagnostic)?.let { summary ->
                        DiagnosticSummaryView(summary = summary, onContinueToPath = viewModel::dismissDiagnosticSummary)
                    }
                    RootDestination.ONBOARDING -> {
                        val kanjiCounts = remember(viewModel.repo) {
                            viewModel.repo.jlptBundle.kanji.groupBy { it.level }.mapValues { it.value.size }
                        }
                        OnboardingScreen(
                            jlptTracks = viewModel.repo.jlptBundle.tracks,
                            kanjiCountByLevel = kanjiCounts,
                            onStartDiagnostic = viewModel::startDiagnostic,
                            onSelectTrackDirect = { track -> viewModel.selectTrack(track, finishOnboarding = true) },
                            onPlayAudio = { key -> viewModel.playAudio(key, false) },
                            onPaintDarumaEye = viewModel::paintDarumaEye,
                        )
                    }
                    RootDestination.MAIN -> MainScaffoldShell(viewModel, state, onOpenTrackSheet = { showTrackSheet = true })
                }
            }

            RootModalSheets(viewModel, state, showTrackSheet, { showTrackSheet = false }, onExportJsonClick, onImportJsonClick, onImportApkgClick)

            if (showSplash) KanaSplashReveal(visible = true, onFinished = { showSplash = false })
        }
    }
}

@Composable
private fun MainScaffoldShell(
    viewModel: KanaViewModel,
    state: AppUiState,
    onOpenTrackSheet: () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val tabShiftPx = with(LocalDensity.current) { 20.dp.roundToPx() }

    WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = state.activeTab,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(160))
                    } else {
                        val right = targetState.ordinal >= initialState.ordinal
                        val enterShift = if (right) tabShiftPx else -tabShiftPx
                        val exitShift = if (right) -tabShiftPx else tabShiftPx
                        (slideInHorizontally(KanaSprings.snappyIntOffset()) { enterShift } +
                            scaleIn(animationSpec = KanaSprings.snappySpec(), initialScale = 0.985f) + fadeIn(tween(170))) togetherWith
                            (slideOutHorizontally(KanaSprings.smoothIntOffset()) { exitShift } +
                                scaleOut(animationSpec = KanaSprings.smoothSpec(), targetScale = 0.985f) + fadeOut(tween(130)))
                    }
                },
                label = "mainTabTransition",
            ) { tab ->
                when (tab) {
                    NavTab.HOME -> HomeScreen(
                        state = state,
                        todayUnit = viewModel.buildTodayUnitUi(),
                        onOpenTrackSwitcher = onOpenTrackSheet,
                        onOpenCapsules = { viewModel.setShowCapsules(true) },
                        onOpenSettings = { viewModel.setShowSettings(true) },
                        onStartTodayUnit = viewModel::startUnit,
                        onPlayAudio = { key -> viewModel.playAudio(key) },
                        onOpenReview = { viewModel.selectTab(NavTab.REVIEW) },
                        onOpenCoreDeck = { viewModel.selectReviewDeck("core2k6k"); viewModel.selectTab(NavTab.REVIEW) },
                        onOpenKanjiLibrary = { viewModel.selectTab(NavTab.LIBRARY) },
                        onOpenGrammarLibrary = { viewModel.selectTab(NavTab.LIBRARY) },
                        onStartSpeedRound = viewModel::startSpeedRound,
                        onStartLeechDrill = { viewModel.startLeechDrill() },
                        onTickHaptic = { viewModel.playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK) },
                    )
                    NavTab.PATH -> {
                        val activeTrack = StudyTrack.fromCode(state.settings.activeTrack)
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
                    NavTab.REVIEW -> ReviewScreen(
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
                        onStudyAheadNow = viewModel::studyAheadNow,
                        onClearUndoToast = viewModel::clearUndoToast,
                    )
                    NavTab.LIBRARY -> LibraryScreen(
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
                        onOpenGlobalSearch = { viewModel.setShowGlobalSearch(true) },
                    )
                }
            }

            AnimatedVisibility(
                visible = state.showGlobalSearchSheet,
                enter = if (reduceMotion) fadeIn(tween(180)) else fadeIn(tween(180)) + slideInVertically(KanaSprings.smoothIntOffset()) { it / 16 },
                exit = if (reduceMotion) fadeOut(tween(150)) else fadeOut(tween(140)) + slideOutVertically(KanaSprings.smoothIntOffset()) { it / 16 },
            ) {
                GlobalSearchOverlay(
                    query = state.globalSearchQuery,
                    result = state.globalSearchResult,
                    onSelectSuggestion = viewModel::updateGlobalSearchQuery,
                    onClearQuery = { viewModel.updateGlobalSearchQuery("") },
                    onSelectKanji = viewModel::openKanjiDetail,
                    onSelectGrammar = viewModel::openGrammarDetail,
                    onSelectKana = viewModel::openKanaDetail,
                    onPlayVocabAudio = { key -> viewModel.playAudio(key) },
                )
            }

            GlassSearchMorphBar(
                activeTab = state.activeTab,
                onSelectTab = viewModel::selectTab,
                isSearchExpanded = state.showGlobalSearchSheet,
                query = state.globalSearchQuery,
                onQueryChange = viewModel::updateGlobalSearchQuery,
                onToggleSearch = viewModel::setShowGlobalSearch,
                reviewBadgeCount = state.dueKanaCount + state.dueDeckCount,
                onClearQuery = { viewModel.updateGlobalSearchQuery("") },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun RootModalSheets(
    viewModel: KanaViewModel,
    state: AppUiState,
    showTrackSheet: Boolean,
    onDismissTrackSheet: () -> Unit,
    onExportJsonClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    onImportApkgClick: () -> Unit,
) {
    if (showTrackSheet && !state.isLoading) {
        TrackSwitcherSheet(
            activeTrackCode = state.settings.activeTrack,
            jlptTracks = viewModel.repo.jlptBundle.tracks,
            completedByTrack = viewModel.completedByTrackMap(),
            onSelectTrack = { track -> onDismissTrackSheet(); viewModel.selectTrack(track) },
            onDismiss = onDismissTrackSheet,
            darumaEyesByTrack = state.settings.darumaEyesByTrack,
        )
    }
    if (state.showCapsuleSheet) {
        CapsuleShelfSheet(
            activeTrack = StudyTrack.fromCode(state.settings.activeTrack),
            streakDays = state.settings.streakDays,
            completedUnitCount = state.completedUnitIds.size,
            unlockedBadgeIds = state.unlockedBadgeIds,
            unlockedStickers = state.unlockedStickers,
            darumaEyesByTrack = state.settings.darumaEyesByTrack,
            onDismiss = { viewModel.setShowCapsules(false) },
        )
    }
    if (state.showSettingsSheet) {
        SettingsSheet(
            settings = state.settings, importInProgress = state.importInProgress,
            importStatusMessage = state.importStatusMessage, importErrorKind = state.importErrorKind,
            onDismiss = { viewModel.setShowSettings(false) },
            onSelectCompanion = { c -> viewModel.updateSettings { it.copy(activeCompanion = c.id) } },
            onSelectAvatar = { av -> viewModel.updateSettings { it.copy(avatarId = av) } },
            onSelectCompanionId = { id -> viewModel.updateSettings { it.copy(activeCompanion = id, avatarId = KanaAssets.companionDrawable(id)) } },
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
            onExportJsonBackup = onExportJsonClick, onImportJsonBackup = onImportJsonClick, onImportApkgDeck = onImportApkgClick,
            onRunDiagnostic = viewModel::startDiagnostic, onResetProgress = viewModel::resetAllProgress,
        )
    }
    state.activeGrammarDetail?.let { g ->
        GrammarGuideSheet(g, state.settings.slowAudioDefault, viewModel.isGrammarInReview(g.id), { viewModel.openGrammarDetail(null) }, { k, s -> viewModel.playAudio(k, s) }, viewModel::enrollGrammarToReview, { viewModel.startGrammarDrill(it.id) })
    }
    state.activeKanjiDetail?.let { k ->
        KanjiDetailSheet(k, state.settings.slowAudioDefault, viewModel.isKanjiInReview(k.id), { viewModel.openKanjiDetail(null) }, { key, s -> viewModel.playAudio(key, s) }, viewModel::enrollKanjiToReview)
    }
    state.activeKanaDetailId?.let { cid ->
        viewModel.repo.kanaById[cid]?.let { kana ->
            KanaDetailSheet(kana, state.masteryByCharId[cid], kana.confusableWith.mapNotNull { viewModel.repo.kanaById[it] }, state.settings.slowAudioDefault, { viewModel.openKanaDetail(null) }, { key, s -> viewModel.playAudio(key, s) }, viewModel::saveMnemonic, { viewModel.startLeechDrill(it) })
        }
    }
    state.milestoneUnlockDrawable?.let { unlockImg ->
        val tc = state.settings.activeTrack
        MilestoneUnlockDialog(unlockImg, state.milestoneUnlockTitle.orEmpty(), state.milestoneUnlockBody.orEmpty(), viewModel::dismissMilestone, tc, state.settings.darumaEyesByTrack[tc] ?: 1, { code -> viewModel.paintDarumaEye(code, 2) })
    }
}
