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

    private fun nextId(prefix: String): String = "${prefix}_${idCounter.getAndIncrement()}"

    fun primaryKanjiReading(k: JlptKanji): String = when {
        k.kunyomi.isNotEmpty() && k.onyomi.isNotEmpty() -> "${k.kunyomi[0]} / ${k.onyomi[0]}"
        k.kunyomi.isNotEmpty() -> k.kunyomi[0]
        k.onyomi.isNotEmpty() -> k.onyomi[0]
        else -> k.meaning
    }

    fun buildVocabMeaningQuestion(
        vocab: JlptVocabWord,
        unitPool: List<JlptVocabWord>,
        repo: CurriculumRepository,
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
        return LessonQuestion(
            id = nextId("j_vm"),
            kind = ExerciseKind.JLPT_VOCAB_MEANING,
            promptLabel = "Pick the meaning",
            heroGlyph = vocab.word,
            subPrompt = vocab.reading,
            audioKey = vocab.audioMp3 ?: vocab.word,
            correctOptionId = correctOpt.id,
            options = AntiSerialShuffler.fisherYates(rawOptions, rng),
            explainJp = vocab.exampleJp.ifBlank { vocab.word },
            explainReading = vocab.reading,
            explainEn = vocab.meaning,
            explainNote = vocab.exampleEn.ifBlank { "${vocab.word} (${vocab.reading}): ${vocab.meaning}" },
        )
    }

    fun buildVocabAudioQuestion(
        vocab: JlptVocabWord,
        unitPool: List<JlptVocabWord>,
        repo: CurriculumRepository,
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
        return LessonQuestion(
            id = nextId("j_va"),
            kind = ExerciseKind.JLPT_VOCAB_AUDIO,
            promptLabel = "Listen and match the word",
            heroGlyph = "",
            subPrompt = vocab.pos,
            audioKey = vocab.audioMp3 ?: vocab.word,
            correctOptionId = correctOpt.id,
            options = AntiSerialShuffler.fisherYates(rawOptions, rng),
            explainJp = vocab.word,
            explainReading = vocab.reading,
            explainEn = vocab.meaning,
            explainNote = vocab.exampleEn,
        )
    }

    fun buildKanjiMeaningQuestion(
        kanji: JlptKanji,
        unitPool: List<JlptKanji>,
        repo: CurriculumRepository,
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
        return LessonQuestion(
            id = nextId("j_km"),
            kind = ExerciseKind.JLPT_KANJI_MEANING,
            promptLabel = "What does this kanji mean?",
            heroGlyph = kanji.kanji,
            subPrompt = primaryKanjiReading(kanji),
            audioKey = ex?.audioMp3 ?: ex?.word ?: kanji.kanji,
            correctOptionId = correctOpt.id,
            options = AntiSerialShuffler.fisherYates(rawOptions, rng),
            explainJp = ex?.word ?: kanji.kanji,
            explainReading = ex?.reading ?: primaryKanjiReading(kanji),
            explainEn = kanji.meaning,
            explainNote = kanji.radicalHint,
        )
    }

    fun buildKanjiReadingQuestion(
        kanji: JlptKanji,
        unitPool: List<JlptKanji>,
        repo: CurriculumRepository,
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
        return LessonQuestion(
            id = nextId("j_kr"),
            kind = ExerciseKind.JLPT_KANJI_READING,
            promptLabel = "Pick the kanji reading",
            heroGlyph = kanji.kanji,
            subPrompt = kanji.meaning,
            audioKey = ex?.audioMp3 ?: ex?.word ?: kanji.kanji,
            correctOptionId = correctOpt.id,
            options = AntiSerialShuffler.fisherYates(rawOptions, rng),
            explainJp = kanji.kanji,
            explainReading = reading,
            explainEn = kanji.meaning,
            explainNote = kanji.radicalHint,
        )
    }

    fun buildGrammarClozeQuestion(
        grammar: JlptGrammarPoint,
        promptIndex: Int,
        repo: CurriculumRepository,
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
                promptLabel = "Match the grammar pattern",
                heroGlyph = grammar.meaning,
                subPrompt = ex?.en.orEmpty(),
                audioKey = ex?.audioMp3 ?: ex?.jp,
                correctOptionId = correctOpt.id,
                options = AntiSerialShuffler.fisherYates(rawOptions, rng),
                explainJp = grammar.pattern,
                explainReading = grammar.formation,
                explainEn = grammar.meaning,
                explainNote = grammar.nuanceNote,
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
            promptLabel = "Complete the sentence",
            heroGlyph = prompt.sentence,
            subPrompt = prompt.translation,
            audioKey = completed,
            correctOptionId = correctId,
            options = shuffled.map { it.first },
            explainJp = completed,
            explainReading = prompt.reading,
            explainEn = prompt.translation,
            explainNote = "${prompt.explanation} (${grammar.pattern}: ${grammar.meaning})",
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
        return LessonQuestion(
            id = nextId("j_rd"),
            kind = ExerciseKind.JLPT_READING_PASSAGE,
            promptLabel = "Reading Check: ${passage.title}",
            heroGlyph = q.question,
            subPrompt = passage.setting,
            audioKey = passage.lines.firstOrNull()?.jp,
            correctOptionId = correctId,
            options = shuffled.map { it.first },
            explainJp = passage.title,
            explainEn = q.answer,
            explainNote = q.explanation,
            passage = passage,
        )
    }
}
