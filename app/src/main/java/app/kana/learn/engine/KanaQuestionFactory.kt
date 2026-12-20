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

    /**
     * Iconic Kana lookalike characters that receive interactive finger stroke-hook tracing
     * in cluster units so learners encode the distinguishing stroke motorically.
     */
    val STROKE_TRACE_PRIORITY_IDS: Set<String> = setOf(
        "h_nu", "h_me",
        "h_wa", "h_re", "h_ne",
        "h_ru", "h_ro",
        "k_shi", "k_tsu", "k_so", "k_n",
    )

    private val STROKE_HOOK_CUES: Map<String, String> = mapOf(
        "h_nu" to "Trace the closed noodle loop at the bottom-right tail (unlike め).",
        "h_me" to "Sweep open cleanly at the bottom-right with no loop (unlike ぬ).",
        "h_wa" to "Curve smoothly around and tuck inward with an open bottom (unlike れ and ね).",
        "h_re" to "Kick the bottom-right tail sharply outward to the right (unlike わ and ね).",
        "h_ne" to "Tie a neat closed loop at the bottom-right tail (unlike わ and れ).",
        "h_ru" to "Close the bottom curve into a small tight loop (unlike ろ).",
        "h_ro" to "Leave the bottom curve wide open with zero loop (unlike る).",
        "k_shi" to "Stack two flat dots down the left, then sweep upward from bottom-left.",
        "k_tsu" to "Place two vertical ticks across the top, then sweep steeply downward.",
        "k_so" to "Drop one steep top tick, then sweep sharply downward from upper-right.",
        "k_n" to "Place one horizontal left dash, then sweep upward from the bottom.",
    )

    private fun nextId(prefix: String): String = "${prefix}_${idCounter.getAndIncrement()}"

    fun strokeHookCueFor(char: KanaChar): String =
        STROKE_HOOK_CUES[char.id] ?: char.socratic.visualCue

    fun empiricalConfusionsFor(charId: String, confusions: List<ConfusionEntry>): List<String> =
        confusions
            .filter { it.shownId == charId && it.pickedId != charId }
            .sortedByDescending { it.count }
            .map { it.pickedId }

    /**
     * Anki Encoding Card (`STUDY_INTRO`) introducing an unseen Kana character
     * with its glyph, reading, distinguishing visual hook, lookalike comparison,
     * audio, and sample word BEFORE quizzing it. Zero penalty.
     */
    fun buildStudyIntroQuestion(
        char: KanaChar,
        repo: CurriculumRepository,
    ): LessonQuestion {
        val sampleWord = repo.kanaCatalog.words.firstOrNull { char.id in it.charIds && it.script == char.script }
        val twin = char.confusableWith.firstOrNull()?.let { repo.kanaById[it] }
        val hookNote = buildString {
            append(strokeHookCueFor(char))
            if (twin != null) {
                append(" Watch out for lookalike ")
                append(twin.glyph)
                append(" (")
                append(twin.romaji)
                append(").")
            }
        }
        return LessonQuestion(
            id = nextId("k_intro"),
            kind = ExerciseKind.STUDY_INTRO,
            promptLabel = if (char.script == "katakana") "New katakana" else "New hiragana",
            heroGlyph = char.glyph,
            subPrompt = char.romaji,
            audioKey = char.glyph,
            correctOptionId = "got_it",
            options = listOf(LessonOption(id = "got_it", primaryText = "Start practice")),
            targetCharId = char.id,
            socraticProbe = char.socratic,
            explainJp = char.glyph,
            explainReading = char.romaji,
            explainEn = char.romaji,
            explainNote = hookNote,
            targetWord = char.glyph,
            targetReading = char.romaji,
            targetMeaning = char.romaji,
            nuanceNote = hookNote,
            exampleJp = sampleWord?.text.orEmpty(),
            exampleReading = sampleWord?.romaji.orEmpty(),
            exampleEn = sampleWord?.meaning.orEmpty(),
            sentenceAudio = sampleWord?.text,
            isKanaLookalike = true,
            strokeHookCue = strokeHookCueFor(char),
            sourceItemId = char.id,
            introHookLabel = if (char.script == "katakana") "Katakana intro" else "Hiragana intro",
            speakerId = "hachi",
        )
    }

    /**
     * Rapid 4x2 Tap-to-Match pairs (`PAIR_MATCH_4X2`) breaking gojuon chart-order dependence.
     */
    fun buildPairMatchQuestion(
        chars: List<KanaChar>,
        repo: CurriculumRepository,
        rng: Random = Random.Default,
    ): LessonQuestion {
        val chosen = mutableListOf<KanaChar>()
        val usedIds = hashSetOf<String>()
        val usedRomaji = hashSetOf<String>()

        fun tryAdd(c: KanaChar) {
            if (chosen.size >= 4 || c.id in usedIds || c.romaji in usedRomaji) return
            usedIds.add(c.id)
            usedRomaji.add(c.romaji)
            chosen.add(c)
        }

        for (c in AntiSerialShuffler.fisherYates(chars, rng)) tryAdd(c)
        if (chosen.size < 4 && chars.isNotEmpty()) {
            val padded = DistractorEngine.buildKanaDistractorOptions(chars.first(), repo, count = 4, rng = rng)
            for (c in padded) tryAdd(c)
        }
        val ordered = AntiSerialShuffler.antiSerialShuffle(chosen.take(4), rng)
        return LessonQuestion(
            id = nextId("k_match"),
            kind = ExerciseKind.PAIR_MATCH_4X2,
            promptLabel = "Match the 4 kana pairs",
            heroGlyph = "",
            subPrompt = "Tap each character and its romaji reading",
            audioKey = null,
            correctOptionId = "matched_all",
            matchPairs = ordered.map { it.glyph to it.romaji },
            explainJp = ordered.joinToString(" · ") { "${it.glyph} (${it.romaji})" },
            explainReading = ordered.joinToString(", ") { it.romaji },
            isKanaLookalike = false,
            speakerId = "mina",
        )
    }

    /**
     * Interactive finger stroke check (`STROKE_TRACE`) for distinguishing lookalike hooks.
     */
    fun buildStrokeTraceQuestion(
        char: KanaChar,
        promptLabelOverride: String? = null,
        isReask: Boolean = false,
    ): LessonQuestion {
        val cue = strokeHookCueFor(char)
        return LessonQuestion(
            id = nextId("k_trace"),
            kind = ExerciseKind.STROKE_TRACE,
            promptLabel = promptLabelOverride ?: "Trace \"${char.romaji}\"",
            heroGlyph = char.glyph,
            subPrompt = "",
            audioKey = char.glyph,
            correctOptionId = "traced",
            targetCharId = char.id,
            socraticProbe = char.socratic,
            explainJp = char.glyph,
            explainReading = char.romaji,
            explainNote = cue,
            targetWord = char.glyph,
            targetReading = char.romaji,
            targetMeaning = char.romaji,
            nuanceNote = cue,
            isKanaLookalike = true,
            strokeHookCue = cue,
            sourceItemId = char.id,
            isReask = isReask,
            speakerId = "kenji",
        )
    }

    fun buildQuestionForChar(
        char: KanaChar,
        kind: ExerciseKind,
        repo: CurriculumRepository,
        confusions: List<ConfusionEntry> = emptyList(),
        priorityDistractorIds: List<String> = emptyList(),
        promptLabelOverride: String? = null,
        isReask: Boolean = false,
        rng: Random = Random.Default,
        speakerIdOverride: String? = null,
    ): LessonQuestion {
        val empirical = empiricalConfusionsFor(char.id, confusions)
        val priority = (priorityDistractorIds + empirical).distinct().filter { it != char.id }
        val baseExplain = char.socratic.visualCue
        val defaultSpeaker = when (kind) {
            ExerciseKind.STUDY_INTRO -> "hachi"
            ExerciseKind.STROKE_TRACE, ExerciseKind.GLYPH_TO_ROMAJI_TYPED -> "kenji"
            ExerciseKind.CONTRAST_PAIR, ExerciseKind.ODD_ONE_OUT -> "poko"
            ExerciseKind.AUDIO_TO_GLYPH, ExerciseKind.SPEED_SWIPE -> "mina"
            else -> "hachi"
        }
        val speaker = speakerIdOverride ?: defaultSpeaker

        return when (kind) {
            ExerciseKind.STUDY_INTRO -> buildStudyIntroQuestion(char, repo).copy(speakerId = speaker)

            ExerciseKind.STROKE_TRACE -> buildStrokeTraceQuestion(char, promptLabelOverride, isReask).copy(speakerId = speaker)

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
                targetWord = char.glyph,
                targetReading = char.romaji,
                targetMeaning = char.romaji,
                nuanceNote = baseExplain,
                isKanaLookalike = true,
                sourceItemId = char.id,
                isReask = isReask,
                speakerId = speaker,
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
                    targetWord = char.glyph,
                    targetReading = char.romaji,
                    targetMeaning = char.romaji,
                    nuanceNote = baseExplain,
                    isKanaLookalike = true,
                    sourceItemId = char.id,
                    isReask = isReask,
                    speakerId = speaker,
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
                    targetWord = char.glyph,
                    targetReading = char.romaji,
                    targetMeaning = char.romaji,
                    nuanceNote = baseExplain,
                    isKanaLookalike = true,
                    sourceItemId = char.id,
                    isReask = isReask,
                    speakerId = speaker,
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
                    promptLabel = promptLabelOverride ?: "Spot the odd character out",
                    heroGlyph = "",
                    subPrompt = "One character differs from its lookalike twins",
                    audioKey = null,
                    correctOptionId = "${char.id}_odd",
                    options = AntiSerialShuffler.fisherYates(raw, rng),
                    targetCharId = char.id,
                    socraticProbe = char.socratic,
                    explainJp = char.glyph,
                    explainReading = char.romaji,
                    explainNote = baseExplain,
                    targetWord = char.glyph,
                    targetReading = char.romaji,
                    targetMeaning = char.romaji,
                    nuanceNote = baseExplain,
                    sentenceAudio = char.glyph,
                    isKanaLookalike = true,
                    sourceItemId = char.id,
                    isReask = isReask,
                    speakerId = speaker,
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
                    targetWord = char.glyph,
                    targetReading = char.romaji,
                    targetMeaning = char.romaji,
                    nuanceNote = baseExplain,
                    isKanaLookalike = true,
                    sourceItemId = char.id,
                    isReask = isReask,
                    speakerId = speaker,
                )
            }

            ExerciseKind.SPEED_SWIPE -> LessonQuestion(
                id = nextId("k_spd"),
                kind = ExerciseKind.SPEED_SWIPE,
                promptLabel = promptLabelOverride ?: "Swipe right if you knew it",
                heroGlyph = char.glyph,
                subPrompt = "",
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
                hintReading = char.romaji,
                targetWord = char.glyph,
                targetReading = char.romaji,
                targetMeaning = char.romaji,
                nuanceNote = baseExplain,
                isKanaLookalike = true,
                sourceItemId = char.id,
                isReask = isReask,
                speakerId = speaker,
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
                    targetWord = char.glyph,
                    targetReading = char.romaji,
                    targetMeaning = char.romaji,
                    nuanceNote = baseExplain,
                    isKanaLookalike = true,
                    sourceItemId = char.id,
                    isReask = isReask,
                    speakerId = speaker,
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
        targetWord = word.text,
        targetReading = word.romaji,
        targetMeaning = word.meaning,
        isKanaLookalike = false,
        sourceItemId = word.id,
        speakerId = "rei",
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
            ExerciseKind.GLYPH_TO_ROMAJI_TYPED,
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
