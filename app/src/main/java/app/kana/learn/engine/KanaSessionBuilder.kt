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
import kotlin.math.max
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
            title = "Kana Diagnostic",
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
        val targetTotal = unit.exerciseCount.coerceIn(8, 12)

        val words = KanaQuestionFactory.pickUnlockedWords(unit, repo, unlockedCharIds, if (drillFocus == "word_lab") 5 else 2, rng)
        val charSlots = max(5, targetTotal - words.size)
        val orderedChars = KanaQuestionFactory.sampleWeightedUnitChars(unitChars, charSlots, masteryMap, confusions, rng)
        val rotation = selectFormatRotation(drillFocus, audioEnabled)

        val charQuestions = orderedChars.mapIndexed { idx, ch ->
            var kind = rotation[idx % rotation.size]
            if (kind == ExerciseKind.GLYPH_TO_ROMAJI && (masteryMap[ch.id]?.level ?: 0) >= 2) {
                kind = ExerciseKind.GLYPH_TO_ROMAJI_TYPED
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
        val wordQuestions = words.map { KanaQuestionFactory.buildWordReadingQuestion(it) }
        return LessonSessionState(
            mode = LessonMode.KANA_UNIT,
            title = unit.title,
            subtitle = unit.subtitle,
            unitId = unit.id,
            chapterIndex = meta?.order ?: 1,
            questions = KanaQuestionFactory.interleaveWords(charQuestions, wordQuestions).take(12),
        )
    }

    fun buildSpeedSwipeSession(
        repo: CurriculumRepository,
        charIds: List<String>,
        title: String = "60s Speed Round",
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
        val target = repo.kanaById[leechCharId]
            ?: return LessonSessionState(LessonMode.LEECH_DRILL, "Leech Contrast Drill", "No target found")
        val empirical = KanaQuestionFactory.empiricalConfusionsFor(leechCharId, confusions)
        val partners = (empirical + target.confusableWith)
            .distinct()
            .filter { it != leechCharId }
            .mapNotNull { repo.kanaById[it] }
            .take(3)
        val rawPool = listOf(target, target, target, target) + partners + partners.take(2)
        val sequence = AntiSerialShuffler.antiSerialShuffle(rawPool, rng).take(8)
        val formats = if (audioEnabled) {
            listOf(ExerciseKind.CONTRAST_PAIR, ExerciseKind.ROMAJI_TO_GLYPH, ExerciseKind.GLYPH_TO_ROMAJI_TYPED, ExerciseKind.AUDIO_TO_GLYPH, ExerciseKind.ODD_ONE_OUT)
        } else {
            listOf(ExerciseKind.CONTRAST_PAIR, ExerciseKind.ROMAJI_TO_GLYPH, ExerciseKind.GLYPH_TO_ROMAJI_TYPED, ExerciseKind.ODD_ONE_OUT)
        }
        return LessonSessionState(
            mode = LessonMode.LEECH_DRILL,
            title = "Leech Contrast: ${target.glyph}",
            subtitle = "Targeted drills against ${target.glyph}'s top lookalikes",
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
        val label = if (script == ScriptType.HIRAGANA) "Katakana Unlock Gate" else "Cross-Script Unlock Gate"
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

    private fun selectFormatRotation(drillFocus: String, audioEnabled: Boolean): List<ExerciseKind> = when (drillFocus) {
        "word_lab" -> if (audioEnabled) listOf(ExerciseKind.AUDIO_TO_GLYPH, ExerciseKind.GLYPH_TO_ROMAJI_TYPED, ExerciseKind.ROMAJI_TO_GLYPH)
        else listOf(ExerciseKind.GLYPH_TO_ROMAJI_TYPED, ExerciseKind.ROMAJI_TO_GLYPH, ExerciseKind.CONTRAST_PAIR)
        "audio_lab" -> if (audioEnabled) listOf(ExerciseKind.AUDIO_TO_GLYPH, ExerciseKind.CONTRAST_PAIR, ExerciseKind.AUDIO_TO_GLYPH, ExerciseKind.ROMAJI_TO_GLYPH)
        else listOf(ExerciseKind.CONTRAST_PAIR, ExerciseKind.ROMAJI_TO_GLYPH, ExerciseKind.GLYPH_TO_ROMAJI)
        "boss" -> if (audioEnabled) listOf(ExerciseKind.GLYPH_TO_ROMAJI_TYPED, ExerciseKind.CONTRAST_PAIR, ExerciseKind.AUDIO_TO_GLYPH, ExerciseKind.ROMAJI_TO_GLYPH)
        else listOf(ExerciseKind.GLYPH_TO_ROMAJI_TYPED, ExerciseKind.CONTRAST_PAIR, ExerciseKind.ROMAJI_TO_GLYPH)
        else -> if (audioEnabled) listOf(ExerciseKind.ROMAJI_TO_GLYPH, ExerciseKind.CONTRAST_PAIR, ExerciseKind.GLYPH_TO_ROMAJI, ExerciseKind.ODD_ONE_OUT, ExerciseKind.AUDIO_TO_GLYPH, ExerciseKind.GLYPH_TO_ROMAJI_TYPED)
        else listOf(ExerciseKind.ROMAJI_TO_GLYPH, ExerciseKind.CONTRAST_PAIR, ExerciseKind.GLYPH_TO_ROMAJI, ExerciseKind.ODD_ONE_OUT, ExerciseKind.GLYPH_TO_ROMAJI_TYPED)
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
