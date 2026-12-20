package app.kana.learn.engine

import app.kana.learn.data.CurriculumRepository
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.model.JlptReadingPassage
import app.kana.learn.model.JlptVocabWord
import app.kana.learn.model.LessonOption
import app.kana.learn.model.LessonQuestion
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

object JlptQuestionFactory {
    private val idCounter = AtomicLong(1L)

    private val POLITE_ENDINGS = listOf(
        "ですか", "ですね", "でした", "です", "ください",
        "ありません", "あります", "います", "しました", "します", "ません",
    )

    private val PARTICLE_REGEX = Regex("(から|まで|より|ので|のに|けど|[はがをにへともので])")

    private fun nextId(prefix: String): String = "${prefix}_${idCounter.getAndIncrement()}"

    fun primaryKanjiReading(k: JlptKanji): String = when {
        k.kunyomi.isNotEmpty() && k.onyomi.isNotEmpty() -> "${k.kunyomi[0]} / ${k.onyomi[0]}"
        k.kunyomi.isNotEmpty() -> k.kunyomi[0]
        k.onyomi.isNotEmpty() -> k.onyomi[0]
        else -> k.meaning
    }

    /**
     * Anki Encoding Card (`STUDY_INTRO`) for an unseen JLPT Vocab word.
     * Shows word, reading, meaning, POS/topic note, `i+1` example sentence, and audio BEFORE testing.
     */
    fun buildStudyIntroForVocab(vocab: JlptVocabWord): LessonQuestion {
        val posLabel = DistractorEngine.inferPos(vocab).label
        val nuance = buildString {
            append(posLabel)
            append(" · ")
            append(vocab.level)
            if (vocab.topic.isNotBlank()) {
                append(" · ")
                append(vocab.topic)
            }
        }
        return LessonQuestion(
            id = nextId("j_vintro"),
            kind = ExerciseKind.STUDY_INTRO,
            promptLabel = "New word · ${vocab.level}",
            heroGlyph = vocab.word,
            subPrompt = vocab.reading,
            audioKey = vocab.audioMp3 ?: vocab.word,
            correctOptionId = "got_it",
            options = listOf(LessonOption(id = "got_it", primaryText = "Start practice")),
            explainJp = vocab.word,
            explainReading = vocab.reading,
            explainEn = vocab.meaning,
            explainNote = nuance,
            hintReading = vocab.reading,
            targetWord = vocab.word,
            targetReading = vocab.reading,
            targetMeaning = vocab.meaning,
            nuanceNote = nuance,
            exampleJp = vocab.exampleJp,
            exampleReading = vocab.exampleKana,
            exampleEn = vocab.exampleEn,
            sentenceAudio = vocab.sentenceAudioMp3 ?: vocab.exampleJp.takeIf { it.isNotBlank() },
            isKanaLookalike = false,
            sourceItemId = vocab.id,
            introHookLabel = "New word · ${vocab.level}",
            speakerId = when (vocab.level) {
                "N5" -> "hachi"
                "N2" -> "rei"
                else -> "mina"
            },
        )
    }

    /**
     * Anki Encoding Card (`STUDY_INTRO`) for an unseen JLPT Kanji.
     */
    fun buildStudyIntroForKanji(kanji: JlptKanji): LessonQuestion {
        val reading = primaryKanjiReading(kanji)
        val ex = kanji.examples.firstOrNull()
        val nuance = kanji.radicalHint.ifBlank { "${kanji.strokes} strokes · ${kanji.level}" }
        return LessonQuestion(
            id = nextId("j_kintro"),
            kind = ExerciseKind.STUDY_INTRO,
            promptLabel = "New kanji · ${kanji.level}",
            heroGlyph = kanji.kanji,
            subPrompt = reading,
            audioKey = ex?.audioMp3 ?: ex?.word ?: kanji.kanji,
            correctOptionId = "got_it",
            options = listOf(LessonOption(id = "got_it", primaryText = "Start practice")),
            explainJp = kanji.kanji,
            explainReading = reading,
            explainEn = kanji.meaning,
            explainNote = nuance,
            hintReading = reading,
            targetWord = kanji.kanji,
            targetReading = reading,
            targetMeaning = kanji.meaning,
            nuanceNote = nuance,
            exampleJp = ex?.word.orEmpty(),
            exampleReading = ex?.reading.orEmpty(),
            exampleEn = ex?.meaning.orEmpty(),
            sentenceAudio = ex?.audioMp3 ?: ex?.word,
            isKanaLookalike = false,
            sourceItemId = kanji.id,
            introHookLabel = "New kanji · ${kanji.level}",
            speakerId = "kenji",
        )
    }

    /**
     * Anki Encoding Card (`STUDY_INTRO`) for an unseen JLPT Grammar pattern.
     */
    fun buildStudyIntroForGrammar(grammar: JlptGrammarPoint): LessonQuestion {
        val ex = grammar.examples.firstOrNull()
        return LessonQuestion(
            id = nextId("j_gintro"),
            kind = ExerciseKind.STUDY_INTRO,
            promptLabel = "New grammar · ${grammar.level}",
            heroGlyph = grammar.pattern,
            subPrompt = grammar.formation,
            audioKey = ex?.audioMp3 ?: ex?.jp,
            correctOptionId = "got_it",
            options = listOf(LessonOption(id = "got_it", primaryText = "Start practice")),
            explainJp = grammar.pattern,
            explainReading = grammar.formation,
            explainEn = grammar.meaning,
            explainNote = grammar.nuanceNote,
            hintReading = ex?.kana.orEmpty(),
            targetWord = grammar.pattern,
            targetReading = grammar.formation,
            targetMeaning = grammar.meaning,
            nuanceNote = grammar.nuanceNote,
            exampleJp = ex?.jp.orEmpty(),
            exampleReading = ex?.kana.orEmpty(),
            exampleEn = ex?.en.orEmpty(),
            sentenceAudio = ex?.audioMp3 ?: ex?.jp,
            isKanaLookalike = false,
            grammarBadge = grammar.pattern,
            sourceItemId = grammar.id,
            introHookLabel = "New grammar · ${grammar.level}",
            speakerId = if (grammar.level == "N2") "rei" else "poko",
        )
    }

    fun buildVocabMeaningQuestion(
        vocab: JlptVocabWord,
        unitPool: List<JlptVocabWord>,
        repo: CurriculumRepository,
        isSpiralReview: Boolean = false,
        isReask: Boolean = false,
        rng: Random = Random.Default,
    ): LessonQuestion {
        val distractors = DistractorEngine.buildJlptVocabDistractors(
            target = vocab,
            repo = repo,
            count = 3,
            unitPool = unitPool,
            keySelector = { it.meaning },
            rng = rng,
        )
        val correctOpt = LessonOption(id = nextId("opt"), primaryText = vocab.meaning)
        val rawOptions = listOf(correctOpt) + distractors.map { LessonOption(id = nextId("opt"), primaryText = it.meaning) }
        val posLabel = DistractorEngine.inferPos(vocab).label
        val nuance = vocab.topic.ifBlank { "$posLabel · ${vocab.level}" }
        // ZERO SPOILER: NEVER print reading in subPrompt under the Kanji; store in hintReading for [ふ] tap only.
        return LessonQuestion(
            id = nextId("j_vm"),
            kind = ExerciseKind.JLPT_VOCAB_MEANING,
            promptLabel = if (isSpiralReview) "Earlier check: pick the meaning" else "Pick the meaning",
            heroGlyph = vocab.word,
            subPrompt = "",
            audioKey = vocab.audioMp3 ?: vocab.word,
            correctOptionId = correctOpt.id,
            options = AntiSerialShuffler.fisherYates(rawOptions, rng),
            explainJp = vocab.word,
            explainReading = vocab.reading,
            explainEn = vocab.meaning,
            explainNote = vocab.exampleEn.ifBlank { "${vocab.word} (${vocab.reading}): ${vocab.meaning}" },
            hintReading = vocab.reading,
            targetWord = vocab.word,
            targetReading = vocab.reading,
            targetMeaning = vocab.meaning,
            nuanceNote = nuance,
            exampleJp = vocab.exampleJp,
            exampleReading = vocab.exampleKana,
            exampleEn = vocab.exampleEn,
            sentenceAudio = vocab.sentenceAudioMp3 ?: vocab.exampleJp.takeIf { it.isNotBlank() },
            isKanaLookalike = false,
            sourceItemId = vocab.id,
            isSpiralReview = isSpiralReview,
            isReask = isReask,
            speakerId = when (vocab.level) {
                "N5" -> "hachi"
                "N2" -> "rei"
                else -> "mina"
            },
        )
    }

    fun buildVocabAudioQuestion(
        vocab: JlptVocabWord,
        unitPool: List<JlptVocabWord>,
        repo: CurriculumRepository,
        isSpiralReview: Boolean = false,
        isReask: Boolean = false,
        rng: Random = Random.Default,
    ): LessonQuestion {
        val distractors = DistractorEngine.buildJlptVocabDistractors(
            target = vocab,
            repo = repo,
            count = 3,
            unitPool = unitPool,
            keySelector = { it.meaning },
            rng = rng,
        )
        val correctOpt = LessonOption(id = nextId("opt"), primaryText = vocab.meaning, subText = vocab.word)
        val rawOptions = listOf(correctOpt) + distractors.map {
            LessonOption(id = nextId("opt"), primaryText = it.meaning, subText = it.word)
        }
        val posLabel = DistractorEngine.inferPos(vocab).label
        return LessonQuestion(
            id = nextId("j_va"),
            kind = ExerciseKind.JLPT_VOCAB_AUDIO,
            promptLabel = if (isSpiralReview) "Earlier check: listen and match" else "Listen and match the word",
            heroGlyph = "",
            subPrompt = posLabel,
            audioKey = vocab.audioMp3 ?: vocab.word,
            correctOptionId = correctOpt.id,
            options = AntiSerialShuffler.fisherYates(rawOptions, rng),
            explainJp = vocab.word,
            explainReading = vocab.reading,
            explainEn = vocab.meaning,
            explainNote = vocab.exampleEn,
            hintReading = vocab.reading,
            targetWord = vocab.word,
            targetReading = vocab.reading,
            targetMeaning = vocab.meaning,
            nuanceNote = vocab.topic.ifBlank { "$posLabel · ${vocab.level}" },
            exampleJp = vocab.exampleJp,
            exampleReading = vocab.exampleKana,
            exampleEn = vocab.exampleEn,
            sentenceAudio = vocab.sentenceAudioMp3 ?: vocab.exampleJp.takeIf { it.isNotBlank() },
            isKanaLookalike = false,
            sourceItemId = vocab.id,
            isSpiralReview = isSpiralReview,
            isReask = isReask,
            speakerId = "mina",
        )
    }

    fun buildKanjiMeaningQuestion(
        kanji: JlptKanji,
        unitPool: List<JlptKanji>,
        repo: CurriculumRepository,
        isSpiralReview: Boolean = false,
        isReask: Boolean = false,
        rng: Random = Random.Default,
    ): LessonQuestion {
        val distractors = DistractorEngine.buildJlptKanjiDistractors(
            target = kanji,
            repo = repo,
            count = 3,
            unitPool = unitPool,
            keySelector = { it.meaning },
            rng = rng,
        )
        val correctOpt = LessonOption(id = nextId("opt"), primaryText = kanji.meaning)
        val rawOptions = listOf(correctOpt) + distractors.map { LessonOption(id = nextId("opt"), primaryText = it.meaning) }
        val ex = kanji.examples.firstOrNull()
        val reading = primaryKanjiReading(kanji)
        val nuance = kanji.radicalHint.ifBlank { "${kanji.strokes} strokes · ${kanji.level}" }
        // ZERO SPOILER: NEVER reveal reading in subPrompt under Kanji; store in hintReading for [ふ] tap only.
        return LessonQuestion(
            id = nextId("j_km"),
            kind = ExerciseKind.JLPT_KANJI_MEANING,
            promptLabel = if (isSpiralReview) "Earlier check: kanji meaning" else "What does this kanji mean?",
            heroGlyph = kanji.kanji,
            subPrompt = "",
            audioKey = ex?.audioMp3 ?: ex?.word ?: kanji.kanji,
            correctOptionId = correctOpt.id,
            options = AntiSerialShuffler.fisherYates(rawOptions, rng),
            explainJp = kanji.kanji,
            explainReading = reading,
            explainEn = kanji.meaning,
            explainNote = nuance,
            hintReading = reading,
            targetWord = kanji.kanji,
            targetReading = reading,
            targetMeaning = kanji.meaning,
            nuanceNote = nuance,
            exampleJp = ex?.word.orEmpty(),
            exampleReading = ex?.reading.orEmpty(),
            exampleEn = ex?.meaning.orEmpty(),
            sentenceAudio = ex?.audioMp3 ?: ex?.word,
            isKanaLookalike = false,
            sourceItemId = kanji.id,
            isSpiralReview = isSpiralReview,
            isReask = isReask,
            speakerId = "kenji",
        )
    }

    fun buildKanjiReadingQuestion(
        kanji: JlptKanji,
        unitPool: List<JlptKanji>,
        repo: CurriculumRepository,
        isSpiralReview: Boolean = false,
        isReask: Boolean = false,
        rng: Random = Random.Default,
    ): LessonQuestion {
        val reading = primaryKanjiReading(kanji)
        val distractors = DistractorEngine.buildJlptKanjiDistractors(
            target = kanji,
            repo = repo,
            count = 3,
            unitPool = unitPool,
            keySelector = ::primaryKanjiReading,
            rng = rng,
        )
        val correctOpt = LessonOption(id = nextId("opt"), primaryText = reading)
        val rawOptions = listOf(correctOpt) + distractors.map {
            LessonOption(id = nextId("opt"), primaryText = primaryKanjiReading(it))
        }
        val ex = kanji.examples.firstOrNull()
        val nuance = kanji.radicalHint.ifBlank { "${kanji.strokes} strokes · ${kanji.level}" }
        return LessonQuestion(
            id = nextId("j_kr"),
            kind = ExerciseKind.JLPT_KANJI_READING,
            promptLabel = if (isSpiralReview) "Earlier check: kanji reading" else "Pick the kanji reading",
            heroGlyph = kanji.kanji,
            subPrompt = kanji.meaning,
            audioKey = ex?.audioMp3 ?: ex?.word ?: kanji.kanji,
            correctOptionId = correctOpt.id,
            options = AntiSerialShuffler.fisherYates(rawOptions, rng),
            explainJp = kanji.kanji,
            explainReading = reading,
            explainEn = kanji.meaning,
            explainNote = nuance,
            hintReading = "",
            targetWord = kanji.kanji,
            targetReading = reading,
            targetMeaning = kanji.meaning,
            nuanceNote = nuance,
            exampleJp = ex?.word.orEmpty(),
            exampleReading = ex?.reading.orEmpty(),
            exampleEn = ex?.meaning.orEmpty(),
            sentenceAudio = ex?.audioMp3 ?: ex?.word,
            isKanaLookalike = false,
            sourceItemId = kanji.id,
            isSpiralReview = isSpiralReview,
            isReask = isReask,
            speakerId = "kenji",
        )
    }

    fun buildGrammarClozeQuestion(
        grammar: JlptGrammarPoint,
        promptIndex: Int,
        repo: CurriculumRepository,
        isSpiralReview: Boolean = false,
        isReask: Boolean = false,
        rng: Random = Random.Default,
    ): LessonQuestion {
        val prompt = grammar.quizPrompts.getOrNull(promptIndex % maxOf(1, grammar.quizPrompts.size))
        if (prompt == null) {
            val distractors = DistractorEngine.buildJlptGrammarDistractors(grammar, repo, 3, rng = rng)
            val correctOpt = LessonOption(id = nextId("gopt"), primaryText = grammar.pattern, subText = grammar.formation)
            val rawOptions = listOf(correctOpt) + distractors.map {
                LessonOption(id = nextId("gopt"), primaryText = it.pattern, subText = it.formation)
            }
            val ex = grammar.examples.firstOrNull()
            return LessonQuestion(
                id = nextId("j_gc"),
                kind = ExerciseKind.JLPT_GRAMMAR_CLOZE,
                promptLabel = if (isSpiralReview) "Earlier check: match grammar" else "Match the grammar pattern",
                heroGlyph = grammar.meaning,
                subPrompt = ex?.en.orEmpty(),
                audioKey = ex?.audioMp3 ?: ex?.jp,
                correctOptionId = correctOpt.id,
                options = AntiSerialShuffler.fisherYates(rawOptions, rng),
                explainJp = grammar.pattern,
                explainReading = grammar.formation,
                explainEn = grammar.meaning,
                explainNote = grammar.nuanceNote,
                hintReading = ex?.kana.orEmpty(),
                targetWord = grammar.pattern,
                targetReading = grammar.formation,
                targetMeaning = grammar.meaning,
                nuanceNote = grammar.nuanceNote,
                exampleJp = ex?.jp.orEmpty(),
                exampleReading = ex?.kana.orEmpty(),
                exampleEn = ex?.en.orEmpty(),
                sentenceAudio = ex?.audioMp3 ?: ex?.jp,
                isKanaLookalike = false,
                grammarBadge = grammar.pattern,
                sourceItemId = grammar.id,
                isSpiralReview = isSpiralReview,
                isReask = isReask,
                speakerId = if (grammar.level == "N2") "rei" else "poko",
            )
        }

        val rawOptions = prompt.options.map { text ->
            LessonOption(id = nextId("gopt"), primaryText = text) to (text == prompt.answer)
        }
        val shuffled = AntiSerialShuffler.fisherYates(rawOptions, rng)
        val correctId = shuffled.firstOrNull { it.second }?.first?.id ?: shuffled.first().first.id
        val completed = prompt.sentence.replace("（　）", prompt.answer)

        return LessonQuestion(
            id = nextId("j_gc"),
            kind = ExerciseKind.JLPT_GRAMMAR_CLOZE,
            promptLabel = if (isSpiralReview) "Earlier check: complete sentence" else "Complete the sentence",
            heroGlyph = prompt.sentence,
            subPrompt = prompt.translation,
            audioKey = completed,
            correctOptionId = correctId,
            options = shuffled.map { it.first },
            explainJp = completed,
            explainReading = prompt.reading,
            explainEn = prompt.translation,
            explainNote = "${prompt.explanation} (${grammar.pattern}: ${grammar.meaning})",
            hintReading = prompt.reading,
            targetWord = grammar.pattern,
            targetReading = grammar.formation,
            targetMeaning = grammar.meaning,
            nuanceNote = prompt.explanation.ifBlank { grammar.nuanceNote },
            exampleJp = completed,
            exampleReading = prompt.reading,
            exampleEn = prompt.translation,
            sentenceAudio = completed,
            isKanaLookalike = false,
            grammarBadge = grammar.pattern,
            sourceItemId = grammar.id,
            isSpiralReview = isSpiralReview,
            isReask = isReask,
            speakerId = if (grammar.level == "N2") "rei" else "poko",
        )
    }

    /**
     * Rapid 4x2 Tap-to-Match pairs (`PAIR_MATCH_4X2`) for curated JLPT vocabulary.
     */
    fun buildVocabPairMatchQuestion(
        words: List<JlptVocabWord>,
        rng: Random = Random.Default,
    ): LessonQuestion {
        val chosen = mutableListOf<JlptVocabWord>()
        val usedWords = hashSetOf<String>()
        val usedMeanings = hashSetOf<String>()
        for (v in AntiSerialShuffler.fisherYates(words, rng)) {
            if (chosen.size >= 4) break
            val mKey = v.meaning.trim().lowercase()
            if (v.word in usedWords || mKey in usedMeanings) continue
            usedWords.add(v.word)
            usedMeanings.add(mKey)
            chosen.add(v)
        }
        return LessonQuestion(
            id = nextId("j_vmatch"),
            kind = ExerciseKind.PAIR_MATCH_4X2,
            promptLabel = "Match the 4 words",
            heroGlyph = "",
            subPrompt = "Tap each Japanese word and its English meaning",
            audioKey = null,
            correctOptionId = "matched_all",
            matchPairs = chosen.map { it.word to it.meaning },
            explainJp = chosen.joinToString(" · ") { "${it.word} (${it.reading})" },
            explainEn = chosen.joinToString(" · ") { it.meaning },
            targetWord = chosen.firstOrNull()?.word.orEmpty(),
            targetReading = chosen.firstOrNull()?.reading.orEmpty(),
            targetMeaning = chosen.firstOrNull()?.meaning.orEmpty(),
            isKanaLookalike = false,
            speakerId = "mina",
        )
    }

    /**
     * Rapid 4x2 Tap-to-Match pairs (`PAIR_MATCH_4X2`) for curated JLPT kanji.
     */
    fun buildKanjiPairMatchQuestion(
        kanjis: List<JlptKanji>,
        rng: Random = Random.Default,
    ): LessonQuestion {
        val chosen = mutableListOf<JlptKanji>()
        val usedGlyphs = hashSetOf<String>()
        val usedMeanings = hashSetOf<String>()
        for (k in AntiSerialShuffler.fisherYates(kanjis, rng)) {
            if (chosen.size >= 4) break
            val mKey = k.meaning.trim().lowercase()
            if (k.kanji in usedGlyphs || mKey in usedMeanings) continue
            usedGlyphs.add(k.kanji)
            usedMeanings.add(mKey)
            chosen.add(k)
        }
        return LessonQuestion(
            id = nextId("j_kmatch"),
            kind = ExerciseKind.PAIR_MATCH_4X2,
            promptLabel = "Match the 4 kanji",
            heroGlyph = "",
            subPrompt = "Tap each kanji and its core meaning",
            audioKey = null,
            correctOptionId = "matched_all",
            matchPairs = chosen.map { it.kanji to it.meaning },
            explainJp = chosen.joinToString(" · ") { "${it.kanji} (${primaryKanjiReading(it)})" },
            explainEn = chosen.joinToString(" · ") { it.meaning },
            targetWord = chosen.firstOrNull()?.kanji.orEmpty(),
            targetReading = chosen.firstOrNull()?.let(::primaryKanjiReading).orEmpty(),
            targetMeaning = chosen.firstOrNull()?.meaning.orEmpty(),
            isKanaLookalike = false,
            speakerId = "kenji",
        )
    }

    /**
     * Word-Tile `i+1` Sentence Builder (`SENTENCE_BUILD`) for a JLPT Vocab example sentence.
     */
    fun buildVocabSentenceBuildQuestion(
        vocab: JlptVocabWord,
        isSpiralReview: Boolean = false,
        isReask: Boolean = false,
        rng: Random = Random.Default,
    ): LessonQuestion {
        val sentence = vocab.exampleJp.ifBlank { vocab.word }
        val expected = chunkJapaneseSentence(sentence, anchor = vocab.word)
        val shuffled = shuffleTilesDistinctFromExpected(expected, rng)
        val posLabel = DistractorEngine.inferPos(vocab).label
        val audio = vocab.sentenceAudioMp3 ?: sentence
        return LessonQuestion(
            id = nextId("j_vsb"),
            kind = ExerciseKind.SENTENCE_BUILD,
            promptLabel = if (isSpiralReview) "Earlier check: build the sentence" else "Build the Japanese sentence",
            heroGlyph = vocab.exampleEn.ifBlank { vocab.meaning },
            subPrompt = "Tap tiles in natural Japanese order",
            audioKey = audio,
            correctOptionId = sentence,
            explainJp = sentence,
            explainReading = vocab.exampleKana.ifBlank { vocab.reading },
            explainEn = vocab.exampleEn.ifBlank { vocab.meaning },
            explainNote = "${vocab.word} (${vocab.reading}): ${vocab.meaning}",
            hintReading = vocab.exampleKana.ifBlank { vocab.reading },
            targetWord = vocab.word,
            targetReading = vocab.reading,
            targetMeaning = vocab.meaning,
            nuanceNote = "$posLabel · ${vocab.level}",
            exampleJp = sentence,
            exampleReading = vocab.exampleKana,
            exampleEn = vocab.exampleEn,
            sentenceAudio = audio,
            isKanaLookalike = false,
            sentenceTiles = shuffled,
            expectedTileOrder = expected,
            grammarBadge = "${vocab.word} (${vocab.level})",
            sourceItemId = vocab.id,
            isSpiralReview = isSpiralReview,
            isReask = isReask,
            speakerId = "kenji",
        )
    }

    /**
     * Word-Tile `i+1` Sentence Builder (`SENTENCE_BUILD`) for a JLPT Grammar pattern example sentence.
     */
    fun buildGrammarSentenceBuildQuestion(
        grammar: JlptGrammarPoint,
        exampleIndex: Int = 0,
        isSpiralReview: Boolean = false,
        isReask: Boolean = false,
        rng: Random = Random.Default,
    ): LessonQuestion {
        val ex = grammar.examples.getOrNull(exampleIndex % maxOf(1, grammar.examples.size))
            ?: grammar.examples.firstOrNull()
        val sentence = ex?.jp ?: grammar.pattern
        val expected = chunkJapaneseSentence(sentence)
        val shuffled = shuffleTilesDistinctFromExpected(expected, rng)
        val audio = ex?.audioMp3 ?: sentence
        return LessonQuestion(
            id = nextId("j_gsb"),
            kind = ExerciseKind.SENTENCE_BUILD,
            promptLabel = if (isSpiralReview) "Earlier check: build the sentence" else "Build the Japanese sentence",
            heroGlyph = ex?.en ?: grammar.meaning,
            subPrompt = "Arrange the tiles using ${grammar.pattern}",
            audioKey = audio,
            correctOptionId = sentence,
            explainJp = sentence,
            explainReading = ex?.kana.orEmpty(),
            explainEn = ex?.en ?: grammar.meaning,
            explainNote = grammar.nuanceNote,
            hintReading = ex?.kana.orEmpty(),
            targetWord = grammar.pattern,
            targetReading = grammar.formation,
            targetMeaning = grammar.meaning,
            nuanceNote = grammar.nuanceNote,
            exampleJp = sentence,
            exampleReading = ex?.kana.orEmpty(),
            exampleEn = ex?.en ?: grammar.meaning,
            sentenceAudio = audio,
            isKanaLookalike = false,
            sentenceTiles = shuffled,
            expectedTileOrder = expected,
            grammarBadge = grammar.pattern,
            sourceItemId = grammar.id,
            isSpiralReview = isSpiralReview,
            isReask = isReask,
            speakerId = "poko",
        )
    }

    fun buildReadingQuestion(
        passage: JlptReadingPassage,
        questionIndex: Int,
        rng: Random = Random.Default,
    ): LessonQuestion {
        val q = passage.questions[questionIndex % passage.questions.size]
        val rawOptions = q.options.map { opt ->
            LessonOption(id = nextId("ropt"), primaryText = opt) to (opt == q.answer)
        }
        val shuffled = AntiSerialShuffler.fisherYates(rawOptions, rng)
        val correctId = shuffled.firstOrNull { it.second }?.first?.id ?: shuffled.first().first.id
        val firstLine = passage.lines.firstOrNull()
        return LessonQuestion(
            id = nextId("j_rd"),
            kind = ExerciseKind.JLPT_READING_PASSAGE,
            promptLabel = "Reading check: ${passage.title}",
            heroGlyph = q.question,
            subPrompt = passage.setting,
            audioKey = firstLine?.jp,
            correctOptionId = correctId,
            options = shuffled.map { it.first },
            explainJp = passage.title,
            explainReading = firstLine?.kana.orEmpty(),
            explainEn = q.answer,
            explainNote = q.explanation,
            targetWord = passage.title,
            targetReading = passage.level,
            targetMeaning = q.answer,
            nuanceNote = q.explanation,
            exampleJp = firstLine?.jp.orEmpty(),
            exampleReading = firstLine?.kana.orEmpty(),
            exampleEn = firstLine?.en.orEmpty(),
            sentenceAudio = firstLine?.jp,
            isKanaLookalike = false,
            passage = passage,
            sourceItemId = passage.id,
            speakerId = "rei",
        )
    }

    /**
     * Builds a fresh-format intraday retry question (`isReask = true`) for any missed or
     * slow-recalled JLPT question, flipping exercise format whenever possible so the learner
     * truly recalls rather than recognizing button positions.
     */
    fun buildRetryQuestion(
        missed: LessonQuestion,
        repo: CurriculumRepository,
        audioEnabled: Boolean = true,
        rng: Random = Random.Default,
    ): LessonQuestion? {
        val itemId = missed.sourceItemId ?: return null

        repo.vocabById[itemId]?.let { vocab ->
            val pool = repo.vocabByLevel[vocab.level].orEmpty()
            return when (missed.kind) {
                ExerciseKind.JLPT_VOCAB_MEANING -> if (audioEnabled) {
                    buildVocabAudioQuestion(vocab, pool, repo, isReask = true, rng = rng)
                } else {
                    buildVocabSentenceBuildQuestion(vocab, isReask = true, rng = rng)
                }
                ExerciseKind.JLPT_VOCAB_AUDIO -> buildVocabMeaningQuestion(vocab, pool, repo, isReask = true, rng = rng)
                ExerciseKind.SENTENCE_BUILD -> buildVocabMeaningQuestion(vocab, pool, repo, isReask = true, rng = rng)
                else -> buildVocabMeaningQuestion(vocab, pool, repo, isReask = true, rng = rng)
            }
        }

        repo.kanjiById[itemId]?.let { kanji ->
            val pool = repo.kanjiByLevel[kanji.level].orEmpty()
            return when (missed.kind) {
                ExerciseKind.JLPT_KANJI_MEANING -> buildKanjiReadingQuestion(kanji, pool, repo, isReask = true, rng = rng)
                else -> buildKanjiMeaningQuestion(kanji, pool, repo, isReask = true, rng = rng)
            }
        }

        repo.grammarById[itemId]?.let { grammar ->
            return when (missed.kind) {
                ExerciseKind.JLPT_GRAMMAR_CLOZE -> if (grammar.examples.isNotEmpty()) {
                    buildGrammarSentenceBuildQuestion(grammar, exampleIndex = 0, isReask = true, rng = rng)
                } else {
                    buildGrammarClozeQuestion(grammar, promptIndex = 1, repo = repo, isReask = true, rng = rng)
                }
                else -> buildGrammarClozeQuestion(grammar, promptIndex = 1, repo = repo, isReask = true, rng = rng)
            }
        }

        return null
    }

    /**
     * Segments a Japanese sentence into 3..6 natural bunsetsu-style tiles without breaking
     * polite endings (`です`/`でした`/`ません`/`ください`) or splitting the target anchor word.
     */
    fun chunkJapaneseSentence(sentence: String, anchor: String = ""): List<String> {
        val s = sentence.trim()
        if (s.isEmpty()) return emptyList()
        if (s.length <= 3) return listOf(s)

        val breaks = hashSetOf<Int>()

        // 1. After Japanese comma
        for (i in s.indices) {
            if (s[i] == '、' && i + 1 < s.length) breaks.add(i + 1)
        }

        // 2. Before polite predicate endings when preceded by >= 2 chars
        for (ending in POLITE_ENDINGS) {
            val idx = s.indexOf(ending)
            if (idx >= 2) breaks.add(idx)
        }

        // 3. After bunsetsu case/topic particles (protecting です/でした/でも/では/ので/のに/とき/もの)
        for (match in PARTICLE_REGEX.findAll(s)) {
            val tok = match.value
            val pos = match.range.first
            val end = match.range.last + 1
            if (pos == 0 || end >= s.length) continue
            val nextTwo = s.substring(pos, minOf(pos + 2, s.length))
            if (tok == "で" && nextTwo in setOf("です", "でし", "でき", "でも", "では")) continue
            if (tok == "の" && nextTwo in setOf("ので", "のに")) continue
            if (tok == "に" && pos >= 1 && s.substring(pos - 1, pos + 1) == "のに") continue
            val nextChar = s.getOrNull(pos + 1)
            if (tok == "と" && nextChar in setOf('き', 'こ', 'っ', 'て')) continue
            if (tok == "も" && nextChar in setOf('の', 'う', 'っ')) continue
            if (tok == "が" && pos >= 1 && s.substring(pos - 1, pos + 1) in setOf("なが", "あが", "さが", "ちが")) continue

            if (anchor.isNotEmpty()) {
                val ai = s.indexOf(anchor)
                if (ai >= 0 && end in (ai + 1) until (ai + anchor.length)) continue
            }
            breaks.add(end)
        }

        // 4. Clean anchor boundaries
        if (anchor.length >= 2) {
            val ai = s.indexOf(anchor)
            if (ai >= 2) breaks.add(ai)
            if (ai >= 0 && ai + anchor.length < s.length) {
                val nxt = s[ai + anchor.length]
                if (nxt !in "はがをにでへともので、。？！か") {
                    breaks.add(ai + anchor.length)
                }
            }
        }

        val pts = (listOf(0, s.length) + breaks.filter { it in 1 until s.length }).distinct().sorted()
        val raw = mutableListOf<String>()
        for (i in 0 until pts.size - 1) {
            val piece = s.substring(pts[i], pts[i + 1])
            if (piece.isNotEmpty()) raw.add(piece)
        }

        // Merge 1-char orphans
        val merged = mutableListOf<String>()
        for (piece in raw) {
            when {
                merged.isNotEmpty() && piece.length == 1 -> merged[merged.lastIndex] = merged.last() + piece
                merged.isNotEmpty() && merged.last().length == 1 -> merged[merged.lastIndex] = merged.last() + piece
                else -> merged.add(piece)
            }
        }

        // Ensure at least 3 tiles when sentence is long enough, preferring script boundaries over raw midpoint
        while (merged.size < 3) {
            val longestIdx = merged.indices.maxByOrNull { merged[it].length } ?: break
            val seg = merged[longestIdx]
            if (seg.length < 4) break
            val splitAt = findBestScriptBoundary(seg) ?: (seg.length / 2)
            merged[longestIdx] = seg.substring(0, splitAt)
            merged.add(longestIdx + 1, seg.substring(splitAt))
        }

        // Cap cleanly at 6 tiles by merging shortest adjacent pair
        while (merged.size > 6) {
            var bestIdx = 0
            var bestLen = Int.MAX_VALUE
            for (i in 0 until merged.size - 1) {
                val combined = merged[i].length + merged[i + 1].length
                if (combined < bestLen) {
                    bestLen = combined
                    bestIdx = i
                }
            }
            merged[bestIdx] = merged[bestIdx] + merged[bestIdx + 1]
            merged.removeAt(bestIdx + 1)
        }

        return merged
    }

    private fun findBestScriptBoundary(seg: String): Int? {
        val mid = seg.length / 2
        var best: Int? = null
        var bestDist = Int.MAX_VALUE
        for (i in 2..(seg.length - 2)) {
            val prevType = charScriptClass(seg[i - 1])
            val currType = charScriptClass(seg[i])
            if (prevType != currType && !(prevType == 1 && currType == 2)) {
                // Prefer transitions like Hiragana->Kanji (冷たい|水を) or Kanji->Katakana (毎朝|コーヒーを)
                val dist = kotlin.math.abs(i - mid)
                if (dist < bestDist) {
                    bestDist = dist
                    best = i
                }
            }
        }
        return best
    }

    private fun charScriptClass(ch: Char): Int = when (ch) {
        in '\u4E00'..'\u9FFF' -> 1 // Kanji
        in '\u3040'..'\u309F' -> 2 // Hiragana
        in '\u30A0'..'\u30FF' -> 3 // Katakana
        else -> 4
    }

    private fun shuffleTilesDistinctFromExpected(expected: List<String>, rng: Random): List<String> {
        if (expected.size <= 1) return expected
        var shuffled = AntiSerialShuffler.fisherYates(expected, rng)
        if (shuffled == expected) {
            val swapped = expected.toMutableList()
            val tmp = swapped[0]
            swapped[0] = swapped[swapped.lastIndex]
            swapped[swapped.lastIndex] = tmp
            shuffled = swapped
        }
        return shuffled
    }
}
