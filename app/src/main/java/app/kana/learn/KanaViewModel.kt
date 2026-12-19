package app.kana.learn

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kana.learn.audio.BenchoFoleySynthesizer
import app.kana.learn.audio.FoleySound
import app.kana.learn.audio.HapticComposer
import app.kana.learn.audio.HapticCue
import app.kana.learn.audio.StudioAudioPlayer
import app.kana.learn.data.ApkgImportResult
import app.kana.learn.data.BackupAndApkgImporter
import app.kana.learn.data.CurriculumRepository
import app.kana.learn.data.KanaDatabase
import app.kana.learn.engine.DiagnosticAnswer
import app.kana.learn.engine.Fsrs5Engine
import app.kana.learn.engine.GateAnswer
import app.kana.learn.engine.MasteryEngine
import app.kana.learn.engine.SessionBuilders
import app.kana.learn.model.AppUiState
import app.kana.learn.model.CardFlag
import app.kana.learn.model.CompanionId
import app.kana.learn.model.DeckSummary
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.LessonOption
import app.kana.learn.model.NavTab
import app.kana.learn.model.ReviewUiState
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsGrade
import app.kana.learn.model.SrsState
import app.kana.learn.model.StudyTrack
import app.kana.learn.model.ThemeMode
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
    internal var speedTimerJob: Job? = null

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repo = CurriculumRepository.fromAssets(application)
                seedInitialDecksIfEmpty()
            }
            refreshFromDb()
        }
    }

    private fun seedInitialDecksIfEmpty() {
        val existing = db.loadAllSrsCards()
        if (existing.isNotEmpty()) return
        val now = System.currentTimeMillis()
        val initialKana = repo.kanaCatalog.hiragana.filter { it.stage == "A" }.map { ch ->
            SrsCard(
                id = "kana_${ch.id}",
                deckId = "kana",
                state = SrsState.NEW.id,
                dueAt = now,
                frontText = ch.glyph,
                readingText = ch.romaji,
                backText = ch.romaji,
                exampleJp = ch.socratic.visualCue,
                wordAudio = ch.glyph,
            )
        }
        val initialCore = repo.coreCards.take(180).map { c ->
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
            )
        }
        db.upsertSrsCards(initialKana + initialCore)
    }

    internal fun refreshFromDb() {
        val settings = db.loadSettings()
        val mastery = db.loadAllMastery()
        val confusions = db.loadConfusions()
        val completed = db.loadCompletedUnitIds()
        val badges = db.loadUnlockedBadges()
        val stickers = db.loadUnlockedStickers()
        val allCards = db.loadAllSrsCards()
        val logs = db.loadRecentReviewLogs(2000)
        val customDecks = db.loadCustomDecks()
        val todayKey = MasteryEngine.getLocalDayKey()
        val now = System.currentTimeMillis()

        val activeDeckId = _uiState.value.reviewState.activeDeckId
        val decks = buildDeckSummaries(allCards, customDecks, settings, todayKey, now)
        val deckCards = if (activeDeckId == "all") allCards else allCards.filter { it.deckId == activeDeckId }
        val newCap = if (activeDeckId == "kana") settings.newKanaPerDay else settings.newDeckCardsPerDay
        val introducedToday = logs.count { it.dayKey == todayKey && (activeDeckId == "all" || it.deckId == activeDeckId) }
        val queue = Fsrs5Engine.selectAnkiQueue(deckCards, todayKey, newPerDay = newCap, introducedTodayCount = introducedToday, nowMs = now)
        val currentCard = queue.nextCard
        val intervalLabels = currentCard?.let { Fsrs5Engine.projectedIntervalLabels(it, now) }.orEmpty()
        val stats = Fsrs5Engine.computeReviewStats(deckCards, logs, now)

        val kanaDue = decks.firstOrNull { it.id == "kana" }?.dueCount ?: 0
        val deckDue = decks.filter { it.id != "all" && it.id != "kana" }.sumOf { it.dueCount }
        val leeches = allCards.filter { it.isLeech && it.deckId == "kana" }.map { it.id.removePrefix("kana_") }
        val gate = SessionBuilders.checkGateProgressStatus(repo, mastery, settings.katakanaUnlocked, settings.crossScriptUnlocked)
        val comp = repo.companions.firstOrNull { it.id == settings.activeCompanion } ?: repo.companions.first()

        _uiState.update { prev ->
            prev.copy(
                isLoading = false,
                settings = settings,
                companion = comp,
                completedUnitIds = completed,
                unlockedBadgeIds = badges,
                unlockedStickers = stickers,
                masteryByCharId = mastery,
                confusions = confusions,
                dueKanaCount = kanaDue,
                dueDeckCount = deckDue,
                leechCharIds = leeches,
                gateStatus = gate,
                reviewState = ReviewUiState(
                    activeDeckId = activeDeckId,
                    decks = decks,
                    currentCard = currentCard,
                    nextPeekCard = queue.peekCard,
                    isRevealed = false,
                    dueRemaining = queue.totalDue,
                    canUndo = logs.isNotEmpty(),
                    intervalLabels = intervalLabels,
                    stats = stats,
                    showStatsSheet = prev.reviewState.showStatsSheet,
                    showFurigana = prev.reviewState.showFurigana,
                ),
            )
        }
    }

    private fun buildDeckSummaries(
        cards: List<SrsCard>,
        customDecks: List<app.kana.learn.model.CustomDeck>,
        settings: UserSettings,
        todayKey: String,
        now: Long,
    ): List<DeckSummary> {
        fun summarize(id: String, title: String, list: List<SrsCard>, newCap: Int, custom: Boolean = false): DeckSummary {
            val sel = Fsrs5Engine.selectAnkiQueue(list, todayKey, newPerDay = newCap, nowMs = now)
            return DeckSummary(id, title, sel.totalDue, sel.newBatch.size, list.size, custom)
        }
        val out = mutableListOf<DeckSummary>()
        out += summarize("all", "All decks", cards, settings.newDeckCardsPerDay + settings.newKanaPerDay)
        out += summarize("kana", "Kana", cards.filter { it.deckId == "kana" }, settings.newKanaPerDay)
        val jlptCards = cards.filter { it.deckId.startsWith("jlpt_") }
        if (jlptCards.isNotEmpty()) {
            out += summarize("jlpt_all", "JLPT Enrolled", jlptCards, settings.newDeckCardsPerDay)
        }
        out += summarize("core2k6k", "Core 2k/6k", cards.filter { it.deckId == "core2k6k" }, settings.newDeckCardsPerDay)
        customDecks.forEach { d ->
            out += summarize(d.id, d.name, cards.filter { it.deckId == d.id }, settings.newDeckCardsPerDay, custom = true)
        }
        return out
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
        playFoleyAndHaptic(FoleySound.GLINT, HapticCue.SELECT)
        val updated = _uiState.value.settings.copy(
            activeTrack = track.code,
            onboardingDone = if (finishOnboarding) true else _uiState.value.settings.onboardingDone,
        )
        db.saveSettings(updated)
        refreshFromDb()
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val next = transform(_uiState.value.settings)
        db.saveSettings(next)
        refreshFromDb()
    }

    fun setShowSettings(show: Boolean) {
        if (show) playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
        _uiState.update { it.copy(showSettingsSheet = show, importStatusMessage = null, importErrorKind = null) }
    }

    fun setShowCapsules(show: Boolean) {
        if (show) playFoleyAndHaptic(FoleySound.GLINT, HapticCue.SELECT)
        _uiState.update { it.copy(showCapsuleSheet = show) }
    }

    fun openGrammarDetail(g: JlptGrammarPoint?) = _uiState.update { it.copy(activeGrammarDetail = g) }
    fun openKanjiDetail(k: JlptKanji?) = _uiState.update { it.copy(activeKanjiDetail = k) }
    fun openKanaDetail(id: String?) = _uiState.update { it.copy(activeKanaDetailId = id) }
    fun dismissDiagnosticSummary() = _uiState.update { it.copy(lastDiagnostic = null, activeTab = NavTab.PATH) }
    fun dismissMilestone() = _uiState.update { it.copy(milestoneUnlockDrawable = null, milestoneUnlockTitle = null, milestoneUnlockBody = null) }

    fun saveMnemonic(charId: String, note: String) {
        val cur = db.loadAllMastery()[charId] ?: MasteryEngine.createInitialMastery(charId)
        db.upsertMastery(cur.copy(mnemonic = note.trim()))
        playFoleyAndHaptic(FoleySound.GLINT, HapticCue.SELECT)
        refreshFromDb()
    }

    fun enrollKanjiToReview(kanji: JlptKanji) {
        val card = SrsCard(
            id = "kanji_${kanji.id}",
            deckId = "jlpt_${kanji.level}",
            state = SrsState.NEW.id,
            dueAt = System.currentTimeMillis(),
            frontText = kanji.kanji,
            readingText = (kanji.onyomi + kanji.kunyomi).joinToString(" · "),
            backText = kanji.meaning,
            exampleJp = kanji.examples.firstOrNull()?.word.orEmpty(),
            exampleReading = kanji.examples.firstOrNull()?.reading.orEmpty(),
            exampleEn = kanji.examples.firstOrNull()?.meaning.orEmpty(),
            wordAudio = kanji.examples.firstOrNull()?.audioMp3 ?: kanji.examples.firstOrNull()?.word.orEmpty(),
        )
        db.upsertSrsCard(card)
        playFoleyAndHaptic(FoleySound.PAID, HapticCue.SELECT)
        refreshFromDb()
    }

    fun enrollGrammarToReview(g: JlptGrammarPoint) {
        val ex = g.examples.firstOrNull()
        val card = SrsCard(
            id = "grammar_${g.id}",
            deckId = "jlpt_${g.level}",
            state = SrsState.NEW.id,
            dueAt = System.currentTimeMillis(),
            frontText = g.pattern,
            readingText = g.formation,
            backText = g.meaning,
            exampleJp = ex?.jp.orEmpty(),
            exampleReading = ex?.kana.orEmpty(),
            exampleEn = ex?.en.orEmpty(),
            sentenceAudio = ex?.audioMp3 ?: ex?.jp.orEmpty(),
        )
        db.upsertSrsCard(card)
        playFoleyAndHaptic(FoleySound.PAID, HapticCue.SELECT)
        refreshFromDb()
    }

    // --- Review Actions ---
    fun selectReviewDeck(deckId: String) {
        playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
        _uiState.update { it.copy(reviewState = it.reviewState.copy(activeDeckId = deckId, isRevealed = false)) }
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
        val log = Fsrs5Engine.createReviewLog(card, grade, 1800L, now, dayKey)
        val updated = Fsrs5Engine.scheduleCard(card, grade, now)
        db.insertReviewLog(log)
        db.upsertSrsCard(updated)
        if (grade == SrsGrade.AGAIN) {
            playFoleyAndHaptic(FoleySound.BUMP, HapticCue.WRONG)
        } else {
            playFoleyAndHaptic(FoleySound.PAID, HapticCue.CORRECT)
        }
        checkAndUnlockMatureBadge()
        refreshFromDb()
    }

    private fun checkAndUnlockMatureBadge() {
        val matureCount = db.loadAllSrsCards().count { it.fsrs.scheduledDays >= 21.0 }
        if (matureCount >= 100) db.unlockBadge("mature_100")
    }

    fun undoLastReview() {
        val latest = db.loadLatestReviewLog() ?: return
        val restored = Fsrs5Engine.restoreCardFromUndo(latest) ?: return
        db.upsertSrsCard(restored)
        db.deleteReviewLogById(latest.id)
        playFoleyAndHaptic(FoleySound.CARD_FLICK, HapticCue.SELECT)
        refreshFromDb()
    }

    fun buryCurrentCard() {
        val card = _uiState.value.reviewState.currentCard ?: return
        db.upsertSrsCard(Fsrs5Engine.buryCard(card, MasteryEngine.getLocalDayKey()))
        playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
        refreshFromDb()
    }

    fun suspendCurrentCard() {
        val card = _uiState.value.reviewState.currentCard ?: return
        db.upsertSrsCard(Fsrs5Engine.toggleSuspendCard(card))
        playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
        refreshFromDb()
    }

    fun setCurrentCardFlag(flag: CardFlag) {
        val card = _uiState.value.reviewState.currentCard ?: return
        db.upsertSrsCard(Fsrs5Engine.setCardFlag(card, flag))
        playFoleyAndHaptic(FoleySound.GLINT, HapticCue.TICK)
        refreshFromDb()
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
        viewModelScope.launch(Dispatchers.IO) {
            val text = runCatching {
                getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
            }.getOrNull()
            if (text.isNullOrBlank()) {
                _uiState.update { it.copy(importStatusMessage = "Empty backup file.", importErrorKind = "empty_deck") }
                return@launch
            }
            BackupAndApkgImporter.importBackupJson(db, text)
                .onSuccess {
                    withContext(Dispatchers.Main) { refreshFromDb() }
                    _uiState.update { it.copy(importStatusMessage = "Backup restored cleanly.", importErrorKind = null) }
                }
                .onFailure {
                    _uiState.update { it.copy(importStatusMessage = "Backup JSON could not be read.", importErrorKind = "corrupt_apkg") }
                }
        }
    }

    fun importApkgFromUri(uri: Uri, displayName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(importInProgress = true, importStatusMessage = null, importErrorKind = null) }
            val result = withContext(Dispatchers.IO) {
                val stream = getApplication<Application>().contentResolver.openInputStream(uri)
                    ?: return@withContext ApkgImportResult.Failure(app.kana.learn.data.ApkgErrorKind.CORRUPT_APKG, "Could not open file.")
                stream.use { BackupAndApkgImporter.importApkg(getApplication(), it, displayName, db) }
            }
            when (result) {
                is ApkgImportResult.Success -> {
                    refreshFromDb()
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
        db.clearAllProgress()
        seedInitialDecksIfEmpty()
        playFoleyAndHaptic(FoleySound.CLACK, HapticCue.HANKO)
        _uiState.update { it.copy(showSettingsSheet = false, activeLesson = null, lastDiagnostic = null) }
        refreshFromDb()
    }

    // --- Computed UI Projections ---
    fun buildTodayUnitUi(): HomeTodayUnitUi {
        val state = _uiState.value
        val track = StudyTrack.entries.firstOrNull { it.code == state.settings.activeTrack } ?: StudyTrack.KANA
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
        val track = StudyTrack.entries.firstOrNull { it.code == state.settings.activeTrack } ?: StudyTrack.KANA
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
                if (cur.finished || cur.mode != app.kana.learn.model.LessonMode.SPEED_ROUND) break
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
        audioPlayer.release()
        foley.release()
        db.close()
        super.onCleared()
    }
}
