package app.kana.learn.engine

import app.kana.learn.data.CurriculumRepository
import app.kana.learn.model.HomeUnitPreviewItem
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.model.JlptUnit
import app.kana.learn.model.JlptVocabWord
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsState
import kotlin.math.min
import kotlin.random.Random

object JlptSessionBuilder {

    fun buildUnitSession(
        unit: JlptUnit,
        repo: CurriculumRepository,
        audioEnabled: Boolean = true,
        targetLength: Int = if (unit.kind == "checkpoint") 11 else 10,
        rng: Random = Random.Default,
    ): LessonSessionState {
        val desired = targetLength.coerceIn(8, 12)
        val unitVocab = unit.vocabIds.mapNotNull { repo.vocabById[it] }
        val unitKanji = unit.kanjiIds.mapNotNull { repo.kanjiById[it] }
        val unitGrammar = unit.grammarIds.mapNotNull { repo.grammarById[it] }
        val passage = unit.passageId?.let { repo.passageById[it] }

        val coreSlice = repo.getCoreCardsInRange(repo.unitCoreRanges[unit.id])
            .map { repo.coreCardToJlptVocab(it, unit.level) }
        val vocabDistractorPool = (unitVocab + coreSlice.take(24)).filter { it.level == unit.level }

        val questions = mutableListOf<LessonQuestion>()

        when (unit.kind) {
            "vocab" -> {
                val orderedCurated = AntiSerialShuffler.fisherYates(unitVocab, rng)
                val curatedWords = orderedCurated.map { it.word }.toSet()
                val orderedCore = AntiSerialShuffler.fisherYates(coreSlice.filter { it.word !in curatedWords }, rng)
                val vocabQuota = desired - if (unitKanji.isNotEmpty()) 2 else 0
                val coreCount = if (orderedCore.isNotEmpty()) min(3, vocabQuota / 3) else 0
                val chosen = orderedCurated.take(vocabQuota - coreCount) + orderedCore.take(coreCount)

                chosen.forEachIndexed { idx, v ->
                    questions.add(
                        if (idx % 2 == 1 && audioEnabled) JlptQuestionFactory.buildVocabAudioQuestion(v, vocabDistractorPool, repo, rng)
                        else JlptQuestionFactory.buildVocabMeaningQuestion(v, vocabDistractorPool, repo, rng),
                    )
                }
                AntiSerialShuffler.fisherYates(unitKanji, rng).take(2).forEachIndexed { idx, k ->
                    questions.add(
                        if (idx % 2 == 0) JlptQuestionFactory.buildKanjiMeaningQuestion(k, unitKanji, repo, rng)
                        else JlptQuestionFactory.buildKanjiReadingQuestion(k, unitKanji, repo, rng),
                    )
                }
            }

            "kanji" -> {
                val ordered = AntiSerialShuffler.fisherYates(unitKanji, rng)
                if (ordered.isNotEmpty()) {
                    for (i in 0 until desired) {
                        val k = ordered[i % ordered.size]
                        questions.add(
                            if (i % 2 == 0) JlptQuestionFactory.buildKanjiMeaningQuestion(k, unitKanji, repo, rng)
                            else JlptQuestionFactory.buildKanjiReadingQuestion(k, unitKanji, repo, rng),
                        )
                    }
                }
            }

            "grammar" -> {
                val ordered = AntiSerialShuffler.fisherYates(unitGrammar, rng)
                if (ordered.isNotEmpty()) {
                    var pass = 0
                    while (questions.size < desired) {
                        val g = ordered[pass % ordered.size]
                        questions.add(JlptQuestionFactory.buildGrammarClozeQuestion(g, pass / ordered.size, repo, rng))
                        pass += 1
                    }
                }
            }

            else -> {
                if (passage != null) {
                    for (qi in passage.questions.indices) {
                        if (questions.size >= desired) break
                        questions.add(JlptQuestionFactory.buildReadingQuestion(passage, qi, rng))
                    }
                }
                val orderedGrammar = AntiSerialShuffler.fisherYates(unitGrammar, rng)
                val grammarSlots = min(orderedGrammar.size, if (unit.kind == "checkpoint") 4 else 3)
                for (i in 0 until grammarSlots) {
                    if (questions.size >= desired) break
                    questions.add(JlptQuestionFactory.buildGrammarClozeQuestion(orderedGrammar[i], i % 2, repo, rng))
                }
                val orderedKanji = AntiSerialShuffler.fisherYates(unitKanji, rng)
                for (i in 0 until min(orderedKanji.size, 2)) {
                    if (questions.size >= desired) break
                    questions.add(
                        if (i % 2 == 0) JlptQuestionFactory.buildKanjiMeaningQuestion(orderedKanji[i], unitKanji, repo, rng)
                        else JlptQuestionFactory.buildKanjiReadingQuestion(orderedKanji[i], unitKanji, repo, rng),
                    )
                }
                val orderedVocab = AntiSerialShuffler.fisherYates(unitVocab, rng)
                var vIdx = 0
                while (questions.size < desired) {
                    if (vIdx < orderedVocab.size) {
                        val v = orderedVocab[vIdx]
                        questions.add(
                            if (vIdx % 2 == 0 && audioEnabled) JlptQuestionFactory.buildVocabAudioQuestion(v, vocabDistractorPool, repo, rng)
                            else JlptQuestionFactory.buildVocabMeaningQuestion(v, vocabDistractorPool, repo, rng),
                        )
                        vIdx += 1
                    } else if (orderedGrammar.isNotEmpty()) {
                        questions.add(JlptQuestionFactory.buildGrammarClozeQuestion(orderedGrammar[questions.size % orderedGrammar.size], 1, repo, rng))
                    } else if (orderedKanji.isNotEmpty()) {
                        questions.add(JlptQuestionFactory.buildKanjiReadingQuestion(orderedKanji[questions.size % orderedKanji.size], unitKanji, repo, rng))
                    } else {
                        break
                    }
                }
            }
        }

        return LessonSessionState(
            mode = LessonMode.JLPT_UNIT,
            title = unit.title,
            subtitle = unit.subtitle,
            unitId = unit.id,
            chapterIndex = unit.chapterIndex,
            questions = questions.take(12),
            enrolledCardLabels = buildEnrolledLabels(unitVocab, unitKanji, unitGrammar),
        )
    }

    fun buildGrammarDrillSession(
        grammarId: String,
        repo: CurriculumRepository,
        rng: Random = Random.Default,
    ): LessonSessionState {
        val grammar = repo.grammarById[grammarId]
            ?: return LessonSessionState(LessonMode.GRAMMAR_DRILL, "Grammar Drill", "Pattern not found")
        val peers = AntiSerialShuffler.fisherYates(
            repo.grammarByLevel[grammar.level].orEmpty().filter { it.id != grammar.id },
            rng,
        ).take(2)
        val questions = buildList {
            for (i in grammar.quizPrompts.indices) add(JlptQuestionFactory.buildGrammarClozeQuestion(grammar, i, repo, rng))
            if (isEmpty()) add(JlptQuestionFactory.buildGrammarClozeQuestion(grammar, 0, repo, rng))
            peers.forEach { add(JlptQuestionFactory.buildGrammarClozeQuestion(it, 0, repo, rng)) }
        }
        return LessonSessionState(
            mode = LessonMode.GRAMMAR_DRILL,
            title = "Grammar: ${grammar.pattern}",
            subtitle = grammar.meaning,
            chapterIndex = grammar.chapterIndex ?: 1,
            questions = questions,
            enrolledCardLabels = listOf(grammar.pattern to grammar.meaning),
        )
    }

    fun buildHomePreviewItemsForJlptUnit(
        unit: JlptUnit,
        repo: CurriculumRepository,
    ): List<HomeUnitPreviewItem> = when (unit.kind) {
        "kanji" -> unit.kanjiIds.mapNotNull { repo.kanjiById[it] }.take(3).map { k ->
            val ex = k.examples.firstOrNull()
            HomeUnitPreviewItem(k.kanji, JlptQuestionFactory.primaryKanjiReading(k), k.meaning, ex?.audioMp3 ?: ex?.word ?: k.kanji)
        }
        "grammar" -> unit.grammarIds.mapNotNull { repo.grammarById[it] }.take(3).map { g ->
            val ex = g.examples.firstOrNull()
            HomeUnitPreviewItem(g.pattern, g.formation, g.meaning, ex?.audioMp3 ?: ex?.jp)
        }
        "reading" -> buildList {
            unit.passageId?.let { repo.passageById[it] }?.let { p ->
                add(HomeUnitPreviewItem(p.title, "${p.lines.size} lines", p.setting, p.lines.firstOrNull()?.jp))
            }
            unit.grammarIds.mapNotNull { repo.grammarById[it] }.take(2).forEach { g ->
                add(HomeUnitPreviewItem(g.pattern, g.formation, g.meaning, g.examples.firstOrNull()?.jp))
            }
        }.take(3)
        "checkpoint" -> buildList {
            unit.kanjiIds.firstOrNull()?.let { repo.kanjiById[it] }?.let { k ->
                add(HomeUnitPreviewItem(k.kanji, JlptQuestionFactory.primaryKanjiReading(k), k.meaning, k.examples.firstOrNull()?.word ?: k.kanji))
            }
            unit.grammarIds.firstOrNull()?.let { repo.grammarById[it] }?.let { g ->
                add(HomeUnitPreviewItem(g.pattern, g.formation, g.meaning, g.examples.firstOrNull()?.jp))
            }
            unit.vocabIds.firstOrNull()?.let { repo.vocabById[it] }?.let { v ->
                add(HomeUnitPreviewItem(v.word, v.reading, v.meaning, v.audioMp3 ?: v.word))
            }
        }.take(3)
        else -> unit.vocabIds.mapNotNull { repo.vocabById[it] }.take(3).map { v ->
            HomeUnitPreviewItem(v.word, v.reading, v.meaning, v.audioMp3 ?: v.word)
        }
    }

    fun enrollCardsForJlptUnit(
        unit: JlptUnit,
        repo: CurriculumRepository,
        nowMs: Long = System.currentTimeMillis(),
    ): List<SrsCard> {
        val deckId = "jlpt_${unit.level.lowercase()}"
        val out = linkedMapOf<String, SrsCard>()
        unit.vocabIds.mapNotNull { repo.vocabById[it] }.forEach { v ->
            out[v.id] = SrsCard(
                id = v.id,
                deckId = deckId,
                state = SrsState.NEW.id,
                dueAt = nowMs,
                frontText = v.word,
                readingText = v.reading,
                backText = v.meaning,
                exampleJp = v.exampleJp,
                exampleReading = v.exampleKana,
                exampleEn = v.exampleEn,
                wordAudio = v.audioMp3 ?: v.word,
                sentenceAudio = v.sentenceAudioMp3 ?: v.exampleJp,
            )
        }
        unit.kanjiIds.mapNotNull { repo.kanjiById[it] }.forEach { k ->
            val ex = k.examples.firstOrNull()
            out[k.id] = SrsCard(
                id = k.id,
                deckId = deckId,
                state = SrsState.NEW.id,
                dueAt = nowMs,
                frontText = k.kanji,
                readingText = JlptQuestionFactory.primaryKanjiReading(k),
                backText = k.meaning,
                exampleJp = ex?.word.orEmpty(),
                exampleReading = ex?.reading.orEmpty(),
                exampleEn = ex?.meaning.orEmpty(),
                wordAudio = ex?.audioMp3 ?: ex?.word ?: k.kanji,
            )
        }
        unit.grammarIds.mapNotNull { repo.grammarById[it] }.forEach { g ->
            val ex = g.examples.firstOrNull()
            out[g.id] = SrsCard(
                id = g.id,
                deckId = deckId,
                state = SrsState.NEW.id,
                dueAt = nowMs,
                frontText = g.pattern,
                readingText = g.formation,
                backText = g.meaning,
                exampleJp = ex?.jp.orEmpty(),
                exampleReading = ex?.kana.orEmpty(),
                exampleEn = ex?.en.orEmpty(),
                wordAudio = ex?.audioMp3 ?: ex?.jp.orEmpty(),
            )
        }
        return out.values.toList()
    }

    private fun buildEnrolledLabels(
        vocab: List<JlptVocabWord>,
        kanji: List<JlptKanji>,
        grammar: List<JlptGrammarPoint>,
    ): List<Pair<String, String>> = buildList {
        vocab.take(4).forEach { add(it.word to it.meaning) }
        kanji.take(3).forEach { add(it.kanji to it.meaning) }
        grammar.take(3).forEach { add(it.pattern to it.meaning) }
    }
}
