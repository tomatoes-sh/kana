package app.kana.learn.engine

import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.ScriptType
import java.time.ZoneOffset
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MasteryAndGateTest {

    private val repo = TestFixtures.repo
    private val day1 = 1_750_000_000_000L
    private val day2 = day1 + MasteryEngine.ONE_DAY_MS + 600_000L
    private val day3 = day2 + MasteryEngine.ONE_DAY_MS + 600_000L

    @Test
    fun masteryRisesStrictlyFromL0ToL5OnlyWhenAllEvidenceEarned() {
        var rec = MasteryEngine.createInitialMastery("h_nu")
        assertEquals(0, rec.level)

        // Two checks without time gap must NOT advance L0 -> L1
        rec = MasteryEngine.applyOutcome(rec, MasteryUpdateInput(true, 1800L, "glyph_to_romaji", false, false, nowMs = day1), ZoneOffset.UTC).record
        rec = MasteryEngine.applyOutcome(rec, MasteryUpdateInput(true, 1800L, "glyph_to_romaji", false, false, nowMs = day1 + 10_000L), ZoneOffset.UTC).record
        assertEquals("Gap < 60s must not earn L1", 0, rec.level)

        // Check after >= 60s gap earns L1
        rec = MasteryEngine.applyOutcome(rec, MasteryUpdateInput(true, 1800L, "glyph_to_romaji", false, false, nowMs = day1 + 70_000L), ZoneOffset.UTC).record
        assertEquals(1, rec.level)

        // L1 -> L2 requires lookalike checks with gap
        rec = MasteryEngine.applyOutcome(rec, MasteryUpdateInput(true, 1700L, "romaji_to_glyph", true, false, nowMs = day1 + 80_000L), ZoneOffset.UTC).record
        assertEquals(1, rec.level)
        rec = MasteryEngine.applyOutcome(rec, MasteryUpdateInput(true, 1700L, "contrast_pair", true, false, nowMs = day1 + 150_000L), ZoneOffset.UTC).record
        assertEquals(2, rec.level)

        // L2 -> L3 requires typed checks with gap
        rec = MasteryEngine.applyOutcome(rec, MasteryUpdateInput(true, 2100L, "glyph_to_romaji_typed", false, true, nowMs = day1 + 160_000L), ZoneOffset.UTC).record
        assertEquals(2, rec.level)
        rec = MasteryEngine.applyOutcome(rec, MasteryUpdateInput(true, 2100L, "glyph_to_romaji_typed", false, true, nowMs = day1 + 230_000L), ZoneOffset.UTC).record
        assertEquals(3, rec.level)

        // L3 -> L4: slow typed (>= 3000ms) after 1-day gap must NOT earn L4
        val slowAttempt = MasteryEngine.applyOutcome(rec, MasteryUpdateInput(true, 3100L, "glyph_to_romaji_typed", false, true, nowMs = day2), ZoneOffset.UTC).record
        assertEquals("Slow >= 3000ms must not earn L4", 3, slowAttempt.level)

        // L3 -> L4: fast typed (< 3000ms) after >= 1 day gap earns L4
        rec = MasteryEngine.applyOutcome(rec, MasteryUpdateInput(true, 1900L, "glyph_to_romaji_typed", false, true, nowMs = day2), ZoneOffset.UTC).record
        assertEquals(4, rec.level)

        // L4 -> L5 requires contrast + audio + speed across 3+ distinct days
        rec = MasteryEngine.applyOutcome(rec, MasteryUpdateInput(true, 1500L, "audio_to_glyph", true, false, nowMs = day2 + 120_000L), ZoneOffset.UTC).record
        assertEquals("Only 2 distinct days so far, must remain L4", 4, rec.level)

        rec = MasteryEngine.applyOutcome(rec, MasteryUpdateInput(true, 1400L, "speed_swipe", true, false, nowMs = day3), ZoneOffset.UTC).record
        assertEquals("3 distinct days + contrast + audio + speed earns L5", 5, rec.level)
    }

    @Test
    fun wrongAnswerAlwaysDropsOneLevelTriggersMnemonicOnThirdDailyMissAndRecordsConfusion() {
        var rec = MasteryRecord(charId = "h_nu", level = 3)

        val miss1 = MasteryEngine.applyOutcome(
            rec,
            MasteryUpdateInput(false, 2200L, "romaji_to_glyph", true, false, pickedCharId = "h_me", nowMs = day1),
            ZoneOffset.UTC,
        )
        assertEquals(2, miss1.newLevel)
        assertFalse(miss1.shouldPromptMnemonic)
        assertEquals("h_me", miss1.confusionEntry?.pickedId)
        rec = miss1.record

        val miss2 = MasteryEngine.applyOutcome(
            rec,
            MasteryUpdateInput(false, 2200L, "romaji_to_glyph", true, false, pickedCharId = "h_me", nowMs = day1 + 5000L),
            ZoneOffset.UTC,
        )
        assertEquals(1, miss2.newLevel)
        assertFalse(miss2.shouldPromptMnemonic)
        rec = miss2.record

        val miss3 = MasteryEngine.applyOutcome(
            rec,
            MasteryUpdateInput(false, 2200L, "romaji_to_glyph", true, false, pickedCharId = "h_me", nowMs = day1 + 10_000L),
            ZoneOffset.UTC,
        )
        assertEquals(0, miss3.newLevel)
        assertTrue("3rd daily miss MUST trigger mnemonic prompt", miss3.shouldPromptMnemonic)
        assertEquals(3, miss3.todayMissCount)

        // Floor at L0
        val miss4 = MasteryEngine.applyOutcome(
            miss3.record,
            MasteryUpdateInput(false, 2200L, "romaji_to_glyph", true, false, pickedCharId = "h_no", nowMs = day1 + 15_000L),
            ZoneOffset.UTC,
        )
        assertEquals(0, miss4.newLevel)
        assertFalse(miss4.shouldPromptMnemonic)

        val withMnemonic = MasteryEngine.saveMnemonic(miss3.record, "Loop like noodles")
        assertEquals("Loop like noodles", withMnemonic.mnemonic)
    }

    @Test
    fun diagnosticProduces30ShuffledPromptsAndComputesRankedConfusions() {
        val diag = SessionBuilders.buildDiagnosticSession(repo, Random(12))
        assertEquals(30, diag.questions.size)

        val answers = diag.questions.mapIndexed { idx, q ->
            val charId = q.targetCharId!!
            when {
                idx < 3 -> DiagnosticAnswer(charId = charId, correct = false, responseMs = 2400L, pickedCharId = "h_me")
                idx < 15 -> DiagnosticAnswer(charId = charId, correct = true, responseMs = 1600L, withLookalikes = true)
                else -> DiagnosticAnswer(charId = charId, correct = true, responseMs = 3100L, withLookalikes = true)
            }
        }
        val outcome = SessionBuilders.computeDiagnosticSummary(answers, emptyMap(), day1)
        assertEquals(30, outcome.summary.totalPrompts)
        assertEquals(27, outcome.summary.correctCount)
        assertEquals(3, outcome.summary.rankedConfusions.sumOf { it.third })
        assertTrue("Conservative placement never awards L4 or L5", outcome.updatedMastery.values.all { it.level <= 2 })
    }

    @Test
    fun katakanaGateEnforces71HiraganaL4ReadinessAnd95PctUnder3sThresholds() {
        val gateChars = repo.getGateCharsForScript(ScriptType.HIRAGANA)
        assertEquals(71, gateChars.size)

        // 70 at L4, 1 at L3 -> LOCKED
        val almostReady = gateChars.mapIndexed { idx, ch ->
            ch.id to MasteryRecord(charId = ch.id, level = if (idx == 0) 3 else 4)
        }.toMap()
        val lockedStatus = SessionBuilders.checkGateProgressStatus(repo, almostReady, katakanaUnlocked = false, crossScriptUnlocked = false)
        assertEquals(70, lockedStatus.hiraganaReadyCount)
        assertFalse(lockedStatus.canAttemptGateNow)
        assertNull("Gate session must remain locked until all 71 hit L4+", SessionBuilders.buildKatakanaGateSession(repo, almostReady, emptyList()))

        // All 71 at L4 -> UNLOCKED
        val allReady = gateChars.associate { ch -> ch.id to MasteryRecord(charId = ch.id, level = 4) }
        val unlockedStatus = SessionBuilders.checkGateProgressStatus(repo, allReady, katakanaUnlocked = false, crossScriptUnlocked = false)
        assertTrue(unlockedStatus.canAttemptGateNow)

        val gateSession = SessionBuilders.buildKatakanaGateSession(repo, allReady, emptyList(), rng = Random(55))
        assertNotNull(gateSession)
        assertEquals("71 hiragana + 8 unlocked words", 79, gateSession!!.questions.size)

        // Threshold checks: 95%+ & median < 3000ms passes
        val passAnswers = (1..79).map { idx ->
            GateAnswer("q$idx", correct = idx <= 76, responseMs = 2400L, promptGlyph = "あ", expectedReading = "a")
        }
        val passEval = SessionBuilders.evaluateGateSession(passAnswers)
        assertTrue("96.2% at 2400ms must pass", passEval.passed)
        assertEquals(3, passEval.misses.size)

        // Accuracy < 95% fails and reports exact misses
        val lowScoreAnswers = (1..79).map { idx ->
            GateAnswer("q$idx", correct = idx <= 74, responseMs = 1500L, promptGlyph = "ぬ", expectedReading = "nu")
        }
        val lowScoreEval = SessionBuilders.evaluateGateSession(lowScoreAnswers)
        assertFalse("93.7% must fail gate", lowScoreEval.passed)
        assertEquals(5, lowScoreEval.misses.size)
        assertEquals("ぬ" to "nu", lowScoreEval.misses.first())

        // Median >= 3000ms fails even at 100%
        val slowAnswers = (1..79).map { idx ->
            GateAnswer("q$idx", correct = true, responseMs = 3000L, promptGlyph = "あ", expectedReading = "a")
        }
        assertFalse("Median 3000ms must fail gate", SessionBuilders.evaluateGateSession(slowAnswers).passed)
    }

    @Test
    fun all8KanaFormatsWorkAndWordReadingUsesStrictlyUnlockedChars() {
        val nu = repo.kanaById.getValue("h_nu")
        val allKanaKinds = listOf(
            ExerciseKind.GLYPH_TO_ROMAJI,
            ExerciseKind.GLYPH_TO_ROMAJI_TYPED,
            ExerciseKind.ROMAJI_TO_GLYPH,
            ExerciseKind.CONTRAST_PAIR,
            ExerciseKind.ODD_ONE_OUT,
            ExerciseKind.AUDIO_TO_GLYPH,
            ExerciseKind.SPEED_SWIPE,
        )
        for (kind in allKanaKinds) {
            val q = SessionBuilders.buildKanaQuestion(nu, kind, repo, rng = Random(7))
            assertEquals(kind, q.kind)
            assertEquals("h_nu", q.targetCharId)
        }

        // Strict unlocked charId filtering for WORD_READING
        val smallUnlocked = setOf("h_i", "h_nu")
        val unit = repo.kanaCatalog.pathUnits.first()
        val session = SessionBuilders.buildKanaUnitSession(
            unit = unit,
            repo = repo,
            masteryMap = emptyMap(),
            confusions = emptyList(),
            unlockedCharIds = smallUnlocked,
            rng = Random(3),
        )
        val wordQuestions = session.questions.filter { it.kind == ExerciseKind.WORD_READING }
        val allowedWordTexts = repo.getUnlockedWords(smallUnlocked, unit.script).map { it.text }.toSet()
        assertTrue(
            "Every WORD_READING question must strictly use unlocked chars only",
            wordQuestions.all { it.heroGlyph in allowedWordTexts },
        )

        val leechDrill = SessionBuilders.buildLeechDrillSession("h_nu", repo, emptyList(), rng = Random(8))
        assertEquals(8, leechDrill.questions.size)
        assertTrue(leechDrill.questions.any { it.targetCharId == "h_nu" })
    }
}
