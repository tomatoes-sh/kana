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
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object JlptSessionBuilder {

    /**
     * Builds a themed JLPT unit session following the proven Anki-first Intraday Ladder:
     * 1. Strictly draws questions from the unit's OWN curated `unitVocab`, `unitKanji`,
     *    `unitGrammar`, and `passage` (ZERO uncurated Core 2k/6k `coreSlice` bleed!).
     * 2. Prepends up to 3 `STUDY_INTRO` encoding cards for unseen unit items (`id !in knownItemIds`).
     * 3. Step 1 (Fast Discrimination) -> `PAIR_MATCH_4X2` -> Step 2 (Active Recall Production:
     *    `SENTENCE_BUILD`, `JLPT_KANJI_READING`, `JLPT_GRAMMAR_CLOZE`) separated by >= 3 slots.
     * 4. Appends up to 20% (up to 2 questions) **Spiral Review** from earlier completed units'
     *    weak/due items (`spiralReviewItemIds`).
     */
    fun buildUnitSession(
        unit: JlptUnit,
        repo: CurriculumRepository,
        audioEnabled: Boolean = true,
        targetLength: Int = if (unit.kind == "checkpoint") 11 else 10,
        knownItemIds: Set<String> = emptySet(),
        spiralReviewItemIds: List<String> = emptyList(),
        rng: Random = Random.Default,
    ): LessonSessionState {
        val unitVocab = unit.vocabIds.mapNotNull { repo.vocabById[it] }
        val unitKanji = unit.kanjiIds.mapNotNull { repo.kanjiById[it] }
        val unitGrammar = unit.grammarIds.mapNotNull { repo.grammarById[it] }
        val passage = unit.passageId?.let { repo.passageById[it] }

        // Strictly curated distractor pool from this unit only (ZERO coreSlice pollution!)
        val vocabDistractorPool = unitVocab.filter { it.level == unit.level }

        // Up to 2 spiral review questions (at most 20% of session) strictly excluding current unit items
        val currentUnitIds = (unit.vocabIds + unit.kanjiIds + unit.grammarIds).toSet()
        val spiralQuestions = buildSpiralReviewQuestions(
            spiralReviewItemIds = spiralReviewItemIds.filter { it !in currentUnitIds },
            level = unit.level,
            repo = repo,
            audioEnabled = audioEnabled,
            maxCount = min(2, max(1, targetLength / 5)),
            rng = rng,
        )

        val questions = mutableListOf<LessonQuestion>()

        when (unit.kind) {
            "vocab" -> {
                val orderedCurated = AntiSerialShuffler.fisherYates(unitVocab, rng)
                val unseenVocab = orderedCurated.filter { it.id !in knownItemIds }
                val introVocab = unseenVocab.take(min(3, unseenVocab.size))

                // 1. STUDY_INTRO encoding cards for unseen items
                introVocab.forEach { v -> questions.add(JlptQuestionFactory.buildStudyIntroForVocab(v)) }

                // 2. Step 1 (Fast Discrimination): cover introduced words + unit peers (>= 3 slots)
                val step1Vocab = if (introVocab.isNotEmpty()) {
                    val extras = orderedCurated.filter { v -> introVocab.none { it.id == v.id } }
                    (introVocab + extras).take(max(3, introVocab.size + 1))
                } else {
                    orderedCurated.take(4)
                }
                step1Vocab.forEachIndexed { idx, v ->
                    questions.add(
                        if (idx % 2 == 1 && audioEnabled) {
                            JlptQuestionFactory.buildVocabAudioQuestion(v, vocabDistractorPool, repo, rng = rng)
                        } else {
                            JlptQuestionFactory.buildVocabMeaningQuestion(v, vocabDistractorPool, repo, rng = rng)
                        },
                    )
                }

                // 3. Rapid 4x2 Tap-to-Match on curated unit vocab (widens Step 1 -> Step 2 gap >= 3)
                if (unitVocab.size >= 4) {
                    questions.add(JlptQuestionFactory.buildVocabPairMatchQuestion(unitVocab, rng))
                }

                // 4. Step 2 (Active Recall Production >= 3 slots after Step 1): SENTENCE_BUILD + Audio/Kanji
                val step2Vocab = if (introVocab.isNotEmpty()) introVocab else orderedCurated.take(3)
                step2Vocab.forEachIndexed { idx, v ->
                    questions.add(
                        if (idx < 2 || !audioEnabled) {
                            JlptQuestionFactory.buildVocabSentenceBuildQuestion(v, rng = rng)
                        } else {
                            JlptQuestionFactory.buildVocabAudioQuestion(v, vocabDistractorPool, repo, rng = rng)
                        },
                    )
                }

                // Curated unit kanji reinforcement (if unit includes kanjiIds and room remains)
                val kanjiSlots = if (spiralQuestions.isEmpty()) 2 else 1
                AntiSerialShuffler.fisherYates(unitKanji, rng).take(kanjiSlots).forEachIndexed { idx, k ->
                    questions.add(
                        if (idx % 2 == 0) JlptQuestionFactory.buildKanjiMeaningQuestion(k, unitKanji, repo, rng = rng)
                        else JlptQuestionFactory.buildKanjiReadingQuestion(k, unitKanji, repo, rng = rng),
                    )
                }

                questions.addAll(spiralQuestions)
            }

            "kanji" -> {
                val ordered = AntiSerialShuffler.fisherYates(unitKanji, rng)
                val unseenKanji = ordered.filter { it.id !in knownItemIds }
                val introKanji = unseenKanji.take(min(3, unseenKanji.size))

                // 1. STUDY_INTRO encoding cards
                introKanji.forEach { k -> questions.add(JlptQuestionFactory.buildStudyIntroForKanji(k)) }

                // 2. Step 1: JLPT_KANJI_MEANING (spoiler-free!) for introduced + peer kanji (>= 3 slots)
                val step1Kanji = if (introKanji.isNotEmpty()) {
                    val extras = ordered.filter { k -> introKanji.none { it.id == k.id } }
                    (introKanji + extras).take(max(3, introKanji.size + 1))
                } else {
                    ordered.take(4)
                }
                step1Kanji.forEach { k ->
                    questions.add(JlptQuestionFactory.buildKanjiMeaningQuestion(k, unitKanji, repo, rng = rng))
                }

                // 3. Rapid 4x2 Kanji Pair Match
                if (unitKanji.size >= 4) {
                    questions.add(JlptQuestionFactory.buildKanjiPairMatchQuestion(unitKanji, rng))
                }

                // 4. Step 2 (>= 3 slots later): JLPT_KANJI_READING active recall
                val step2Kanji = if (introKanji.isNotEmpty()) introKanji else ordered.take(3)
                step2Kanji.forEach { k ->
                    questions.add(JlptQuestionFactory.buildKanjiReadingQuestion(k, unitKanji, repo, rng = rng))
                }

                // Curated unit vocab tie-in if available
                val vocabTie = AntiSerialShuffler.fisherYates(unitVocab, rng).take(if (spiralQuestions.isEmpty()) 2 else 1)
                vocabTie.forEach { v ->
                    questions.add(JlptQuestionFactory.buildVocabMeaningQuestion(v, vocabDistractorPool, repo, rng = rng))
                }

                questions.addAll(spiralQuestions)
            }

            "grammar" -> {
                val ordered = AntiSerialShuffler.fisherYates(unitGrammar, rng)
                val unseenGrammar = ordered.filter { it.id !in knownItemIds }
                val introGrammar = unseenGrammar.take(min(3, unseenGrammar.size))

                // 1. STUDY_INTRO encoding cards
                introGrammar.forEach { g -> questions.add(JlptQuestionFactory.buildStudyIntroForGrammar(g)) }

                // 2. Step 1: JLPT_GRAMMAR_CLOZE (prompt 0) covering all introduced patterns (>= 3 slots)
                val step1Grammar = if (introGrammar.isNotEmpty()) {
                    val extras = ordered.filter { g -> introGrammar.none { it.id == g.id } }
                    (introGrammar + extras).take(max(3, ordered.size))
                } else {
                    ordered
                }
                step1Grammar.forEach { g ->
                    questions.add(JlptQuestionFactory.buildGrammarClozeQuestion(g, promptIndex = 0, repo = repo, rng = rng))
                }

                // 3. Step 2 (>= 3 slots later): SENTENCE_BUILD + second cloze check
                val step2Grammar = if (introGrammar.isNotEmpty()) introGrammar else ordered.take(3)
                step2Grammar.forEachIndexed { idx, g ->
                    questions.add(JlptQuestionFactory.buildGrammarSentenceBuildQuestion(g, exampleIndex = idx, rng = rng))
                }
                step1Grammar.take(if (spiralQuestions.isEmpty()) 2 else 1).forEach { g ->
                    questions.add(JlptQuestionFactory.buildGrammarClozeQuestion(g, promptIndex = 1, repo = repo, rng = rng))
                }

                questions.addAll(spiralQuestions)
            }

            else -> {
                // "reading" and "checkpoint" units: strictly curated passage + grammar + kanji + vocab + spiral review
                val unseenGrammar = unitGrammar.filter { it.id !in knownItemIds }
                val unseenVocab = unitVocab.filter { it.id !in knownItemIds }
                if (unit.kind == "reading") {
                    unseenGrammar.take(1).forEach { questions.add(JlptQuestionFactory.buildStudyIntroForGrammar(it)) }
                    unseenVocab.take(2).forEach { questions.add(JlptQuestionFactory.buildStudyIntroForVocab(it)) }
                } else if (unseenVocab.isNotEmpty()) {
                    unseenVocab.take(2).forEach { questions.add(JlptQuestionFactory.buildStudyIntroForVocab(it)) }
                }

                if (passage != null) {
                    for (qi in passage.questions.indices) {
                        questions.add(JlptQuestionFactory.buildReadingQuestion(passage, qi, rng))
                    }
                }
                val orderedGrammar = AntiSerialShuffler.fisherYates(unitGrammar, rng)
                orderedGrammar.take(if (unit.kind == "checkpoint") 3 else 2).forEachIndexed { i, g ->
                    questions.add(JlptQuestionFactory.buildGrammarClozeQuestion(g, i % 2, repo, rng = rng))
                }
                if (unitVocab.size >= 4) {
                    questions.add(JlptQuestionFactory.buildVocabPairMatchQuestion(unitVocab, rng))
                }
                val orderedKanji = AntiSerialShuffler.fisherYates(unitKanji, rng)
                orderedKanji.take(2).forEachIndexed { i, k ->
                    questions.add(
                        if (i % 2 == 0) JlptQuestionFactory.buildKanjiMeaningQuestion(k, unitKanji, repo, rng = rng)
                        else JlptQuestionFactory.buildKanjiReadingQuestion(k, unitKanji, repo, rng = rng),
                    )
                }
                val orderedVocab = AntiSerialShuffler.fisherYates(unitVocab, rng)
                orderedVocab.take(2).forEachIndexed { idx, v ->
                    questions.add(
                        if (idx == 0) JlptQuestionFactory.buildVocabMeaningQuestion(v, vocabDistractorPool, repo, rng = rng)
                        else JlptQuestionFactory.buildVocabSentenceBuildQuestion(v, rng = rng),
                    )
                }
                if (orderedGrammar.isNotEmpty() && questions.none { it.kind == app.kana.learn.model.ExerciseKind.SENTENCE_BUILD }) {
                    questions.add(JlptQuestionFactory.buildGrammarSentenceBuildQuestion(orderedGrammar.first(), rng = rng))
                }
            }
        }

        val maxCoreSlots = (14 - spiralQuestions.size).coerceAtLeast(8)
        val finalQuestions = if (questions.any { it.isSpiralReview }) {
            questions.take(14)
        } else {
            questions.take(maxCoreSlots) + spiralQuestions
        }

        return LessonSessionState(
            mode = LessonMode.JLPT_UNIT,
            title = unit.title,
            subtitle = unit.subtitle,
            unitId = unit.id,
            chapterIndex = unit.chapterIndex,
            questions = finalQuestions,
            enrolledCardLabels = buildEnrolledLabels(unitVocab, unitKanji, unitGrammar),
        )
    }

    private fun buildSpiralReviewQuestions(
        spiralReviewItemIds: List<String>,
        level: String,
        repo: CurriculumRepository,
        audioEnabled: Boolean,
        maxCount: Int,
        rng: Random,
    ): List<LessonQuestion> {
        if (spiralReviewItemIds.isEmpty() || maxCount <= 0) return emptyList()
        val out = mutableListOf<LessonQuestion>()
        val usedIds = hashSetOf<String>()
        for (rawId in spiralReviewItemIds) {
            if (out.size >= maxCount) break
            val itemId = rawId.substringBefore("::").removePrefix("kanji_").removePrefix("grammar_")
            if (itemId in usedIds) continue

            val v = repo.vocabById[itemId]?.takeIf { it.level == level }
            if (v != null) {
                usedIds.add(itemId)
                val pool = repo.vocabByLevel[level].orEmpty()
                out.add(
                    if (out.size % 2 == 1 && audioEnabled) {
                        JlptQuestionFactory.buildVocabAudioQuestion(v, pool, repo, isSpiralReview = true, rng = rng)
                    } else {
                        JlptQuestionFactory.buildVocabMeaningQuestion(v, pool, repo, isSpiralReview = true, rng = rng)
                    },
                )
                continue
            }

            val k = repo.kanjiById[itemId]?.takeIf { it.level == level }
            if (k != null) {
                usedIds.add(itemId)
                val pool = repo.kanjiByLevel[level].orEmpty()
                out.add(
                    if (out.size % 2 == 0) JlptQuestionFactory.buildKanjiMeaningQuestion(k, pool, repo, isSpiralReview = true, rng = rng)
                    else JlptQuestionFactory.buildKanjiReadingQuestion(k, pool, repo, isSpiralReview = true, rng = rng),
                )
                continue
            }

            val g = repo.grammarById[itemId]?.takeIf { it.level == level }
            if (g != null) {
                usedIds.add(itemId)
                out.add(JlptQuestionFactory.buildGrammarClozeQuestion(g, promptIndex = 0, repo = repo, isSpiralReview = true, rng = rng))
            }
        }
        return out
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
            add(JlptQuestionFactory.buildStudyIntroForGrammar(grammar))
            for (i in grammar.quizPrompts.indices) add(JlptQuestionFactory.buildGrammarClozeQuestion(grammar, i, repo, rng = rng))
            if (grammar.examples.isNotEmpty()) {
                add(JlptQuestionFactory.buildGrammarSentenceBuildQuestion(grammar, exampleIndex = 0, rng = rng))
            }
            peers.forEach { add(JlptQuestionFactory.buildGrammarClozeQuestion(it, 0, repo, rng = rng)) }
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

    /**
     * Enrolls **bidirectional FSRS-5 sibling cards** for every curated item in [unit]:
     * - Card 1 (`${id}::rec`, cardOrd = 0): Recognition (`JP -> Reading + Meaning`)
     * - Card 2 (`${id}::prod`, cardOrd = 1): Production / Recall (`Meaning / Audio -> JP`)
     * Both siblings share the exact same `noteId` so Anki Sibling Burying automatically
     * buries Production until tomorrow whenever Recognition is graded today (and vice versa).
     */
    fun enrollCardsForJlptUnit(
        unit: JlptUnit,
        repo: CurriculumRepository,
        nowMs: Long = System.currentTimeMillis(),
        baseQueueOrd: Int = 0,
    ): List<SrsCard> {
        val deckId = "jlpt_${unit.level.lowercase()}"
        val recCards = linkedMapOf<String, SrsCard>()
        val prodCards = linkedMapOf<String, SrsCard>()

        unit.vocabIds.mapNotNull { repo.vocabById[it] }.forEach { v ->
            val noteId = "note_vocab_${v.id}"
            val wordAudio = v.audioMp3 ?: v.word
            val sentAudio = v.sentenceAudioMp3 ?: v.exampleJp
            recCards["${v.id}::rec"] = SrsCard(
                id = "${v.id}::rec",
                deckId = deckId,
                state = SrsState.NEW.id,
                dueAt = nowMs,
                frontText = v.word,
                readingText = v.reading,
                backText = v.meaning,
                exampleJp = v.exampleJp,
                exampleReading = v.exampleKana,
                exampleEn = v.exampleEn,
                wordAudio = wordAudio,
                sentenceAudio = sentAudio,
                noteId = noteId,
                cardOrd = 0,
            )
            prodCards["${v.id}::prod"] = SrsCard(
                id = "${v.id}::prod",
                deckId = deckId,
                state = SrsState.NEW.id,
                dueAt = nowMs,
                frontText = v.meaning,
                readingText = v.reading,
                backText = v.word,
                exampleJp = v.exampleJp,
                exampleReading = v.exampleKana,
                exampleEn = v.exampleEn,
                wordAudio = wordAudio,
                sentenceAudio = sentAudio,
                noteId = noteId,
                cardOrd = 1,
            )
        }

        unit.kanjiIds.mapNotNull { repo.kanjiById[it] }.forEach { k ->
            val ex = k.examples.firstOrNull()
            val noteId = "note_kanji_${k.id}"
            val reading = JlptQuestionFactory.primaryKanjiReading(k)
            val wordAudio = ex?.audioMp3 ?: ex?.word ?: k.kanji
            recCards["${k.id}::rec"] = SrsCard(
                id = "${k.id}::rec",
                deckId = deckId,
                state = SrsState.NEW.id,
                dueAt = nowMs,
                frontText = k.kanji,
                readingText = reading,
                backText = k.meaning,
                exampleJp = ex?.word.orEmpty(),
                exampleReading = ex?.reading.orEmpty(),
                exampleEn = ex?.meaning.orEmpty(),
                wordAudio = wordAudio,
                noteId = noteId,
                cardOrd = 0,
            )
            prodCards["${k.id}::prod"] = SrsCard(
                id = "${k.id}::prod",
                deckId = deckId,
                state = SrsState.NEW.id,
                dueAt = nowMs,
                frontText = k.meaning,
                readingText = reading,
                backText = k.kanji,
                exampleJp = ex?.word.orEmpty(),
                exampleReading = ex?.reading.orEmpty(),
                exampleEn = ex?.meaning.orEmpty(),
                wordAudio = wordAudio,
                noteId = noteId,
                cardOrd = 1,
            )
        }

        unit.grammarIds.mapNotNull { repo.grammarById[it] }.forEach { g ->
            val ex = g.examples.firstOrNull()
            val noteId = "note_grammar_${g.id}"
            val audio = ex?.audioMp3 ?: ex?.jp.orEmpty()
            recCards["${g.id}::rec"] = SrsCard(
                id = "${g.id}::rec",
                deckId = deckId,
                state = SrsState.NEW.id,
                dueAt = nowMs,
                frontText = g.pattern,
                readingText = g.formation,
                backText = g.meaning,
                exampleJp = ex?.jp.orEmpty(),
                exampleReading = ex?.kana.orEmpty(),
                exampleEn = ex?.en.orEmpty(),
                wordAudio = audio,
                sentenceAudio = audio,
                noteId = noteId,
                cardOrd = 0,
            )
            prodCards["${g.id}::prod"] = SrsCard(
                id = "${g.id}::prod",
                deckId = deckId,
                state = SrsState.NEW.id,
                dueAt = nowMs,
                frontText = g.meaning,
                readingText = g.formation,
                backText = g.pattern,
                exampleJp = ex?.jp.orEmpty(),
                exampleReading = ex?.kana.orEmpty(),
                exampleEn = ex?.en.orEmpty(),
                wordAudio = audio,
                sentenceAudio = audio,
                noteId = noteId,
                cardOrd = 1,
            )
        }

        val orderedRec = recCards.values.mapIndexed { idx, c -> c.copy(queueOrd = baseQueueOrd + idx) }
        val orderedProd = prodCards.values.mapIndexed { idx, c -> c.copy(queueOrd = baseQueueOrd + orderedRec.size + idx) }
        return orderedRec + orderedProd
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
