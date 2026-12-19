package app.kana.learn.engine

import app.kana.learn.data.BackupAndApkgImporter
import app.kana.learn.data.KanaDbSchema
import app.kana.learn.model.CardFlag
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.FsrsMemoryState
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsState
import app.kana.learn.model.UserBackupSnapshot
import app.kana.learn.model.UserSettings
import kotlin.random.Random
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupApkgAndQueueTest {

    private val repo = TestFixtures.repo
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun htmlStripperPreservesKanjiFuriganaAndConvertsHtmlRuby() {
        val bracketed = "<b>それ</b>はいい 話[はなし]だ。[sound:foo.mp3]<img src=\"pic.jpg\">"
        assertEquals("それはいい 話[はなし]だ。", BackupAndApkgImporter.cleanAnkiHtmlPreservingRuby(bracketed))

        val htmlRuby = "<div><ruby>日本語<rt>にほんご</rt></ruby>を<ruby>勉強<rp>(</rp><rt>べんきょう</rt><rp>)</rp></ruby>する</div>"
        assertEquals("日本語[にほんご]を勉強[べんきょう]する", BackupAndApkgImporter.cleanAnkiHtmlPreservingRuby(htmlRuby))

        val withStyle = "<style>.card{color:red;}</style>水&nbsp;&amp;&nbsp;火<br><span>みず</span>"
        assertEquals("水 & 火 みず", BackupAndApkgImporter.cleanAnkiHtmlPreservingRuby(withStyle))
    }

    @Test
    fun mediaManifestParsesBothJsonAndProtobufFormats() {
        val jsonMap = BackupAndApkgImporter.parseMediaManifestBytes("""{"0":"hello.mp3","1":"pic.jpg"}""".toByteArray())
        assertEquals("hello.mp3", jsonMap["0"])
        assertEquals("pic.jpg", jsonMap["1"])

        val inner = byteArrayOf(0x0A, 0x05, 'a'.code.toByte(), '.'.code.toByte(), 'm'.code.toByte(), 'p'.code.toByte(), '3'.code.toByte())
        val outer = byteArrayOf(0x0A, inner.size.toByte()) + inner
        val pbMap = BackupAndApkgImporter.parseMediaManifestBytes(outer)
        assertEquals("a.mp3", pbMap["0"])
        assertTrue(BackupAndApkgImporter.parseMediaManifestBytes(null).isEmpty())
    }

    @Test
    fun sqliteSchemaDefinesAllNineRequiredTables() {
        val expectedTables = listOf(
            "srs_cards",
            "mastery_records",
            "confusion_matrix",
            "unit_progress",
            "unlocked_badges",
            "unlocked_stickers",
            "custom_decks",
            "review_log",
            "user_settings",
        )
        assertEquals(expectedTables, KanaDbSchema.ALL_TABLES)
        for (table in expectedTables) {
            assertTrue(
                "Schema must create table $table",
                KanaDbSchema.SCHEMA_STATEMENTS.any { it.contains("CREATE TABLE IF NOT EXISTS $table ") },
            )
        }
    }

    @Test
    fun userBackupSnapshotRoundTripsCleanlyThroughJson() {
        val snap = UserBackupSnapshot(
            version = 1,
            exportedAt = 1_750_000_000_000L,
            settings = UserSettings(activeTrack = "N5", streakDays = 6, totalXp = 480, onboardingDone = true),
            srsCards = listOf(
                SrsCard(id = "n5_v_kyou", deckId = "jlpt_n5", state = SrsState.REVIEW.id, dueAt = 1000L, frontText = "今日", backText = "today"),
            ),
            masteryRecords = listOf(MasteryRecord(charId = "h_nu", level = 4, mnemonic = "Noodle loop")),
            confusions = listOf(ConfusionEntry("h_nu", "h_me", 3, 2000L)),
            completedUnitIds = listOf("u_h_loop_trap", "jlpt_n5_c1_u1_vocab"),
            unlockedBadges = listOf("first_hanko", "streak_3"),
            unlockedStickers = listOf("sticker_ch01"),
        )
        val encoded = json.encodeToString(snap)
        val decoded = json.decodeFromString<UserBackupSnapshot>(encoded)
        assertEquals(snap, decoded)
    }

    @Test
    fun ankiQueuePrioritizesLearningThenLeechesThenReviewsThenNewAndRespectsBurySuspend() {
        val now = 1_750_000_000_000L
        val today = "2026-12-19"
        val learning = SrsCard(id = "c_learn", deckId = "kana", state = SrsState.LEARNING.id, dueAt = now - 1000L)
        val reviewNormal = SrsCard(id = "c_rev", deckId = "kana", state = SrsState.REVIEW.id, dueAt = now - 5000L)
        val reviewLeech = SrsCard(id = "c_leech", deckId = "kana", state = SrsState.REVIEW.id, dueAt = now - 1000L, isLeech = true)
        val newCard = SrsCard(id = "c_new", deckId = "kana", state = SrsState.NEW.id, dueAt = now)
        val buried = Fsrs5Engine.buryCard(SrsCard(id = "c_buried", deckId = "kana", state = SrsState.REVIEW.id, dueAt = now - 1000L), today)
        val suspended = Fsrs5Engine.toggleSuspendCard(SrsCard(id = "c_susp", deckId = "kana", state = SrsState.REVIEW.id, dueAt = now - 1000L))
        val learnAhead = SrsCard(id = "c_ahead", deckId = "kana", state = SrsState.LEARNING.id, dueAt = now + 5 * Fsrs5Engine.ONE_MINUTE_MS)

        val queue = Fsrs5Engine.selectAnkiQueue(
            cards = listOf(newCard, reviewNormal, buried, suspended, learnAhead, reviewLeech, learning),
            todayDayKey = today,
            newPerDay = 5,
            introducedTodayCount = 0,
            nowMs = now,
        )
        assertEquals(
            listOf("c_learn", "c_leech", "c_rev", "c_new", "c_ahead"),
            queue.orderedQueue.map { it.id },
        )
        assertEquals(CardFlag.RED.code, Fsrs5Engine.setCardFlag(newCard, CardFlag.RED).flag)
    }

    @Test
    fun fuzzIsDeterministicAndBoundedAndRetrievabilityMatchesForgettingCurve() {
        assertEquals(1, Fsrs5Engine.applyAnkiFuzz(1, seed = 42L))
        assertEquals(2, Fsrs5Engine.applyAnkiFuzz(2, seed = 42L))
        val fuzzed1 = Fsrs5Engine.applyAnkiFuzz(100, seed = 999L)
        val fuzzed2 = Fsrs5Engine.applyAnkiFuzz(100, seed = 999L)
        assertEquals(fuzzed1, fuzzed2)
        assertTrue("Fuzz must stay within +/-5% of 100", fuzzed1 in 95..105)

        val now = 1_750_000_000_000L
        val card = SrsCard(
            id = "c_ret",
            deckId = "kana",
            state = SrsState.REVIEW.id,
            fsrs = FsrsMemoryState(stability = 10.0, difficulty = 5.0, scheduledDays = 10.0, reps = 2),
            dueAt = now,
            lastReviewAt = now - 10 * Fsrs5Engine.ONE_DAY_MS,
        )
        assertEquals(0.90, Fsrs5Engine.computeCurrentRetrievability(card, now), 1e-9)
    }

    @Test
    fun retryUsesDifferentFormatSpeedRoundAndJlptEnrollmentWork() {
        val nu = repo.kanaById.getValue("h_nu")
        val retry = SessionBuilders.buildKanaRetryQuestion(nu, ExerciseKind.ROMAJI_TO_GLYPH, repo, emptyList(), Random(11))
        assertNotEquals(ExerciseKind.ROMAJI_TO_GLYPH, retry.kind)
        assertTrue(retry.isReask)

        val speed = SessionBuilders.buildSpeedSwipeSession(repo, listOf("h_nu", "h_me", "h_wa", "h_re", "h_ne"), rng = Random(12))
        assertEquals(5, speed.questions.size)
        assertTrue(speed.questions.all { it.kind == ExerciseKind.SPEED_SWIPE })

        val firstN5 = repo.jlptUnitsByLevel.getValue("N5").first()
        val enrolled = SessionBuilders.enrollCardsForJlptUnit(firstN5, repo, nowMs = 5000L)
        assertTrue("Enrolling N5 unit must yield SRS cards", enrolled.isNotEmpty())
        assertTrue(enrolled.all { it.deckId == "jlpt_n5" && it.frontText.isNotBlank() && it.backText.isNotBlank() })

        val gId = repo.jlptBundle.grammar.first().id
        val gDrill = SessionBuilders.buildGrammarDrillSession(gId, repo, Random(13))
        assertTrue("Grammar drill must have questions", gDrill.questions.isNotEmpty())
        assertFalse(MasteryEngine.describeNextLevelRequirement(MasteryRecord("h_nu", level = 4)).isBlank())
        assertEquals("Mastered", MasteryEngine.getMasteryLabel(5))
    }
}
