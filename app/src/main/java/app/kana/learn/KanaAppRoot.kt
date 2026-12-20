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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kana.learn.audio.FoleySound
import app.kana.learn.audio.HapticCue
import app.kana.learn.engine.SmartStudyPlanner
import app.kana.learn.model.*
import app.kana.learn.sync.SyncStatus
import app.kana.learn.ui.capsules.CapsuleShelfSheet
import app.kana.learn.ui.components.*
import app.kana.learn.ui.glass.GlassSearchMorphBar
import app.kana.learn.ui.home.HomeScreen
import app.kana.learn.ui.home.HomeSkeletonView
import app.kana.learn.ui.home.TrackSwitcherSheet
import app.kana.learn.ui.lesson.GrammarGuideSheet
import app.kana.learn.ui.lesson.LessonScreen
import app.kana.learn.ui.library.*
import app.kana.learn.ui.onboarding.AuthGateScreen
import app.kana.learn.ui.onboarding.DiagnosticSummaryView
import app.kana.learn.ui.onboarding.OnboardingScreen
import app.kana.learn.ui.path.MilestoneUnlockDialog
import app.kana.learn.ui.path.PathScreen
import app.kana.learn.ui.review.ReviewScreen
import app.kana.learn.ui.settings.SettingsSheet
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaTheme

private enum class RootDestination { LOADING, AUTH_GATE, ONBOARDING, DIAGNOSTIC, MAIN, LESSON }

@Composable
fun KanaAppRoot(
    viewModel: KanaViewModel,
    onExportJsonClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    onImportApkgClick: () -> Unit,
    onSignInWithGoogleClick: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSplash by remember { mutableStateOf(true) }
    var showTrackSheet by remember { mutableStateOf(false) }

    var retainedLesson by remember { mutableStateOf(state.activeLesson) }
    if (state.activeLesson != null) retainedLesson = state.activeLesson
    var retainedDiagnostic by remember { mutableStateOf(state.lastDiagnostic) }
    if (state.lastDiagnostic != null) retainedDiagnostic = state.lastDiagnostic

    val stayOnAuthGate = !state.settings.onboardingDone && !state.settings.authPromptSeen &&
        (state.cloudSync.user == null || state.cloudSync.signInInProgress || state.cloudSync.status == SyncStatus.SYNCING)
    val destination = when {
        state.isLoading -> RootDestination.LOADING
        state.activeLesson != null -> RootDestination.LESSON
        state.lastDiagnostic != null -> RootDestination.DIAGNOSTIC
        stayOnAuthGate -> RootDestination.AUTH_GATE
        !state.settings.onboardingDone -> RootDestination.ONBOARDING
        else -> RootDestination.MAIN
    }
    val darkTheme = when (state.settings.themeMode) {
        ThemeMode.LIGHT.id -> false
        ThemeMode.DARK.id -> true
        else -> isSystemInDarkTheme()
    }

    KanaTheme(darkTheme = darkTheme, handwritingFont = state.settings.handwritingFont, reduceMotion = state.settings.reduceMotion) {
        val reduceMotion = rememberEffectiveReduceMotion()

        BackHandler(enabled = state.activeLesson != null) { viewModel.closeLesson() }
        BackHandler(enabled = state.activeLesson == null && state.lastDiagnostic != null) { viewModel.dismissDiagnosticSummary() }
        BackHandler(enabled = state.activeLesson == null && state.showGlobalSearchSheet) { viewModel.setShowGlobalSearch(false) }

        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = destination,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(KanaMotion.ROUTE_ENTER_MS)) togetherWith fadeOut(tween(KanaMotion.ROUTE_EXIT_MS))
                    } else when {
                        targetState == RootDestination.LESSON ->
                            (scaleIn(animationSpec = KanaSprings.snappySpec(), initialScale = KanaMotion.SCALE_LESSON_ENTER) + fadeIn(tween(KanaMotion.ROUTE_ENTER_MS))) togetherWith
                                (scaleOut(animationSpec = KanaSprings.smoothSpec(), targetScale = KanaMotion.SCALE_ROUTE_BACKDROP) + fadeOut(tween(KanaMotion.CROSS_FADE_MS)))
                        initialState == RootDestination.LESSON ->
                            (scaleIn(animationSpec = KanaSprings.smoothSpec(), initialScale = KanaMotion.SCALE_ROUTE_RESUME) + fadeIn(tween(KanaMotion.ROUTE_ENTER_MS))) togetherWith
                                (scaleOut(animationSpec = KanaSprings.snappySpec(), targetScale = KanaMotion.SCALE_LESSON_EXIT) + fadeOut(tween(KanaMotion.ROUTE_EXIT_MS)))
                        else ->
                            (scaleIn(animationSpec = KanaSprings.smoothSpec(), initialScale = KanaMotion.SCALE_ROUTE_BACKDROP) + fadeIn(tween(KanaMotion.ROUTE_FADE_MS))) togetherWith fadeOut(tween(KanaMotion.CROSS_FADE_MS))
                    }
                },
                label = "rootRouteTransition",
            ) { target ->
                when (target) {
                    RootDestination.LOADING -> HomeSkeletonView(modifier = Modifier.fillMaxSize())
                    RootDestination.AUTH_GATE -> AuthGateScreen(
                        cloudSync = state.cloudSync,
                        onContinueWithGoogle = onSignInWithGoogleClick,
                        onContinueOffline = viewModel::continueOfflineFromAuthGate,
                    )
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
                            repo = viewModel.repo, confusions = state.confusions,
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

            RootModalSheets(viewModel, state, showTrackSheet, { showTrackSheet = false }, onExportJsonClick, onImportJsonClick, onImportApkgClick, onSignInWithGoogleClick)

            if (showSplash) KanaSplashReveal(visible = true, onFinished = { showSplash = false })
        }
    }
}

@Composable
private fun MainScaffoldShell(viewModel: KanaViewModel, state: AppUiState, onOpenTrackSheet: () -> Unit) {
    val reduceMotion = rememberEffectiveReduceMotion()
    val tabShiftPx = with(LocalDensity.current) { KanaSpacing.xl.roundToPx() }

    WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = state.activeTab,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(KanaMotion.ROUTE_ENTER_MS)) togetherWith fadeOut(tween(KanaMotion.ROUTE_EXIT_MS))
                    } else {
                        val right = targetState.ordinal >= initialState.ordinal
                        val enterShift = if (right) tabShiftPx else -tabShiftPx
                        val exitShift = if (right) -tabShiftPx else tabShiftPx
                        (slideInHorizontally(KanaSprings.snappyIntOffset()) { enterShift } +
                            scaleIn(animationSpec = KanaSprings.snappySpec(), initialScale = KanaMotion.SCALE_TAB_SUBTLE) + fadeIn(tween(KanaMotion.TAB_ENTER_MS))) togetherWith
                            (slideOutHorizontally(KanaSprings.smoothIntOffset()) { exitShift } +
                                scaleOut(animationSpec = KanaSprings.smoothSpec(), targetScale = KanaMotion.SCALE_TAB_SUBTLE) + fadeOut(tween(KanaMotion.TAB_EXIT_MS)))
                    }
                },
                label = "mainTabTransition",
            ) { tab ->
                when (tab) {
                    NavTab.HOME -> {
                        val todayUnit = viewModel.buildTodayUnitUi()
                        val focusPlan = SmartStudyPlanner.buildDailyFocusPlan(
                            dueKanaCount = state.dueKanaCount, dueDeckCount = state.dueDeckCount,
                            leechCharIds = state.leechCharIds, confusions = state.confusions,
                            nextUnitNumber = todayUnit.unitNumber, nextUnitTitle = todayUnit.title,
                            estimatedMinutes = todayUnit.estimatedMinutes, repo = viewModel.repo,
                            preferredSpeakerId = state.companion.id,
                        )
                        HomeScreen(
                            state = state, todayUnit = todayUnit, focusPlan = focusPlan,
                            onOpenTrackSwitcher = onOpenTrackSheet, onOpenCapsules = { viewModel.setShowCapsules(true) },
                            onOpenSettings = { viewModel.setShowSettings(true) }, onStartTodayUnit = viewModel::startUnit,
                            onPlayAudio = { key -> viewModel.playAudio(key) }, onOpenReview = { viewModel.selectTab(NavTab.REVIEW) },
                            onOpenCoreDeck = { viewModel.selectReviewDeck("core2k6k"); viewModel.selectTab(NavTab.REVIEW) },
                            onOpenKanjiLibrary = { viewModel.selectTab(NavTab.LIBRARY) },
                            onOpenGrammarLibrary = { viewModel.selectTab(NavTab.LIBRARY) },
                            onStartSpeedRound = viewModel::startSpeedRound, onStartLeechDrill = { viewModel.startLeechDrill() },
                            onTickHaptic = { viewModel.playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK) },
                        )
                    }
                    NavTab.PATH -> {
                        val activeTrack = StudyTrack.fromCode(state.settings.activeTrack)
                        val (chapters, done, total) = viewModel.buildPathChapters()
                        PathScreen(
                            activeTrack = activeTrack, chapters = chapters, completedUnitsInTrack = done,
                            totalUnitsInTrack = total, gateStatus = state.gateStatus,
                            onOpenTrackSwitcher = onOpenTrackSheet, onStartUnit = viewModel::startUnit,
                            onStartKatakanaGate = { viewModel.startKatakanaGate(allowSkip = false) },
                            onStartDiagnosticSkipCheck = viewModel::startDiagnostic,
                            onTickHaptic = { viewModel.playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK) },
                        )
                    }
                    NavTab.REVIEW -> ReviewScreen(
                        state = state.reviewState, audioAutoPlay = state.settings.audioAutoPlay,
                        slowAudioDefault = state.settings.slowAudioDefault, onSelectDeck = viewModel::selectReviewDeck,
                        onRevealAnswer = viewModel::revealReviewCard, onGradeCard = viewModel::gradeCurrentReviewCard,
                        onUndo = viewModel::undoLastReview, onBuryCard = viewModel::buryCurrentCard,
                        onSuspendCard = viewModel::suspendCurrentCard, onSetFlag = viewModel::setCurrentCardFlag,
                        onToggleFurigana = viewModel::toggleReviewFurigana,
                        onOpenStats = { viewModel.setShowReviewStats(true) },
                        onDismissStats = { viewModel.setShowReviewStats(false) },
                        onPlayAudio = { key, slow -> viewModel.playAudio(key, slow) },
                        onOpenPath = { viewModel.selectTab(NavTab.PATH) }, onStartSpeedRound = viewModel::startSpeedRound,
                        onStudyAheadNow = viewModel::studyAheadNow, onClearUndoToast = viewModel::clearUndoToast,
                    )
                    NavTab.LIBRARY -> LibraryScreen(
                        allKanji = viewModel.repo.jlptBundle.kanji, allGrammar = viewModel.repo.jlptBundle.grammar,
                        clusters = viewModel.repo.kanaCatalog.clusters, kanaById = viewModel.repo.kanaById,
                        hiraganaChars = viewModel.repo.kanaCatalog.hiragana, katakanaChars = viewModel.repo.kanaCatalog.katakana,
                        masteryByCharId = state.masteryByCharId, confusions = state.confusions,
                        katakanaUnlocked = state.settings.katakanaUnlocked, onSelectKanji = viewModel::openKanjiDetail,
                        onSelectGrammar = viewModel::openGrammarDetail, onSelectKana = viewModel::openKanaDetail,
                        onDrillPair = { shownId, _ -> viewModel.startLeechDrill(shownId) },
                        onStartSpeedCheck = viewModel::startSpeedRound,
                        onOpenGlobalSearch = { viewModel.setShowGlobalSearch(true) },
                    )
                }
            }

            AnimatedVisibility(
                visible = state.showGlobalSearchSheet,
                enter = if (reduceMotion) fadeIn(tween(KanaMotion.ROUTE_ENTER_MS)) else fadeIn(tween(KanaMotion.ROUTE_ENTER_MS)) + slideInVertically(KanaSprings.smoothIntOffset()) { it / KanaMotion.SEARCH_SLIDE_DIVISOR },
                exit = if (reduceMotion) fadeOut(tween(KanaMotion.CROSS_FADE_MS)) else fadeOut(tween(KanaMotion.SEARCH_EXIT_MS)) + slideOutVertically(KanaSprings.smoothIntOffset()) { it / KanaMotion.SEARCH_SLIDE_DIVISOR },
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
    viewModel: KanaViewModel, state: AppUiState, showTrackSheet: Boolean, onDismissTrackSheet: () -> Unit,
    onExportJsonClick: () -> Unit, onImportJsonClick: () -> Unit, onImportApkgClick: () -> Unit, onSignInWithGoogleClick: () -> Unit,
) {
    if (showTrackSheet && !state.isLoading) {
        TrackSwitcherSheet(
            activeTrackCode = state.settings.activeTrack, jlptTracks = viewModel.repo.jlptBundle.tracks,
            completedByTrack = viewModel.completedByTrackMap(),
            onSelectTrack = { track -> onDismissTrackSheet(); viewModel.selectTrack(track) },
            onDismiss = onDismissTrackSheet, darumaEyesByTrack = state.settings.darumaEyesByTrack,
        )
    }
    if (state.showCapsuleSheet) {
        CapsuleShelfSheet(
            activeTrack = StudyTrack.fromCode(state.settings.activeTrack), streakDays = state.settings.streakDays,
            completedUnitCount = state.completedUnitIds.size, unlockedBadgeIds = state.unlockedBadgeIds,
            unlockedStickers = state.unlockedStickers, darumaEyesByTrack = state.settings.darumaEyesByTrack,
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
            cloudSync = state.cloudSync, onSignInWithGoogle = onSignInWithGoogleClick,
            onSyncNow = viewModel::syncCloudNow, onSignOut = viewModel::signOutGoogle,
            onDeleteAccount = viewModel::deleteCloudAccount,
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
