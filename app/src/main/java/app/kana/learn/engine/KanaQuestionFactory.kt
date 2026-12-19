package app.kana.learn.engine

import app.kana.learn.data.CurriculumRepository
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.KanaChar
import app.kana.learn.model.KanaPathUnit
import app.kana.learn.model.KanaWord
import app.kana.learn.model.LessonOption
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.MasteryRecord
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.ceil
import kotlin.math.max
import kotlin.random.Random

object KanaQuestionFactory {
    private val idCounter = AtomicLong(1L)

    private fun nextId(prefix: String): String = "${prefix}_${idCounter.getAndIncrement()}"

    fun empiricalConfusionsFor(charId: String, confusions: List<ConfusionEntry>): List<String> =
        confusions
            .filter { it.shownId == charId && it.pickedId != charId }
            .sortedByDescending { it.count }
            .map { it.pickedId }

    fun buildQuestionForChar(
        char: KanaChar,
        kind: ExerciseKind,
        repo: CurriculumRepository,
        confusions: List<ConfusionEntry> = emptyList(),
        priorityDistractorIds: List<String> = emptyList(),
        promptLabelOverride: String? = null,
        isReask: Boolean = false,
        rng: Random = Random.Default,
    ): LessonQuestion {
        val empirical = empiricalConfusionsFor(char.id, confusions)
        val priority = (priorityDistractorIds + empirical).distinct().filter { it != char.id }
        val baseExplain = char.socratic.visualCue

        return when (kind) {
            ExerciseKind.GLYPH_TO_ROMAJI_TYPED -> LessonQuestion(
                id = nextId("k_type"),
                kind = ExerciseKind.GLYPH_TO_ROMAJI_TYPED,
                promptLabel = promptLabelOverride ?: "Type the romaji",
                heroGlyph = char.glyph,
                audioKey = char.glyph,
                correctOptionId = char.romaji,
                acceptedTypedAnswers = (listOf(char.romaji) + char.acceptedRomaji).distinct(),
                targetCharId = char.id,
                socraticProbe = char.socratic,
                explainJp = char.glyph,
                explainReading = char.romaji,
                explainNote = baseExplain,
                isReask = isReask,
            )

            ExerciseKind.ROMAJI_TO_GLYPH -> {
                val opts = DistractorEngine.buildKanaDistractorOptions(char, repo, 4, empirical, priority, rng)
                LessonQuestion(
                    id = nextId("k_r2g"),
                    kind = ExerciseKind.ROMAJI_TO_GLYPH,
                    promptLabel = promptLabelOverride ?: "Find \"${char.romaji}\"",
                    heroGlyph = char.romaji,
                    audioKey = char.glyph,
                    correctOptionId = char.id,
                    options = opts.map { LessonOption(id = it.id, primaryText = it.glyph, glyphId = it.id) },
                    targetCharId = char.id,
                    socraticProbe = char.socratic,
                    explainJp = char.glyph,
                    explainReading = char.romaji,
                    explainNote = baseExplain,
                    isReask = isReask,
                )
            }

            ExerciseKind.CONTRAST_PAIR -> {
                val partner = DistractorEngine.pickContrastPartner(char, repo, empirical, priority, rng)
                val pair = AntiSerialShuffler.antiSerialShuffle(listOf(char, partner), rng)
                LessonQuestion(
                    id = nextId("k_pair"),
                    kind = ExerciseKind.CONTRAST_PAIR,
                    promptLabel = promptLabelOverride ?: "Which one is ${char.romaji}?",
                    heroGlyph = char.romaji,
                    audioKey = char.glyph,
                    correctOptionId = char.id,
                    options = pair.map { LessonOption(id = it.id, primaryText = it.glyph, glyphId = it.id) },
                    targetCharId = char.id,
                    socraticProbe = char.socratic,
                    explainJp = char.glyph,
                    explainReading = char.romaji,
                    explainNote = baseExplain,
                    isReask = isReask,
                )
            }

            ExerciseKind.ODD_ONE_OUT -> {
                val distractor = DistractorEngine.pickContrastPartner(char, repo, empirical, priority, rng)
                val raw = listOf(
                    LessonOption(id = "${char.id}_odd", primaryText = char.glyph, glyphId = char.id),
                    LessonOption(id = "${distractor.id}_1", primaryText = distractor.glyph, glyphId = distractor.id),
                    LessonOption(id = "${distractor.id}_2", primaryText = distractor.glyph, glyphId = distractor.id),
                    LessonOption(id = "${distractor.id}_3", primaryText = distractor.glyph, glyphId = distractor.id),
                )
                LessonQuestion(
                    id = nextId("k_odd"),
                    kind = ExerciseKind.ODD_ONE_OUT,
                    promptLabel = promptLabelOverride ?: "Tap the odd one out",
                    heroGlyph = char.glyph,
                    subPrompt = "One tile differs from the rest",
                    audioKey = char.glyph,
                    correctOptionId = "${char.id}_odd",
                    options = AntiSerialShuffler.fisherYates(raw, rng),
                    targetCharId = char.id,
                    socraticProbe = char.socratic,
                    explainJp = char.glyph,
                    explainReading = char.romaji,
                    explainNote = baseExplain,
                    isReask = isReask,
                )
            }

            ExerciseKind.AUDIO_TO_GLYPH -> {
                val opts = DistractorEngine.buildKanaDistractorOptions(char, repo, 4, empirical, priority, rng)
                LessonQuestion(
                    id = nextId("k_aud"),
                    kind = ExerciseKind.AUDIO_TO_GLYPH,
                    promptLabel = promptLabelOverride ?: "Listen and pick the glyph",
                    heroGlyph = "",
                    audioKey = char.glyph,
                    correctOptionId = char.id,
                    options = opts.map { LessonOption(id = it.id, primaryText = it.glyph, glyphId = it.id) },
                    targetCharId = char.id,
                    socraticProbe = char.socratic,
                    explainJp = char.glyph,
                    explainReading = char.romaji,
                    explainNote = baseExplain,
                    isReask = isReask,
                )
            }

            ExerciseKind.SPEED_SWIPE -> LessonQuestion(
                id = nextId("k_spd"),
                kind = ExerciseKind.SPEED_SWIPE,
                promptLabel = promptLabelOverride ?: "Swipe right if you knew it",
                heroGlyph = char.glyph,
                subPrompt = char.romaji,
                audioKey = char.glyph,
                correctOptionId = "knew",
                options = listOf(
                    LessonOption(id = "missed", primaryText = "Missed"),
                    LessonOption(id = "knew", primaryText = "Knew it"),
                ),
                targetCharId = char.id,
                socraticProbe = char.socratic,
                explainJp = char.glyph,
                explainReading = char.romaji,
                explainNote = baseExplain,
                isReask = isReask,
            )

            else -> {
                val opts = DistractorEngine.buildKanaDistractorOptions(char, repo, 4, empirical, priority, rng)
                LessonQuestion(
                    id = nextId("k_g2r"),
                    kind = ExerciseKind.GLYPH_TO_ROMAJI,
                    promptLabel = promptLabelOverride ?: "Pick the reading",
                    heroGlyph = char.glyph,
                    audioKey = char.glyph,
                    correctOptionId = char.id,
                    options = opts.map { LessonOption(id = it.id, primaryText = it.romaji, glyphId = it.id) },
                    targetCharId = char.id,
                    socraticProbe = char.socratic,
                    explainJp = char.glyph,
                    explainReading = char.romaji,
                    explainNote = baseExplain,
                    isReask = isReask,
                )
            }
        }
    }

    fun buildWordReadingQuestion(
        word: KanaWord,
        promptLabel: String = "Read the kana word",
    ): LessonQuestion = LessonQuestion(
        id = nextId("k_word"),
        kind = ExerciseKind.WORD_READING,
        promptLabel = promptLabel,
        heroGlyph = word.text,
        subPrompt = word.meaning,
        audioKey = word.text,
        correctOptionId = word.romaji,
        acceptedTypedAnswers = (listOf(word.romaji) + word.acceptedRomaji).distinct(),
        explainJp = word.text,
        explainReading = word.romaji,
        explainEn = word.meaning,
    )

    fun buildRetryQuestion(
        char: KanaChar,
        previousKind: ExerciseKind,
        repo: CurriculumRepository,
        confusions: List<ConfusionEntry>,
        rng: Random = Random.Default,
    ): LessonQuestion {
        val candidates = listOf(
            ExerciseKind.CONTRAST_PAIR,
            ExerciseKind.ROMAJI_TO_GLYPH,
            ExerciseKind.GLYPH_TO_ROMAJI,
            ExerciseKind.AUDIO_TO_GLYPH,
            ExerciseKind.ODD_ONE_OUT,
        ).filter { it != previousKind }
        val picked = candidates[rng.nextInt(candidates.size)]
        return buildQuestionForChar(char, picked, repo, confusions, isReask = true, rng = rng)
    }

    internal fun sampleWeightedUnitChars(
        unitChars: List<KanaChar>,
        targetCount: Int,
        masteryMap: Map<String, MasteryRecord>,
        confusions: List<ConfusionEntry>,
        rng: Random,
    ): List<KanaChar> {
        if (unitChars.isEmpty() || targetCount <= 0) return emptyList()
        val missMap = confusions.groupBy { it.shownId }.mapValues { (_, list) -> list.sumOf { it.count } }
        val weightedPool = buildList {
            for (ch in unitChars) {
                val lvl = masteryMap[ch.id]?.level ?: 0
                val misses = missMap[ch.id] ?: 0
                val slow = when (masteryMap[ch.id]?.medianMs) {
                    null -> 0
                    in 2600L..Long.MAX_VALUE -> 2
                    in 1800L until 2600L -> 1
                    else -> 0
                }
                val copies = (if (lvl <= 1) 3 else if (lvl == 2) 2 else 1) + (if (misses >= 2) 2 else if (misses >= 1) 1 else 0) + slow
                repeat(copies) { add(ch) }
            }
        }
        val picked = mutableListOf<KanaChar>()
        if (unitChars.size <= targetCount) {
            picked.addAll(AntiSerialShuffler.antiSerialShuffle(unitChars, rng))
        } else {
            val prioritized = unitChars.sortedByDescending { ch ->
                (5 - (masteryMap[ch.id]?.level ?: 0)) * 2 + (missMap[ch.id] ?: 0) * 3 + rng.nextDouble(-0.75, 0.75)
            }
            val topCount = ceil(targetCount * 0.7).toInt()
            picked.addAll((prioritized.take(topCount) + AntiSerialShuffler.fisherYates(prioritized.drop(topCount), rng)).take(targetCount))
        }
        while (picked.size < targetCount && weightedPool.isNotEmpty()) {
            picked.add(weightedPool[rng.nextInt(weightedPool.size)])
        }
        return AntiSerialShuffler.antiSerialShuffle(picked, rng)
    }

    internal fun pickUnlockedWords(
        unit: KanaPathUnit,
        repo: CurriculumRepository,
        unlockedCharIds: Set<String>,
        maxWords: Int,
        rng: Random,
    ): List<KanaWord> {
        if (unit.script == "cross" || maxWords <= 0 || unlockedCharIds.isEmpty()) return emptyList()
        val available = repo.getUnlockedWords(unlockedCharIds, unit.script)
        if (available.isEmpty()) return emptyList()
        val unitSet = unit.charIds.toSet()
        val relevant = available.filter { w -> w.charIds.any { it in unitSet } }
        val other = available.filter { w -> w.charIds.none { it in unitSet } }
        return (AntiSerialShuffler.fisherYates(relevant, rng) + AntiSerialShuffler.fisherYates(other, rng)).take(maxWords)
    }

    internal fun interleaveWords(
        charQuestions: List<LessonQuestion>,
        wordQuestions: List<LessonQuestion>,
    ): List<LessonQuestion> {
        if (wordQuestions.isEmpty()) return charQuestions
        if (charQuestions.isEmpty()) return wordQuestions
        val out = mutableListOf<LessonQuestion>()
        val step = max(1, charQuestions.size / (wordQuestions.size + 1))
        var wIdx = 0
        for (i in charQuestions.indices) {
            out.add(charQuestions[i])
            if (wIdx < wordQuestions.size && (i + 1) % step == 0) out.add(wordQuestions[wIdx++])
        }
        while (wIdx < wordQuestions.size) out.add(wordQuestions[wIdx++])
        return out
    }
}
