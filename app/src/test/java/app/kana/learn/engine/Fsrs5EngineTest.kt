package app.kana.learn.engine

import app.kana.learn.model.CardFlag
import app.kana.learn.model.FsrsMemoryState
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsGrade
import app.kana.learn.model.SrsState
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Fsrs5EngineTest {

    private val baseTime = 1_750_000_000_000L

    private fun newCard(id: String = "h_nu", deck: String = "kana"): SrsCard = SrsCard(
        id = id,
        deckId = deck,
        state = SrsState.NEW.id,
        dueAt = baseTime,
        frontText = "ぬ",
        backText = "nu",
    )

    @Test
    fun forgettingCurveSatisfiesExact90PctAtStability() {
        assertEquals(19, Fsrs5Engine.FSRS5_DEFAULT_WEIGHTS.size)
        for (s in listOf(0.5, 3.173, 15.69105, 42.0, 180.0)) {
            val r = Fsrs5Engine.forgettingCurve(s, s)
            assertEquals("R(S,S) must be 0.90 exactly", 0.90, r, 1e-9)
        }
        assertEquals(1.0, Fsrs5Engine.forgettingCurve(0.0, 10.0), 1e-9)
        assertEquals(0.0, Fsrs5Engine.forgettingCurve(5.0, 0.0), 1e-9)
    }

    @Test
    fun intervalInverseMatchesForgettingCurve() {
        assertEquals(10, Fsrs5Engine.nextIntervalFromStability(10.0, 0.90))
        val higherRet = Fsrs5Engine.nextIntervalFromStability(10.0, 0.95)
        val lowerRet = Fsrs5Engine.nextIntervalFromStability(10.0, 0.80)
        assertTrue("Higher retention requires shorter interval", higherRet < 10)
        assertTrue("Lower retention allows longer interval", lowerRet > 10)
        assertEquals(365, Fsrs5Engine.nextIntervalFromStability(9999.0, 0.90, maxInterval = 365))
    }

    @Test
    fun initialStabilityAndDifficultyAreMonotonic() {
        val sAgain = Fsrs5Engine.initStability(SrsGrade.AGAIN)
        val sHard = Fsrs5Engine.initStability(SrsGrade.HARD)
        val sGood = Fsrs5Engine.initStability(SrsGrade.GOOD)
        val sEasy = Fsrs5Engine.initStability(SrsGrade.EASY)
        assertTrue(sAgain < sHard && sHard < sGood && sGood < sEasy)

        val dAgain = Fsrs5Engine.initDifficulty(SrsGrade.AGAIN)
        val dHard = Fsrs5Engine.initDifficulty(SrsGrade.HARD)
        val dGood = Fsrs5Engine.initDifficulty(SrsGrade.GOOD)
        val dEasy = Fsrs5Engine.initDifficulty(SrsGrade.EASY)
        assertTrue(dAgain > dHard && dHard > dGood && dGood > dEasy)
        assertTrue(dEasy in 1.0..10.0 && dAgain in 1.0..10.0)
    }

    @Test
    fun recallStabilityGrowsAndForgetStabilityNeverIncreases() {
        val d = 5.0
        val s = 12.0
        val r = Fsrs5Engine.forgettingCurve(12.0, s)
        val sHard = Fsrs5Engine.nextRecallStability(d, s, r, SrsGrade.HARD)
        val sGood = Fsrs5Engine.nextRecallStability(d, s, r, SrsGrade.GOOD)
        val sEasy = Fsrs5Engine.nextRecallStability(d, s, r, SrsGrade.EASY)
        assertTrue("Recall must grow stability", sHard > s && sGood > sHard && sEasy > sGood)

        val sForget = Fsrs5Engine.nextForgetStability(d, s, r)
        assertTrue("Lapse must never exceed prior stability", sForget in 0.1..s)

        val dNextHard = Fsrs5Engine.nextDifficulty(d, SrsGrade.HARD)
        val dNextEasy = Fsrs5Engine.nextDifficulty(d, SrsGrade.EASY)
        assertTrue("Hard raises difficulty, Easy lowers difficulty", dNextHard > d && dNextEasy < d)
    }

    @Test
    fun intradayLearningStepsAndReviewGraduationWork() {
        val preset = FsrsPreset(enableFuzz = false)
        val c0 = newCard()

        // Again on NEW -> step 0 (1m)
        val cAgain = Fsrs5Engine.scheduleCard(c0, SrsGrade.AGAIN, baseTime, preset)
        assertEquals(SrsState.LEARNING.id, cAgain.state)
        assertEquals(baseTime + 1 * Fsrs5Engine.ONE_MINUTE_MS, cAgain.dueAt)
        assertEquals(0, cAgain.fsrs.lapses)

        // Good on NEW -> step 1 (10m)
        val cStep1 = Fsrs5Engine.scheduleCard(c0, SrsGrade.GOOD, baseTime, preset)
        assertEquals(SrsState.LEARNING.id, cStep1.state)
        assertEquals(1, cStep1.fsrs.stepIndex)
        assertEquals(baseTime + 10 * Fsrs5Engine.ONE_MINUTE_MS, cStep1.dueAt)

        // Good on step 1 -> graduates to REVIEW
        val cGrad = Fsrs5Engine.scheduleCard(cStep1, SrsGrade.GOOD, baseTime + 10 * Fsrs5Engine.ONE_MINUTE_MS, preset)
        assertEquals(SrsState.REVIEW.id, cGrad.state)
        assertTrue("Graduated review due at least 1d ahead", cGrad.dueAt >= baseTime + Fsrs5Engine.ONE_DAY_MS)

        // Easy on NEW -> immediate graduation
        val cEasy = Fsrs5Engine.scheduleCard(c0, SrsGrade.EASY, baseTime, preset)
        assertEquals(SrsState.REVIEW.id, cEasy.state)
        assertTrue(cEasy.fsrs.scheduledDays >= 1.0)
    }

    @Test
    fun projectedIntervalLabelsAndFormattingAreReadable() {
        assertEquals("1m", Fsrs5Engine.formatIntervalDuration(1 * Fsrs5Engine.ONE_MINUTE_MS))
        assertEquals("10m", Fsrs5Engine.formatIntervalDuration(10 * Fsrs5Engine.ONE_MINUTE_MS))
        assertEquals("2h", Fsrs5Engine.formatIntervalDuration(120 * Fsrs5Engine.ONE_MINUTE_MS))
        assertEquals("4d", Fsrs5Engine.formatIntervalDuration(4 * Fsrs5Engine.ONE_DAY_MS))
        assertEquals("2.1w", Fsrs5Engine.formatIntervalDuration(15 * Fsrs5Engine.ONE_DAY_MS))
        assertEquals("1.5mo", Fsrs5Engine.formatIntervalDuration(45 * Fsrs5Engine.ONE_DAY_MS))
        assertEquals("1.1y", Fsrs5Engine.formatIntervalDuration(400 * Fsrs5Engine.ONE_DAY_MS))

        val labels = Fsrs5Engine.projectedIntervalLabels(newCard(), baseTime)
        assertEquals(4, labels.size)
        assertEquals("1m", labels[SrsGrade.AGAIN])
        assertEquals("6m", labels[SrsGrade.HARD])
        assertEquals("10m", labels[SrsGrade.GOOD])
        assertTrue(labels[SrsGrade.EASY]!!.endsWith("d") || labels[SrsGrade.EASY]!!.endsWith("w"))
    }

    @Test
    fun autoGradeDerivationAndLeechThresholdAtFourLapses() {
        assertEquals(SrsGrade.AGAIN, Fsrs5Engine.deriveAutoGrade(false, 900L))
        assertEquals(SrsGrade.HARD, Fsrs5Engine.deriveAutoGrade(true, 1000L, hadSocraticHelp = true))
        assertEquals(SrsGrade.HARD, Fsrs5Engine.deriveAutoGrade(true, 4500L))
        assertEquals(SrsGrade.GOOD, Fsrs5Engine.deriveAutoGrade(true, 2500L))
        assertEquals(SrsGrade.EASY, Fsrs5Engine.deriveAutoGrade(true, 1200L))

        val preset = FsrsPreset(enableFuzz = false, relearningStepsMin = emptyList())
        var card = Fsrs5Engine.scheduleCard(newCard(), SrsGrade.EASY, baseTime, preset)
        var t = baseTime
        repeat(3) {
            t += 2 * Fsrs5Engine.ONE_DAY_MS
            card = Fsrs5Engine.scheduleCard(card, SrsGrade.AGAIN, t, preset)
            assertFalse("Must not be leech before 4 lapses", card.isLeech)
        }
        t += 2 * Fsrs5Engine.ONE_DAY_MS
        card = Fsrs5Engine.scheduleCard(card, SrsGrade.AGAIN, t, preset)
        assertEquals(4, card.fsrs.lapses)
        assertTrue("Must flag leech at exactly 4 lapses", card.isLeech)
    }

    @Test
    fun undoRestoresExactPriorCardAndStatsCompute14DayForecastAndRetention() {
        val original = newCard("v_kyou", "jlpt_n5").copy(flag = CardFlag.ORANGE.code)
        val dayKey = MasteryEngine.getLocalDayKey(baseTime, ZoneOffset.UTC)
        val log = Fsrs5Engine.createReviewLog(original, SrsGrade.GOOD, 1900L, baseTime, dayKey)
        val restored = Fsrs5Engine.restoreCardFromUndo(log)
        assertNotNull(restored)
        assertEquals(original, restored)

        val matureCard = SrsCard(
            id = "c_mature",
            deckId = "jlpt_n5",
            state = SrsState.REVIEW.id,
            fsrs = FsrsMemoryState(stability = 30.0, scheduledDays = 30.0, reps = 6),
            dueAt = baseTime + 3 * Fsrs5Engine.ONE_DAY_MS,
            lastReviewAt = baseTime - 27 * Fsrs5Engine.ONE_DAY_MS,
        )
        val youngCard = SrsCard(
            id = "c_young",
            deckId = "jlpt_n5",
            state = SrsState.REVIEW.id,
            fsrs = FsrsMemoryState(stability = 5.0, scheduledDays = 5.0, reps = 2),
            dueAt = baseTime,
            lastReviewAt = baseTime - 5 * Fsrs5Engine.ONE_DAY_MS,
        )
        val learnCard = SrsCard(
            id = "c_learn",
            deckId = "jlpt_n5",
            state = SrsState.LEARNING.id,
            dueAt = baseTime + 5 * Fsrs5Engine.ONE_MINUTE_MS,
        )
        val logs = listOf(
            log,
            Fsrs5Engine.createReviewLog(youngCard, SrsGrade.AGAIN, 3100L, baseTime, dayKey),
            Fsrs5Engine.createReviewLog(matureCard, SrsGrade.EASY, 1100L, baseTime, dayKey),
            Fsrs5Engine.createReviewLog(learnCard, SrsGrade.HARD, 4300L, baseTime, dayKey),
        )

        val stats = Fsrs5Engine.computeReviewStats(
            cards = listOf(original, learnCard, youngCard, matureCard),
            logs = logs,
            nowMs = baseTime,
            zoneId = ZoneOffset.UTC,
        )
        assertEquals(1, stats.newCount)
        assertEquals(1, stats.learningCount)
        assertEquals(1, stats.youngCount)
        assertEquals(1, stats.matureCount)
        assertEquals(4, stats.reviewsToday)
        assertEquals(75, stats.retentionPct)
        assertEquals(7, stats.weeklyActivity.size)
        assertEquals(14, stats.forecast14Days.size)
        assertEquals(2, stats.forecast14Days[0])
        assertEquals(1, stats.forecast14Days[3])
    }
}
