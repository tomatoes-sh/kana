package app.kana.learn.engine

import app.kana.learn.IntradayAdaptiveEngine
import app.kana.learn.KanaViewModel
import app.kana.learn.model.DeckSummary
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.JlptVocabWord
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonSessionState
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsGrade
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnkiFirstCourseEngineTest {

    private val repo = TestFixtures.repo

    @Test
    fun zeroSpoilersAcrossLeechOddOneOutSpeedSwipeVocabAndKanjiMeaning() {
        val nu = repo.kanaById.getValue("h_nu")

        // 1. Leech drill title/subtitle NEVER reveals answer glyph or romaji
        val leech = KanaSessionBuilder.buildLeechDrillSession("h_nu", repo, emptyList(), rng = Random(1))
        assertEquals("Twin Mix-up Drill", leech.title)
        assertEquals("Spot subtle stroke differences against lookalikes", leech.subtitle)
        assertFalse("Leech title must not leak glyph", leech.title.contains(nu.glyph))
        assertFalse("Leech subtitle must not leak glyph", leech.subtitle.contains(nu.glyph))
        assertFalse("Leech title must not leak romaji", leech.title.lowercase().contains(nu.romaji))

        // 2. ODD_ONE_OUT NEVER renders answer glyph in heroGlyph or plays spoiler audio
        val odd = KanaQuestionFactory.buildQuestionForChar(nu, ExerciseKind.ODD_ONE_OUT, repo, rng = Random(2))
        assertEquals("", odd.heroGlyph)
        assertEquals("Spot the odd character out", odd.promptLabel)
        assertNull("ODD_ONE_OUT must not auto-play spoiler audio", odd.audioKey)
        assertEquals(4, odd.options.size)
        assertEquals(1, odd.options.count { it.primaryText == nu.glyph })
        assertTrue(odd.isKanaLookalike)

        // 3. SPEED_SWIPE NEVER prints romaji in subPrompt before swipe
        val swipe = KanaQuestionFactory.buildQuestionForChar(nu, ExerciseKind.SPEED_SWIPE, repo, rng = Random(3))
        assertEquals(nu.glyph, swipe.heroGlyph)
        assertEquals("", swipe.subPrompt)
        assertEquals(nu.romaji, swipe.explainReading)
        assertEquals(nu.romaji, swipe.hintReading)

        // 4. JLPT_VOCAB_MEANING & JLPT_KANJI_MEANING NEVER print reading in subPrompt
        val mizu = repo.vocabById.getValue("n5_v_mizu")
        val vm = JlptQuestionFactory.buildVocabMeaningQuestion(mizu, listOf(mizu), repo, rng = Random(4))
        assertEquals("", vm.subPrompt)
        assertEquals(mizu.reading, vm.hintReading)
        assertEquals(mizu.word, vm.targetWord)
        assertEquals(mizu.reading, vm.targetReading)
        assertEquals(mizu.meaning, vm.targetMeaning)
        assertTrue(vm.exampleJp.isNotBlank())
        assertTrue(vm.exampleEn.isNotBlank())
        assertFalse("JLPT vocab must NEVER open Kana LookalikeStrokeCanvas", vm.isKanaLookalike)

        val kanji = repo.kanjiByLevel.getValue("N5").first()
        val km = JlptQuestionFactory.buildKanjiMeaningQuestion(kanji, listOf(kanji), repo, rng = Random(5))
        assertEquals("", km.subPrompt)
        assertEquals(JlptQuestionFactory.primaryKanjiReading(kanji), km.hintReading)
        assertEquals(kanji.kanji, km.targetWord)
        assertEquals(kanji.meaning, km.targetMeaning)
        assertFalse("JLPT kanji must NEVER open Kana LookalikeStrokeCanvas", km.isKanaLookalike)

        // 5. Using [ふ] hint caps FSRS auto-grade at Hard even on sub-1s recall
        assertEquals(SrsGrade.EASY, Fsrs5Engine.deriveAutoGrade(correct = true, responseMs = 900L, usedHint = false))
        assertEquals(SrsGrade.HARD, Fsrs5Engine.deriveAutoGrade(correct = true, responseMs = 900L, usedHint = true))
    }

    @Test
    fun studyIntroPrecedesUnseenItemsAndSeparatesStep1FromStep2ByAtLeast3Slots() {
        // Kana lookalike cluster unit (unseen -> empty mastery)
        val loopUnit = repo.kanaUnitById.getValue("u_h_loop_trap")
        val kanaSession = KanaSessionBuilder.buildUnitSession(
            unit = loopUnit,
            repo = repo,
            masteryMap = emptyMap(),
            confusions = emptyList(),
            unlockedCharIds = loopUnit.charIds.toSet(),
            audioEnabled = true,
            rng = Random(17),
        )
        val kanaIntros = kanaSession.questions.takeWhile { it.kind == ExerciseKind.STUDY_INTRO }
        assertTrue("Unseen Kana unit must prepend 3-4 STUDY_INTRO cards", kanaIntros.size in 3..4)
        assertTrue("Kana unit must contain PAIR_MATCH_4X2", kanaSession.questions.any { it.kind == ExerciseKind.PAIR_MATCH_4X2 })
        assertTrue("Lookalike cluster unit must contain STROKE_TRACE", kanaSession.questions.any { it.kind == ExerciseKind.STROKE_TRACE })

        // Every introduced Kana char must be tested AFTER its intro and separated by >= 3 slots between Check A & Check B
        for (intro in kanaIntros) {
            val cid = intro.targetCharId!!
            val introIdx = kanaSession.questions.indexOf(intro)
            val quizIndices = kanaSession.questions.withIndex()
                .filter { (_, q) -> q.kind != ExerciseKind.STUDY_INTRO && q.targetCharId == cid }
                .map { it.index }
            assertTrue("Introduced kana $cid must have Step 1 and Step 2 checks", quizIndices.size >= 2)
            assertTrue("Check A must follow STUDY_INTRO", quizIndices[0] > introIdx)
            assertTrue("Check B must be >= 3 slots after Check A for $cid (got $quizIndices)", quizIndices[1] - quizIndices[0] >= 3)
        }

        // Known Kana unit (level >= 1) skips STUDY_INTRO
        val masteredMap = loopUnit.charIds.associateWith { MasteryRecord(charId = it, level = 2) }
        val reviewKana = KanaSessionBuilder.buildUnitSession(
            unit = loopUnit,
            repo = repo,
            masteryMap = masteredMap,
            confusions = emptyList(),
            unlockedCharIds = loopUnit.charIds.toSet(),
            rng = Random(18),
        )
        assertEquals("Already-seen unit should skip STUDY_INTRO", 0, reviewKana.questions.count { it.kind == ExerciseKind.STUDY_INTRO })

        // JLPT N5 Vocab Unit 1
        val n5u1 = repo.jlptUnitById.getValue("jlpt_n5_c1_u1_vocab")
        val jlptSession = JlptSessionBuilder.buildUnitSession(n5u1, repo, audioEnabled = true, rng = Random(21))
        val jlptIntros = jlptSession.questions.takeWhile { it.kind == ExerciseKind.STUDY_INTRO }
        assertEquals("Unseen JLPT vocab unit prepends 3 STUDY_INTRO cards", 3, jlptIntros.size)
        assertTrue("JLPT vocab unit includes PAIR_MATCH_4X2", jlptSession.questions.any { it.kind == ExerciseKind.PAIR_MATCH_4X2 })
        assertTrue("JLPT vocab unit includes SENTENCE_BUILD", jlptSession.questions.any { it.kind == ExerciseKind.SENTENCE_BUILD })

        for (intro in jlptIntros) {
            val itemId = intro.sourceItemId!!
            val introIdx = jlptSession.questions.indexOf(intro)
            val quizIndices = jlptSession.questions.withIndex()
                .filter { (_, q) -> q.kind != ExerciseKind.STUDY_INTRO && q.sourceItemId == itemId }
                .map { it.index }
            assertTrue("Introduced vocab $itemId must have Check A and Check B", quizIndices.size >= 2)
            assertTrue("Check A must follow STUDY_INTRO", quizIndices[0] > introIdx)
            assertTrue("Check B must be >= 3 slots after Check A for $itemId (got $quizIndices)", quizIndices[1] - quizIndices[0] >= 3)
        }
    }

    @Test
    fun pairMatchSentenceBuildAndStrokeTraceGenerateCleanPayloads() {
        // 1. PAIR_MATCH_4X2 for Kana, JLPT Vocab, JLPT Kanji
        val kanaPair = KanaQuestionFactory.buildPairMatchQuestion(
            listOf("h_nu", "h_me", "h_wa", "h_re").map { repo.kanaById.getValue(it) },
            repo,
            Random(5),
        )
        assertEquals(ExerciseKind.PAIR_MATCH_4X2, kanaPair.kind)
        assertEquals(4, kanaPair.matchPairs.size)
        assertEquals(4, kanaPair.matchPairs.map { it.first }.toSet().size)
        assertEquals(4, kanaPair.matchPairs.map { it.second }.toSet().size)

        val n5u1Vocab = repo.jlptUnitById.getValue("jlpt_n5_c1_u1_vocab").vocabIds.mapNotNull { repo.vocabById[it] }
        val vocabPair = JlptQuestionFactory.buildVocabPairMatchQuestion(n5u1Vocab, Random(6))
        assertEquals(ExerciseKind.PAIR_MATCH_4X2, vocabPair.kind)
        assertEquals(4, vocabPair.matchPairs.size)

        // 2. SENTENCE_BUILD across ALL 192 curated vocab & ALL 124 grammar points
        val rng = Random(31)
        for (v in repo.jlptBundle.vocab) {
            val q = JlptQuestionFactory.buildVocabSentenceBuildQuestion(v, rng = rng)
            assertEquals(ExerciseKind.SENTENCE_BUILD, q.kind)
            assertTrue("Vocab ${v.id} must yield 3..6 tiles (got ${q.expectedTileOrder})", q.expectedTileOrder.size in 3..6)
            assertEquals(v.exampleJp, q.expectedTileOrder.joinToString(""))
            assertEquals(q.expectedTileOrder.sorted(), q.sentenceTiles.sorted())
            assertNotEquals("Shuffled tiles must not start already solved for ${v.id}", q.expectedTileOrder, q.sentenceTiles)
            assertFalse(q.isKanaLookalike)
        }
        for (g in repo.jlptBundle.grammar) {
            val q = JlptQuestionFactory.buildGrammarSentenceBuildQuestion(g, rng = rng)
            assertEquals(ExerciseKind.SENTENCE_BUILD, q.kind)
            assertTrue("Grammar ${g.id} must yield 3..6 tiles (got ${q.expectedTileOrder})", q.expectedTileOrder.size in 3..6)
            assertEquals(g.examples.first().jp, q.expectedTileOrder.joinToString(""))
            assertEquals(g.pattern, q.grammarBadge)
            assertFalse(q.isKanaLookalike)
        }

        // 3. STROKE_TRACE for all 11 iconic Kana lookalikes
        for (id in KanaQuestionFactory.STROKE_TRACE_PRIORITY_IDS) {
            val ch = repo.kanaById.getValue(id)
            val trace = KanaQuestionFactory.buildStrokeTraceQuestion(ch)
            assertEquals(ExerciseKind.STROKE_TRACE, trace.kind)
            assertEquals(ch.glyph, trace.heroGlyph)
            assertTrue("Stroke cue must be populated for $id", trace.strokeHookCue.isNotBlank())
            assertTrue(trace.isKanaLookalike)
        }
    }

    @Test
    fun strictPosIsolationPreventsPronounsAndNumbersPollutingNounsAndTime() {
        val mizu = repo.vocabById.getValue("n5_v_mizu")
        val kyou = repo.vocabById.getValue("n5_v_kyou")
        assertEquals(CanonicalPos.NOUN, DistractorEngine.inferPos(mizu))
        assertEquals(CanonicalPos.TIME, DistractorEngine.inferPos(kyou))

        // Verify blank POS inference works across all buckets
        val blankVerb = JlptVocabWord("t_v", "N5", "食べる", "たべる", meaning = "to eat", pos = "")
        val blankIAdj = JlptVocabWord("t_ia", "N5", "大きい", "おおきい", meaning = "big", pos = "")
        val blankNaAdj = JlptVocabWord("t_na", "N5", "静かな", "しずかな", meaning = "quiet", pos = "")
        val blankPronoun = JlptVocabWord("t_pr", "N5", "それ", "それ", meaning = "that, that one", pos = "")
        val blankNum = JlptVocabWord("t_num", "N5", "四", "よん", meaning = "four", pos = "")
        val blankTime = JlptVocabWord("t_tm", "N5", "今日", "きょう", meaning = "today", pos = "")
        assertEquals(CanonicalPos.VERB, DistractorEngine.inferPos(blankVerb))
        assertEquals(CanonicalPos.I_ADJECTIVE, DistractorEngine.inferPos(blankIAdj))
        assertEquals(CanonicalPos.NA_ADJECTIVE, DistractorEngine.inferPos(blankNaAdj))
        assertEquals(CanonicalPos.PRONOUN, DistractorEngine.inferPos(blankPronoun))
        assertEquals(CanonicalPos.NUMBER, DistractorEngine.inferPos(blankNum))
        assertEquals(CanonicalPos.TIME, DistractorEngine.inferPos(blankTime))

        // Even when polluted core cards ("それ" that, "これ" this, "四" four, "一つ" one) are passed in unitPool,
        // they MUST NEVER appear as distractors for "water" (水) or "today" (今日)!
        val coreTop24 = repo.getCoreCardsInRange(1..24).map { repo.coreCardToJlptVocab(it, "N5") }
        val forbiddenMeanings = setOf("that, that one", "this, this one", "four", "one (thing)", "one", "two", "three")
        for (seed in 1..100) {
            val rng = Random(seed)
            val waterDistractors = DistractorEngine.buildJlptVocabDistractors(mizu, repo, 3, unitPool = coreTop24, rng = rng)
            assertEquals(3, waterDistractors.size)
            assertTrue(
                "Water distractors must all be NOUN (seed $seed): ${waterDistractors.map { it.meaning }}",
                waterDistractors.all { DistractorEngine.inferPos(it) == CanonicalPos.NOUN && it.meaning.lowercase() !in forbiddenMeanings },
            )

            val todayDistractors = DistractorEngine.buildJlptVocabDistractors(kyou, repo, 3, unitPool = coreTop24, rng = rng)
            assertEquals(3, todayDistractors.size)
            assertTrue(
                "Today distractors must all be TIME (seed $seed): ${todayDistractors.map { it.meaning }}",
                todayDistractors.all { DistractorEngine.inferPos(it) == CanonicalPos.TIME && it.meaning.lowercase() !in forbiddenMeanings },
            )
        }
    }

    @Test
    fun zeroCoreSliceBleedIntoThemedJlptUnitsAndMax20PctSpiralReview() {
        // Core 2k/6k retains all 5,999 cards intact
        assertEquals(5999, repo.coreCards.size)

        // Check ALL 64 themed JLPT units: zero core_* bleed!
        val rng = Random(44)
        for (unit in repo.jlptBundle.units) {
            val allowedIds = (unit.vocabIds + unit.kanjiIds + unit.grammarIds + listOfNotNull(unit.passageId)).toSet()
            val session = JlptSessionBuilder.buildUnitSession(unit, repo, rng = rng)
            for (q in session.questions) {
                val sid = q.sourceItemId ?: continue
                assertFalse("Core card $sid must NEVER bleed into themed unit ${unit.id}", sid.startsWith("core_"))
                assertTrue("Item $sid in ${unit.id} must come strictly from unit curated IDs", sid in allowedIds)
            }
        }

        // Specifically verify N5 Unit 1 has zero core_n5_* items (including Core #46 水 / Core #1 それ / Core #9 四)
        val n5u1 = repo.jlptUnitById.getValue("jlpt_n5_c1_u1_vocab")
        val u1Session = JlptSessionBuilder.buildUnitSession(n5u1, repo, rng = Random(101))
        assertTrue(u1Session.questions.none { it.sourceItemId?.startsWith("core_") == true })

        // Verify 20% Spiral Review draws up to 2 questions from earlier completed units' weak/due cards
        val n5u5 = repo.jlptUnitById.getValue("jlpt_n5_c2_u1_vocab")
        val earlierWeakIds = listOf("n5_v_kyou", "n5_v_ashita", "n5_k_ichi", "n5_v_jikan")
        val withSpiral = JlptSessionBuilder.buildUnitSession(
            unit = n5u5,
            repo = repo,
            spiralReviewItemIds = earlierWeakIds,
            rng = Random(102),
        )
        val spiralQs = withSpiral.questions.filter { it.isSpiralReview }
        assertTrue("Spiral review must inject 1..2 items (got ${spiralQs.size})", spiralQs.size in 1..2)
        assertTrue(
            "Spiral review must stay <= 20% of session (${spiralQs.size}/${withSpiral.questions.size})",
            spiralQs.size * 5 <= withSpiral.questions.size + 1,
        )
        assertTrue(spiralQs.all { it.sourceItemId in earlierWeakIds })
    }

    @Test
    fun adaptiveRequeueResetsComboAndInsertsRetry3SlotsAheadOnMissOrSlowRecallWithCap() {
        val n5u1 = repo.jlptUnitById.getValue("jlpt_n5_c1_u1_vocab")
        val baseSession = JlptSessionBuilder.buildUnitSession(n5u1, repo, knownItemIds = n5u1.vocabIds.toSet(), rng = Random(7))
        val firstMcqIdx = baseSession.questions.indexOfFirst { it.kind == ExerciseKind.JLPT_VOCAB_MEANING }
        assertTrue(firstMcqIdx >= 0)
        val q = baseSession.questions[firstMcqIdx]

        // 1. Fast correct increments comboStreak & maxCombo with no re-ask
        val fastOk = IntradayAdaptiveEngine.applyAnswerAdaptively(
            session = baseSession.copy(currentIndex = firstMcqIdx, combo = 2, comboStreak = 2, maxCombo = 2),
            question = q,
            correct = true,
            elapsedMs = 1500L,
            usedHint = false,
            repo = repo,
            rng = Random(1),
        )
        assertEquals(3, fastOk.nextCombo)
        assertEquals(3, fastOk.nextMaxCombo)
        assertFalse(fastOk.reaskInserted)

        // 2. Wrong answer resets comboStreak = 0, preserves maxCombo, inserts fresh-format retry 3 slots ahead
        val onMiss = IntradayAdaptiveEngine.applyAnswerAdaptively(
            session = baseSession.copy(currentIndex = firstMcqIdx, combo = 4, comboStreak = 4, maxCombo = 4),
            question = q,
            correct = false,
            elapsedMs = 1800L,
            usedHint = false,
            repo = repo,
            rng = Random(2),
        )
        assertEquals(0, onMiss.nextCombo)
        assertEquals(4, onMiss.nextMaxCombo)
        assertTrue(onMiss.reaskInserted)
        assertEquals(1, onMiss.nextReaskCount)
        val insertedAt = (firstMcqIdx + IntradayAdaptiveEngine.REASK_SLOT_OFFSET).coerceAtMost(baseSession.questions.size)
        val retryQ = onMiss.questions[insertedAt]
        assertTrue("Inserted question must be marked isReask", retryQ.isReask)
        assertEquals(q.sourceItemId, retryQ.sourceItemId)
        assertNotEquals("Retry should switch to a fresh format", q.kind, retryQ.kind)

        // 3. Slow correct response (> 4000ms hesitation) ALSO resets combo & inserts retry 3 slots ahead
        val onSlow = IntradayAdaptiveEngine.applyAnswerAdaptively(
            session = baseSession.copy(currentIndex = firstMcqIdx, combo = 3, comboStreak = 3, maxCombo = 5),
            question = q,
            correct = true,
            elapsedMs = 4600L,
            usedHint = false,
            repo = repo,
            rng = Random(3),
        )
        assertEquals(0, onSlow.nextCombo)
        assertEquals(5, onSlow.nextMaxCombo)
        assertTrue(onSlow.wasSlowHesitation)
        assertTrue(onSlow.reaskInserted)

        // 4. Slow response on JLPT_READING_PASSAGE does NOT trigger hesitation re-queue
        val readingQ = JlptQuestionFactory.buildReadingQuestion(repo.jlptBundle.passages.first(), 0, Random(4))
        val readingSession = LessonSessionState(LessonMode.JLPT_UNIT, "Read", "Sub", questions = listOf(readingQ))
        val slowReading = IntradayAdaptiveEngine.applyAnswerAdaptively(
            session = readingSession,
            question = readingQ,
            correct = true,
            elapsedMs = 9500L,
            usedHint = false,
            repo = repo,
            rng = Random(4),
        )
        assertFalse("Reading passage must not penalize >4s reading time", slowReading.reaskInserted)
        assertEquals(1, slowReading.nextCombo)

        // 5. Re-asks are capped cleanly at MAX_SESSION_REASKS and isReask never spawns recursive retries
        val capped = IntradayAdaptiveEngine.applyAnswerAdaptively(
            session = baseSession.copy(currentIndex = firstMcqIdx, reaskCount = IntradayAdaptiveEngine.MAX_SESSION_REASKS),
            question = q,
            correct = false,
            elapsedMs = 2000L,
            usedHint = false,
            repo = repo,
            rng = Random(5),
        )
        assertFalse("Re-ask cap prevents infinite loops", capped.reaskInserted)
        val noRecursive = IntradayAdaptiveEngine.applyAnswerAdaptively(
            session = baseSession.copy(currentIndex = firstMcqIdx),
            question = retryQ,
            correct = false,
            elapsedMs = 2000L,
            usedHint = false,
            repo = repo,
            rng = Random(6),
        )
        assertFalse("Retry question must not spawn recursive retry", noRecursive.reaskInserted)
    }

    @Test
    fun bidirectionalFsrs5SiblingsAndAutomaticSiblingBuryingWorkEndToEnd() {
        val now = 1_766_150_400_000L
        val today = "2026-12-19"
        val tomorrow = "2026-12-20"

        // 1. JLPT unit enrollment produces paired ::rec and ::prod siblings sharing exact noteId
        val n5u1 = repo.jlptUnitById.getValue("jlpt_n5_c1_u1_vocab")
        val jlptCards = JlptSessionBuilder.enrollCardsForJlptUnit(n5u1, repo, nowMs = now)
        val recKyou = jlptCards.firstOrNull { it.id == "n5_v_kyou::rec" }
        val prodKyou = jlptCards.firstOrNull { it.id == "n5_v_kyou::prod" }
        assertNotNull(recKyou)
        assertNotNull(prodKyou)
        assertEquals(recKyou!!.noteId, prodKyou!!.noteId)
        assertEquals(0, recKyou.cardOrd)
        assertEquals(1, prodKyou.cardOrd)
        assertEquals(SrsCard.DIRECTION_RECOGNITION, recKyou.cardDirection)
        assertEquals(SrsCard.DIRECTION_RECALL, prodKyou.cardDirection)
        assertEquals("今日", recKyou.frontText)
        assertEquals("today", recKyou.backText)
        assertEquals("today", prodKyou.frontText)
        assertEquals("今日", prodKyou.backText)
        assertTrue("Recognition must be queued before Production", recKyou.queueOrd < prodKyou.queueOrd)

        // 2. Kana unit enrollment produces paired ::rec and ::prod siblings sharing exact noteId
        val kanaCards = KanaSessionBuilder.enrollCardsForKanaUnit(listOf("h_nu", "h_me"), repo, nowMs = now)
        val recNu = kanaCards.first { it.id == "kana_h_nu::rec" }
        val prodNu = kanaCards.first { it.id == "kana_h_nu::prod" }
        assertEquals(recNu.noteId, prodNu.noteId)
        assertEquals("ぬ", recNu.frontText)
        assertEquals("nu", recNu.backText)
        assertEquals("nu", prodNu.frontText)
        assertEquals("ぬ", prodNu.backText)
        assertTrue(prodNu.isProductionCard)

        // 3. Grading Recognition today buries Production until tomorrow
        val (graded, afterBury) = Fsrs5Engine.scheduleCardAndBurySiblings(
            cards = listOf(recKyou, prodKyou),
            cardId = recKyou.id,
            grade = SrsGrade.EASY,
            nowMs = now,
            todayDayKey = today,
        )
        assertNotNull(graded)
        val buriedProd = afterBury.first { it.id == prodKyou.id }
        assertEquals("Production sibling must be buried for today", today, buriedProd.buriedUntilDay)

        val queueToday = Fsrs5Engine.selectAnkiQueue(afterBury, todayDayKey = today, nowMs = now)
        assertFalse("Buried Production card must NOT appear today", queueToday.orderedQueue.any { it.id == prodKyou.id })

        val queueTomorrow = Fsrs5Engine.selectAnkiQueue(afterBury, todayDayKey = tomorrow, nowMs = now + Fsrs5Engine.ONE_DAY_MS)
        assertTrue("Production sibling MUST unbury automatically tomorrow", queueTomorrow.orderedQueue.any { it.id == prodKyou.id })
    }

    @Test
    fun reviewDeckDefaultSyncAndGlobalSearchWorkAcrossAllCatalogs() {
        val decksWithN5 = listOf(
            DeckSummary("all", "All decks", dueCount = 20, newCount = 10, totalCount = 6080),
            DeckSummary("kana", "Kana", dueCount = 5, newCount = 5, totalCount = 92),
            DeckSummary("jlpt_n5", "JLPT N5", dueCount = 10, newCount = 10, totalCount = 40),
            DeckSummary("core2k6k", "Core 2k/6k", dueCount = 10, newCount = 10, totalCount = 5999),
        )
        assertEquals("kana", KanaViewModel.resolveDefaultReviewDeckId("kana", decksWithN5))
        assertEquals("jlpt_n5", KanaViewModel.resolveDefaultReviewDeckId("N5", decksWithN5))
        // Track with 0 enrolled cards falls back gracefully to core2k6k
        assertEquals("core2k6k", KanaViewModel.resolveDefaultReviewDeckId("N3", decksWithN5))

        val onlyAll = listOf(DeckSummary("all", "All decks", dueCount = 0, newCount = 0, totalCount = 0))
        assertEquals("all", KanaViewModel.resolveDefaultReviewDeckId("N2", onlyAll))

        // Global search hits Kanji, Grammar, Kana, and Core 2k/6k Vocab
        val waterSearch = KanaViewModel.searchCurriculum(repo, "water")
        assertTrue("Should find water kanji", waterSearch.kanji.any { it.kanji == "水" })
        assertTrue("Should find water vocab", waterSearch.vocab.any { it.word == "水" })

        val kanaSearch = KanaViewModel.searchCurriculum(repo, "ぬ")
        assertTrue("Should find ぬ in Kana catalog", kanaSearch.kana.any { it.id == "h_nu" })

        val grammarSearch = KanaViewModel.searchCurriculum(repo, "polite")
        assertTrue("Should find grammar points", grammarSearch.grammar.isNotEmpty())
        assertTrue(KanaViewModel.searchCurriculum(repo, "   ").isEmpty)
    }
}
