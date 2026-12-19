package app.kana.learn

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import app.kana.learn.data.KanaDatabase
import app.kana.learn.engine.AntiSerialShuffler
import app.kana.learn.engine.Fsrs5Engine
import app.kana.learn.engine.FsrsPreset
import app.kana.learn.engine.TestFixtures
import app.kana.learn.model.CardFlag
import app.kana.learn.model.FsrsMemoryState
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsGrade
import app.kana.learn.model.SrsState
import java.time.ZoneOffset
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FsrsAnkiV3Test {

    private lateinit var context: Context
    private val createdDbNames = mutableListOf<String>()
    private val baseTime = 1_766_150_400_000L // 2025-12-19T12:00:00Z
    private val todayKey = "2025-12-19"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        createdDbNames.forEach { name ->
            runCatching { context.deleteDatabase(name) }
        }
        createdDbNames.clear()
    }

    private fun openFreshDb(tag: String): KanaDatabase {
        val dbName = "test_${tag}_${System.nanoTime()}.db"
        createdDbNames += dbName
        return KanaDatabase(context, dbName)
    }

    private fun makeNewCard(
        id: String,
        deckId: String = "core2k6k",
        noteId: String = "note_$id",
        cardOrd: Int = 0,
        queueOrd: Int = 0,
        front: String = "字$id",
        back: String = "meaning_$id",
    ): SrsCard = SrsCard(
        id = id,
        deckId = deckId,
        state = SrsState.NEW.id,
        dueAt = baseTime,
        frontText = front,
        readingText = "reading_$id",
        backText = back,
        noteId = noteId,
        cardOrd = cardOrd,
        queueOrd = queueOrd,
    )

    @Test
    fun uniqueIntroducedDayCapHoldsAcross50ReviewsAndClearsOnUndo() {
        val db = openFreshDb("intro_cap")
        try {
            val cards = (1..25).map { idx ->
                makeNewCard(id = "c_$idx", deckId = "core2k6k", noteId = "note_core_c_$idx", queueOrd = idx)
            }
            db.insertSrsCardsIgnore(cards)

            val preset = FsrsPreset(enableFuzz = false)
            var now = baseTime
            var totalLogRows = 0

            // Review the first 5 unique cards 5 times each (25 total review_log rows!)
            for (idx in 1..5) {
                val id = "c_$idx"
                val grades = listOf(SrsGrade.AGAIN, SrsGrade.AGAIN, SrsGrade.HARD, SrsGrade.GOOD, SrsGrade.GOOD)
                for (grade in grades) {
                    val current = db.getSrsCard(id)!!
                    val log = Fsrs5Engine.createReviewLog(current, grade, 1500L, now, todayKey)
                    val updated = Fsrs5Engine.scheduleCard(current, grade, now, preset, todayDayKey = todayKey)
                    db.recordReviewGradeAndBurySiblings(log, updated, todayKey)
                    totalLogRows += 1
                    now += 65_000L
                }
            }

            assertEquals("Expected 25 review logs", 25, totalLogRows)
            assertEquals("Unique introduced count must be 5, never 25", 5, db.countIntroducedToday("core2k6k", todayKey))

            val cutoffAfter5 = now + preset.learnAheadLimitMin * Fsrs5Engine.ONE_MINUTE_MS
            val summaryAfter5 = db.queryDeckSummaryCounts(todayKey, now, cutoffAfter5).first { it.deckId == "core2k6k" }
            assertEquals(5, summaryAfter5.introducedTodayCount)
            val remainingNewAfter5 = (10 - summaryAfter5.introducedTodayCount).coerceAtLeast(0)
            assertEquals(5, remainingNewAfter5)

            // Review cards 6..10 five times each -> 50 total review_log rows, 10 unique cards introduced
            var lastNewFirstLogId = -1L
            for (idx in 6..10) {
                val id = "c_$idx"
                val grades = listOf(SrsGrade.AGAIN, SrsGrade.AGAIN, SrsGrade.HARD, SrsGrade.GOOD, SrsGrade.GOOD)
                for ((step, grade) in grades.withIndex()) {
                    val current = db.getSrsCard(id)!!
                    val log = Fsrs5Engine.createReviewLog(current, grade, 1400L, now, todayKey)
                    val updated = Fsrs5Engine.scheduleCard(current, grade, now, preset, todayDayKey = todayKey)
                    val logId = db.recordReviewGradeAndBurySiblings(log, updated, todayKey)
                    if (idx == 10 && step == 0) lastNewFirstLogId = logId
                    totalLogRows += 1
                    now += 65_000L
                }
            }

            assertEquals(50, totalLogRows)
            assertEquals("Cap reached at 10 unique cards despite 50 reviews", 10, db.countIntroducedToday("core2k6k", todayKey))

            val cutoffAfter10 = now + preset.learnAheadLimitMin * Fsrs5Engine.ONE_MINUTE_MS
            val introduced = db.countIntroducedToday("core2k6k", todayKey)
            val candidates = db.queryActiveQueueCandidates("core2k6k", todayKey, (10 - introduced).coerceAtLeast(0), now, cutoffAfter10)
            val queue = Fsrs5Engine.selectAnkiQueue(candidates, todayKey, newPerDay = 10, introducedTodayCount = introduced, nowMs = now, preset = preset)
            assertEquals("No 11th NEW card may surface today", 0, queue.newCount)

            val summaryRows = db.queryDeckSummaryCounts(todayKey, now, cutoffAfter10)
            val deckSummaries = KanaViewModel.buildDeckSummariesFromRows(summaryRows, emptyList(), app.kana.learn.model.UserSettings(newDeckCardsPerDay = 10))
            val coreSummary = deckSummaries.first { it.id == "core2k6k" }
            assertEquals(queue.newCount, coreSummary.newCount)
            assertEquals(queue.learningCount, coreSummary.learningCount)
            assertEquals(queue.reviewCount, coreSummary.reviewDueCount)
            assertEquals(queue.totalDue, coreSummary.dueCount)

            // Verify Undo of a NEW card's first review clears introducedDay and frees 1 cap slot
            val card11 = db.getSrsCard("c_11")!!
            val log11 = Fsrs5Engine.createReviewLog(card11, SrsGrade.GOOD, 1200L, now, todayKey)
            val graded11 = Fsrs5Engine.scheduleCard(card11, SrsGrade.GOOD, now, preset, todayDayKey = todayKey)
            assertEquals(todayKey, graded11.introducedDay)
            val log11Id = db.recordReviewGradeAndBurySiblings(log11, graded11, todayKey)
            assertEquals(11, db.countIntroducedToday("core2k6k", todayKey))

            val latestLog = db.loadLatestReviewLog()!!
            assertEquals(log11Id, latestLog.id)
            val restored11 = Fsrs5Engine.restoreCardFromUndo(latestLog)!!
            assertEquals(SrsState.NEW.id, restored11.state)
            assertNull("Undo of first review must clear introducedDay", restored11.introducedDay)
            db.undoReviewAndUnburySiblings(restored11, latestLog.id)
            assertEquals(10, db.countIntroducedToday("core2k6k", todayKey))
            assertTrue(lastNewFirstLogId > 0L)
        } finally {
            db.close()
        }
    }

    @Test
    fun fullStateMachineNewLearningReviewLapseRelearningReview() {
        val preset = FsrsPreset(enableFuzz = false)
        val fresh = makeNewCard("sm_1")

        // 1. NEW card transitions
        val nAgain = Fsrs5Engine.scheduleCard(fresh, SrsGrade.AGAIN, baseTime, preset, todayKey)
        assertEquals(SrsState.LEARNING.id, nAgain.state)
        assertEquals(0, nAgain.fsrs.stepIndex)
        assertEquals(0, nAgain.fsrs.reps)
        assertEquals(0, nAgain.fsrs.lapses)
        assertEquals(baseTime + 1 * Fsrs5Engine.ONE_MINUTE_MS, nAgain.dueAt)
        assertEquals(Fsrs5Engine.initStability(SrsGrade.AGAIN), nAgain.fsrs.stability, 1e-6)
        assertEquals(todayKey, nAgain.introducedDay)

        val nHard = Fsrs5Engine.scheduleCard(fresh, SrsGrade.HARD, baseTime, preset, todayKey)
        assertEquals(SrsState.LEARNING.id, nHard.state)
        assertEquals(0, nHard.fsrs.stepIndex)
        assertEquals(baseTime + 6 * Fsrs5Engine.ONE_MINUTE_MS, nHard.dueAt)
        assertEquals(Fsrs5Engine.initStability(SrsGrade.HARD), nHard.fsrs.stability, 1e-6)

        val nGood = Fsrs5Engine.scheduleCard(fresh, SrsGrade.GOOD, baseTime, preset, todayKey)
        assertEquals(SrsState.LEARNING.id, nGood.state)
        assertEquals(1, nGood.fsrs.stepIndex)
        assertEquals(baseTime + 10 * Fsrs5Engine.ONE_MINUTE_MS, nGood.dueAt)
        assertEquals(Fsrs5Engine.initStability(SrsGrade.GOOD), nGood.fsrs.stability, 1e-6)

        val nEasy = Fsrs5Engine.scheduleCard(fresh, SrsGrade.EASY, baseTime, preset, todayKey)
        assertEquals(SrsState.REVIEW.id, nEasy.state)
        assertEquals(0, nEasy.fsrs.stepIndex)
        assertEquals(1, nEasy.fsrs.reps)
        assertTrue("NEW + EASY must graduate at >= 4d", nEasy.fsrs.scheduledDays >= 4.0)

        // 2. LEARNING intraday stability does NOT compound on repeated Again/Hard
        var retrying = nAgain
        var t = baseTime
        repeat(5) {
            t += 60_000L
            retrying = Fsrs5Engine.scheduleCard(retrying, SrsGrade.AGAIN, t, preset, todayKey)
            assertEquals(SrsState.LEARNING.id, retrying.state)
            assertEquals(0, retrying.fsrs.stepIndex)
            assertEquals(0, retrying.fsrs.lapses)
            assertEquals(Fsrs5Engine.initStability(SrsGrade.AGAIN), retrying.fsrs.stability, 1e-6)
        }
        // HARD keeps stepIndex unchanged (0 -> 6m)
        t += 60_000L
        val lHard0 = Fsrs5Engine.scheduleCard(retrying, SrsGrade.HARD, t, preset, todayKey)
        assertEquals(0, lHard0.fsrs.stepIndex)
        assertEquals(t + 6 * Fsrs5Engine.ONE_MINUTE_MS, lHard0.dueAt)
        assertTrue("HARD increases difficulty", lHard0.fsrs.difficulty > retrying.fsrs.difficulty)

        // GOOD advances step 0 -> step 1 (10m)
        t += 6 * Fsrs5Engine.ONE_MINUTE_MS
        val lStep1 = Fsrs5Engine.scheduleCard(lHard0, SrsGrade.GOOD, t, preset, todayKey)
        assertEquals(SrsState.LEARNING.id, lStep1.state)
        assertEquals(1, lStep1.fsrs.stepIndex)
        assertEquals(t + 10 * Fsrs5Engine.ONE_MINUTE_MS, lStep1.dueAt)

        // HARD on step 1 stays step 1 (10m)
        t += 10 * Fsrs5Engine.ONE_MINUTE_MS
        val lHard1 = Fsrs5Engine.scheduleCard(lStep1, SrsGrade.HARD, t, preset, todayKey)
        assertEquals(1, lHard1.fsrs.stepIndex)
        assertEquals(t + 10 * Fsrs5Engine.ONE_MINUTE_MS, lHard1.dueAt)

        // GOOD on step 1 after earlier AGAIN graduates at 1d
        t += 10 * Fsrs5Engine.ONE_MINUTE_MS
        val gradAfterAgain = Fsrs5Engine.scheduleCard(lHard1, SrsGrade.GOOD, t, preset, todayKey)
        assertEquals(SrsState.REVIEW.id, gradAfterAgain.state)
        assertEquals(1, gradAfterAgain.fsrs.reps)
        assertEquals(0, gradAfterAgain.fsrs.stepIndex)
        assertEquals(1.0, gradAfterAgain.fsrs.scheduledDays, 1e-6)

        // Clean NEW -> GOOD -> GOOD graduates at ~3d (not 1d)
        val cleanGrad = Fsrs5Engine.scheduleCard(nGood, SrsGrade.GOOD, baseTime + 10 * Fsrs5Engine.ONE_MINUTE_MS, preset, todayKey)
        assertEquals(SrsState.REVIEW.id, cleanGrad.state)
        assertEquals(1, cleanGrad.fsrs.reps)
        assertEquals(3.0, cleanGrad.fsrs.scheduledDays, 1e-6)

        // LEARNING + EASY strictly > GOOD graduation and >= 4d
        val learningEasy = Fsrs5Engine.scheduleCard(nGood, SrsGrade.EASY, baseTime + 10 * Fsrs5Engine.ONE_MINUTE_MS, preset, todayKey)
        assertEquals(SrsState.REVIEW.id, learningEasy.state)
        assertTrue(learningEasy.fsrs.scheduledDays > cleanGrad.fsrs.scheduledDays && learningEasy.fsrs.scheduledDays >= 4.0)

        // 3. REVIEW monotonic recall & LAPSE -> RELEARNING
        val revTime = cleanGrad.dueAt
        val rHard = Fsrs5Engine.scheduleCard(cleanGrad, SrsGrade.HARD, revTime, preset, "2025-12-22")
        val rGood = Fsrs5Engine.scheduleCard(cleanGrad, SrsGrade.GOOD, revTime, preset, "2025-12-22")
        val rEasy = Fsrs5Engine.scheduleCard(cleanGrad, SrsGrade.EASY, revTime, preset, "2025-12-22")
        assertTrue("1 <= hard < good < easy", 1.0 <= rHard.fsrs.scheduledDays && rHard.fsrs.scheduledDays < rGood.fsrs.scheduledDays && rGood.fsrs.scheduledDays < rEasy.fsrs.scheduledDays)
        assertEquals("introducedDay must never be overwritten on later days", todayKey, rGood.introducedDay)

        // Advance card to larger stability then lapse it
        val matureRev = rEasy.copy(
            fsrs = rEasy.fsrs.copy(stability = 25.0, scheduledDays = 25.0, reps = 4),
            lastReviewAt = revTime,
            dueAt = revTime + 25 * Fsrs5Engine.ONE_DAY_MS,
        )
        val lapseTime = matureRev.dueAt
        val lapsed = Fsrs5Engine.scheduleCard(matureRev, SrsGrade.AGAIN, lapseTime, preset, "2026-01-16")
        assertEquals(SrsState.RELEARNING.id, lapsed.state)
        assertEquals(1, lapsed.fsrs.lapses)
        assertFalse(lapsed.isLeech)
        assertEquals(0, lapsed.fsrs.stepIndex)
        assertEquals(lapseTime + 10 * Fsrs5Engine.ONE_MINUTE_MS, lapsed.dueAt)
        assertTrue("Post-lapse stability drops", lapsed.fsrs.stability < matureRev.fsrs.stability)
        assertTrue("Post-lapse target stored in scheduledDays", lapsed.fsrs.scheduledDays >= 1.0)
        val expectedPostLapseTarget = lapsed.fsrs.scheduledDays.roundToInt()

        // 4. RELEARNING retries do NOT increment lapses again!
        var rel = lapsed
        var rt = lapseTime
        repeat(3) {
            rt += 10 * Fsrs5Engine.ONE_MINUTE_MS
            rel = Fsrs5Engine.scheduleCard(rel, SrsGrade.AGAIN, rt, preset, "2026-01-16")
            assertEquals(SrsState.RELEARNING.id, rel.state)
            assertEquals(0, rel.fsrs.stepIndex)
            assertEquals("Intraday relearning Again must NOT increment lapses", 1, rel.fsrs.lapses)
            assertEquals(rt + 10 * Fsrs5Engine.ONE_MINUTE_MS, rel.dueAt)
        }

        // RELEARNING + HARD -> 15m (1.5x of 10m step)
        rt += 10 * Fsrs5Engine.ONE_MINUTE_MS
        val relHard = Fsrs5Engine.scheduleCard(rel, SrsGrade.HARD, rt, preset, "2026-01-16")
        assertEquals(SrsState.RELEARNING.id, relHard.state)
        assertEquals(rt + 15 * Fsrs5Engine.ONE_MINUTE_MS, relHard.dueAt)

        // RELEARNING + GOOD -> re-graduates to REVIEW at stored post-lapse target
        rt += 15 * Fsrs5Engine.ONE_MINUTE_MS
        val reGradGood = Fsrs5Engine.scheduleCard(relHard, SrsGrade.GOOD, rt, preset, "2026-01-16")
        assertEquals(SrsState.REVIEW.id, reGradGood.state)
        assertEquals(matureRev.fsrs.reps + 1, reGradGood.fsrs.reps)
        assertEquals(expectedPostLapseTarget.toDouble(), reGradGood.fsrs.scheduledDays, 1e-6)

        // RELEARNING + EASY -> re-graduates strictly > GOOD
        val reGradEasy = Fsrs5Engine.scheduleCard(relHard, SrsGrade.EASY, rt, preset, "2026-01-16")
        assertEquals(SrsState.REVIEW.id, reGradEasy.state)
        assertTrue(reGradEasy.fsrs.scheduledDays > reGradGood.fsrs.scheduledDays)
    }

    @Test
    fun gradeMonotonicityStageBadgesAndActionSubtitlesAcrossAllStates() {
        val fuzzedPreset = FsrsPreset(enableFuzz = true)
        val newCard = makeNewCard("m_new")
        val learnStep0 = Fsrs5Engine.scheduleCard(newCard, SrsGrade.AGAIN, baseTime, fuzzedPreset, todayKey)
        val learnStep1 = Fsrs5Engine.scheduleCard(newCard, SrsGrade.GOOD, baseTime, fuzzedPreset, todayKey)
        val reviewCard = SrsCard(
            id = "m_rev",
            deckId = "core2k6k",
            state = SrsState.REVIEW.id,
            fsrs = FsrsMemoryState(stability = 10.0, difficulty = 5.0, scheduledDays = 10.0, reps = 3),
            dueAt = baseTime,
            lastReviewAt = baseTime - 10 * Fsrs5Engine.ONE_DAY_MS,
        )
        val relearnCard = Fsrs5Engine.scheduleCard(reviewCard, SrsGrade.AGAIN, baseTime, fuzzedPreset, todayKey)

        for (card in listOf(newCard, learnStep0, learnStep1, reviewCard, relearnCard)) {
            val dAgain = Fsrs5Engine.scheduleCard(card, SrsGrade.AGAIN, baseTime, fuzzedPreset, todayKey).dueAt
            val dHard = Fsrs5Engine.scheduleCard(card, SrsGrade.HARD, baseTime, fuzzedPreset, todayKey).dueAt
            val dGood = Fsrs5Engine.scheduleCard(card, SrsGrade.GOOD, baseTime, fuzzedPreset, todayKey).dueAt
            val dEasy = Fsrs5Engine.scheduleCard(card, SrsGrade.EASY, baseTime, fuzzedPreset, todayKey).dueAt
            assertTrue("Strict monotonicity failed for ${card.id} (${card.state}): $dAgain < $dHard < $dGood < $dEasy", dAgain < dHard && dHard < dGood && dGood < dEasy)
        }

        // Stage badges
        assertEquals("New \u00B7 Step 1 of 2", Fsrs5Engine.formatCardStageBadge(newCard, baseTime))
        assertEquals("Learning \u00B7 Step 1 of 2", Fsrs5Engine.formatCardStageBadge(learnStep0, baseTime))
        assertEquals("Learning \u00B7 Step 2 of 2", Fsrs5Engine.formatCardStageBadge(learnStep1, baseTime))
        assertEquals("Relearning \u00B7 Lapse", Fsrs5Engine.formatCardStageBadge(relearnCard, baseTime))
        assertEquals("Review \u00B7 90% recall", Fsrs5Engine.formatCardStageBadge(reviewCard, baseTime))

        // Action subtitles
        val newSubs = Fsrs5Engine.gradeActionSubtitles(newCard)
        assertEquals("Reset", newSubs[SrsGrade.AGAIN])
        assertEquals("Hold step", newSubs[SrsGrade.HARD])
        assertEquals("Step 2", newSubs[SrsGrade.GOOD])
        assertEquals("Graduate", newSubs[SrsGrade.EASY])

        val step1Subs = Fsrs5Engine.gradeActionSubtitles(learnStep1)
        assertEquals("Graduate", step1Subs[SrsGrade.GOOD])

        val revSubs = Fsrs5Engine.gradeActionSubtitles(reviewCard)
        assertEquals("Relearn", revSubs[SrsGrade.AGAIN])
        assertEquals("Closer", revSubs[SrsGrade.HARD])
        assertEquals("Target 90%", revSubs[SrsGrade.GOOD])
        assertEquals("Boost", revSubs[SrsGrade.EASY])

        // Non-blocking undo toast formatting on grade
        assertEquals("Graded Again (1m)", KanaViewModel.formatGradedUndoToast(SrsGrade.AGAIN, baseTime + Fsrs5Engine.ONE_MINUTE_MS, baseTime))
        assertEquals("Graded Good (10m)", KanaViewModel.formatGradedUndoToast(SrsGrade.GOOD, baseTime + 10 * Fsrs5Engine.ONE_MINUTE_MS, baseTime))
        assertEquals("Graded Easy (4d)", KanaViewModel.formatGradedUndoToast(SrsGrade.EASY, baseTime + 4 * Fsrs5Engine.ONE_DAY_MS, baseTime))
    }

    @Test
    fun ankiV3InterleavingFourReviewsPerOneNewAndThreeCounters() {
        val dueLearning = SrsCard(id = "l1", deckId = "core2k6k", state = SrsState.LEARNING.id, dueAt = baseTime - 5000L)
        val learnAhead = SrsCard(id = "la1", deckId = "core2k6k", state = SrsState.LEARNING.id, dueAt = baseTime + 5 * Fsrs5Engine.ONE_MINUTE_MS)
        val reviews = (1..8).map { i ->
            SrsCard(
                id = "r$i",
                deckId = "core2k6k",
                state = SrsState.REVIEW.id,
                dueAt = baseTime - (100 - i) * 1000L,
                isLeech = i == 7,
            )
        }
        val newCards = listOf(
            makeNewCard("n3", queueOrd = 30),
            makeNewCard("n1", queueOrd = 10),
            makeNewCard("n2", queueOrd = 20),
        )

        val sel = Fsrs5Engine.selectAnkiQueue(
            cards = newCards + reviews + listOf(learnAhead, dueLearning),
            todayDayKey = todayKey,
            newPerDay = 10,
            introducedTodayCount = 0,
            nowMs = baseTime,
        )

        assertEquals(3, sel.newCount)
        assertEquals(2, sel.learningCount)
        assertEquals(8, sel.reviewCount)
        assertEquals(13, sel.totalDue)
        assertEquals("l1", sel.nextCard?.id)
        assertEquals("r7", sel.peekCard?.id) // leech prioritized first among reviews

        // Order: l1, then 4 reviews (r7, r1, r2, r3), then n1, then 4 reviews (r4, r5, r6, r8), then n2, n3, then la1
        assertEquals(
            listOf("l1", "r7", "r1", "r2", "r3", "n1", "r4", "r5", "r6", "r8", "n2", "n3", "la1"),
            sel.orderedQueue.map { it.id },
        )
    }

    @Test
    fun siblingBuryingAndUndoInSqliteV2() {
        val db = openFreshDb("siblings")
        try {
            val sib0 = makeNewCard("sib_0", deckId = "jlpt_n5", noteId = "note_kanji_k1", cardOrd = 0, queueOrd = 0)
            val sib1 = makeNewCard("sib_1", deckId = "jlpt_n5", noteId = "note_kanji_k1", cardOrd = 1, queueOrd = 1)
            val other = makeNewCard("other_0", deckId = "jlpt_n5", noteId = "note_kanji_k2", cardOrd = 0, queueOrd = 2)
            db.insertSrsCardsIgnore(listOf(sib0, sib1, other))

            // Grade sib_0 -> sib_1 must be buried for today, other_0 untouched
            val log = Fsrs5Engine.createReviewLog(sib0, SrsGrade.GOOD, 1300L, baseTime, todayKey)
            val updated0 = Fsrs5Engine.scheduleCard(sib0, SrsGrade.GOOD, baseTime, todayDayKey = todayKey)
            val logId = db.recordReviewGradeAndBurySiblings(log, updated0, todayKey)

            assertEquals(todayKey, db.getSrsCard("sib_1")?.buriedUntilDay)
            assertNull(db.getSrsCard("other_0")?.buriedUntilDay)

            val cutoff = baseTime + 20 * Fsrs5Engine.ONE_MINUTE_MS
            val candidates = db.queryActiveQueueCandidates("jlpt_n5", todayKey, 10, baseTime, cutoff)
            assertFalse("Buried sibling must be excluded from active candidates", candidates.any { it.id == "sib_1" })
            assertTrue("Unrelated card remains active", candidates.any { it.id == "other_0" })

            // Undo -> restores sib_0 AND unburies sib_1
            val restored0 = Fsrs5Engine.restoreCardFromUndo(db.loadLatestReviewLog()!!)!!
            db.undoReviewAndUnburySiblings(restored0, logId)

            assertEquals(SrsState.NEW.id, db.getSrsCard("sib_0")?.state)
            assertNull(db.getSrsCard("sib_0")?.introducedDay)
            assertNull("Undo must unbury sibling", db.getSrsCard("sib_1")?.buriedUntilDay)

            val restoredCandidates = db.queryActiveQueueCandidates("jlpt_n5", todayKey, 10, baseTime, cutoff)
            assertTrue(restoredCandidates.any { it.id == "sib_0" })
            assertTrue(restoredCandidates.any { it.id == "sib_1" })
        } finally {
            db.close()
        }
    }

    @Test
    fun learnAheadCooldownPreventsImmediateRepeatAndStudyAheadOverrides() {
        val cardA = SrsCard(
            id = "card_a",
            deckId = "kana",
            state = SrsState.LEARNING.id,
            dueAt = baseTime + 60_000L,
            lastReviewAt = baseTime,
        )

        // 5 seconds after grading card_a (only card left, < 45s) -> cooldown blocks immediate repeat
        val duringCooldown = Fsrs5Engine.selectAnkiQueue(
            cards = listOf(cardA),
            todayDayKey = todayKey,
            newPerDay = 5,
            introducedTodayCount = 5,
            nowMs = baseTime + 5_000L,
            lastReviewedCardId = "card_a",
            lastReviewedAtMs = baseTime,
            forceLearnAhead = false,
        )
        assertNull("Must not flash same card 5s after grading", duringCooldown.nextCard)
        assertEquals(cardA.dueAt, duringCooldown.nextLearningReadyAtMs)
        assertEquals(1, duringCooldown.learningPendingCount)
        assertEquals(1, duringCooldown.learningCount)

        // "Study ahead now" overrides cooldown immediately
        val forced = Fsrs5Engine.selectAnkiQueue(
            cards = listOf(cardA),
            todayDayKey = todayKey,
            newPerDay = 5,
            introducedTodayCount = 5,
            nowMs = baseTime + 5_000L,
            lastReviewedCardId = "card_a",
            lastReviewedAtMs = baseTime,
            forceLearnAhead = true,
        )
        assertEquals("card_a", forced.nextCard?.id)
        assertNull(forced.nextLearningReadyAtMs)

        // After 46s (>= 45s cooldown), card surfaces via learn-ahead automatically
        val afterCooldown = Fsrs5Engine.selectAnkiQueue(
            cards = listOf(cardA),
            todayDayKey = todayKey,
            newPerDay = 5,
            introducedTodayCount = 5,
            nowMs = baseTime + 46_000L,
            lastReviewedCardId = "card_a",
            lastReviewedAtMs = baseTime,
            forceLearnAhead = false,
        )
        assertEquals("card_a", afterCooldown.nextCard?.id)

        // With 2 cards in learnAhead, rotate away from lastReviewedCardId instead of repeating it
        val cardB = SrsCard(
            id = "card_b",
            deckId = "kana",
            state = SrsState.LEARNING.id,
            dueAt = baseTime + 5 * Fsrs5Engine.ONE_MINUTE_MS,
            lastReviewAt = baseTime - 120_000L,
        )
        val twoCards = Fsrs5Engine.selectAnkiQueue(
            cards = listOf(cardA, cardB),
            todayDayKey = todayKey,
            newPerDay = 5,
            introducedTodayCount = 5,
            nowMs = baseTime + 5_000L,
            lastReviewedCardId = "card_a",
            lastReviewedAtMs = baseTime,
            forceLearnAhead = false,
        )
        assertEquals("Must show card_b instead of repeating card_a", "card_b", twoCards.nextCard?.id)
    }

    @Test
    fun sqliteV1ToV2MigrationIsLosslessAndPreservesReviewedCardsOnCoreExpand() {
        val dbName = "test_v1_migrate_${System.nanoTime()}.db"
        createdDbNames += dbName
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        val repo = TestFixtures.repo
        val v1Core180 = repo.coreCards.take(180)
        val reviewedId = v1Core180[0].id

        // Manually build a genuine v1 SQLite database with card_json blobs
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { v1 ->
            v1.version = 1
            v1.execSQL(
                "CREATE TABLE srs_cards (" +
                    "id TEXT PRIMARY KEY NOT NULL, " +
                    "deck_id TEXT NOT NULL, " +
                    "state TEXT NOT NULL, " +
                    "due_at INTEGER NOT NULL, " +
                    "last_review_at INTEGER, " +
                    "is_leech INTEGER NOT NULL DEFAULT 0, " +
                    "flag INTEGER NOT NULL DEFAULT 0, " +
                    "buried_until_day TEXT, " +
                    "suspended INTEGER NOT NULL DEFAULT 0, " +
                    "card_json TEXT NOT NULL)",
            )
            v1.execSQL("CREATE INDEX idx_srs_deck_due ON srs_cards (deck_id, due_at)")
            v1.beginTransaction()
            try {
                v1Core180.forEachIndexed { idx, c ->
                    val card = if (idx == 0) {
                        SrsCard(
                            id = c.id,
                            deckId = "core2k6k",
                            state = SrsState.REVIEW.id,
                            fsrs = FsrsMemoryState(stability = 14.5, difficulty = 4.2, elapsedDays = 6.0, scheduledDays = 14.0, reps = 5, lapses = 1, stepIndex = 0),
                            dueAt = baseTime + 14 * Fsrs5Engine.ONE_DAY_MS,
                            lastReviewAt = baseTime,
                            isLeech = false,
                            flag = CardFlag.GREEN.code,
                            frontText = c.k,
                            readingText = c.f.ifBlank { c.ka },
                            backText = c.en,
                            exampleJp = c.ex,
                            exampleReading = c.rd,
                            exampleEn = c.se,
                            wordAudio = c.va,
                            sentenceAudio = c.sa,
                        )
                    } else {
                        SrsCard(
                            id = c.id,
                            deckId = "core2k6k",
                            state = SrsState.NEW.id,
                            dueAt = baseTime,
                            frontText = c.k,
                            readingText = c.f.ifBlank { c.ka },
                            backText = c.en,
                            exampleJp = c.ex,
                            exampleReading = c.rd,
                            exampleEn = c.se,
                            wordAudio = c.va,
                            sentenceAudio = c.sa,
                        )
                    }
                    val cv = ContentValues().apply {
                        put("id", card.id)
                        put("deck_id", card.deckId)
                        put("state", card.state)
                        put("due_at", card.dueAt)
                        if (card.lastReviewAt != null) put("last_review_at", card.lastReviewAt) else putNull("last_review_at")
                        put("is_leech", if (card.isLeech) 1 else 0)
                        put("flag", card.flag)
                        if (card.buriedUntilDay != null) put("buried_until_day", card.buriedUntilDay) else putNull("buried_until_day")
                        put("suspended", if (card.suspended) 1 else 0)
                        put("card_json", json.encodeToString(card))
                    }
                    v1.insert("srs_cards", null, cv)
                }
                v1.setTransactionSuccessful()
            } finally {
                v1.endTransaction()
            }
        }

        // Open with KanaDatabase (DB_VERSION = 2) -> runs onUpgrade(1 -> 2)
        val db = KanaDatabase(context, dbName)
        try {
            assertEquals(2, db.readableDatabase.version)

            // Verify normalized columns & absence of card_json
            val cols = mutableSetOf<String>()
            db.readableDatabase.rawQuery("PRAGMA table_info(srs_cards)", null).use { c ->
                while (c.moveToNext()) cols += c.getString(1)
            }
            assertFalse("v2 must drop card_json blob column", "card_json" in cols)
            assertTrue("note_id" in cols && "card_ord" in cols && "queue_ord" in cols && "introduced_day" in cols)
            assertTrue("stability" in cols && "difficulty" in cols && "scheduled_days" in cols && "front_text" in cols)

            // Verify all 4 v2 indexes exist
            val indexes = mutableSetOf<String>()
            db.readableDatabase.rawQuery("PRAGMA index_list(srs_cards)", null).use { c ->
                while (c.moveToNext()) indexes += c.getString(1)
            }
            assertTrue("idx_srs_deck_state_due" in indexes)
            assertTrue("idx_srs_deck_intro" in indexes)
            assertTrue("idx_srs_note" in indexes)
            assertTrue("idx_srs_new_ord" in indexes)

            // Verify reviewed card survived v1 -> v2 losslessly
            assertEquals(180, db.countCardsInDeck("core2k6k"))
            val migratedReviewed = db.getSrsCard(reviewedId)!!
            assertEquals(SrsState.REVIEW.id, migratedReviewed.state)
            assertEquals(14.5, migratedReviewed.fsrs.stability, 1e-6)
            assertEquals(4.2, migratedReviewed.fsrs.difficulty, 1e-6)
            assertEquals(5, migratedReviewed.fsrs.reps)
            assertEquals(1, migratedReviewed.fsrs.lapses)
            assertEquals(CardFlag.GREEN.code, migratedReviewed.flag)
            assertEquals("note_core_$reviewedId", migratedReviewed.noteId)

            // Now expand with INSERT OR IGNORE for all 5,999 Core cards -> reviewed card stays untouched!
            val allCore = repo.coreCards.mapIndexed { idx, c ->
                SrsCard(
                    id = c.id,
                    deckId = "core2k6k",
                    state = SrsState.NEW.id,
                    dueAt = baseTime,
                    frontText = c.k,
                    readingText = c.f.ifBlank { c.ka },
                    backText = c.en,
                    exampleJp = c.ex,
                    exampleReading = c.rd.ifBlank { c.ex },
                    exampleEn = c.se,
                    wordAudio = c.va.ifBlank { c.k },
                    sentenceAudio = c.sa.ifBlank { c.ex },
                    noteId = "note_core_${c.id}",
                    cardOrd = 0,
                    queueOrd = if (c.v > 0) c.v else idx + 1,
                )
            }
            db.insertSrsCardsIgnore(allCore)
            assertEquals(5999, db.countCardsInDeck("core2k6k"))
            val stillReviewed = db.getSrsCard(reviewedId)!!
            assertEquals("INSERT OR IGNORE must never overwrite reviewed card", SrsState.REVIEW.id, stillReviewed.state)
            assertEquals(14.5, stillReviewed.fsrs.stability, 1e-6)
            assertEquals(5, stillReviewed.fsrs.reps)

            // Export & restore round-trip on v2
            val snap = db.exportSnapshot(baseTime)
            assertEquals(5999, snap.srsCards.size)
            db.restoreSnapshot(snap)
            assertEquals(5999, db.countCardsInDeck("core2k6k"))
            assertEquals(14.5, db.getSrsCard(reviewedId)!!.fsrs.stability, 1e-6)
        } finally {
            db.close()
        }
    }

    @Test
    fun seedingAll5999CoreCardsAndAntiSerialKanaCompletesUnder500ms() {
        val repo = TestFixtures.repo
        assertEquals(5999, repo.coreCards.size)

        val stageA = repo.kanaCatalog.hiragana.filter { it.stage == "A" }
        val shuffledKana = AntiSerialShuffler.antiSerialShuffle(stageA, Random(42))
        assertFalse("Kana seed must never be gojuon order", AntiSerialShuffler.isAscendingGojuonOrder(shuffledKana))
        assertFalse("Kana seed must have zero 3-item gojuon runs", AntiSerialShuffler.hasGojuonRun(shuffledKana, 3))

        val kanaCards = shuffledKana.mapIndexed { idx, ch ->
            SrsCard(
                id = "kana_${ch.id}",
                deckId = "kana",
                state = SrsState.NEW.id,
                dueAt = baseTime,
                frontText = ch.glyph,
                readingText = ch.romaji,
                backText = ch.romaji,
                exampleJp = ch.socratic.visualCue,
                wordAudio = ch.glyph,
                noteId = "note_kana_${ch.id}",
                cardOrd = 0,
                queueOrd = idx,
            )
        }
        val coreCards = repo.coreCards.mapIndexed { idx, c ->
            SrsCard(
                id = c.id,
                deckId = "core2k6k",
                state = SrsState.NEW.id,
                dueAt = baseTime,
                frontText = c.k,
                readingText = c.f.ifBlank { c.ka },
                backText = c.en,
                exampleJp = c.ex,
                exampleReading = c.rd.ifBlank { c.ex },
                exampleEn = c.se,
                wordAudio = c.va.ifBlank { c.k },
                sentenceAudio = c.sa.ifBlank { c.ex },
                noteId = "note_core_${c.id}",
                cardOrd = 0,
                queueOrd = if (c.v > 0) c.v else idx + 1,
            )
        }

        val db = openFreshDb("seed_perf")
        try {
            // Warm up DB open & schema before timing the compiled SQLiteStatement transaction
            db.writableDatabase
            assertEquals(0, db.countCardsInDeck("core2k6k"))

            val startNs = System.nanoTime()
            db.insertSrsCardsIgnore(kanaCards + coreCards)
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L

            assertEquals(5999, db.countCardsInDeck("core2k6k"))
            assertEquals(stageA.size, db.countCardsInDeck("kana"))
            assertEquals(coreCards.first().exampleEn, db.getSrsCard(coreCards.first().id)?.exampleEn)
            assertTrue("Compiled SQLiteStatement bulk seed of 6,045 cards took ${elapsedMs}ms (must be < 500ms)", elapsedMs < 500L)

            // Verify fast indexed SQL queries over 6,045 rows
            val queryStartNs = System.nanoTime()
            val counts = db.queryDeckSummaryCounts(todayKey, baseTime, baseTime + 20 * Fsrs5Engine.ONE_MINUTE_MS)
            val candidates = db.queryActiveQueueCandidates("core2k6k", todayKey, 10, baseTime, baseTime + 20 * Fsrs5Engine.ONE_MINUTE_MS)
            val stats = db.queryReviewStatsSql("all", baseTime, ZoneOffset.UTC)
            val queryMs = (System.nanoTime() - queryStartNs) / 1_000_000L

            assertEquals(2, counts.size)
            assertEquals(10, candidates.size)
            assertEquals(1, candidates.first().queueOrd)
            assertEquals(5999 + stageA.size, stats.newCount)
            assertTrue("Indexed queries over 6,045 cards took ${queryMs}ms", queryMs < 200L)
        } finally {
            db.close()
        }
    }
}
