package app.kana.learn

import app.kana.learn.audio.FoleySound
import app.kana.learn.audio.HapticCue
import app.kana.learn.data.CurriculumRepository
import app.kana.learn.engine.DiagnosticAnswer
import app.kana.learn.engine.Fsrs5Engine
import app.kana.learn.engine.GateAnswer
import app.kana.learn.engine.JlptQuestionFactory
import app.kana.learn.engine.JlptSessionBuilder
import app.kana.learn.engine.KanaQuestionFactory
import app.kana.learn.engine.KanaSessionBuilder
import app.kana.learn.engine.MasteryEngine
import app.kana.learn.engine.MasteryUpdateInput
import app.kana.learn.engine.SessionBuilders
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.ConfusionEntry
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
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

data class AdaptiveStepOutcome(
    val questions: List<LessonQuestion>,
    val nextCombo: Int,
    val nextMaxCombo: Int,
    val reaskInserted: Boolean,
    val nextReaskCount: Int,
    val wasSlowHesitation: Boolean,
)

/**
 * Pure intraday adaptive re-queue and combo tracker used by [KanaViewModelLessonOps].
 * Resets `comboStreak = 0` and inserts a fresh-format retry question 3 slots ahead on
 * any wrong answer OR slow recall (`> 4000ms`) on timed single-item recall prompts,
 * capped at [MAX_SESSION_REASKS] so sessions stay snappy and never loop infinitely.
 */
object IntradayAdaptiveEngine {
    const val SLOW_RECALL_THRESHOLD_MS = 4000L
    const val MAX_SESSION_REASKS = 4
    const val REASK_SLOT_OFFSET = 3

    private val UNTIMED_KINDS = setOf(
        ExerciseKind.STUDY_INTRO,
        ExerciseKind.JLPT_READING_PASSAGE,
        ExerciseKind.PAIR_MATCH_4X2,
        ExerciseKind.SENTENCE_BUILD,
        ExerciseKind.STROKE_TRACE,
    )

    fun isTimedRecallKind(kind: ExerciseKind): Boolean = kind !in UNTIMED_KINDS

    fun applyAnswerAdaptively(
        session: LessonSessionState,
        question: LessonQuestion,
        correct: Boolean,
        elapsedMs: Long,
        usedHint: Boolean,
        repo: CurriculumRepository,
        confusions: List<ConfusionEntry> = emptyList(),
        audioEnabled: Boolean = true,
        rng: Random = Random.Default,
    ): AdaptiveStepOutcome {
        val slowHesitation = correct &&
            elapsedMs > SLOW_RECALL_THRESHOLD_MS &&
            isTimedRecallKind(question.kind)

        val resetCombo = !correct || slowHesitation || usedHint
        val currentCombo = maxOf(session.comboStreak, session.combo)
        val nextCombo = if (resetCombo) 0 else currentCombo + 1
        val nextMaxCombo = maxOf(session.maxCombo, nextCombo)

        val allowReask = session.mode != LessonMode.DIAGNOSTIC &&
            session.mode != LessonMode.KATAKANA_GATE &&
            session.mode != LessonMode.SPEED_ROUND &&
            !question.isReask &&
            session.reaskCount < MAX_SESSION_REASKS &&
            (!correct || slowHesitation)

        if (!allowReask) {
            return AdaptiveStepOutcome(
                questions = session.questions,
                nextCombo = nextCombo,
                nextMaxCombo = nextMaxCombo,
                reaskInserted = false,
                nextReaskCount = session.reaskCount,
                wasSlowHesitation = slowHesitation,
            )
        }

        val retryQuestion = buildFreshFormatRetry(question, repo, confusions, audioEnabled, rng)
            ?: return AdaptiveStepOutcome(
                questions = session.questions,
                nextCombo = nextCombo,
                nextMaxCombo = nextMaxCombo,
                reaskInserted = false,
                nextReaskCount = session.reaskCount,
                wasSlowHesitation = slowHesitation,
            )

        val insertAt = (session.currentIndex + REASK_SLOT_OFFSET).coerceAtMost(session.questions.size)
        val updatedQuestions = session.questions.toMutableList().apply { add(insertAt, retryQuestion) }
        return AdaptiveStepOutcome(
            questions = updatedQuestions,
            nextCombo = nextCombo,
            nextMaxCombo = nextMaxCombo,
            reaskInserted = true,
            nextReaskCount = session.reaskCount + 1,
            wasSlowHesitation = slowHesitation,
        )
    }

    private fun buildFreshFormatRetry(
        question: LessonQuestion,
        repo: CurriculumRepository,
        confusions: List<ConfusionEntry>,
        audioEnabled: Boolean,
        rng: Random,
    ): LessonQuestion? {
        val cid = question.targetCharId
        if (cid != null) {
            val ch = repo.kanaById[cid] ?: return null
            return KanaQuestionFactory.buildRetryQuestion(ch, question.kind, repo, confusions, rng)
        }
        return JlptQuestionFactory.buildRetryQuestion(question, repo, audioEnabled, rng)
    }
}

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
            KanaSessionBuilder.buildUnitSession(
                unit = kanaUnit,
                repo = vm.repo,
                masteryMap = state.masteryByCharId,
                confusions = state.confusions,
                unlockedCharIds = unlocked,
                audioEnabled = state.settings.audioAutoPlay,
            )
        } else {
            val jlptUnit = vm.repo.jlptUnitById[unitId] ?: return
            val earlierCompletedUnits = vm.repo.jlptUnitsByLevel[jlptUnit.level]
                .orEmpty()
                .filter { it.index < jlptUnit.index && it.id in state.completedUnitIds }
            val earlierIds = earlierCompletedUnits.flatMap { u -> u.vocabIds + u.kanjiIds + u.grammarIds }
            val knownIds = vm.enrolledJlptItemIds + earlierIds +
                if (jlptUnit.id in state.completedUnitIds) {
                    (jlptUnit.vocabIds + jlptUnit.kanjiIds + jlptUnit.grammarIds)
                } else {
                    emptyList()
                }
            val weakFromDb = vm.weakJlptItemIdsByLevel[jlptUnit.level].orEmpty()
            val spiralIds = (weakFromDb + earlierIds.reversed()).distinct()
            JlptSessionBuilder.buildUnitSession(
                unit = jlptUnit,
                repo = vm.repo,
                audioEnabled = state.settings.audioAutoPlay,
                knownItemIds = knownIds,
                spiralReviewItemIds = spiralIds,
            )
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

    /**
     * Advances past an Anki Encoding Card (`STUDY_INTRO`) with zero penalty and no combo loss.
     */
    fun acknowledgeStudyIntro() {
        val session = vm._uiState.value.activeLesson ?: return
        val q = session.questions.getOrNull(session.currentIndex) ?: return
        if (q.kind != ExerciseKind.STUDY_INTRO) return
        vm.playFoleyAndHaptic(FoleySound.CARD_FLICK, HapticCue.TICK)
        advanceToNext(session)
    }

    /**
     * Records that the learner tapped the optional `[ふ]` Furigana reading hint on the
     * current question, capping automatic FSRS grading at `SrsGrade.HARD`.
     */
    fun markHintUsed() {
        vm._uiState.update { st ->
            val cur = st.activeLesson ?: return@update st
            if (cur.usedHintOnCurrent) st else st.copy(activeLesson = cur.copy(usedHintOnCurrent = true))
        }
    }

    /**
     * Completes a rapid 4x2 Tap-to-Match (`PAIR_MATCH_4X2`) prompt.
     */
    fun completePairMatch(mistakes: Int = 0) {
        val session = vm._uiState.value.activeLesson ?: return
        val q = session.questions.getOrNull(session.currentIndex) ?: return
        if (q.kind != ExerciseKind.PAIR_MATCH_4X2 || session.phase != AnswerPhase.ASKING) return
        val elapsed = (System.currentTimeMillis() - session.questionStartedAtMs).coerceAtLeast(300L)
        val clean = mistakes <= 0
        vm.playFoleyAndHaptic(if (clean) FoleySound.PAID else FoleySound.GLINT, HapticCue.CORRECT)
        val nextCombo = if (clean) maxOf(session.comboStreak, session.combo) + 1 else 0
        val nextMaxCombo = maxOf(session.maxCombo, nextCombo)
        val updated = session.copy(
            phase = AnswerPhase.REVEALED_CORRECT,
            correctCount = session.correctCount + 1,
            wrongCount = session.wrongCount + if (clean) 0 else 1,
            combo = nextCombo,
            comboStreak = nextCombo,
            maxCombo = nextMaxCombo,
            pairMatchMistakes = mistakes,
            responseTimesMs = session.responseTimesMs + elapsed,
        )
        vm._uiState.update { it.copy(activeLesson = updated) }
    }

    fun tapSentenceTile(tile: String) {
        vm._uiState.update { st ->
            val cur = st.activeLesson ?: return@update st
            if (cur.phase != AnswerPhase.ASKING) return@update st
            vm.playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
            st.copy(activeLesson = cur.copy(assembledTiles = cur.assembledTiles + tile))
        }
    }

    fun removeSentenceTile(index: Int) {
        vm._uiState.update { st ->
            val cur = st.activeLesson ?: return@update st
            if (cur.phase != AnswerPhase.ASKING || index !in cur.assembledTiles.indices) return@update st
            val next = cur.assembledTiles.toMutableList().apply { removeAt(index) }
            st.copy(activeLesson = cur.copy(assembledTiles = next))
        }
    }

    fun clearSentenceTiles() {
        vm._uiState.update { st ->
            val cur = st.activeLesson ?: return@update st
            if (cur.phase != AnswerPhase.ASKING) return@update st
            st.copy(activeLesson = cur.copy(assembledTiles = emptyList()))
        }
    }

    fun submitSentenceBuild() {
        val session = vm._uiState.value.activeLesson ?: return
        if (session.phase != AnswerPhase.ASKING) return
        val q = session.questions.getOrNull(session.currentIndex) ?: return
        if (q.kind != ExerciseKind.SENTENCE_BUILD || session.assembledTiles.isEmpty()) return
        val built = session.assembledTiles.joinToString("")
        val expected = q.expectedTileOrder.joinToString("").ifBlank { q.correctOptionId }
        val isCorrect = built == expected
        processAnswer(session, q, isCorrect, selectedId = built, pickedGlyph = null, pickedCharId = null)
    }

    fun completeStrokeTrace(passed: Boolean = true) {
        val session = vm._uiState.value.activeLesson ?: return
        if (session.phase != AnswerPhase.ASKING) return
        val q = session.questions.getOrNull(session.currentIndex) ?: return
        if (q.kind != ExerciseKind.STROKE_TRACE) return
        processAnswer(session, q, passed, selectedId = if (passed) "traced" else "missed_trace", pickedGlyph = null, pickedCharId = null)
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
        if (q.kind == ExerciseKind.STUDY_INTRO) {
            acknowledgeStudyIntro()
            return
        }
        val isCorrect = option.id == q.correctOptionId
        processAnswer(session, q, isCorrect, selectedId = option.id, pickedGlyph = option.primaryText, pickedCharId = option.glyphId)
    }

    fun handleSpeedSwipe(knewIt: Boolean) {
        val session = vm._uiState.value.activeLesson ?: return
        val q = session.questions.getOrNull(session.currentIndex) ?: return
        val elapsed = (System.currentTimeMillis() - session.questionStartedAtMs).coerceAtLeast(150L)
        recordKanaMasteryAndSrs(q, knewIt, elapsed, pickedCharId = null, hadSocratic = false, usedHint = session.usedHintOnCurrent)
        vm.playFoleyAndHaptic(if (knewIt) FoleySound.PAID else FoleySound.BUMP, if (knewIt) HapticCue.CORRECT else HapticCue.WRONG)
        val nextCombo = if (knewIt) maxOf(session.comboStreak, session.combo) + 1 else 0
        val updated = session.copy(
            correctCount = session.correctCount + if (knewIt) 1 else 0,
            wrongCount = session.wrongCount + if (knewIt) 0 else 1,
            combo = nextCombo,
            comboStreak = nextCombo,
            maxCombo = maxOf(session.maxCombo, nextCombo),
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

        val promptMnemonic = recordKanaMasteryAndSrs(
            q = q,
            correct = correct,
            elapsedMs = elapsed,
            pickedCharId = pickedCharId,
            hadSocratic = false,
            usedHint = session.usedHintOnCurrent,
        )
        if (q.targetCharId == null && q.sourceItemId != null) {
            recordJlptItemSrsIfEnrolled(q, correct, elapsed, usedHint = session.usedHintOnCurrent)
        }

        val adaptive = IntradayAdaptiveEngine.applyAnswerAdaptively(
            session = session,
            question = q,
            correct = correct,
            elapsedMs = elapsed,
            usedHint = session.usedHintOnCurrent,
            repo = vm.repo,
            confusions = vm._uiState.value.confusions,
            audioEnabled = vm._uiState.value.settings.audioAutoPlay,
        )

        if (correct) {
            vm.playFoleyAndHaptic(FoleySound.PAID, HapticCue.CORRECT)
            val updated = session.copy(
                questions = adaptive.questions,
                phase = AnswerPhase.REVEALED_CORRECT,
                selectedOptionId = selectedId,
                correctCount = session.correctCount + 1,
                combo = adaptive.nextCombo,
                comboStreak = adaptive.nextCombo,
                maxCombo = adaptive.nextMaxCombo,
                reaskCount = adaptive.nextReaskCount,
                responseTimesMs = session.responseTimesMs + elapsed,
            )
            vm._uiState.update { it.copy(activeLesson = updated) }
            return
        }

        // Wrong answer: show Kana Lookalike Socratic ONLY for true Kana lookalike prompts;
        // JLPT items go cleanly to REVEALED_WRONG with structured breakdown fields.
        vm.playFoleyAndHaptic(FoleySound.BUMP, HapticCue.WRONG)
        val missFront = q.targetWord.ifBlank { q.heroGlyph.ifBlank { q.explainJp } }
        val missBack = q.targetMeaning.ifBlank { q.explainReading.ifBlank { q.explainEn.ifBlank { q.correctOptionId } } }
        val missPair = missFront to missBack
        val useSocratic = q.isKanaLookalike && q.socraticProbe != null && q.targetCharId != null

        val nextPhase = when {
            useSocratic -> AnswerPhase.SOCRATIC_PROBE
            promptMnemonic && q.targetCharId != null -> AnswerPhase.MNEMONIC_PROMPT
            else -> AnswerPhase.REVEALED_WRONG
        }
        val updated = session.copy(
            questions = adaptive.questions,
            phase = nextPhase,
            selectedOptionId = selectedId,
            pickedCharGlyph = if (q.isKanaLookalike) pickedGlyph else null,
            mnemonicCharId = if (promptMnemonic) q.targetCharId else null,
            wrongCount = session.wrongCount + 1,
            combo = adaptive.nextCombo,
            comboStreak = adaptive.nextCombo,
            maxCombo = adaptive.nextMaxCombo,
            reaskCount = adaptive.nextReaskCount,
            responseTimesMs = session.responseTimesMs + elapsed,
            missesSummary = session.missesSummary + missPair,
        )
        vm._uiState.update { it.copy(activeLesson = updated) }
    }

    private fun recordKanaMasteryAndSrs(
        q: LessonQuestion,
        correct: Boolean,
        elapsedMs: Long,
        pickedCharId: String?,
        hadSocratic: Boolean,
        usedHint: Boolean,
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
                withLookalikes = q.kind in setOf(
                    ExerciseKind.ROMAJI_TO_GLYPH,
                    ExerciseKind.CONTRAST_PAIR,
                    ExerciseKind.ODD_ONE_OUT,
                    ExerciseKind.STROKE_TRACE,
                ),
                typed = q.kind == ExerciseKind.GLYPH_TO_ROMAJI_TYPED,
                pickedCharId = if (correct) null else pickedCharId,
                nowMs = now,
            ),
        )
        vm._uiState.update { st ->
            st.copy(masteryByCharId = st.masteryByCharId + (cid to outcome.record))
        }

        val ch = vm.repo.kanaById[cid]
        val grade = Fsrs5Engine.deriveAutoGrade(correct, elapsedMs, hadSocraticHelp = hadSocratic, usedHint = usedHint)
        val isProductionPrompt = q.kind in setOf(
            ExerciseKind.ROMAJI_TO_GLYPH,
            ExerciseKind.AUDIO_TO_GLYPH,
            ExerciseKind.STROKE_TRACE,
        )
        vm.runDbMutation(refreshAfter = false) {
            vm.db.upsertMastery(outcome.record)
            outcome.confusionEntry?.let { vm.db.recordConfusion(it.shownId, it.pickedId, now) }

            val recId = "kana_${cid}::rec"
            val prodId = "kana_${cid}::prod"
            val legacyId = "kana_$cid"
            val preferredId = if (isProductionPrompt) prodId else recId
            val existingCard = vm.db.getSrsCard(preferredId)
                ?: vm.db.getSrsCard(recId)
                ?: vm.db.getSrsCard(legacyId)

            val card = existingCard ?: run {
                val baseOrd = vm.db.getMaxQueueOrd("kana") + 1
                val pair = KanaSessionBuilder.enrollCardsForKanaUnit(
                    practicedCharIds = listOf(cid),
                    repo = vm.repo,
                    baseQueueOrd = baseOrd,
                    nowMs = now,
                )
                if (pair.isNotEmpty()) vm.db.insertSrsCardsIgnore(pair)
                pair.firstOrNull { it.id == preferredId } ?: pair.firstOrNull() ?: SrsCard(
                    id = recId,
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
                    queueOrd = baseOrd,
                )
            }
            val updated = Fsrs5Engine.scheduleCard(card, grade, now, todayDayKey = todayKey)
            vm.db.upsertSrsCard(updated)
            if (updated.noteId.isNotBlank()) {
                vm.db.burySiblingsForNote(updated.noteId, updated.id, todayKey)
            }
        }
        return outcome.shouldPromptMnemonic
    }

    private fun recordJlptItemSrsIfEnrolled(
        q: LessonQuestion,
        correct: Boolean,
        elapsedMs: Long,
        usedHint: Boolean,
    ) {
        val itemId = q.sourceItemId ?: return
        val now = System.currentTimeMillis()
        val todayKey = MasteryEngine.getLocalDayKey(now)
        val grade = Fsrs5Engine.deriveAutoGrade(correct, elapsedMs, hadSocraticHelp = false, usedHint = usedHint)
        val isProd = q.kind in setOf(ExerciseKind.SENTENCE_BUILD, ExerciseKind.JLPT_VOCAB_AUDIO)
        vm.runDbMutation(refreshAfter = false) {
            val preferred = if (isProd) "${itemId}::prod" else "${itemId}::rec"
            val card = vm.db.getSrsCard(preferred)
                ?: vm.db.getSrsCard("${itemId}::rec")
                ?: vm.db.getSrsCard(itemId)
                ?: return@runDbMutation
            val updated = Fsrs5Engine.scheduleCard(card, grade, now, todayDayKey = todayKey)
            vm.db.upsertSrsCard(updated)
            if (updated.noteId.isNotBlank()) {
                vm.db.burySiblingsForNote(updated.noteId, updated.id, todayKey)
            }
        }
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
                        usedHintOnCurrent = false,
                        assembledTiles = emptyList(),
                        matchedPairKeys = emptySet(),
                        pairMatchMistakes = 0,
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
                        val baseOrd = vm.db.getMaxQueueOrd("kana") + 1
                        val kanaSiblingCards = KanaSessionBuilder.enrollCardsForKanaUnit(
                            practicedCharIds = practicedIds,
                            repo = vm.repo,
                            baseQueueOrd = baseOrd,
                            nowMs = now,
                        )
                        vm.db.insertSrsCardsIgnore(kanaSiblingCards)
                        kanaSiblingCards
                            .filter { !it.isProductionCard }
                            .forEach { c -> enrolledLabels += (c.frontText to c.backText) }
                    }

                    vm.repo.jlptUnitById[uid]?.let { ju ->
                        completedTrackCode = ju.level
                        val deckId = "jlpt_${ju.level.lowercase()}"
                        val baseOrd = vm.db.getMaxQueueOrd(deckId) + 1
                        val siblingCards = JlptSessionBuilder.enrollCardsForJlptUnit(
                            unit = ju,
                            repo = vm.repo,
                            nowMs = now,
                            baseQueueOrd = baseOrd,
                        )
                        vm.db.insertSrsCardsIgnore(siblingCards)
                        siblingCards
                            .filter { !it.isProductionCard }
                            .forEach { c -> enrolledLabels += (c.frontText to c.backText) }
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
