package app.kana.learn

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kana.learn.audio.BenchoFoleySynthesizer
import app.kana.learn.audio.FoleySound
import app.kana.learn.audio.HapticComposer
import app.kana.learn.audio.HapticCue
import app.kana.learn.audio.StudioAudioPlayer
import app.kana.learn.data.ApkgErrorKind
import app.kana.learn.data.ApkgImportResult
import app.kana.learn.data.BackupAndApkgImporter
import app.kana.learn.data.CurriculumRepository
import app.kana.learn.data.DeckCountRow
import app.kana.learn.data.KanaDatabase
import app.kana.learn.sync.FirestoreCloudSyncService
import app.kana.learn.sync.GoogleAuthClient
import app.kana.learn.sync.KanaCloudSyncController
import app.kana.learn.engine.DiagnosticAnswer
import app.kana.learn.engine.Fsrs5Engine
import app.kana.learn.engine.FsrsAnalytics
import app.kana.learn.engine.FsrsPreset
import app.kana.learn.engine.GateAnswer
import app.kana.learn.engine.JlptQuestionFactory
import app.kana.learn.engine.KanaSessionBuilder
import app.kana.learn.engine.MasteryEngine
import app.kana.learn.engine.SessionBuilders
import app.kana.learn.model.AppUiState
import app.kana.learn.model.CardFlag
import app.kana.learn.model.CustomDeck
import app.kana.learn.model.DeckSummary
import app.kana.learn.model.GlobalSearchResult
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.model.JlptVocabWord
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonOption
import app.kana.learn.model.NavTab
import app.kana.learn.model.ReviewUiState
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsGrade
import app.kana.learn.model.SrsState
import app.kana.learn.model.StudyTrack
import app.kana.learn.model.UserSettings
import app.kana.learn.ui.home.HomeTodayUnitUi
import app.kana.learn.ui.path.PathChapterUi
import app.kana.learn.ui.path.buildJlptPathChapters
import app.kana.learn.ui.path.buildKanaPathChapters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class KanaViewModel(application: Application) : AndroidViewModel(application) {

    val db: KanaDatabase = KanaDatabase(application)
    val audioPlayer: StudioAudioPlayer = StudioAudioPlayer.getInstance(application)
    val foley: BenchoFoleySynthesizer = BenchoFoleySynthesizer.getInstance()
    val haptics: HapticComposer = HapticComposer.getInstance(application)

    lateinit var repo: CurriculumRepository
        private set

    internal val _uiState = MutableStateFlow(AppUiState(isLoading = true))
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    internal val diagnosticAnswers = mutableListOf<DiagnosticAnswer>()
    internal val gateAnswers = mutableListOf<GateAnswer>()
    internal val lessonOps = KanaViewModelLessonOps(this)
    internal val syncController = KanaCloudSyncController(
        vm = this,
        scope = viewModelScope,
        authClient = GoogleAuthClient(application),
        syncService = FirestoreCloudSyncService.createOrNoOp(application),
    )
    internal var speedTimerJob: Job? = null

    // Cached from DB during refreshFromDbLocked so startUnit remains instant and zero-I/O
    internal var enrolledJlptItemIds: Set<String> = emptySet()
    internal var weakJlptItemIdsByLevel: Map<String, List<String>> = emptyMap()

    private val dbMutex = Mutex()
    private var cooldownRefreshJob: Job? = null
    private var lastReviewedCardId: String? = null
    private var lastReviewedAtMs: Long? = null
    private var forceLearnAhead: Boolean = false
    private var undoToastLabel: String? = null
    private var cardShownAtMs: Long = 0L
    private var userOverrodeReviewDeck: Boolean = false

    init {
        viewModelScope.launch {
            dbMutex.withLock {
                withContext(Dispatchers.IO) {
                    repo = CurriculumRepository.fromAssets(application)
                    seedInitialDecksIfNeeded()
                }
                refreshFromDbLocked()
            }
            syncController.initializeAfterDbReady()
        }
    }

    internal suspend fun <T> withDbLock(block: suspend () -> T): T = dbMutex.withLock { block() }

    internal fun runDbMutation(
        refreshAfter: Boolean = true,
        triggerCloudSync: Boolean = true,
        block: () -> Unit,
    ) {
        viewModelScope.launch {
            dbMutex.withLock {
                withContext(Dispatchers.IO) { block() }
                if (refreshAfter) refreshFromDbLocked()
            }
            if (triggerCloudSync) syncController.scheduleAutoSync()
        }
    }

    internal fun runDbSuspend(block: suspend () -> Unit) {
        viewModelScope.launch {
            dbMutex.withLock { block() }
            syncController.scheduleAutoSync()
        }
    }

    internal fun seedInitialDecksIfNeeded() {
        val now = System.currentTimeMillis()
        val stageAHiragana = repo.kanaCatalog.hiragana.filter { it.stage == "A" }
        val existingKanaCount = db.countCardsInDeck("kana")
        if (existingKanaCount == 0) {
            val bidirectionalKana = KanaSessionBuilder.enrollCardsForKanaUnit(
                practicedCharIds = stageAHiragana.map { it.id },
                repo = repo,
                baseQueueOrd = 0,
                nowMs = now,
            )
            db.insertSrsCardsIgnore(bidirectionalKana)
        }

        val existingCoreCount = db.countCardsInDeck("core2k6k")
        if (existingCoreCount < repo.coreCards.size) {
            val initialCore = repo.coreCards.mapIndexed { idx, c ->
                SrsCard(
                    id = c.id,
                    deckId = "core2k6k",
                    state = SrsState.NEW.id,
                    dueAt = now,
                    frontText = c.k,
                    readingText = c.f.ifBlank { c.ka },
                    backText = c.en,
                    exampleJp = c.ex,
                    exampleReading = c.rd.ifBlank { c.ex },
                    exampleEn = c.se,
                    wordAudio = c.va.ifBlank { c.k },
                    sentenceAudio = c.sa.ifBlank { c.ex },
                    noteId = "note_core_${c.id}",
                    cardOrd = 0,
                    queueOrd = if (c.v > 0) c.v else idx + 1,
                )
            }
            db.insertSrsCardsIgnore(initialCore)
        }
    }

    internal fun refreshFromDb() {
        viewModelScope.launch {
            dbMutex.withLock {
                refreshFromDbLocked()
            }
        }
    }

    internal suspend fun refreshFromDbLocked() {
        val prevSelectedDeckId = _uiState.value.reviewState.activeDeckId
        val prevCardId = _uiState.value.reviewState.currentCard?.id
        val preset = FsrsPreset.DEFAULT

        val snapshot = withContext(Dispatchers.IO) {
            val settings = db.loadSettings()
            val mastery = db.loadAllMastery()
            val confusions = db.loadConfusions()
            val completed = db.loadCompletedUnitIds()
            val badges = db.loadUnlockedBadges()
            val stickers = db.loadUnlockedStickers()
            val customDecks = db.loadCustomDecks()
            val now = System.currentTimeMillis()
            val todayKey = MasteryEngine.getLocalDayKey(now)
            val learnAheadCutoff = now + preset.learnAheadLimitMin * Fsrs5Engine.ONE_MINUTE_MS

            val countRows = db.queryDeckSummaryCounts(todayKey, now, learnAheadCutoff)
            val decks = buildDeckSummariesFromRows(countRows, customDecks, settings)

            // Sync Review default deck to active study track unless user manually chose a filter
            val activeDeckId = if (userOverrodeReviewDeck && decks.any { it.id == prevSelectedDeckId }) {
                prevSelectedDeckId
            } else {
                resolveDefaultReviewDeckId(settings.activeTrack, decks)
            }

            val newCap = newCapForDeck(activeDeckId, settings)
            val introducedToday = db.countIntroducedToday(activeDeckId, todayKey)
            val remainingNew = (newCap - introducedToday).coerceAtLeast(0)
            val candidates = db.queryActiveQueueCandidates(
                deckId = activeDeckId,
                todayKey = todayKey,
                newLimit = remainingNew,
                nowMs = now,
                learnAheadCutoffMs = learnAheadCutoff,
            )
            val (pendingLearningCount, earliestPendingAt) = db.queryPendingLearningMeta(activeDeckId, todayKey, now)

            val queue = Fsrs5Engine.selectAnkiQueue(
                cards = candidates,
                todayDayKey = todayKey,
                newPerDay = newCap,
                introducedTodayCount = introducedToday,
                nowMs = now,
                preset = preset,
                lastReviewedCardId = lastReviewedCardId,
                lastReviewedAtMs = lastReviewedAtMs,
                forceLearnAhead = forceLearnAhead,
            )
            val currentCard = queue.nextCard
            val intervalLabels = currentCard?.let { Fsrs5Engine.projectedIntervalLabels(it, now, preset) }.orEmpty()
            val gradeSubtitles = currentCard?.let { Fsrs5Engine.gradeActionSubtitles(it, preset) }.orEmpty()
            val stageBadge = currentCard?.let { Fsrs5Engine.formatCardStageBadge(it, now, preset) }.orEmpty()
            val totalPending = maxOf(queue.learningPendingCount, pendingLearningCount)
            val activeBucket = Fsrs5Engine.activeQueueBucket(currentCard, totalPending)
            val nextReadyAt = queue.nextLearningReadyAtMs ?: if (currentCard == null) earliestPendingAt else null

            val stats = db.queryReviewStatsSql(activeDeckId, now)
            val canUndo = db.hasAnyReviewLogs()
            val leeches = db.loadLeechKanaIds().map { it.substringBefore("::") }.distinct()
            val kanaDue = decks.firstOrNull { it.id == "kana" }?.dueCount ?: 0
            val deckDue = decks.filter { it.id != "all" && it.id != "kana" && it.id != "jlpt_all" }.sumOf { it.dueCount }
            val gate = SessionBuilders.checkGateProgressStatus(repo, mastery, settings.katakanaUnlocked, settings.crossScriptUnlocked)
            val comp = repo.resolveCompanion(settings.activeCompanion)

            // Refresh lightweight JLPT spiral-review cache (weak/due cards per track level)
            val enrolledIds = hashSetOf<String>()
            val weakByLevel = linkedMapOf<String, List<String>>()
            for (lvl in listOf("N5", "N4", "N3", "N2")) {
                val deckCards = db.loadSrsCardsForDeck("jlpt_${lvl.lowercase()}")
                if (deckCards.isEmpty()) continue
                deckCards.forEach { c ->
                    if (c.state != SrsState.NEW.id || c.fsrs.reps > 0) {
                        enrolledIds.add(normalizeItemIdFromCardId(c.id))
                    }
                }
                val weakIds = deckCards
                    .filter { !it.suspended && (it.isLeech || it.fsrs.lapses > 0 || it.state != SrsState.NEW.id || it.dueAt <= now) }
                    .sortedWith(
                        compareByDescending<SrsCard> { it.isLeech }
                            .thenByDescending { it.fsrs.lapses }
                            .thenBy { it.dueAt },
                    )
                    .map { normalizeItemIdFromCardId(it.id) }
                    .distinct()
                    .take(24)
                if (weakIds.isNotEmpty()) {
                    weakByLevel[lvl] = weakIds
                }
            }

            DbRefreshSnapshot(
                now = now,
                activeDeckId = activeDeckId,
                settings = settings,
                companion = comp,
                completed = completed,
                badges = badges,
                stickers = stickers,
                mastery = mastery,
                confusions = confusions,
                kanaDue = kanaDue,
                deckDue = deckDue,
                leeches = leeches,
                gate = gate,
                decks = decks,
                currentCard = currentCard,
                nextPeekCard = queue.peekCard,
                dueRemaining = queue.totalDue,
                canUndo = canUndo,
                intervalLabels = intervalLabels,
                stats = stats,
                newCount = queue.newCount,
                learningCount = queue.learningCount,
                reviewCount = queue.reviewCount,
                activeQueueBucket = activeBucket,
                cardStageBadge = stageBadge,
                gradeActionSubtitles = gradeSubtitles,
                nextLearningReadyAtMs = nextReadyAt,
                learningPendingCount = totalPending,
                enrolledJlptIds = enrolledIds,
                weakJlptByLevel = weakByLevel,
            )
        }

        enrolledJlptItemIds = snapshot.enrolledJlptIds
        weakJlptItemIdsByLevel = snapshot.weakJlptByLevel

        if (snapshot.currentCard?.id != prevCardId) {
            cardShownAtMs = snapshot.now
        }

        scheduleCooldownAutoWake(snapshot.currentCard, snapshot.nextLearningReadyAtMs, snapshot.now)

        _uiState.update { prev ->
            prev.copy(
                isLoading = false,
                settings = snapshot.settings,
                companion = snapshot.companion,
                completedUnitIds = snapshot.completed,
                unlockedBadgeIds = snapshot.badges,
                unlockedStickers = snapshot.stickers,
                masteryByCharId = snapshot.mastery,
                confusions = snapshot.confusions,
                dueKanaCount = snapshot.kanaDue,
                dueDeckCount = snapshot.deckDue,
                leechCharIds = snapshot.leeches,
                gateStatus = snapshot.gate,
                reviewState = ReviewUiState(
                    activeDeckId = snapshot.activeDeckId,
                    decks = snapshot.decks,
                    currentCard = snapshot.currentCard,
                    nextPeekCard = snapshot.nextPeekCard,
                    isRevealed = false,
                    dueRemaining = snapshot.dueRemaining,
                    canUndo = snapshot.canUndo,
                    intervalLabels = snapshot.intervalLabels,
                    stats = snapshot.stats,
                    showStatsSheet = prev.reviewState.showStatsSheet,
                    showFurigana = prev.reviewState.showFurigana,
                    newCount = snapshot.newCount,
                    learningCount = snapshot.learningCount,
                    reviewCount = snapshot.reviewCount,
                    activeQueueBucket = snapshot.activeQueueBucket,
                    cardStageBadge = snapshot.cardStageBadge,
                    gradeActionSubtitles = snapshot.gradeActionSubtitles,
                    nextLearningReadyAtMs = snapshot.nextLearningReadyAtMs,
                    learningPendingCount = snapshot.learningPendingCount,
                    undoToastLabel = undoToastLabel,
                ),
            )
        }
    }

    private fun scheduleCooldownAutoWake(
        currentCard: SrsCard?,
        nextLearningReadyAtMs: Long?,
        nowMs: Long,
    ) {
        cooldownRefreshJob?.cancel()
        if (currentCard != null || nextLearningReadyAtMs == null) return
        val cooldownDoneAt = lastReviewedAtMs?.let { it + FsrsAnalytics.LEARN_AHEAD_COOLDOWN_MS }
        val wakeAt = if (cooldownDoneAt != null) minOf(nextLearningReadyAtMs, cooldownDoneAt) else nextLearningReadyAtMs
        val delayMs = (wakeAt - nowMs).coerceAtLeast(500L)
        cooldownRefreshJob = viewModelScope.launch {
            delay(delayMs)
            refreshFromDb()
        }
    }

    fun playFoleyAndHaptic(sound: FoleySound, cue: HapticCue) {
        val s = _uiState.value.settings
        foley.play(sound, enabled = s.soundFxEnabled)
        haptics.play(cue, hapticsEnabled = s.hapticsEnabled)
    }

    fun playAudio(keyOrText: String, slow: Boolean = _uiState.value.settings.slowAudioDefault) {
        audioPlayer.play(keyOrText, slow = slow)
    }

    fun selectTab(tab: NavTab) {
        playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectTrack(track: StudyTrack, finishOnboarding: Boolean = false) {
        cooldownRefreshJob?.cancel()
        lastReviewedCardId = null
        lastReviewedAtMs = null
        forceLearnAhead = false
        userOverrodeReviewDeck = false
        playFoleyAndHaptic(FoleySound.GLINT, HapticCue.SELECT)
        runDbMutation {
            val cur = db.loadSettings()
            val curEyes = cur.darumaEyesByTrack[track.code] ?: 0
            val nextEyes = if (curEyes == 0) cur.darumaEyesByTrack + (track.code to 1) else cur.darumaEyesByTrack
            val updated = cur.copy(
                activeTrack = track.code,
                onboardingDone = if (finishOnboarding) true else cur.onboardingDone,
                darumaEyesByTrack = nextEyes,
            )
            db.saveSettings(updated)
        }
    }

    fun paintDarumaEye(trackCode: String, eyes: Int) {
        val clamped = eyes.coerceIn(0, 2)
        playFoleyAndHaptic(FoleySound.HANKO, HapticCue.HANKO)
        runDbMutation {
            val cur = db.loadSettings()
            db.saveSettings(cur.copy(darumaEyesByTrack = cur.darumaEyesByTrack + (trackCode to clamped)))
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        runDbMutation {
            val cur = db.loadSettings()
            db.saveSettings(transform(cur).copy(settingsUpdatedAt = System.currentTimeMillis()))
        }
    }

    fun continueOfflineFromAuthGate() = syncController.continueOffline()
    fun signInWithGoogle(activity: Activity, onLaunchLegacyIntent: (Intent) -> Unit) =
        syncController.signInWithGoogle(activity, onLaunchLegacyIntent)
    fun handleLegacyGoogleSignInResult(resultOk: Boolean, data: Intent?) =
        syncController.handleLegacySignInResult(resultOk, data)
    fun syncCloudNow() = syncController.syncNow()
    fun flushPendingCloudSync() = syncController.flushPendingSync()
    fun signOutGoogle() = syncController.signOut()
    fun deleteCloudAccount() = syncController.deleteAccountAndCloudData()

    fun setShowSettings(show: Boolean) {
        if (show) playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
        _uiState.update { it.copy(showSettingsSheet = show, importStatusMessage = null, importErrorKind = null) }
    }

    fun setShowCapsules(show: Boolean) {
        if (show) playFoleyAndHaptic(FoleySound.GLINT, HapticCue.SELECT)
        _uiState.update { it.copy(showCapsuleSheet = show) }
    }

    // --- Global Search (iOS-26 detached Search across Kanji, Grammar, Kana, Core 2k/6k) ---
    fun searchAll(query: String): GlobalSearchResult = searchCurriculum(repo, query)

    fun updateGlobalSearchQuery(query: String) {
        val result = if (::repo.isInitialized) searchCurriculum(repo, query) else GlobalSearchResult(query = query)
        _uiState.update { it.copy(globalSearchQuery = query, globalSearchResult = result) }
    }

    fun setShowGlobalSearch(show: Boolean) {
        if (show) playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
        _uiState.update { prev ->
            if (show) {
                prev.copy(showGlobalSearchSheet = true)
            } else {
                prev.copy(
                    showGlobalSearchSheet = false,
                    globalSearchQuery = "",
                    globalSearchResult = GlobalSearchResult(),
                )
            }
        }
    }

    fun openGrammarDetail(g: JlptGrammarPoint?) = _uiState.update { it.copy(activeGrammarDetail = g) }
    fun openKanjiDetail(k: JlptKanji?) = _uiState.update { it.copy(activeKanjiDetail = k) }
    fun openKanaDetail(id: String?) = _uiState.update { it.copy(activeKanaDetailId = id) }
    fun dismissDiagnosticSummary() = _uiState.update { it.copy(lastDiagnostic = null, activeTab = NavTab.PATH) }
    fun dismissMilestone() = _uiState.update { it.copy(milestoneUnlockDrawable = null, milestoneUnlockTitle = null, milestoneUnlockBody = null) }

    fun saveMnemonic(charId: String, note: String) {
        playFoleyAndHaptic(FoleySound.GLINT, HapticCue.SELECT)
        runDbMutation {
            val cur = db.loadMasteryById(charId) ?: MasteryEngine.createInitialMastery(charId)
            db.upsertMastery(cur.copy(mnemonic = note.trim()))
        }
    }

    fun isKanjiInReview(kanjiId: String): Boolean =
        db.getSrsCard("${kanjiId}::rec") != null || db.getSrsCard("kanji_$kanjiId") != null

    fun isGrammarInReview(grammarId: String): Boolean =
        db.getSrsCard("${grammarId}::rec") != null || db.getSrsCard("grammar_$grammarId") != null

    fun enrollKanjiToReview(kanji: JlptKanji) {
        playFoleyAndHaptic(FoleySound.PAID, HapticCue.SELECT)
        runDbMutation {
            val deckId = "jlpt_${kanji.level.lowercase()}"
            val nextOrd = db.getMaxQueueOrd(deckId) + 1
            val now = System.currentTimeMillis()
            val ex = kanji.examples.firstOrNull()
            val reading = JlptQuestionFactory.primaryKanjiReading(kanji)
            val audio = ex?.audioMp3 ?: ex?.word ?: kanji.kanji
            val noteId = "note_kanji_${kanji.id}"
            val recCard = SrsCard(
                id = "${kanji.id}::rec",
                deckId = deckId,
                state = SrsState.NEW.id,
                dueAt = now,
                frontText = kanji.kanji,
                readingText = reading,
                backText = kanji.meaning,
                exampleJp = ex?.word.orEmpty(),
                exampleReading = ex?.reading.orEmpty(),
                exampleEn = ex?.meaning.orEmpty(),
                wordAudio = audio,
                noteId = noteId,
                cardOrd = 0,
                queueOrd = nextOrd,
            )
            val prodCard = SrsCard(
                id = "${kanji.id}::prod",
                deckId = deckId,
                state = SrsState.NEW.id,
                dueAt = now,
                frontText = kanji.meaning,
                readingText = reading,
                backText = kanji.kanji,
                exampleJp = ex?.word.orEmpty(),
                exampleReading = ex?.reading.orEmpty(),
                exampleEn = ex?.meaning.orEmpty(),
                wordAudio = audio,
                noteId = noteId,
                cardOrd = 1,
                queueOrd = nextOrd + 1,
            )
            db.insertSrsCardsIgnore(listOf(recCard, prodCard))
        }
    }

    fun enrollGrammarToReview(g: JlptGrammarPoint) {
        playFoleyAndHaptic(FoleySound.PAID, HapticCue.SELECT)
        runDbMutation {
            val deckId = "jlpt_${g.level.lowercase()}"
            val nextOrd = db.getMaxQueueOrd(deckId) + 1
            val now = System.currentTimeMillis()
            val ex = g.examples.firstOrNull()
            val audio = ex?.audioMp3 ?: ex?.jp.orEmpty()
            val noteId = "note_grammar_${g.id}"
            val recCard = SrsCard(
                id = "${g.id}::rec",
                deckId = deckId,
                state = SrsState.NEW.id,
                dueAt = now,
                frontText = g.pattern,
                readingText = g.formation,
                backText = g.meaning,
                exampleJp = ex?.jp.orEmpty(),
                exampleReading = ex?.kana.orEmpty(),
                exampleEn = ex?.en.orEmpty(),
                wordAudio = audio,
                sentenceAudio = audio,
                noteId = noteId,
                cardOrd = 0,
                queueOrd = nextOrd,
            )
            val prodCard = SrsCard(
                id = "${g.id}::prod",
                deckId = deckId,
                state = SrsState.NEW.id,
                dueAt = now,
                frontText = g.meaning,
                readingText = g.formation,
                backText = g.pattern,
                exampleJp = ex?.jp.orEmpty(),
                exampleReading = ex?.kana.orEmpty(),
                exampleEn = ex?.en.orEmpty(),
                wordAudio = audio,
                sentenceAudio = audio,
                noteId = noteId,
                cardOrd = 1,
                queueOrd = nextOrd + 1,
            )
            db.insertSrsCardsIgnore(listOf(recCard, prodCard))
        }
    }

    // --- Review Actions ---
    fun selectReviewDeck(deckId: String) {
        cooldownRefreshJob?.cancel()
        lastReviewedCardId = null
        lastReviewedAtMs = null
        forceLearnAhead = false
        undoToastLabel = null
        userOverrodeReviewDeck = true
        playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
        _uiState.update {
            it.copy(
                reviewState = it.reviewState.copy(
                    activeDeckId = deckId,
                    isRevealed = false,
                    undoToastLabel = null,
                ),
            )
        }
        refreshFromDb()
    }

    fun revealReviewCard() {
        playFoleyAndHaptic(FoleySound.CARD_FLICK, HapticCue.TICK)
        _uiState.update { it.copy(reviewState = it.reviewState.copy(isRevealed = true)) }
    }

    fun gradeCurrentReviewCard(grade: SrsGrade) {
        val card = _uiState.value.reviewState.currentCard ?: return
        val now = System.currentTimeMillis()
        val dayKey = MasteryEngine.getLocalDayKey(now)
        val responseMs = if (cardShownAtMs > 0L) (now - cardShownAtMs).coerceIn(300L, 60_000L) else 1800L

        if (grade == SrsGrade.AGAIN) {
            playFoleyAndHaptic(FoleySound.BUMP, HapticCue.WRONG)
        } else {
            playFoleyAndHaptic(FoleySound.PAID, HapticCue.CORRECT)
        }

        lastReviewedCardId = card.id
        lastReviewedAtMs = now
        forceLearnAhead = false

        runDbMutation {
            val log = Fsrs5Engine.createReviewLog(card, grade, responseMs, now, dayKey)
            val updated = Fsrs5Engine.scheduleCard(card, grade, now, todayDayKey = dayKey)
            undoToastLabel = formatGradedUndoToast(grade, updated.dueAt, now)
            // Atomically saves grade AND executes Anki Sibling Burying for shared noteId
            db.recordReviewGradeAndBurySiblings(log, updated, dayKey)
            if (db.countMatureCards() >= 100) db.unlockBadge("mature_100", now)
        }
    }

    fun studyAheadNow() {
        cooldownRefreshJob?.cancel()
        forceLearnAhead = true
        playFoleyAndHaptic(FoleySound.CARD_FLICK, HapticCue.TICK)
        refreshFromDb()
    }

    fun clearUndoToast() {
        undoToastLabel = null
        _uiState.update { it.copy(reviewState = it.reviewState.copy(undoToastLabel = null)) }
    }

    fun undoLastReview() {
        cooldownRefreshJob?.cancel()
        playFoleyAndHaptic(FoleySound.CARD_FLICK, HapticCue.SELECT)
        runDbMutation {
            val latest = db.loadLatestReviewLog() ?: return@runDbMutation
            val restored = Fsrs5Engine.restoreCardFromUndo(latest) ?: return@runDbMutation
            db.undoReviewAndUnburySiblings(restored, latest.id)
            lastReviewedCardId = null
            lastReviewedAtMs = null
            forceLearnAhead = false
            undoToastLabel = null
        }
    }

    fun buryCurrentCard() {
        val card = _uiState.value.reviewState.currentCard ?: return
        undoToastLabel = null
        playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
        runDbMutation {
            db.upsertSrsCard(Fsrs5Engine.buryCard(card, MasteryEngine.getLocalDayKey()))
        }
    }

    fun suspendCurrentCard() {
        val card = _uiState.value.reviewState.currentCard ?: return
        undoToastLabel = null
        playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
        runDbMutation {
            db.upsertSrsCard(Fsrs5Engine.toggleSuspendCard(card))
        }
    }

    fun setCurrentCardFlag(flag: CardFlag) {
        val card = _uiState.value.reviewState.currentCard ?: return
        playFoleyAndHaptic(FoleySound.GLINT, HapticCue.TICK)
        runDbMutation {
            db.upsertSrsCard(Fsrs5Engine.setCardFlag(card, flag))
        }
    }

    fun toggleReviewFurigana() = _uiState.update { it.copy(reviewState = it.reviewState.copy(showFurigana = !it.reviewState.showFurigana)) }
    fun setShowReviewStats(show: Boolean) = _uiState.update { it.copy(reviewState = it.reviewState.copy(showStatsSheet = show)) }

    // --- Backup, Import & Reset ---
    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val jsonText = BackupAndApkgImporter.exportBackupJson(db)
            runCatching {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { it.write(jsonText.toByteArray()) }
            }.onSuccess {
                _uiState.update { it.copy(importStatusMessage = "Backup saved to device.", importErrorKind = null) }
            }.onFailure {
                _uiState.update { it.copy(importStatusMessage = "Could not save backup file.", importErrorKind = "storage_full") }
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            dbMutex.withLock {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
                    }.getOrNull()
                }
                if (text.isNullOrBlank()) {
                    _uiState.update { it.copy(importStatusMessage = "Empty backup file.", importErrorKind = "empty_deck") }
                    return@withLock
                }
                val result = withContext(Dispatchers.IO) {
                    BackupAndApkgImporter.importBackupJson(db, text).also { res ->
                        if (res.isSuccess) seedInitialDecksIfNeeded()
                    }
                }
                result
                    .onSuccess {
                        lastReviewedCardId = null
                        lastReviewedAtMs = null
                        forceLearnAhead = false
                        undoToastLabel = null
                        userOverrodeReviewDeck = false
                        refreshFromDbLocked()
                        syncController.scheduleAutoSync(debounceMs = 200L)
                        _uiState.update { it.copy(importStatusMessage = "Backup restored cleanly.", importErrorKind = null) }
                    }
                    .onFailure {
                        _uiState.update { it.copy(importStatusMessage = "Backup JSON could not be read.", importErrorKind = "corrupt_apkg") }
                    }
            }
        }
    }

    fun importApkgFromUri(uri: Uri, displayName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(importInProgress = true, importStatusMessage = null, importErrorKind = null) }
            val result = dbMutex.withLock {
                val imported = withContext(Dispatchers.IO) {
                    val stream = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?: return@withContext ApkgImportResult.Failure(ApkgErrorKind.CORRUPT_APKG, "Could not open file.")
                    stream.use { BackupAndApkgImporter.importApkg(getApplication(), it, displayName, db) }
                }
                if (imported is ApkgImportResult.Success) {
                    refreshFromDbLocked()
                    syncController.scheduleAutoSync(debounceMs = 300L)
                }
                imported
            }
            when (result) {
                is ApkgImportResult.Success -> {
                    _uiState.update {
                        it.copy(
                            importInProgress = false,
                            importStatusMessage = "Imported ${result.deck.name} (${result.cards.size} cards).",
                            importErrorKind = null,
                        )
                    }
                }
                is ApkgImportResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            importInProgress = false,
                            importStatusMessage = result.message,
                            importErrorKind = result.kind.code,
                        )
                    }
                }
            }
        }
    }

    fun resetAllProgress() {
        cooldownRefreshJob?.cancel()
        lastReviewedCardId = null
        lastReviewedAtMs = null
        forceLearnAhead = false
        undoToastLabel = null
        userOverrodeReviewDeck = false
        syncController.disconnectWithoutUpload()
        playFoleyAndHaptic(FoleySound.CLACK, HapticCue.HANKO)
        _uiState.update { it.copy(showSettingsSheet = false, activeLesson = null, lastDiagnostic = null) }
        runDbMutation(triggerCloudSync = false) {
            db.clearAllProgress()
            seedInitialDecksIfNeeded()
        }
    }

    // --- Computed UI Projections ---
    fun buildTodayUnitUi(): HomeTodayUnitUi {
        val state = _uiState.value
        val track = StudyTrack.fromCode(state.settings.activeTrack)
        if (track == StudyTrack.KANA) {
            val units = repo.kanaCatalog.pathUnits
            val next = units.firstOrNull { it.id !in state.completedUnitIds } ?: units.first()
            val idx = units.indexOfFirst { it.id == next.id }.coerceAtLeast(0) + 1
            val meta = repo.kanaUnitMetaById[next.id]
            return HomeTodayUnitUi(
                unitId = next.id,
                unitNumber = idx,
                title = meta?.shortTitle ?: next.title,
                subtitle = next.subtitle,
                estimatedMinutes = meta?.estimatedMinutes ?: 3,
                completedUnitsInTrack = units.count { it.id in state.completedUnitIds },
                totalUnitsInTrack = units.size,
                previewItems = SessionBuilders.buildHomePreviewItems(next, repo),
            )
        }
        val units = repo.jlptUnitsByLevel[track.code].orEmpty()
        val next = units.firstOrNull { it.id !in state.completedUnitIds } ?: units.first()
        val idx = units.indexOfFirst { it.id == next.id }.coerceAtLeast(0) + 1
        return HomeTodayUnitUi(
            unitId = next.id,
            unitNumber = idx,
            title = next.title,
            subtitle = next.subtitle,
            estimatedMinutes = next.estimatedMinutes,
            completedUnitsInTrack = units.count { it.id in state.completedUnitIds },
            totalUnitsInTrack = units.size,
            previewItems = SessionBuilders.buildHomePreviewItems(next, repo),
        )
    }

    fun buildPathChapters(): Triple<List<PathChapterUi>, Int, Int> {
        val state = _uiState.value
        val track = StudyTrack.fromCode(state.settings.activeTrack)
        return if (track == StudyTrack.KANA) {
            val ch = buildKanaPathChapters(repo.kanaCatalog, state.completedUnitIds, state.gateStatus, repo.companions)
            val done = repo.kanaCatalog.pathUnits.count { it.id in state.completedUnitIds }
            Triple(ch, done, repo.kanaCatalog.pathUnits.size)
        } else {
            val meta = repo.jlptTrackByLevel[track.code] ?: repo.jlptBundle.tracks.first()
            val units = repo.jlptUnitsByLevel[track.code].orEmpty()
            val ch = buildJlptPathChapters(meta, units, state.completedUnitIds, repo.companions)
            Triple(ch, units.count { it.id in state.completedUnitIds }, units.size)
        }
    }

    fun completedByTrackMap(): Map<String, Pair<Int, Int>> {
        val done = _uiState.value.completedUnitIds
        return buildMap {
            val kanaUnits = repo.kanaCatalog.pathUnits
            put(StudyTrack.KANA.code, kanaUnits.count { it.id in done } to kanaUnits.size)
            listOf("N5", "N4", "N3", "N2").forEach { lvl ->
                val list = repo.jlptUnitsByLevel[lvl].orEmpty()
                put(lvl, list.count { it.id in done } to list.size)
            }
        }
    }

    // Delegated lesson operations
    fun startDiagnostic() = lessonOps.startDiagnostic()
    fun startUnit(unitId: String) = lessonOps.startUnit(unitId)
    fun startSpeedRound() = lessonOps.startSpeedRound()
    fun startLeechDrill(charId: String? = null) = lessonOps.startLeechDrill(charId)
    fun startGrammarDrill(grammarId: String) = lessonOps.startGrammarDrill(grammarId)
    fun startKatakanaGate(allowSkip: Boolean = false) = lessonOps.startKatakanaGate(allowSkip)
    fun closeLesson() = lessonOps.closeLesson()
    fun selectLessonOption(opt: LessonOption) = lessonOps.selectOption(opt)
    fun acknowledgeStudyIntro() = lessonOps.acknowledgeStudyIntro()
    fun markLessonHintUsed() = lessonOps.markHintUsed()
    fun completePairMatch(mistakes: Int = 0) = lessonOps.completePairMatch(mistakes)
    fun tapSentenceTile(tile: String) = lessonOps.tapSentenceTile(tile)
    fun removeSentenceTile(index: Int) = lessonOps.removeSentenceTile(index)
    fun clearSentenceTiles() = lessonOps.clearSentenceTiles()
    fun submitSentenceBuild() = lessonOps.submitSentenceBuild()
    fun completeStrokeTrace(passed: Boolean = true) = lessonOps.completeStrokeTrace(passed)
    fun updateTypedInput(txt: String) = lessonOps.updateTypedInput(txt)
    fun submitTypedInput() = lessonOps.submitTypedInput()
    fun handleSpeedSwipe(knewIt: Boolean) = lessonOps.handleSpeedSwipe(knewIt)
    fun answerSocratic(pickedCorrect: Boolean) = lessonOps.answerSocratic(pickedCorrect)
    fun continueAfterReveal() = lessonOps.continueAfterReveal()
    fun updateMnemonicDraft(txt: String) = lessonOps.updateMnemonicDraft(txt)
    fun saveMnemonicInLesson(charId: String, note: String) = lessonOps.saveMnemonicInLesson(charId, note)
    fun skipMnemonicInLesson() = lessonOps.skipMnemonicInLesson()

    internal fun startSpeedCountdown() {
        speedTimerJob?.cancel()
        speedTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val cur = _uiState.value.activeLesson ?: break
                if (cur.finished || cur.mode != LessonMode.SPEED_ROUND) break
                val nextSec = (cur.speedSecondsLeft - 1).coerceAtLeast(0)
                if (nextSec == 0) {
                    lessonOps.finishLesson(cur.copy(speedSecondsLeft = 0))
                    break
                } else {
                    _uiState.update { it.copy(activeLesson = cur.copy(speedSecondsLeft = nextSec)) }
                }
            }
        }
    }

    override fun onCleared() {
        speedTimerJob?.cancel()
        cooldownRefreshJob?.cancel()
        syncController.cancelJobs()
        audioPlayer.release()
        foley.release()
        db.close()
        super.onCleared()
    }

    private data class DbRefreshSnapshot(
        val now: Long,
        val activeDeckId: String,
        val settings: UserSettings,
        val companion: app.kana.learn.model.CompanionProfile,
        val completed: Set<String>,
        val badges: Set<String>,
        val stickers: Set<String>,
        val mastery: Map<String, app.kana.learn.model.MasteryRecord>,
        val confusions: List<app.kana.learn.model.ConfusionEntry>,
        val kanaDue: Int,
        val deckDue: Int,
        val leeches: List<String>,
        val gate: app.kana.learn.model.GateProgressStatus,
        val decks: List<DeckSummary>,
        val currentCard: SrsCard?,
        val nextPeekCard: SrsCard?,
        val dueRemaining: Int,
        val canUndo: Boolean,
        val intervalLabels: Map<SrsGrade, String>,
        val stats: app.kana.learn.model.ReviewStatsSummary,
        val newCount: Int,
        val learningCount: Int,
        val reviewCount: Int,
        val activeQueueBucket: String,
        val cardStageBadge: String,
        val gradeActionSubtitles: Map<SrsGrade, String>,
        val nextLearningReadyAtMs: Long?,
        val learningPendingCount: Int,
        val enrolledJlptIds: Set<String>,
        val weakJlptByLevel: Map<String, List<String>>,
    )

    companion object {
        internal fun normalizeItemIdFromCardId(cardId: String): String =
            cardId.substringBefore("::").removePrefix("kanji_").removePrefix("grammar_").removePrefix("kana_")

        internal fun formatGradedUndoToast(grade: SrsGrade, dueAtMs: Long, nowMs: Long): String =
            "Graded ${grade.label} (${Fsrs5Engine.formatIntervalDuration(dueAtMs - nowMs)})"

        internal fun newCapForDeck(deckId: String, settings: UserSettings): Int = when (deckId) {
            "kana" -> settings.newKanaPerDay
            "all" -> settings.newKanaPerDay + settings.newDeckCardsPerDay
            else -> settings.newDeckCardsPerDay
        }

        /**
         * Resolves the default Review deck synced to the user's active StudyTrack
         * (`kana` -> `"kana"`, `N5` -> `"jlpt_n5"`, etc.), falling back gracefully to
         * `"core2k6k"` or `"all"` ONLY if the track's dedicated deck has 0 cards.
         */
        fun resolveDefaultReviewDeckId(
            activeTrack: String,
            decks: List<DeckSummary>,
        ): String {
            val preferred = StudyTrack.fromCode(activeTrack).defaultReviewDeckId
            if (decks.any { it.id == preferred && it.totalCount > 0 }) {
                return preferred
            }
            if (decks.any { it.id == "core2k6k" && it.totalCount > 0 }) {
                return "core2k6k"
            }
            return "all"
        }

        /**
         * Live categorized global search across Kanji (493), Grammar (124), Kana (208),
         * and Curated + Core 2k/6k Vocab (top hits ranked by exact/prefix match).
         */
        fun searchCurriculum(
            repo: CurriculumRepository,
            query: String,
            maxVocabHits: Int = 25,
        ): GlobalSearchResult {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return GlobalSearchResult(query = "")
            val q = trimmed.lowercase()

            val kanaMatches = repo.allKana
                .filter { ch ->
                    ch.glyph.contains(trimmed) ||
                        ch.romaji.lowercase().contains(q) ||
                        ch.acceptedRomaji.any { it.lowercase().contains(q) } ||
                        ch.socratic.featureTag.lowercase().contains(q)
                }
                .sortedWith(
                    compareByDescending<app.kana.learn.model.KanaChar> { it.glyph == trimmed || it.romaji.equals(q, ignoreCase = true) }
                        .thenBy { it.romaji.length }
                        .thenBy { it.gojuonIndex },
                )
                .take(24)

            val kanjiMatches = repo.jlptBundle.kanji
                .filter { k ->
                    k.kanji.contains(trimmed) ||
                        k.meaning.lowercase().contains(q) ||
                        k.onyomi.any { it.contains(trimmed) } ||
                        k.kunyomi.any { it.contains(trimmed) } ||
                        k.radicalHint.lowercase().contains(q) ||
                        k.level.equals(q, ignoreCase = true) ||
                        k.examples.any { it.word.contains(trimmed) || it.reading.contains(trimmed) || it.meaning.lowercase().contains(q) }
                }
                .sortedWith(
                    compareByDescending<JlptKanji> { it.kanji == trimmed || it.meaning.lowercase() == q }
                        .thenByDescending { it.meaning.lowercase().startsWith(q) }
                        .thenBy { it.strokes },
                )
                .take(30)

            val grammarMatches = repo.jlptBundle.grammar
                .filter { g ->
                    g.pattern.lowercase().contains(q) ||
                        g.meaning.lowercase().contains(q) ||
                        g.formation.lowercase().contains(q) ||
                        g.nuanceNote.lowercase().contains(q) ||
                        g.level.equals(q, ignoreCase = true)
                }
                .sortedWith(
                    compareByDescending<JlptGrammarPoint> { g -> g.pattern.contains(trimmed) || g.meaning.lowercase().startsWith(q) }
                        .thenBy { it.level },
                )
                .take(24)

            val vocabHits = mutableListOf<JlptVocabWord>()
            val seenWords = hashSetOf<String>()

            // 1. Curated JLPT vocabulary first
            val curatedHits = repo.jlptBundle.vocab
                .filter { v ->
                    v.word.contains(trimmed) ||
                        v.reading.contains(trimmed) ||
                        v.romaji.lowercase().contains(q) ||
                        v.meaning.lowercase().contains(q) ||
                        v.topic.lowercase().contains(q)
                }
                .sortedWith(
                    compareByDescending<JlptVocabWord> { it.word == trimmed || it.reading == trimmed || it.meaning.lowercase() == q }
                        .thenByDescending { it.word.startsWith(trimmed) || it.meaning.lowercase().startsWith(q) },
                )
            for (v in curatedHits) {
                if (vocabHits.size >= maxVocabHits) break
                if (seenWords.add(v.word)) vocabHits.add(v)
            }

            // 2. Core 2k/6k vocabulary top hits
            if (vocabHits.size < maxVocabHits) {
                val exactCore = mutableListOf<JlptVocabWord>()
                val prefixCore = mutableListOf<JlptVocabWord>()
                val partialCore = mutableListOf<JlptVocabWord>()

                for (c in repo.coreCards) {
                    val enLow = c.en.lowercase()
                    val matched = c.k.contains(trimmed) || c.ka.contains(trimmed) || enLow.contains(q)
                    if (!matched) continue
                    val lvl = levelForCoreRank(c.v)
                    val converted = repo.coreCardToJlptVocab(c, lvl)
                    when {
                        c.k == trimmed || c.ka == trimmed || enLow == q -> exactCore.add(converted)
                        c.k.startsWith(trimmed) || c.ka.startsWith(trimmed) || enLow.startsWith(q) -> prefixCore.add(converted)
                        else -> if (partialCore.size < maxVocabHits * 2) partialCore.add(converted)
                    }
                }
                for (bucket in listOf(exactCore, prefixCore, partialCore)) {
                    for (v in bucket) {
                        if (vocabHits.size >= maxVocabHits) break
                        if (seenWords.add(v.word)) vocabHits.add(v)
                    }
                    if (vocabHits.size >= maxVocabHits) break
                }
            }

            return GlobalSearchResult(
                query = trimmed,
                kanji = kanjiMatches,
                grammar = grammarMatches,
                kana = kanaMatches,
                vocab = vocabHits,
            )
        }

        private fun levelForCoreRank(rank: Int): String = when {
            rank <= 800 -> "N5"
            rank <= 1800 -> "N4"
            rank <= 3600 -> "N3"
            else -> "N2"
        }

        internal fun buildDeckSummariesFromRows(
            rows: List<DeckCountRow>,
            customDecks: List<CustomDeck>,
            settings: UserSettings,
        ): List<DeckSummary> {
            val byDeck = rows.associateBy { it.deckId }

            fun summarizeRows(id: String, title: String, subset: List<DeckCountRow>, custom: Boolean = false): DeckSummary {
                val newCap = newCapForDeck(id, settings)
                val totalCount = subset.sumOf { it.totalCount }
                val dueLearning = subset.sumOf { it.dueLearningCount }
                val learnAhead = subset.sumOf { it.learnAheadCount }
                val dueReviews = subset.sumOf { it.dueReviewCount }
                val availableNew = subset.sumOf { it.availableNewCount }
                val introducedToday = subset.sumOf { it.introducedTodayCount }
                val remainingNew = (newCap - introducedToday).coerceAtLeast(0).coerceAtMost(availableNew)
                val learningTotal = dueLearning + learnAhead
                val dueTotal = remainingNew + learningTotal + dueReviews
                return DeckSummary(
                    id = id,
                    title = title,
                    dueCount = dueTotal,
                    newCount = remainingNew,
                    totalCount = totalCount,
                    isCustom = custom,
                    learningCount = learningTotal,
                    reviewDueCount = dueReviews,
                )
            }

            val out = mutableListOf<DeckSummary>()
            out += summarizeRows("all", "All decks", rows)
            out += summarizeRows("kana", "Kana", listOfNotNull(byDeck["kana"]))
            listOf(
                "jlpt_n5" to "JLPT N5",
                "jlpt_n4" to "JLPT N4",
                "jlpt_n3" to "JLPT N3",
                "jlpt_n2" to "JLPT N2",
            ).forEach { (deckId, label) ->
                byDeck[deckId]?.let { row ->
                    out += summarizeRows(deckId, label, listOf(row))
                }
            }
            val jlptRows = rows.filter { it.deckId.startsWith("jlpt_") }
            if (jlptRows.isNotEmpty()) {
                out += summarizeRows("jlpt_all", "JLPT Enrolled", jlptRows)
            }
            out += summarizeRows("core2k6k", "Core 2k/6k", listOfNotNull(byDeck["core2k6k"]))
            customDecks.forEach { d ->
                out += summarizeRows(d.id, d.name, listOfNotNull(byDeck[d.id]), custom = true)
            }
            return out
        }
    }
}
