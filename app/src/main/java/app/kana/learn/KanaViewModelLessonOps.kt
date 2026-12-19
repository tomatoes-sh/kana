package app.kana.learn

import app.kana.learn.audio.FoleySound
import app.kana.learn.audio.HapticCue
import app.kana.learn.engine.AntiSerialShuffler
import app.kana.learn.engine.DiagnosticAnswer
import app.kana.learn.engine.Fsrs5Engine
import app.kana.learn.engine.GateAnswer
import app.kana.learn.engine.MasteryEngine
import app.kana.learn.engine.MasteryUpdateInput
import app.kana.learn.engine.SessionBuilders
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonOption
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.model.ScriptType
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsState
import app.kana.learn.model.StudyTrack
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

class KanaViewModelLessonOps(private val vm: KanaViewModel) {

    fun startDiagnostic() {
        vm.diagnosticAnswers.clear()
        val session = SessionBuilders.buildDiagnosticSession(vm.repo)
            .copy(questionStartedAtMs = System.currentTimeMillis())
        vm.playFoleyAndHaptic(FoleySound.GLINT, HapticCue.SELECT)
        vm._uiState.update { it.copy(activeLesson = session, showSettingsSheet = false) }
    }

    fun startUnit(unitId: String) {
        val state = vm._uiState.value
        val kanaUnit = vm.repo.kanaUnitById[unitId]
        val session = if (kanaUnit != null) {
            val unlocked = vm.repo.kanaCatalog.hiragana.filter { it.stage == "A" }.map { it.id }.toSet() +
                state.masteryByCharId.filterValues { it.level >= 1 }.keys
            SessionBuilders.buildKanaUnitSession(
                unit = kanaUnit,
                repo = vm.repo,
                masteryMap = state.masteryByCharId,
                confusions = state.confusions,
                unlockedCharIds = unlocked,
                audioEnabled = state.settings.audioAutoPlay,
            )
        } else {
            val jlptUnit = vm.repo.jlptUnitById[unitId] ?: return
            SessionBuilders.buildJlptUnitSession(jlptUnit, vm.repo, audioEnabled = state.settings.audioAutoPlay)
        }
        vm.playFoleyAndHaptic(FoleySound.GLINT, HapticCue.SELECT)
        vm._uiState.update { it.copy(activeLesson = session.copy(questionStartedAtMs = System.currentTimeMillis())) }
    }

    fun startSpeedRound() {
        val ids = vm.repo.kanaCatalog.hiragana.filter { it.stage == "A" }.map { it.id }
        val session = SessionBuilders.buildSpeedSwipeSession(vm.repo, ids)
            .copy(questionStartedAtMs = System.currentTimeMillis())
        vm.playFoleyAndHaptic(FoleySound.CLACK, HapticCue.SELECT)
        vm._uiState.update { it.copy(activeLesson = session) }
        vm.startSpeedCountdown()
    }

    fun startLeechDrill(charId: String?) {
        val state = vm._uiState.value
        val target = charId ?: state.leechCharIds.firstOrNull() ?: state.confusions.firstOrNull()?.shownId ?: "h_nu"
        val session = SessionBuilders.buildLeechDrillSession(target, vm.repo, state.confusions, state.settings.audioAutoPlay)
            .copy(questionStartedAtMs = System.currentTimeMillis())
        vm.playFoleyAndHaptic(FoleySound.GLINT, HapticCue.SELECT)
        vm._uiState.update { it.copy(activeLesson = session, activeKanaDetailId = null) }
    }

    fun startGrammarDrill(grammarId: String) {
        val session = SessionBuilders.buildGrammarDrillSession(grammarId, vm.repo)
            .copy(questionStartedAtMs = System.currentTimeMillis())
        vm.playFoleyAndHaptic(FoleySound.GLINT, HapticCue.SELECT)
        vm._uiState.update { it.copy(activeLesson = session, activeGrammarDetail = null) }
    }

    fun startKatakanaGate(allowSkip: Boolean) {
        vm.gateAnswers.clear()
        val state = vm._uiState.value
        val session = SessionBuilders.buildKatakanaGateSession(
            repo = vm.repo,
            masteryMap = state.masteryByCharId,
            confusions = state.confusions,
            script = ScriptType.HIRAGANA,
            allowBypassReadiness = allowSkip,
        ) ?: return
        vm.playFoleyAndHaptic(FoleySound.CLACK, HapticCue.SELECT)
        vm._uiState.update { it.copy(activeLesson = session.copy(questionStartedAtMs = System.currentTimeMillis())) }
    }

    fun closeLesson() {
        vm.speedTimerJob?.cancel()
        vm.playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
        vm._uiState.update { it.copy(activeLesson = null) }
        vm.refreshFromDb()
    }

    fun updateTypedInput(txt: String) {
        vm._uiState.update { st -> st.copy(activeLesson = st.activeLesson?.copy(typedInput = txt)) }
    }

    fun submitTypedInput() {
        val session = vm._uiState.value.activeLesson ?: return
        val q = session.questions.getOrNull(session.currentIndex) ?: return
        val cleaned = session.typedInput.trim().lowercase()
        if (cleaned.isEmpty()) return
        val isCorrect = q.acceptedTypedAnswers.any { it.equals(cleaned, ignoreCase = true) }
        processAnswer(session, q, isCorrect, selectedId = cleaned, pickedGlyph = null, pickedCharId = null)
    }

    fun selectOption(option: LessonOption) {
        val session = vm._uiState.value.activeLesson ?: return
        if (session.phase != AnswerPhase.ASKING) return
        val q = session.questions.getOrNull(session.currentIndex) ?: return
        val isCorrect = option.id == q.correctOptionId
        processAnswer(session, q, isCorrect, selectedId = option.id, pickedGlyph = option.primaryText, pickedCharId = option.glyphId)
    }

    fun handleSpeedSwipe(knewIt: Boolean) {
        val session = vm._uiState.value.activeLesson ?: return
        val q = session.questions.getOrNull(session.currentIndex) ?: return
        val elapsed = (System.currentTimeMillis() - session.questionStartedAtMs).coerceAtLeast(150L)
        recordKanaMasteryAndSrs(q, knewIt, elapsed, pickedCharId = null, hadSocratic = false)
        vm.playFoleyAndHaptic(if (knewIt) FoleySound.PAID else FoleySound.BUMP, if (knewIt) HapticCue.CORRECT else HapticCue.WRONG)
        val updated = session.copy(
            correctCount = session.correctCount + if (knewIt) 1 else 0,
            wrongCount = session.wrongCount + if (knewIt) 0 else 1,
            combo = if (knewIt) session.combo + 1 else 0,
            responseTimesMs = session.responseTimesMs + elapsed,
        )
        advanceToNext(updated)
    }

    private fun processAnswer(
        session: LessonSessionState,
        q: LessonQuestion,
        correct: Boolean,
        selectedId: String,
        pickedGlyph: String?,
        pickedCharId: String?,
    ) {
        val now = System.currentTimeMillis()
        val elapsed = (now - session.questionStartedAtMs).coerceAtLeast(180L)

        // Diagnostic mode: never reveal answers mid-test
        if (session.mode == LessonMode.DIAGNOSTIC) {
            q.targetCharId?.let { cid ->
                vm.diagnosticAnswers += DiagnosticAnswer(cid, correct, elapsed, pickedCharId = if (correct) null else pickedCharId)
            }
            vm.playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
            val updated = session.copy(
                correctCount = session.correctCount + if (correct) 1 else 0,
                wrongCount = session.wrongCount + if (correct) 0 else 1,
                responseTimesMs = session.responseTimesMs + elapsed,
                typedInput = "",
            )
            advanceToNext(updated)
            return
        }

        if (session.mode == LessonMode.KATAKANA_GATE) {
            vm.gateAnswers += GateAnswer(q.id, correct, elapsed, q.heroGlyph, q.explainReading.ifBlank { q.correctOptionId })
        }

        val promptMnemonic = recordKanaMasteryAndSrs(q, correct, elapsed, pickedCharId, hadSocratic = false)

        if (correct) {
            vm.playFoleyAndHaptic(FoleySound.PAID, HapticCue.CORRECT)
            val updated = session.copy(
                phase = AnswerPhase.REVEALED_CORRECT,
                selectedOptionId = selectedId,
                correctCount = session.correctCount + 1,
                combo = session.combo + 1,
                responseTimesMs = session.responseTimesMs + elapsed,
            )
            vm._uiState.update { it.copy(activeLesson = updated) }
            return
        }

        // Wrong answer: queue a re-ask in a different format later in the same session for Kana
        vm.playFoleyAndHaptic(FoleySound.BUMP, HapticCue.WRONG)
        val questionsWithReask = maybeAppendKanaReask(session.questions, q, session.currentIndex)
        val missPair = q.heroGlyph to (q.explainReading.ifBlank { q.explainEn.ifBlank { q.correctOptionId } })
        val useSocratic = q.socraticProbe != null && q.targetCharId != null

        val nextPhase = when {
            useSocratic -> AnswerPhase.SOCRATIC_PROBE
            promptMnemonic && q.targetCharId != null -> AnswerPhase.MNEMONIC_PROMPT
            else -> AnswerPhase.REVEALED_WRONG
        }
        val updated = session.copy(
            questions = questionsWithReask,
            phase = nextPhase,
            selectedOptionId = selectedId,
            pickedCharGlyph = pickedGlyph,
            mnemonicCharId = if (promptMnemonic) q.targetCharId else null,
            wrongCount = session.wrongCount + 1,
            combo = 0,
            responseTimesMs = session.responseTimesMs + elapsed,
            missesSummary = session.missesSummary + missPair,
        )
        vm._uiState.update { it.copy(activeLesson = updated) }
    }

    private fun maybeAppendKanaReask(
        questions: List<LessonQuestion>,
        missed: LessonQuestion,
        currentIdx: Int,
    ): List<LessonQuestion> {
        val cid = missed.targetCharId ?: return questions
        if (missed.isReask) return questions
        val ch = vm.repo.kanaById[cid] ?: return questions
        val retry = SessionBuilders.buildKanaRetryQuestion(ch, missed.kind, vm.repo, vm._uiState.value.confusions)
        val insertAt = (currentIdx + 3).coerceAtMost(questions.size)
        return questions.toMutableList().apply { add(insertAt, retry) }
    }

    private fun recordKanaMasteryAndSrs(
        q: LessonQuestion,
        correct: Boolean,
        elapsedMs: Long,
        pickedCharId: String?,
        hadSocratic: Boolean,
    ): Boolean {
        val cid = q.targetCharId ?: return false
        val now = System.currentTimeMillis()
        val todayKey = MasteryEngine.getLocalDayKey(now)
        val existing = vm._uiState.value.masteryByCharId[cid] ?: MasteryEngine.createInitialMastery(cid)
        val outcome = MasteryEngine.applyOutcome(
            existing = existing,
            input = MasteryUpdateInput(
                correct = correct,
                responseMs = elapsedMs,
                format = q.kind.name.lowercase(),
                withLookalikes = q.kind in setOf(ExerciseKind.ROMAJI_TO_GLYPH, ExerciseKind.CONTRAST_PAIR, ExerciseKind.ODD_ONE_OUT),
                typed = q.kind == ExerciseKind.GLYPH_TO_ROMAJI_TYPED,
                pickedCharId = if (correct) null else pickedCharId,
                nowMs = now,
            ),
        )
        vm._uiState.update { st ->
            st.copy(masteryByCharId = st.masteryByCharId + (cid to outcome.record))
        }

        val ch = vm.repo.kanaById[cid]
        val grade = Fsrs5Engine.deriveAutoGrade(correct, elapsedMs, hadSocratic)
        vm.runDbMutation(refreshAfter = false) {
            vm.db.upsertMastery(outcome.record)
            outcome.confusionEntry?.let { vm.db.recordConfusion(it.shownId, it.pickedId, now) }

            val cardId = "kana_$cid"
            val card = vm.db.getSrsCard(cardId) ?: SrsCard(
                id = cardId,
                deckId = "kana",
                state = SrsState.NEW.id,
                dueAt = now,
                frontText = ch?.glyph ?: q.heroGlyph,
                readingText = ch?.romaji.orEmpty(),
                backText = ch?.romaji.orEmpty(),
                exampleJp = ch?.socratic?.visualCue.orEmpty(),
                wordAudio = ch?.glyph.orEmpty(),
                noteId = "note_kana_$cid",
                cardOrd = 0,
                queueOrd = vm.db.getMaxQueueOrd("kana") + 1,
            )
            vm.db.upsertSrsCard(Fsrs5Engine.scheduleCard(card, grade, now, todayDayKey = todayKey))
        }
        return outcome.shouldPromptMnemonic
    }

    fun answerSocratic(pickedCorrect: Boolean) {
        val session = vm._uiState.value.activeLesson ?: return
        vm.playFoleyAndHaptic(if (pickedCorrect) FoleySound.GLINT else FoleySound.TICK, HapticCue.SELECT)
        vm._uiState.update {
            it.copy(
                activeLesson = session.copy(
                    phase = AnswerPhase.REVEALED_WRONG,
                    socraticPickedCorrect = pickedCorrect,
                ),
            )
        }
    }

    fun continueAfterReveal() {
        val session = vm._uiState.value.activeLesson ?: return
        if (session.phase == AnswerPhase.REVEALED_WRONG && session.mnemonicCharId != null) {
            vm._uiState.update { it.copy(activeLesson = session.copy(phase = AnswerPhase.MNEMONIC_PROMPT)) }
            return
        }
        vm.playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
        advanceToNext(session)
    }

    fun updateMnemonicDraft(txt: String) {
        vm._uiState.update { st -> st.copy(activeLesson = st.activeLesson?.copy(mnemonicDraft = txt)) }
    }

    fun saveMnemonicInLesson(charId: String, note: String) {
        vm.saveMnemonic(charId, note)
        val session = vm._uiState.value.activeLesson ?: return
        advanceToNext(session.copy(mnemonicCharId = null, mnemonicDraft = ""))
    }

    fun skipMnemonicInLesson() {
        val session = vm._uiState.value.activeLesson ?: return
        advanceToNext(session.copy(mnemonicCharId = null, mnemonicDraft = ""))
    }

    private fun advanceToNext(session: LessonSessionState) {
        val nextIdx = session.currentIndex + 1
        if (nextIdx >= session.questions.size) {
            finishLesson(session)
        } else {
            vm._uiState.update {
                it.copy(
                    activeLesson = session.copy(
                        currentIndex = nextIdx,
                        phase = AnswerPhase.ASKING,
                        selectedOptionId = null,
                        pickedCharGlyph = null,
                        typedInput = "",
                        socraticPickedCorrect = null,
                        mnemonicCharId = null,
                        mnemonicDraft = "",
                        questionStartedAtMs = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }

    fun finishLesson(session: LessonSessionState) {
        vm.speedTimerJob?.cancel()
        val now = System.currentTimeMillis()
        val todayKey = MasteryEngine.getLocalDayKey(now)

        if (session.mode == LessonMode.DIAGNOSTIC) {
            val answersCopy = vm.diagnosticAnswers.toList()
            vm.runDbSuspend {
                val outcome = withContext(Dispatchers.IO) {
                    val result = SessionBuilders.computeDiagnosticSummary(answersCopy, vm.db.loadAllMastery(), now)
                    vm.db.upsertMasteryBatch(result.updatedMastery.values.toList())
                    result.confusionEntries.forEach { vm.db.recordConfusion(it.shownId, it.pickedId, now) }
                    val settings = vm.db.loadSettings().copy(onboardingDone = true)
                    vm.db.saveSettings(settings)
                    result
                }
                vm.playFoleyAndHaptic(FoleySound.LANDED, HapticCue.COMPLETE)
                vm._uiState.update { it.copy(activeLesson = null, lastDiagnostic = outcome.summary) }
                vm.refreshFromDbLocked()
            }
            return
        }

        val gateAnswersCopy = vm.gateAnswers.toList()
        vm.runDbSuspend {
            val summary = withContext(Dispatchers.IO) {
                val unlockedBadges = mutableListOf<String>()
                val existingBadges = vm.db.loadUnlockedBadges()
                fun earnBadge(id: String) {
                    if (id !in existingBadges && id !in unlockedBadges) {
                        vm.db.unlockBadge(id, now)
                        unlockedBadges += id
                    }
                }

                var gatePassed: Boolean? = null
                var milestoneDrawable: String? = null
                var milestoneTitle: String? = null
                var milestoneBody: String? = null

                if (session.mode == LessonMode.KATAKANA_GATE) {
                    val eval = SessionBuilders.evaluateGateSession(gateAnswersCopy)
                    gatePassed = eval.passed
                    if (eval.passed) {
                        val cur = vm.db.loadSettings()
                        vm.db.saveSettings(cur.copy(katakanaUnlocked = true))
                        earnBadge("hiragana_gate")
                        milestoneDrawable = KanaAssets.UNLOCK_KATAKANA
                        milestoneTitle = "Katakana Gate Open"
                        milestoneBody = "${eval.scorePct.toInt()}% at ${String.format(Locale.US, "%.1fs", eval.medianMs / 1000.0)} median. Katakana units are now unlocked."
                    }
                }

                val enrolledLabels = mutableListOf<Pair<String, String>>()
                var completedTrackCode: String? = null
                session.unitId?.let { uid ->
                    vm.db.markUnitCompleted(uid, now)
                    earnBadge("first_hanko")

                    vm.repo.kanaUnitById[uid]?.let { ku ->
                        completedTrackCode = StudyTrack.KANA.code
                        val practicedIds = (ku.charIds + session.questions.mapNotNull { it.targetCharId }).distinct()
                        val practicedChars = practicedIds.mapNotNull { vm.repo.kanaById[it] }
                        val shuffled = AntiSerialShuffler.antiSerialShuffle(practicedChars)
                        val baseOrd = vm.db.getMaxQueueOrd("kana") + 1
                        val kanaCards = shuffled.mapIndexed { idx, ch ->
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
                                noteId = "note_kana_${ch.id}",
                                cardOrd = 0,
                                queueOrd = baseOrd + idx,
                            )
                        }
                        vm.db.insertSrsCardsIgnore(kanaCards)
                        kanaCards.forEach { c -> enrolledLabels += (c.frontText to c.backText) }
                    }

                    vm.repo.jlptUnitById[uid]?.let { ju ->
                        completedTrackCode = ju.level
                        val deckId = "jlpt_${ju.level.lowercase()}"
                        val baseOrd = vm.db.getMaxQueueOrd(deckId) + 1
                        val rawCards = SessionBuilders.enrollCardsForJlptUnit(ju, vm.repo, now)
                        val enrichedCards = rawCards.mapIndexed { idx, card ->
                            val noteId = when {
                                card.id in vm.repo.kanjiById -> "note_kanji_${card.id}"
                                card.id in vm.repo.grammarById -> "note_grammar_${card.id}"
                                card.id in vm.repo.vocabById -> "note_vocab_${card.id}"
                                else -> "note_vocab_${card.id}"
                            }
                            card.copy(
                                noteId = noteId,
                                cardOrd = 0,
                                queueOrd = baseOrd + idx,
                            )
                        }
                        vm.db.insertSrsCardsIgnore(enrichedCards)
                        enrichedCards.forEach { c -> enrolledLabels += (c.frontText to c.backText) }
                    }
                }

                val sticker = KanaAssets.stickerForChapter(session.chapterIndex)
                val hadSticker = sticker in vm.db.loadUnlockedStickers()
                if (!hadSticker && session.unitId != null) vm.db.unlockSticker(sticker, now)

                val medianMs = MasteryEngine.computeMedian(session.responseTimesMs) ?: 0L
                if (medianMs in 1L..1999L && session.wrongCount == 0) earnBadge("sub_2s")
                if (session.mode == LessonMode.LEECH_DRILL && session.wrongCount == 0) earnBadge("leech_tamer")
                if (session.mode == LessonMode.KANA_UNIT && session.wrongCount == 0) earnBadge("lookalike_sniper")

                // Streak, daily sessions, and Daruma eye progression
                val curSettings = vm.db.loadSettings()
                val sameDay = curSettings.sessionsTodayKey == todayKey
                val nextStreak = when {
                    curSettings.lastStudyDay == todayKey -> curSettings.streakDays.coerceAtLeast(1)
                    else -> curSettings.streakDays + 1
                }
                if (nextStreak >= 3) earnBadge("streak_3")
                if (nextStreak >= 7) earnBadge("streak_7")
                val earnedXp = session.correctCount * 10 + 25

                val completedIds = vm.db.loadCompletedUnitIds()
                val nextDarumaEyes = curSettings.darumaEyesByTrack.toMutableMap()
                completedTrackCode?.let { trackCode ->
                    val trackUnitIds = if (trackCode == StudyTrack.KANA.code) {
                        vm.repo.kanaCatalog.pathUnits.map { it.id }
                    } else {
                        vm.repo.jlptUnitsByLevel[trackCode].orEmpty().map { it.id }
                    }
                    val allDone = trackUnitIds.isNotEmpty() && trackUnitIds.all { it in completedIds }
                    val existingEyes = nextDarumaEyes[trackCode] ?: 0
                    nextDarumaEyes[trackCode] = when {
                        allDone -> 2
                        existingEyes < 1 -> 1
                        else -> existingEyes
                    }
                }

                vm.db.saveSettings(
                    curSettings.copy(
                        streakDays = nextStreak,
                        lastStudyDay = todayKey,
                        sessionsToday = if (sameDay) curSettings.sessionsToday + 1 else 1,
                        sessionsTodayKey = todayKey,
                        totalXp = curSettings.totalXp + earnedXp,
                        darumaEyesByTrack = nextDarumaEyes,
                    ),
                )

                FinishLessonResult(
                    gatePassed = gatePassed,
                    unlockedBadges = unlockedBadges,
                    newSticker = if (!hadSticker && session.unitId != null) sticker else null,
                    enrolledLabels = enrolledLabels,
                    milestoneDrawable = milestoneDrawable,
                    milestoneTitle = milestoneTitle,
                    milestoneBody = milestoneBody,
                )
            }

            vm.playFoleyAndHaptic(FoleySound.HANKO, HapticCue.HANKO)
            vm.playFoleyAndHaptic(FoleySound.LANDED, HapticCue.COMPLETE)

            vm._uiState.update {
                it.copy(
                    activeLesson = session.copy(
                        finished = true,
                        gatePassed = summary.gatePassed,
                        newlyUnlockedBadgeIds = summary.unlockedBadges,
                        newlyUnlockedSticker = summary.newSticker,
                        enrolledCardLabels = summary.enrolledLabels,
                    ),
                    milestoneUnlockDrawable = summary.milestoneDrawable,
                    milestoneUnlockTitle = summary.milestoneTitle,
                    milestoneUnlockBody = summary.milestoneBody,
                )
            }
            vm.refreshFromDbLocked()
        }
    }

    private data class FinishLessonResult(
        val gatePassed: Boolean?,
        val unlockedBadges: List<String>,
        val newSticker: String?,
        val enrolledLabels: List<Pair<String, String>>,
        val milestoneDrawable: String?,
        val milestoneTitle: String?,
        val milestoneBody: String?,
    )
}
