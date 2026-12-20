package app.kana.learn.engine

import app.kana.learn.data.CurriculumRepository
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.DiagnosticSummary
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.HomeUnitPreviewItem
import app.kana.learn.model.KanaChar
import app.kana.learn.model.KanaPathUnit
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.ScriptType
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsState
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class DiagnosticAnswer(
    val charId: String,
    val correct: Boolean,
    val responseMs: Long,
    val pickedCharId: String? = null,
    val withLookalikes: Boolean = true,
)

data class DiagnosticOutcome(
    val summary: DiagnosticSummary,
    val updatedMastery: Map<String, MasteryRecord>,
    val confusionEntries: List<ConfusionEntry>,
)

data class GateAnswer(
    val questionId: String,
    val correct: Boolean,
    val responseMs: Long,
    val promptGlyph: String,
    val expectedReading: String,
)

object KanaSessionBuilder {
    private val SEEDED_DIAGNOSTIC_IDS = listOf(
        "h_nu", "h_me",
        "h_wa", "h_re", "h_ne",
        "h_ru", "h_ro",
        "h_ha", "h_ho", "h_ma",
        "h_ki", "h_sa", "h_chi",
        "h_i", "h_ri",
        "h_a", "h_o",
        "h_ko", "h_ni",
        "h_ta", "h_na",
        "h_su", "h_mu",
        "h_shi", "h_tsu",
    )

    fun buildQuestionForChar(
        char: KanaChar,
        kind: ExerciseKind,
        repo: CurriculumRepository,
        confusions: List<ConfusionEntry> = emptyList(),
        priorityDistractorIds: List<String> = emptyList(),
        promptLabelOverride: String? = null,
        isReask: Boolean = false,
        rng: Random = Random.Default,
    ): LessonQuestion = KanaQuestionFactory.buildQuestionForChar(
        char, kind, repo, confusions, priorityDistractorIds, promptLabelOverride, isReask, rng,
    )

    fun buildRetryQuestion(
        char: KanaChar,
        previousKind: ExerciseKind,
        repo: CurriculumRepository,
        confusions: List<ConfusionEntry>,
        rng: Random = Random.Default,
    ): LessonQuestion = KanaQuestionFactory.buildRetryQuestion(char, previousKind, repo, confusions, rng)

    fun buildDiagnosticSession(
        repo: CurriculumRepository,
        rng: Random = Random.Default,
    ): LessonSessionState {
        val stageA = repo.getKanaByScript(ScriptType.HIRAGANA.id, setOf("A"))
        val seededSet = SEEDED_DIAGNOSTIC_IDS.toSet()
        val seededChars = SEEDED_DIAGNOSTIC_IDS.mapNotNull { repo.kanaById[it] }
        val needed = max(0, 30 - seededChars.size)
        val extras = AntiSerialShuffler.fisherYates(stageA.filter { it.id !in seededSet }, rng).take(needed)
        val ordered = AntiSerialShuffler.antiSerialShuffle(seededChars + extras, rng)

        val questions = ordered.mapIndexed { idx, char ->
            val kind = if (idx % 2 == 0) ExerciseKind.ROMAJI_TO_GLYPH else ExerciseKind.GLYPH_TO_ROMAJI
            KanaQuestionFactory.buildQuestionForChar(char, kind, repo, rng = rng)
        }
        return LessonSessionState(
            mode = LessonMode.DIAGNOSTIC,
            title = "Kana diagnostic",
            subtitle = "30 shuffled prompts with no mid-test hints",
            questions = questions,
        )
    }

    fun computeDiagnosticSummary(
        answers: List<DiagnosticAnswer>,
        existingMastery: Map<String, MasteryRecord>,
        nowMs: Long = System.currentTimeMillis(),
    ): DiagnosticOutcome {
        val updated = existingMastery.toMutableMap()
        var confusions = emptyList<ConfusionEntry>()
        var correctCount = 0

        for (ans in answers) {
            if (ans.correct) correctCount += 1
            val prev = updated[ans.charId] ?: MasteryEngine.createInitialMastery(ans.charId)
            updated[ans.charId] = MasteryEngine.applyDiagnosticPlacement(
                existing = prev,
                correct = ans.correct,
                responseMs = ans.responseMs,
                withLookalikes = ans.withLookalikes,
                nowMs = nowMs,
            )
            if (!ans.correct && ans.pickedCharId != null && ans.pickedCharId != ans.charId) {
                confusions = MasteryEngine.recordConfusionInList(confusions, ans.charId, ans.pickedCharId, nowMs)
            }
        }

        val levelCounts = linkedMapOf(0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0, 5 to 0)
        answers.map { it.charId }.distinct().forEach { id ->
            val lvl = updated[id]?.level ?: 0
            levelCounts[lvl] = (levelCounts[lvl] ?: 0) + 1
        }

        val ranked = confusions.map { Triple(it.shownId, it.pickedId, it.count) }
        val medianMs = MasteryEngine.computeMedian(answers.map { it.responseMs }) ?: 0L
        return DiagnosticOutcome(
            summary = DiagnosticSummary(answers.size, correctCount, medianMs, ranked, levelCounts),
            updatedMastery = updated,
            confusionEntries = confusions,
        )
    }

    /**
     * Proven Anki-first Intraday Encoding -> Step 1 -> Step 2 Active Recall Ladder:
     * 1. Prepend up to 3-4 crisp `STUDY_INTRO` encoding cards for unseen/low-mastery kana.
     * 2. Step 1 (Fast Discrimination): `CONTRAST_PAIR` / `AUDIO_TO_GLYPH` / `ROMAJI_TO_GLYPH` / `ODD_ONE_OUT`.
     * 3. Rapid `PAIR_MATCH_4X2` to break chart-order dependence and create >= 3-question spacing.
     * 4. Step 2 (Active Recall Production, >= 3 slots after Step 1): `STROKE_TRACE` for lookalike
     *    cluster characters and `GLYPH_TO_ROMAJI_TYPED` for typed recall, plus unlocked `WORD_READING`.
     * Strictly preserves anti-serial gojuon non-adjacency across the full session.
     */
    fun buildUnitSession(
        unit: KanaPathUnit,
        repo: CurriculumRepository,
        masteryMap: Map<String, MasteryRecord>,
        confusions: List<ConfusionEntry>,
        unlockedCharIds: Set<String>,
        audioEnabled: Boolean = true,
        rng: Random = Random.Default,
    ): LessonSessionState {
        val unitChars = unit.charIds.mapNotNull { repo.kanaById[it] }
        val meta = repo.kanaUnitMetaById[unit.id]
        val drillFocus = meta?.drillFocus ?: if (unit.kind == "cluster") "cluster" else "mix"
        val minimalMap = buildMinimalPairMap(meta?.minimalPairs)

        // 1. Identify up to 3-4 unseen / low-mastery chars for STUDY_INTRO encoding
        val unseenChars = unitChars.filter { (masteryMap[it.id]?.level ?: 0) == 0 }
        val maxIntros = if (unitChars.size == 4) 4 else 3
        val introChars = if (unseenChars.isNotEmpty()) {
            AntiSerialShuffler.antiSerialShuffle(unseenChars, rng).take(min(maxIntros, unseenChars.size))
        } else {
            emptyList()
        }
        val introQuestions = introChars.map { ch -> KanaQuestionFactory.buildStudyIntroQuestion(ch, repo) }

        // 2. Step 1 (Fast Discrimination) - covers all introChars first, padded to >= 3 slots
        val step1Formats = selectStep1Formats(drillFocus, audioEnabled)
        val step1Count = max(4, introChars.size)
        val step1Pool = if (introChars.isNotEmpty()) {
            val extras = unitChars.filter { ch -> introChars.none { it.id == ch.id } }
            val combined = (introChars + AntiSerialShuffler.fisherYates(extras, rng)).take(step1Count)
            AntiSerialShuffler.antiSerialShuffle(combined, rng)
        } else {
            KanaQuestionFactory.sampleWeightedUnitChars(unitChars, max(4, unit.exerciseCount / 2), masteryMap, confusions, rng)
        }
        val step1QuestionsBase = step1Pool.mapIndexed { idx, ch ->
            val kind = step1Formats[idx % step1Formats.size]
            KanaQuestionFactory.buildQuestionForChar(
                char = ch,
                kind = kind,
                repo = repo,
                confusions = confusions,
                priorityDistractorIds = minimalMap[ch.id].orEmpty(),
                rng = rng,
            )
        }

        // Empirical personal confusion injection: surface up to 2 real lookalike mix-ups
        // in Step 1 as targeted CONTRAST_PAIR traps + ensure a delayed recall check in Step 2.
        val personalConfusions = selectPersonalConfusionsForUnit(unit, unitChars, repo, confusions)
        val step1Questions = injectEmpiricalContrastTraps(step1QuestionsBase, personalConfusions, repo, confusions, rng)
        val injectedShownChars = personalConfusions.mapNotNull { repo.kanaById[it.shownId] }

        // 3. Rapid 4x2 Pair Match (breaks chart-order dependence & widens Step 1 -> Step 2 gap)
        val pairMatchQuestion = if (unitChars.size >= 2) {
            KanaQuestionFactory.buildPairMatchQuestion(unitChars, repo, rng)
        } else {
            null
        }

        // 4. Step 2 (Active Recall Production: STROKE_TRACE for lookalikes + GLYPH_TO_ROMAJI_TYPED)
        // Guarantee BOTH >= 3 questions between Check A & Check B AND zero gojuon 3-runs.
        val rawStep2 = if (introChars.isNotEmpty()) {
            val extraStep2 = unitChars.filter { ch -> introChars.none { it.id == ch.id } }
            (introChars + injectedShownChars + AntiSerialShuffler.fisherYates(extraStep2, rng))
                .distinctBy { it.id }
                .take(max(3, introChars.size + min(1, injectedShownChars.size)))
        } else {
            (injectedShownChars + KanaQuestionFactory.sampleWeightedUnitChars(unitChars, 4, masteryMap, confusions, rng))
                .distinctBy { it.id }
                .take(max(4, injectedShownChars.size + 2))
        }
        val effectiveStep1Chars = step1Questions.mapNotNull { q -> q.targetCharId?.let(repo.kanaById::get) }
        val step2TargetChars = orderStep2WithSeparation(rawStep2, effectiveStep1Chars, hasPairMatch = pairMatchQuestion != null, rng = rng)

        var strokeTraceUsed = 0
        val maxStrokeTraces = if (drillFocus == "cluster") 2 else 1
        val step2Questions = step2TargetChars.mapIndexed { idx, ch ->
            val shouldTrace = strokeTraceUsed < maxStrokeTraces && (
                ch.id in KanaQuestionFactory.STROKE_TRACE_PRIORITY_IDS ||
                    (drillFocus == "cluster" && idx == 0)
                )
            if (shouldTrace) {
                strokeTraceUsed += 1
                KanaQuestionFactory.buildStrokeTraceQuestion(ch)
            } else {
                val kind = when {
                    drillFocus == "audio_lab" && audioEnabled && idx % 2 == 1 -> ExerciseKind.AUDIO_TO_GLYPH
                    idx % 3 == 2 -> ExerciseKind.CONTRAST_PAIR
                    else -> ExerciseKind.GLYPH_TO_ROMAJI_TYPED
                }
                KanaQuestionFactory.buildQuestionForChar(
                    char = ch,
                    kind = kind,
                    repo = repo,
                    confusions = confusions,
                    priorityDistractorIds = minimalMap[ch.id].orEmpty(),
                    rng = rng,
                )
            }
        }

        // 5. Unlocked Kana word readings (strictly from unlockedCharIds)
        val wordCap = if (drillFocus == "word_lab") 3 else 1
        val words = KanaQuestionFactory.pickUnlockedWords(unit, repo, unlockedCharIds, wordCap, rng)
        val wordQuestions = words.map { KanaQuestionFactory.buildWordReadingQuestion(it) }

        val assembled = buildList {
            addAll(introQuestions)
            addAll(step1Questions)
            if (pairMatchQuestion != null) add(pairMatchQuestion)
            addAll(step2Questions)
            addAll(wordQuestions)
        }

        val repaired = repairBoundaryGojuonRuns(assembled, repo)
        return LessonSessionState(
            mode = LessonMode.KANA_UNIT,
            title = unit.title,
            subtitle = unit.subtitle,
            unitId = unit.id,
            chapterIndex = meta?.order ?: 1,
            questions = repaired,
        )
    }

    /**
     * Enrolls bidirectional FSRS-5 sibling cards (`::rec` and `::prod`) sharing the same
     * `noteId` for every practiced Kana character in a completed unit.
     */
    fun enrollCardsForKanaUnit(
        practicedCharIds: List<String>,
        repo: CurriculumRepository,
        baseQueueOrd: Int = 0,
        nowMs: Long = System.currentTimeMillis(),
        rng: Random = Random.Default,
    ): List<SrsCard> {
        val chars = practicedCharIds.distinct().mapNotNull { repo.kanaById[it] }
        if (chars.isEmpty()) return emptyList()
        val shuffled = AntiSerialShuffler.antiSerialShuffle(chars, rng)
        val recCards = shuffled.mapIndexed { idx, ch ->
            SrsCard(
                id = "kana_${ch.id}::rec",
                deckId = "kana",
                state = SrsState.NEW.id,
                dueAt = nowMs,
                frontText = ch.glyph,
                readingText = ch.romaji,
                backText = ch.romaji,
                exampleJp = ch.socratic.visualCue,
                wordAudio = ch.glyph,
                noteId = "note_kana_${ch.id}",
                cardOrd = 0,
                queueOrd = baseQueueOrd + idx,
            )
        }
        val prodCards = shuffled.mapIndexed { idx, ch ->
            SrsCard(
                id = "kana_${ch.id}::prod",
                deckId = "kana",
                state = SrsState.NEW.id,
                dueAt = nowMs,
                frontText = ch.romaji,
                readingText = ch.romaji,
                backText = ch.glyph,
                exampleJp = ch.socratic.visualCue,
                wordAudio = ch.glyph,
                noteId = "note_kana_${ch.id}",
                cardOrd = 1,
                queueOrd = baseQueueOrd + shuffled.size + idx,
            )
        }
        return recCards + prodCards
    }

    fun buildSpeedSwipeSession(
        repo: CurriculumRepository,
        charIds: List<String>,
        title: String = "60s speed round",
        rng: Random = Random.Default,
    ): LessonSessionState {
        val chars = charIds.mapNotNull { repo.kanaById[it] }
            .ifEmpty { repo.getKanaByScript(ScriptType.HIRAGANA.id, setOf("A")) }
        val shuffled = AntiSerialShuffler.antiSerialShuffle(chars, rng).take(30)
        return LessonSessionState(
            mode = LessonMode.SPEED_ROUND,
            title = title,
            subtitle = "Swipe right if you knew it, left if you hesitated",
            questions = shuffled.map { KanaQuestionFactory.buildQuestionForChar(it, ExerciseKind.SPEED_SWIPE, repo, rng = rng) },
            speedSecondsLeft = 60,
        )
    }

    fun buildLeechDrillSession(
        leechCharId: String,
        repo: CurriculumRepository,
        confusions: List<ConfusionEntry>,
        audioEnabled: Boolean = true,
        rng: Random = Random.Default,
    ): LessonSessionState {
        val normalizedId = leechCharId.substringBefore("::")
        val target = repo.kanaById[normalizedId]
            ?: return LessonSessionState(
                LessonMode.LEECH_DRILL,
                "Twin mix-up drill",
                "Spot subtle stroke differences against lookalikes",
            )
        val empirical = KanaQuestionFactory.empiricalConfusionsFor(normalizedId, confusions)
        val partners = (empirical + target.confusableWith)
            .distinct()
            .filter { it != normalizedId }
            .mapNotNull { repo.kanaById[it] }
            .take(3)
        val rawPool = listOf(target, target, target, target) + partners + partners.take(2)
        val sequence = AntiSerialShuffler.antiSerialShuffle(rawPool, rng).take(8)
        val formats = if (audioEnabled) {
            listOf(ExerciseKind.CONTRAST_PAIR, ExerciseKind.ROMAJI_TO_GLYPH, ExerciseKind.GLYPH_TO_ROMAJI_TYPED, ExerciseKind.AUDIO_TO_GLYPH, ExerciseKind.ODD_ONE_OUT)
        } else {
            listOf(ExerciseKind.CONTRAST_PAIR, ExerciseKind.ROMAJI_TO_GLYPH, ExerciseKind.GLYPH_TO_ROMAJI_TYPED, ExerciseKind.ODD_ONE_OUT)
        }
        // ZERO SPOILER: never place the target answer glyph or reading in title or subtitle.
        return LessonSessionState(
            mode = LessonMode.LEECH_DRILL,
            title = "Twin mix-up drill",
            subtitle = "Spot subtle stroke differences against lookalikes",
            questions = sequence.mapIndexed { idx, ch ->
                KanaQuestionFactory.buildQuestionForChar(ch, formats[idx % formats.size], repo, confusions, rng = rng)
            },
        )
    }

    fun buildGateSession(
        repo: CurriculumRepository,
        masteryMap: Map<String, MasteryRecord>,
        confusions: List<ConfusionEntry>,
        script: ScriptType = ScriptType.HIRAGANA,
        allowBypassReadiness: Boolean = false,
        rng: Random = Random.Default,
    ): LessonSessionState? {
        val readiness = MasteryEngine.checkGateReadiness(script, repo, masteryMap)
        if (!allowBypassReadiness && !readiness.readyForAssessment) return null

        val gateChars = AntiSerialShuffler.antiSerialShuffle(repo.getGateCharsForScript(script), rng)
        val charQuestions = gateChars.mapIndexed { idx, ch ->
            when (idx % 3) {
                0 -> KanaQuestionFactory.buildQuestionForChar(ch, ExerciseKind.GLYPH_TO_ROMAJI_TYPED, repo, confusions, promptLabelOverride = "Gate check: type romaji", rng = rng)
                1 -> KanaQuestionFactory.buildQuestionForChar(ch, ExerciseKind.ROMAJI_TO_GLYPH, repo, confusions, promptLabelOverride = "Gate check: find \"${ch.romaji}\"", rng = rng)
                else -> KanaQuestionFactory.buildQuestionForChar(ch, ExerciseKind.CONTRAST_PAIR, repo, confusions, promptLabelOverride = "Gate check: which is ${ch.romaji}?", rng = rng)
            }
        }
        val unlockedGateIds = gateChars.map { it.id }.toSet()
        val gateWords = AntiSerialShuffler.fisherYates(repo.getUnlockedWords(unlockedGateIds, script.id), rng).take(8)
        val wordQuestions = gateWords.map { KanaQuestionFactory.buildWordReadingQuestion(it, "Gate word check") }
        val label = if (script == ScriptType.HIRAGANA) "Katakana gate check" else "Cross-script gate check"
        return LessonSessionState(
            mode = LessonMode.KATAKANA_GATE,
            title = label,
            subtitle = "Score 95%+ with median recall under 3.0s",
            questions = charQuestions + wordQuestions,
        )
    }

    fun evaluateGateSession(answers: List<GateAnswer>): GateEvaluationResult {
        val correct = answers.count { it.correct }
        val misses = answers.filter { !it.correct }.map { it.promptGlyph to it.expectedReading }
        return MasteryEngine.evaluateGateResult(answers.size, correct, answers.map { it.responseMs }, misses)
    }

    fun buildHomePreviewItemsForKanaUnit(
        unit: KanaPathUnit,
        repo: CurriculumRepository,
    ): List<HomeUnitPreviewItem> = unit.charIds
        .mapNotNull { repo.kanaById[it] }
        .take(3)
        .map { ch -> HomeUnitPreviewItem(ch.glyph, ch.romaji, ch.socratic.featureTag, ch.glyph) }

    private fun selectStep1Formats(drillFocus: String, audioEnabled: Boolean): List<ExerciseKind> = when (drillFocus) {
        "word_lab" -> if (audioEnabled) {
            listOf(ExerciseKind.AUDIO_TO_GLYPH, ExerciseKind.ROMAJI_TO_GLYPH, ExerciseKind.CONTRAST_PAIR, ExerciseKind.GLYPH_TO_ROMAJI)
        } else {
            listOf(ExerciseKind.ROMAJI_TO_GLYPH, ExerciseKind.CONTRAST_PAIR, ExerciseKind.GLYPH_TO_ROMAJI)
        }
        "audio_lab" -> if (audioEnabled) {
            listOf(ExerciseKind.AUDIO_TO_GLYPH, ExerciseKind.CONTRAST_PAIR, ExerciseKind.AUDIO_TO_GLYPH, ExerciseKind.ROMAJI_TO_GLYPH)
        } else {
            listOf(ExerciseKind.CONTRAST_PAIR, ExerciseKind.ROMAJI_TO_GLYPH, ExerciseKind.GLYPH_TO_ROMAJI)
        }
        "boss" -> if (audioEnabled) {
            listOf(ExerciseKind.CONTRAST_PAIR, ExerciseKind.AUDIO_TO_GLYPH, ExerciseKind.ODD_ONE_OUT, ExerciseKind.ROMAJI_TO_GLYPH)
        } else {
            listOf(ExerciseKind.CONTRAST_PAIR, ExerciseKind.ODD_ONE_OUT, ExerciseKind.ROMAJI_TO_GLYPH)
        }
        else -> if (audioEnabled) {
            listOf(ExerciseKind.CONTRAST_PAIR, ExerciseKind.ROMAJI_TO_GLYPH, ExerciseKind.AUDIO_TO_GLYPH, ExerciseKind.ODD_ONE_OUT, ExerciseKind.GLYPH_TO_ROMAJI)
        } else {
            listOf(ExerciseKind.CONTRAST_PAIR, ExerciseKind.ROMAJI_TO_GLYPH, ExerciseKind.ODD_ONE_OUT, ExerciseKind.GLYPH_TO_ROMAJI)
        }
    }

    /**
     * Orders Step 2 characters with anti-serial shuffling while guaranteeing that every
     * character present in [step1Pool] appears at least 3 question slots after its Step 1 check.
     */
    private fun orderStep2WithSeparation(
        candidates: List<KanaChar>,
        step1Pool: List<KanaChar>,
        hasPairMatch: Boolean,
        rng: Random,
    ): List<KanaChar> {
        if (candidates.size <= 1) return candidates
        val gapOffset = step1Pool.size + if (hasPairMatch) 1 else 0
        val step1IndexById = step1Pool.mapIndexed { idx, c -> c.id to idx }.toMap()

        fun satisfiesSeparation(order: List<KanaChar>): Boolean =
            order.withIndex().all { (j, c) ->
                val i = step1IndexById[c.id] ?: return@all true
                (gapOffset + j) - i >= 3
            }

        var best = AntiSerialShuffler.antiSerialShuffle(candidates, rng)
        if (satisfiesSeparation(best)) return best

        repeat(20) {
            val attempt = AntiSerialShuffler.antiSerialShuffle(candidates, rng)
            if (satisfiesSeparation(attempt)) return attempt
            best = attempt
        }

        // Deterministic fallback: sort by Step 1 index (preserving earliest-first order) then repair any 3-run
        val ordered = candidates.sortedBy { step1IndexById[it.id] ?: Int.MAX_VALUE }.toMutableList()
        if (ordered.size >= 3 && (AntiSerialShuffler.isAscendingGojuonOrder(ordered) || AntiSerialShuffler.hasGojuonRun(ordered, 3))) {
            val tmp = ordered[0]
            ordered[0] = ordered[1]
            ordered[1] = tmp
        }
        return ordered
    }

    /**
     * Final safety pass ensuring no boundary or mid-phase 3-item ascending gojuon run
     * survives while strictly keeping STUDY_INTRO -> Step 1 -> PAIR_MATCH -> Step 2 order.
     */
    private fun repairBoundaryGojuonRuns(
        questions: List<LessonQuestion>,
        repo: CurriculumRepository,
    ): List<LessonQuestion> {
        val result = questions.toMutableList()
        val firstNonIntro = result.indexOfFirst { it.kind != ExerciseKind.STUDY_INTRO }.let { if (it < 0) result.size else it }
        val pairIdx = result.indexOfFirst { it.kind == ExerciseKind.PAIR_MATCH_4X2 }.let { if (it < 0) result.size else it }
        val step2Start = if (pairIdx < result.size) pairIdx + 1 else result.size
        val step2End = result.indexOfLast { it.targetCharId != null }.let { if (it < step2Start) step2Start else it + 1 }

        fun phaseRangeFor(index: Int): IntRange? = when {
            index in 0 until firstNonIntro -> 0 until firstNonIntro
            index in firstNonIntro until pairIdx -> firstNonIntro until pairIdx
            index in step2Start until step2End -> step2Start until step2End
            else -> null
        }

        fun countGojuonRuns(list: List<LessonQuestion>): Int {
            val chars = list.mapNotNull { it.targetCharId?.let(repo.kanaById::get) }
            if (chars.size < 3) return 0
            var runs = 0
            for (i in 0..chars.size - 3) {
                if (chars[i].gojuonIndex < chars[i + 1].gojuonIndex && chars[i + 1].gojuonIndex < chars[i + 2].gojuonIndex) {
                    runs++
                }
            }
            return runs
        }

        fun preservesMinStepGap(list: List<LessonQuestion>): Boolean {
            val seen = hashMapOf<String, Int>()
            list.forEachIndexed { idx, q ->
                val cid = q.targetCharId ?: return@forEachIndexed
                if (q.kind == ExerciseKind.STUDY_INTRO) return@forEachIndexed
                val prev = seen[cid]
                if (prev != null && idx - prev < 3) return false
                seen[cid] = idx
            }
            return true
        }

        repeat(24) {
            val charPositions = result.mapIndexedNotNull { idx, q ->
                q.targetCharId?.let(repo.kanaById::get)?.let { idx to it }
            }
            if (charPositions.size < 3) return result

            var badTriplet: Triple<Int, Int, Int>? = null
            for (k in 0..charPositions.size - 3) {
                val (i0, c0) = charPositions[k]
                val (i1, c1) = charPositions[k + 1]
                val (i2, c2) = charPositions[k + 2]
                if (c0.gojuonIndex < c1.gojuonIndex && c1.gojuonIndex < c2.gojuonIndex) {
                    badTriplet = Triple(i0, i1, i2)
                    break
                }
            }
            if (badTriplet == null) return result

            val currentRuns = countGojuonRuns(result)
            var improved = false
            val candidates = listOf(badTriplet.second, badTriplet.third, badTriplet.first)
            for (pivot in candidates) {
                val range = phaseRangeFor(pivot) ?: continue
                for (partner in range) {
                    if (partner == pivot || result[partner].targetCharId == null) continue
                    val tmp = result[pivot]
                    result[pivot] = result[partner]
                    result[partner] = tmp
                    if (countGojuonRuns(result) < currentRuns && preservesMinStepGap(result)) {
                        improved = true
                        break
                    }
                    // Revert non-improving swap
                    result[partner] = result[pivot]
                    result[pivot] = tmp
                }
                if (improved) break
            }
            if (!improved) {
                // Fallback: swap the pair inside the same phase to break monotonic order
                val (i0, i1, i2) = badTriplet
                val r1 = phaseRangeFor(i1)
                if (r1 != null && i2 in r1) {
                    val tmp = result[i1]
                    result[i1] = result[i2]
                    result[i2] = tmp
                } else if (r1 != null && i0 in r1) {
                    val tmp = result[i0]
                    result[i0] = result[i1]
                    result[i1] = tmp
                } else {
                    return result
                }
            }
        }
        return result
    }

    private fun selectPersonalConfusionsForUnit(
        unit: KanaPathUnit,
        unitChars: List<KanaChar>,
        repo: CurriculumRepository,
        confusions: List<ConfusionEntry>,
    ): List<ConfusionEntry> {
        if (confusions.isEmpty()) return emptyList()
        val unitIds = unitChars.map { it.id }.toSet()
        val valid = confusions
            .filter { c ->
                val shown = repo.kanaById[c.shownId]
                val picked = repo.kanaById[c.pickedId]
                c.count >= 1 &&
                    c.shownId != c.pickedId &&
                    shown != null &&
                    picked != null &&
                    shown.romaji != picked.romaji &&
                    (unit.script == "cross" || (shown.script == unit.script && picked.script == unit.script))
            }
            .sortedByDescending { it.count }

        val inUnit = valid.filter { it.shownId in unitIds }
        val crossUnitRepeat = valid.filter { it.shownId !in unitIds && it.count >= 2 }
        return (inUnit + crossUnitRepeat).distinctBy { it.shownId }.take(2)
    }

    private fun injectEmpiricalContrastTraps(
        baseStep1: List<LessonQuestion>,
        personalConfusions: List<ConfusionEntry>,
        repo: CurriculumRepository,
        allConfusions: List<ConfusionEntry>,
        rng: Random,
    ): List<LessonQuestion> {
        if (personalConfusions.isEmpty()) return baseStep1
        val out = baseStep1.toMutableList()
        for (entry in personalConfusions) {
            val shown = repo.kanaById[entry.shownId] ?: continue
            val alreadyContrast = out.any {
                it.kind == ExerciseKind.CONTRAST_PAIR &&
                    it.targetCharId == shown.id &&
                    it.options.any { opt -> opt.glyphId == entry.pickedId }
            }
            if (alreadyContrast) continue
            val trap = KanaQuestionFactory.buildQuestionForChar(
                char = shown,
                kind = ExerciseKind.CONTRAST_PAIR,
                repo = repo,
                confusions = allConfusions,
                priorityDistractorIds = listOf(entry.pickedId),
                promptLabelOverride = "Watch the lookalike: which is ${shown.romaji}?",
                speakerIdOverride = "poko",
                rng = rng,
            )
            val replaceIdx = out.indexOfFirst { it.targetCharId == shown.id && it.kind != ExerciseKind.CONTRAST_PAIR }
            if (replaceIdx >= 0) {
                out[replaceIdx] = trap
            } else {
                // Insert early in Step 1 so delayed Step 2 recall keeps >= 3 question separation
                out.add(0, trap)
            }
        }
        return out
    }

    private fun buildMinimalPairMap(minimalPairs: List<List<String>>?): Map<String, List<String>> {
        if (minimalPairs.isNullOrEmpty()) return emptyMap()
        val map = linkedMapOf<String, MutableList<String>>()
        for (group in minimalPairs) {
            for (id in group) {
                val list = map.getOrPut(id) { mutableListOf() }
                group.filter { it != id && it !in list }.forEach(list::add)
            }
        }
        return map
    }
}
