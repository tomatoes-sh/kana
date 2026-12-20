package app.kana.learn.sync

import androidx.test.core.app.ApplicationProvider
import app.kana.learn.data.KanaDatabase
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.CustomDeck
import app.kana.learn.model.FsrsMemoryState
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.ReviewLogEntry
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsState
import app.kana.learn.model.UserBackupSnapshot
import app.kana.learn.model.UserSettings
import app.kana.learn.ui.settings.formatSyncStatusLabel
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CloudSyncMergerTest {

    @Test
    fun filterSyncableSrsCardsDropsUntouchedCoreDefaultsAndKeepsAllProgress() {
        val untouchedCore = SrsCard(id = "core_1", deckId = "core2k6k", state = SrsState.NEW.id)
        val reviewedCore = SrsCard(
            id = "core_2",
            deckId = "core2k6k",
            state = SrsState.REVIEW.id,
            fsrs = FsrsMemoryState(reps = 3, stability = 5.4),
            lastReviewAt = 1_700_000_000_000L,
        )
        val flaggedCore = SrsCard(id = "core_3", deckId = "core2k6k", state = SrsState.NEW.id, flag = 2)
        val kanaCard = SrsCard(id = "h_nu::rec", deckId = "kana", state = SrsState.NEW.id)
        val jlptCard = SrsCard(id = "n5_v1::rec", deckId = "jlpt_n5", state = SrsState.NEW.id)
        val customCard = SrsCard(id = "c_1", deckId = "deck_abc", state = SrsState.NEW.id)

        val filtered = CloudSyncMerger.filterSyncableSrsCards(
            listOf(untouchedCore, reviewedCore, flaggedCore, kanaCard, jlptCard, customCard),
        )

        assertEquals(setOf("core_2", "core_3", "h_nu::rec", "n5_v1::rec", "c_1"), filtered.map { it.id }.toSet())
    }

    @Test
    fun chunkItemsSplitsLargeDeckUnderLimitAndReconstructsLosslessly() {
        val cards = (1..1200).map { idx ->
            SrsCard(id = "card_$idx", deckId = "deck_custom", frontText = "語$idx", backText = "word $idx")
        }
        val chunks = CloudSyncMerger.chunkItems(cards, CloudSyncMerger.SRS_CHUNK_SIZE)
        assertEquals(5, chunks.size)
        assertEquals(listOf(250, 250, 250, 250, 200), chunks.map { it.size })
        assertEquals(cards, chunks.flatten())
    }

    @Test
    fun mergeSnapshotsCombinesConcurrentOfflineDevicesWithoutDataLoss() {
        val local = UserBackupSnapshot(
            version = 2,
            exportedAt = 10_000L,
            settings = UserSettings(
                activeTrack = "N5",
                streakDays = 5,
                lastStudyDay = "2026-12-20",
                totalXp = 420,
                onboardingDone = true,
                katakanaUnlocked = false,
                darumaEyesByTrack = mapOf("KANA" to 2, "N5" to 1),
                settingsUpdatedAt = 9_500L,
            ),
            srsCards = listOf(
                SrsCard(id = "h_nu::rec", deckId = "kana", state = SrsState.REVIEW.id, fsrs = FsrsMemoryState(reps = 4), lastReviewAt = 9_000L),
                SrsCard(id = "h_me::rec", deckId = "kana", state = SrsState.LEARNING.id, fsrs = FsrsMemoryState(reps = 1), lastReviewAt = 3_000L),
            ),
            masteryRecords = listOf(
                MasteryRecord(
                    charId = "h_nu",
                    level = 3,
                    distinctCorrectDays = listOf("2026-12-18", "2026-12-20"),
                    contrastPassed = true,
                    lastCorrectAt = 9_000L,
                    mnemonic = "Nu has a loop like noodles",
                ),
            ),
            confusions = listOf(ConfusionEntry("h_nu", "h_me", count = 4, lastAt = 8_000L)),
            completedUnitIds = listOf("kana_u1", "kana_u2"),
            unlockedBadges = listOf("first_hanko"),
            unlockedStickers = listOf("sticker_ch01"),
            unitCompletedAt = mapOf("kana_u1" to 5_000L, "kana_u2" to 8_000L),
            customDecks = listOf(CustomDeck("deck_local", "JLPT Genki", 50, 7_000L, "genki.apkg")),
            reviewLogs = listOf(
                ReviewLogEntry(1L, "h_nu::rec", "kana", 3, 1200L, 9_000L, "2026-12-20", "{}"),
            ),
        )

        val remote = UserBackupSnapshot(
            version = 2,
            exportedAt = 9_000L,
            settings = UserSettings(
                activeTrack = "KANA",
                streakDays = 4,
                lastStudyDay = "2026-12-19",
                totalXp = 510,
                onboardingDone = true,
                katakanaUnlocked = true,
                darumaEyesByTrack = mapOf("KANA" to 1, "N4" to 2),
                settingsUpdatedAt = 8_000L,
            ),
            srsCards = listOf(
                SrsCard(id = "h_nu::rec", deckId = "kana", state = SrsState.LEARNING.id, fsrs = FsrsMemoryState(reps = 2), lastReviewAt = 5_000L),
                SrsCard(id = "h_me::rec", deckId = "kana", state = SrsState.REVIEW.id, fsrs = FsrsMemoryState(reps = 5), lastReviewAt = 8_500L),
            ),
            masteryRecords = listOf(
                MasteryRecord(
                    charId = "h_nu",
                    level = 4,
                    distinctCorrectDays = listOf("2026-12-17", "2026-12-19"),
                    audioPassed = true,
                    lastCorrectAt = 7_500L,
                    mnemonic = "",
                ),
            ),
            confusions = listOf(ConfusionEntry("h_nu", "h_me", count = 2, lastAt = 6_000L)),
            completedUnitIds = listOf("kana_u1", "kana_u3"),
            unlockedBadges = listOf("first_hanko", "streak_3"),
            unlockedStickers = listOf("sticker_ch02"),
            unitCompletedAt = mapOf("kana_u1" to 4_000L, "kana_u3" to 7_500L),
            customDecks = listOf(CustomDeck("deck_remote", "Anime Core", 80, 6_500L, "anime.apkg")),
            reviewLogs = listOf(
                ReviewLogEntry(2L, "h_nu::rec", "kana", 3, 1200L, 9_000L, "2026-12-20", ""),
                ReviewLogEntry(3L, "h_me::rec", "kana", 4, 980L, 8_500L, "2026-12-19", ""),
            ),
        )

        val merged = CloudSyncMerger.mergeSnapshots(local, remote, nowMs = 11_000L)

        // Newer settings preference won ("N5"), while milestones/XP/streak preserved max/OR
        assertEquals("N5", merged.settings.activeTrack)
        assertTrue(merged.settings.katakanaUnlocked)
        assertTrue(merged.settings.authPromptSeen)
        assertEquals(510, merged.settings.totalXp)
        assertEquals(5, merged.settings.streakDays)
        assertEquals(mapOf("KANA" to 2, "N5" to 1, "N4" to 2), merged.settings.darumaEyesByTrack)

        // Fresher SRS card wins per ID
        val cardsById = merged.srsCards.associateBy { it.id }
        assertEquals(4, cardsById["h_nu::rec"]!!.fsrs.reps)
        assertEquals(5, cardsById["h_me::rec"]!!.fsrs.reps)

        // Higher mastery level kept, personal mnemonic preserved, check flags & days unioned
        val nu = merged.masteryRecords.first { it.charId == "h_nu" }
        assertEquals(4, nu.level)
        assertEquals("Nu has a loop like noodles", nu.mnemonic)
        assertTrue(nu.contrastPassed && nu.audioPassed)
        assertEquals(4, nu.distinctCorrectDays.size)

        // Sets and timestamps unioned, review logs deduplicated
        assertEquals(setOf("kana_u1", "kana_u2", "kana_u3"), merged.completedUnitIds.toSet())
        assertEquals(4_000L, merged.unitCompletedAt["kana_u1"])
        assertEquals(setOf("first_hanko", "streak_3"), merged.unlockedBadges.toSet())
        assertEquals(setOf("sticker_ch01", "sticker_ch02"), merged.unlockedStickers.toSet())
        assertEquals(setOf("deck_local", "deck_remote"), merged.customDecks.map { it.id }.toSet())
        assertEquals(2, merged.reviewLogs.size)
    }

    @Test
    fun databaseSnapshotRoundTripPreservesCustomDecksReviewLogsAndTimestamps() {
        val db = KanaDatabase(ApplicationProvider.getApplicationContext(), dbName = "cloud_sync_roundtrip.db")
        try {
            db.clearAllProgress()
            db.saveSettings(UserSettings(activeTrack = "N4", streakDays = 9, totalXp = 950, authPromptSeen = true, onboardingDone = true))
            db.markUnitCompleted("kana_u1", 123_456L)
            db.unlockBadge("streak_7", 234_567L)
            db.unlockSticker("sticker_ch03", 345_678L)
            db.upsertCustomDeck(CustomDeck("deck_apkg", "Core Immersion", 120, 456_789L, "immersion.apkg"))
            db.insertReviewLog(ReviewLogEntry(0L, "h_nu::rec", "kana", 3, 1420L, 500_000L, "2026-12-20", ""))

            val exported = db.exportSnapshot(nowMs = 600_000L)
            assertEquals(123_456L, exported.unitCompletedAt["kana_u1"])
            assertEquals(234_567L, exported.badgeUnlockedAt["streak_7"])
            assertEquals(345_678L, exported.stickerUnlockedAt["sticker_ch03"])
            assertEquals(1, exported.customDecks.size)
            assertEquals(1, exported.reviewLogs.size)

            db.clearAllProgress()
            db.restoreSnapshot(exported)
            val reExported = db.exportSnapshot(nowMs = 700_000L)

            assertEquals("N4", reExported.settings.activeTrack)
            assertTrue(reExported.settings.authPromptSeen)
            assertEquals(123_456L, reExported.unitCompletedAt["kana_u1"])
            assertEquals("Core Immersion", reExported.customDecks.first().name)
            assertEquals(1, reExported.reviewLogs.size)
            assertEquals(1420L, reExported.reviewLogs.first().responseMs)
        } finally {
            db.close()
        }
    }

    @Test
    fun chunkItemsByJsonBudgetSplitsOversizedPayloadsIntoValidDecodableJsonArrays() {
        val codec = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        val longExample = "日本語の勉強を毎日続けます。".repeat(120)
        val cards = (1..12).map { idx ->
            SrsCard(
                id = "heavy_$idx",
                deckId = "deck_apkg",
                frontText = "漢字$idx",
                backText = "meaning $idx",
                exampleJp = longExample,
            )
        }
        val chunks = CloudSyncMerger.chunkItemsByJsonBudget(
            items = cards,
            maxItemsPerChunk = CloudSyncMerger.SRS_CHUNK_SIZE,
            maxJsonChars = 5_000,
            encodeItem = { codec.encodeToString(it) },
        )
        assertTrue("Expected multiple budget-bounded chunks", chunks.size >= 4)
        val decoded = mutableListOf<SrsCard>()
        for ((itemCount, payloadJson) in chunks) {
            assertTrue("Chunk JSON exceeded budget: ${payloadJson.length}", payloadJson.length <= 5_000)
            val parsed = codec.decodeFromString<List<SrsCard>>(payloadJson)
            assertEquals(itemCount, parsed.size)
            decoded.addAll(parsed)
        }
        assertEquals(cards.map { it.id }, decoded.map { it.id })
    }

    @Test
    fun encodeListWithinJsonBudgetTrimsOnElementBoundariesAsValidJson() {
        val codec = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        val confusions = (1..30).map { idx ->
            ConfusionEntry(shownId = "h_$idx", pickedId = "h_${idx + 1}", count = idx, lastAt = idx * 1000L)
        }
        val encoded = CloudSyncMerger.encodeListWithinJsonBudget(
            items = confusions,
            maxJsonChars = 400,
            encodeItem = { codec.encodeToString(it) },
        )
        assertTrue("Encoded JSON exceeded budget: ${encoded.length}", encoded.length <= 400)
        val parsed = codec.decodeFromString<List<ConfusionEntry>>(encoded)
        assertTrue("Expected at least one confusion item to fit", parsed.isNotEmpty())
        assertTrue("Expected trimming under tight budget", parsed.size < confusions.size)
        assertEquals(confusions.take(parsed.size), parsed)
    }

    @Test
    fun formatSyncStatusLabelUsesSingularAndPluralCardCounts() {
        val nowMs = 1_700_000_200_000L
        val base = CloudSyncUiState(
            user = KanaAuthUser(uid = "u1", displayName = "Haruka", email = "h@gmail.com"),
            status = SyncStatus.SYNCED,
            lastSyncedAtMs = nowMs - 120_000L,
        )
        assertEquals("Synced 2m ago · 1 card", formatSyncStatusLabel(base.copy(syncedCardCount = 1), nowMs))
        assertEquals("Synced 2m ago · 342 cards", formatSyncStatusLabel(base.copy(syncedCardCount = 342), nowMs))
        assertEquals("Synced 2m ago", formatSyncStatusLabel(base.copy(syncedCardCount = 0), nowMs))
    }
}
