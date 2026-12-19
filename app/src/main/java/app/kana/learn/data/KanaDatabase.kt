package app.kana.learn.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.CustomDeck
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.ReviewLogEntry
import app.kana.learn.model.SrsCard
import app.kana.learn.model.UserBackupSnapshot
import app.kana.learn.model.UserSettings
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class KanaDatabase(
    context: Context,
    dbName: String = DB_NAME,
) : SQLiteOpenHelper(context, dbName, null, DB_VERSION) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    override fun onCreate(db: SQLiteDatabase) {
        KanaDbSchema.SCHEMA_STATEMENTS.forEach(db::execSQL)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    fun loadSettings(): UserSettings =
        readableDatabase.rawQuery("SELECT settings_json FROM user_settings WHERE id = 1", null).use { c ->
            if (!c.moveToFirst()) UserSettings()
            else runCatching { json.decodeFromString<UserSettings>(c.getString(0)) }.getOrDefault(UserSettings())
        }

    fun saveSettings(settings: UserSettings) {
        val values = ContentValues().apply {
            put("id", 1)
            put("settings_json", json.encodeToString(settings))
        }
        writableDatabase.insertWithOnConflict("user_settings", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun loadAllSrsCards(): List<SrsCard> = querySrsCards(
        "SELECT card_json FROM srs_cards ORDER BY due_at ASC, id ASC",
        null,
    )

    fun loadSrsCardsForDeck(deckId: String): List<SrsCard> = querySrsCards(
        "SELECT card_json FROM srs_cards WHERE deck_id = ? ORDER BY due_at ASC, id ASC",
        arrayOf(deckId),
    )

    fun getSrsCard(id: String): SrsCard? =
        querySrsCards("SELECT card_json FROM srs_cards WHERE id = ?", arrayOf(id)).firstOrNull()

    private fun querySrsCards(sql: String, args: Array<String>?): List<SrsCard> {
        val out = mutableListOf<SrsCard>()
        readableDatabase.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                runCatching { json.decodeFromString<SrsCard>(c.getString(0)) }.getOrNull()?.let(out::add)
            }
        }
        return out
    }

    fun upsertSrsCard(card: SrsCard) = upsertSrsCardInternal(writableDatabase, card)

    fun upsertSrsCards(cards: List<SrsCard>) {
        if (cards.isEmpty()) return
        inTransaction { db -> cards.forEach { upsertSrsCardInternal(db, it) } }
    }

    private fun upsertSrsCardInternal(db: SQLiteDatabase, card: SrsCard) {
        val values = ContentValues().apply {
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
        db.insertWithOnConflict("srs_cards", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun loadAllMastery(): Map<String, MasteryRecord> {
        val out = linkedMapOf<String, MasteryRecord>()
        readableDatabase.rawQuery("SELECT char_id, record_json FROM mastery_records", null).use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                runCatching { json.decodeFromString<MasteryRecord>(c.getString(1)) }.getOrNull()?.let { out[id] = it }
            }
        }
        return out
    }

    fun upsertMastery(record: MasteryRecord) = upsertMasteryInternal(writableDatabase, record)

    fun upsertMasteryBatch(records: List<MasteryRecord>) {
        if (records.isEmpty()) return
        inTransaction { db -> records.forEach { upsertMasteryInternal(db, it) } }
    }

    private fun upsertMasteryInternal(db: SQLiteDatabase, record: MasteryRecord) {
        val values = ContentValues().apply {
            put("char_id", record.charId)
            put("level", record.level)
            put("record_json", json.encodeToString(record))
        }
        db.insertWithOnConflict("mastery_records", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun loadConfusions(): List<ConfusionEntry> {
        val out = mutableListOf<ConfusionEntry>()
        readableDatabase.rawQuery(
            "SELECT shown_id, picked_id, count, last_at FROM confusion_matrix ORDER BY count DESC, last_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                out.add(ConfusionEntry(c.getString(0), c.getString(1), c.getInt(2), c.getLong(3)))
            }
        }
        return out
    }

    fun recordConfusion(
        shownId: String,
        pickedId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): ConfusionEntry {
        val db = writableDatabase
        var nextCount = 1
        db.rawQuery(
            "SELECT count FROM confusion_matrix WHERE shown_id = ? AND picked_id = ?",
            arrayOf(shownId, pickedId),
        ).use { c -> if (c.moveToFirst()) nextCount = c.getInt(0) + 1 }
        val entry = ConfusionEntry(shownId, pickedId, nextCount, nowMs)
        insertConfusion(db, entry)
        return entry
    }

    private fun insertConfusion(db: SQLiteDatabase, entry: ConfusionEntry) {
        val values = ContentValues().apply {
            put("shown_id", entry.shownId)
            put("picked_id", entry.pickedId)
            put("count", entry.count)
            put("last_at", entry.lastAt)
        }
        db.insertWithOnConflict("confusion_matrix", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun loadCompletedUnitIds(): Set<String> = loadIdSet("unit_progress", "unit_id")

    fun markUnitCompleted(unitId: String, nowMs: Long = System.currentTimeMillis()) =
        insertIdRow(writableDatabase, "unit_progress", "unit_id", "completed_at", unitId, nowMs, SQLiteDatabase.CONFLICT_REPLACE)

    fun loadUnlockedBadges(): Set<String> = loadIdSet("unlocked_badges", "badge_id")

    fun unlockBadge(badgeId: String, nowMs: Long = System.currentTimeMillis()) =
        insertIdRow(writableDatabase, "unlocked_badges", "badge_id", "unlocked_at", badgeId, nowMs, SQLiteDatabase.CONFLICT_IGNORE)

    fun loadUnlockedStickers(): Set<String> = loadIdSet("unlocked_stickers", "sticker_id")

    fun unlockSticker(stickerId: String, nowMs: Long = System.currentTimeMillis()) =
        insertIdRow(writableDatabase, "unlocked_stickers", "sticker_id", "unlocked_at", stickerId, nowMs, SQLiteDatabase.CONFLICT_IGNORE)

    private fun loadIdSet(table: String, column: String): Set<String> {
        val out = linkedSetOf<String>()
        readableDatabase.rawQuery("SELECT $column FROM $table", null).use { c ->
            while (c.moveToNext()) out.add(c.getString(0))
        }
        return out
    }

    private fun insertIdRow(
        db: SQLiteDatabase,
        table: String,
        idCol: String,
        tsCol: String,
        idValue: String,
        tsValue: Long,
        conflict: Int,
    ) {
        val values = ContentValues().apply {
            put(idCol, idValue)
            put(tsCol, tsValue)
        }
        db.insertWithOnConflict(table, null, values, conflict)
    }

    fun loadCustomDecks(): List<CustomDeck> {
        val out = mutableListOf<CustomDeck>()
        readableDatabase.rawQuery(
            "SELECT id, name, card_count, imported_at, source_file FROM custom_decks ORDER BY imported_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                out.add(CustomDeck(c.getString(0), c.getString(1), c.getInt(2), c.getLong(3), c.getString(4)))
            }
        }
        return out
    }

    fun upsertCustomDeck(deck: CustomDeck) {
        val values = ContentValues().apply {
            put("id", deck.id)
            put("name", deck.name)
            put("card_count", deck.cardCount)
            put("imported_at", deck.importedAt)
            put("source_file", deck.sourceFile)
        }
        writableDatabase.insertWithOnConflict("custom_decks", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteCustomDeck(deckId: String) = inTransaction { db ->
        db.delete("srs_cards", "deck_id = ?", arrayOf(deckId))
        db.delete("custom_decks", "id = ?", arrayOf(deckId))
    }

    fun insertReviewLog(entry: ReviewLogEntry): Long {
        val values = ContentValues().apply {
            put("card_id", entry.cardId)
            put("deck_id", entry.deckId)
            put("grade", entry.grade)
            put("response_ms", entry.responseMs)
            put("reviewed_at", entry.reviewedAt)
            put("day_key", entry.dayKey)
            put("prev_card_json", entry.prevCardJson)
        }
        return writableDatabase.insert("review_log", null, values)
    }

    fun loadRecentReviewLogs(limit: Int = 5000): List<ReviewLogEntry> {
        val out = mutableListOf<ReviewLogEntry>()
        readableDatabase.rawQuery(
            "SELECT id, card_id, deck_id, grade, response_ms, reviewed_at, day_key, prev_card_json " +
                "FROM review_log ORDER BY reviewed_at DESC, id DESC LIMIT ?",
            arrayOf(limit.coerceAtLeast(1).toString()),
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    ReviewLogEntry(
                        id = c.getLong(0),
                        cardId = c.getString(1),
                        deckId = c.getString(2),
                        grade = c.getInt(3),
                        responseMs = c.getLong(4),
                        reviewedAt = c.getLong(5),
                        dayKey = c.getString(6),
                        prevCardJson = c.getString(7),
                    ),
                )
            }
        }
        return out
    }

    fun loadLatestReviewLog(): ReviewLogEntry? = loadRecentReviewLogs(limit = 1).firstOrNull()

    fun deleteReviewLogById(id: Long) {
        writableDatabase.delete("review_log", "id = ?", arrayOf(id.toString()))
    }

    fun clearAllProgress() = inTransaction { db ->
        KanaDbSchema.ALL_TABLES.forEach { db.delete(it, null, null) }
    }

    fun exportSnapshot(nowMs: Long = System.currentTimeMillis()): UserBackupSnapshot = UserBackupSnapshot(
        version = 1,
        exportedAt = nowMs,
        settings = loadSettings(),
        srsCards = loadAllSrsCards(),
        masteryRecords = loadAllMastery().values.toList(),
        confusions = loadConfusions(),
        completedUnitIds = loadCompletedUnitIds().toList(),
        unlockedBadges = loadUnlockedBadges().toList(),
        unlockedStickers = loadUnlockedStickers().toList(),
    )

    fun restoreSnapshot(snapshot: UserBackupSnapshot) = inTransaction { db ->
        KanaDbSchema.ALL_TABLES.forEach { db.delete(it, null, null) }
        db.insertWithOnConflict(
            "user_settings",
            null,
            ContentValues().apply {
                put("id", 1)
                put("settings_json", json.encodeToString(snapshot.settings))
            },
            SQLiteDatabase.CONFLICT_REPLACE,
        )
        snapshot.srsCards.forEach { upsertSrsCardInternal(db, it) }
        snapshot.masteryRecords.forEach { upsertMasteryInternal(db, it) }
        snapshot.confusions.forEach { insertConfusion(db, it) }
        snapshot.completedUnitIds.forEach {
            insertIdRow(db, "unit_progress", "unit_id", "completed_at", it, snapshot.exportedAt, SQLiteDatabase.CONFLICT_REPLACE)
        }
        snapshot.unlockedBadges.forEach {
            insertIdRow(db, "unlocked_badges", "badge_id", "unlocked_at", it, snapshot.exportedAt, SQLiteDatabase.CONFLICT_REPLACE)
        }
        snapshot.unlockedStickers.forEach {
            insertIdRow(db, "unlocked_stickers", "sticker_id", "unlocked_at", it, snapshot.exportedAt, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    private fun inTransaction(block: (SQLiteDatabase) -> Unit) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            block(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    companion object {
        const val DB_NAME = "kana_learn.db"
        const val DB_VERSION = 1
    }
}
