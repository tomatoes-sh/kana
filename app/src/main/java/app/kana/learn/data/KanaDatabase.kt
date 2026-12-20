package app.kana.learn.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.database.sqlite.SQLiteStatement
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.CustomDeck
import app.kana.learn.model.FsrsMemoryState
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.ReviewLogEntry
import app.kana.learn.model.ReviewStatsSummary
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsState
import app.kana.learn.model.UserBackupSnapshot
import app.kana.learn.model.UserSettings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class DeckCountRow(
    val deckId: String,
    val totalCount: Int,
    val dueLearningCount: Int,
    val learnAheadCount: Int,
    val dueReviewCount: Int,
    val availableNewCount: Int,
    val introducedTodayCount: Int,
)

class KanaDatabase(
    context: Context,
    dbName: String = DB_NAME,
) : SQLiteOpenHelper(context, dbName, null, DB_VERSION) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.enableWriteAheadLogging()
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        runCatching {
            db.rawQuery("PRAGMA synchronous = NORMAL", null).use { it.moveToFirst() }
            db.rawQuery("PRAGMA temp_store = MEMORY", null).use { it.moveToFirst() }
            db.rawQuery("PRAGMA cache_size = -8000", null).use { it.moveToFirst() }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        KanaDbSchema.SCHEMA_STATEMENTS.forEach(db::execSQL)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            migrateV1ToV2(db)
        } else {
            onCreate(db)
        }
    }

    private fun migrateV1ToV2(db: SQLiteDatabase) {
        db.beginTransaction()
        try {
            val hasV1CardJson = tableExists(db, "srs_cards") && hasColumn(db, "srs_cards", "card_json")
            if (hasV1CardJson) {
                val migrated = mutableListOf<SrsCard>()
                db.rawQuery(
                    "SELECT id, deck_id, state, due_at, last_review_at, is_leech, flag, buried_until_day, suspended, card_json " +
                        "FROM srs_cards ORDER BY rowid ASC",
                    null,
                ).use { c ->
                    var ordinal = 0
                    while (c.moveToNext()) {
                        val rowId = c.getString(0)
                        val rowDeck = c.getString(1)
                        val rowState = c.getString(2)
                        val rowDueAt = c.getLong(3)
                        val rowLastReview = if (c.isNull(4)) null else c.getLong(4)
                        val rowLeech = c.getInt(5) != 0
                        val rowFlag = c.getInt(6)
                        val rowBuried = if (c.isNull(7)) null else c.getString(7)
                        val rowSuspended = c.getInt(8) != 0
                        val cardJson = if (c.isNull(9)) "" else c.getString(9)

                        val decoded = runCatching {
                            json.decodeFromString<SrsCard>(cardJson)
                        }.getOrElse {
                            SrsCard(
                                id = rowId,
                                deckId = rowDeck,
                                state = rowState,
                                dueAt = rowDueAt,
                                lastReviewAt = rowLastReview,
                                isLeech = rowLeech,
                                flag = rowFlag,
                                buriedUntilDay = rowBuried,
                                suspended = rowSuspended,
                            )
                        }
                        val withDefaults = decoded.copy(
                            id = decoded.id.ifBlank { rowId },
                            deckId = decoded.deckId.ifBlank { rowDeck },
                            noteId = deriveDeterministicNoteId(decoded),
                            queueOrd = if (decoded.queueOrd != 0) decoded.queueOrd else ordinal,
                        )
                        migrated.add(withDefaults)
                        ordinal += 1
                    }
                }

                db.execSQL("DROP INDEX IF EXISTS idx_srs_deck_due")
                db.execSQL("ALTER TABLE srs_cards RENAME TO srs_cards_v1_backup")
                db.execSQL(KanaDbSchema.CREATE_SRS_CARDS_SQL)
                KanaDbSchema.SRS_INDEX_STATEMENTS.forEach(db::execSQL)
                bulkInsertSrsCardsInternal(db, migrated, ignoreConflicts = false)
                db.execSQL("DROP TABLE IF EXISTS srs_cards_v1_backup")
            }

            KanaDbSchema.SCHEMA_STATEMENTS.forEach(db::execSQL)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun tableExists(db: SQLiteDatabase, table: String): Boolean =
        db.rawQuery(
            "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?",
            arrayOf(table),
        ).use { it.moveToFirst() }

    private fun hasColumn(db: SQLiteDatabase, table: String, column: String): Boolean =
        db.rawQuery("PRAGMA table_info($table)", null).use { c ->
            while (c.moveToNext()) {
                if (c.getString(1).equals(column, ignoreCase = true)) return true
            }
            false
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
        "SELECT ${KanaDbSchema.SRS_CARD_COLUMNS} FROM srs_cards ORDER BY due_at ASC, id ASC",
        null,
    )

    fun loadSrsCardsForDeck(deckId: String): List<SrsCard> = querySrsCards(
        "SELECT ${KanaDbSchema.SRS_CARD_COLUMNS} FROM srs_cards WHERE deck_id = ? ORDER BY due_at ASC, id ASC",
        arrayOf(deckId),
    )

    fun getSrsCard(id: String): SrsCard? =
        querySrsCards("SELECT ${KanaDbSchema.SRS_CARD_COLUMNS} FROM srs_cards WHERE id = ?", arrayOf(id)).firstOrNull()

    fun countCardsInDeck(deckId: String): Int {
        val (where, args) = deckFilterClause(deckId)
        val sql = if (where.isEmpty()) "SELECT COUNT(*) FROM srs_cards" else "SELECT COUNT(*) FROM srs_cards WHERE $where"
        return readableDatabase.rawQuery(sql, args.ifEmpty { null }).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun getMaxQueueOrd(deckId: String): Int =
        readableDatabase.rawQuery(
            "SELECT COALESCE(MAX(queue_ord), -1) FROM srs_cards WHERE deck_id = ?",
            arrayOf(deckId),
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else -1 }

    fun countIntroducedToday(deckId: String, todayKey: String): Int {
        val (where, deckArgs) = deckFilterClause(deckId)
        val sql = if (where.isEmpty()) {
            "SELECT COUNT(*) FROM srs_cards WHERE introduced_day = ?"
        } else {
            "SELECT COUNT(*) FROM srs_cards WHERE $where AND introduced_day = ?"
        }
        val args = deckArgs + arrayOf(todayKey)
        return readableDatabase.rawQuery(sql, args).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun queryDeckSummaryCounts(
        todayKey: String,
        nowMs: Long = System.currentTimeMillis(),
        learnAheadCutoffMs: Long = nowMs + 20L * 60_000L,
    ): List<DeckCountRow> {
        val nowStr = nowMs.toString()
        val cutoffStr = learnAheadCutoffMs.toString()
        val sql =
            "SELECT " +
                "deck_id, " +
                "COUNT(*) AS total_count, " +
                "COALESCE(SUM(CASE WHEN suspended = 0 AND (buried_until_day IS NULL OR buried_until_day != ?) AND state IN ('learning', 'relearning') AND due_at <= CAST(? AS INTEGER) THEN 1 ELSE 0 END), 0), " +
                "COALESCE(SUM(CASE WHEN suspended = 0 AND (buried_until_day IS NULL OR buried_until_day != ?) AND state IN ('learning', 'relearning') AND due_at > CAST(? AS INTEGER) AND due_at <= CAST(? AS INTEGER) THEN 1 ELSE 0 END), 0), " +
                "COALESCE(SUM(CASE WHEN suspended = 0 AND (buried_until_day IS NULL OR buried_until_day != ?) AND state = 'review' AND due_at <= CAST(? AS INTEGER) THEN 1 ELSE 0 END), 0), " +
                "COALESCE(SUM(CASE WHEN suspended = 0 AND (buried_until_day IS NULL OR buried_until_day != ?) AND state = 'new' THEN 1 ELSE 0 END), 0), " +
                "COALESCE(SUM(CASE WHEN introduced_day = ? THEN 1 ELSE 0 END), 0) " +
                "FROM srs_cards GROUP BY deck_id"
        val args = arrayOf(
            todayKey, nowStr,
            todayKey, nowStr, cutoffStr,
            todayKey, nowStr,
            todayKey,
            todayKey,
        )
        val out = mutableListOf<DeckCountRow>()
        readableDatabase.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                out.add(
                    DeckCountRow(
                        deckId = c.getString(0),
                        totalCount = c.getInt(1),
                        dueLearningCount = c.getInt(2),
                        learnAheadCount = c.getInt(3),
                        dueReviewCount = c.getInt(4),
                        availableNewCount = c.getInt(5),
                        introducedTodayCount = c.getInt(6),
                    ),
                )
            }
        }
        return out
    }

    fun queryActiveQueueCandidates(
        deckId: String,
        todayKey: String,
        newLimit: Int,
        nowMs: Long = System.currentTimeMillis(),
        learnAheadCutoffMs: Long = nowMs + 20L * 60_000L,
    ): List<SrsCard> {
        val (where, deckArgs) = deckFilterClause(deckId)
        val prefix = if (where.isEmpty()) "" else "$where AND "
        val out = mutableListOf<SrsCard>()

        // 1. Intraday learning / relearning due now or within learn-ahead window (uses idx_srs_deck_state_due)
        val learningSql =
            "SELECT ${KanaDbSchema.SRS_CARD_COLUMNS} FROM srs_cards " +
                "WHERE ${prefix}suspended = 0 " +
                "AND (buried_until_day IS NULL OR buried_until_day != ?) " +
                "AND state IN ('learning', 'relearning') " +
                "AND due_at <= CAST(? AS INTEGER) " +
                "ORDER BY due_at ASC, id ASC"
        out.addAll(querySrsCards(learningSql, deckArgs + arrayOf(todayKey, learnAheadCutoffMs.toString())))

        // 2. Due reviews with leeches prioritized (uses idx_srs_deck_state_due)
        val reviewSql =
            "SELECT ${KanaDbSchema.SRS_CARD_COLUMNS} FROM srs_cards " +
                "WHERE ${prefix}suspended = 0 " +
                "AND (buried_until_day IS NULL OR buried_until_day != ?) " +
                "AND state = 'review' " +
                "AND due_at <= CAST(? AS INTEGER) " +
                "ORDER BY is_leech DESC, due_at ASC, id ASC"
        out.addAll(querySrsCards(reviewSql, deckArgs + arrayOf(todayKey, nowMs.toString())))

        // 3. Bounded new cards in queue_ord order (uses idx_srs_new_ord)
        if (newLimit > 0) {
            val newSql =
                "SELECT ${KanaDbSchema.SRS_CARD_COLUMNS} FROM srs_cards " +
                    "WHERE ${prefix}suspended = 0 " +
                    "AND (buried_until_day IS NULL OR buried_until_day != ?) " +
                    "AND state = 'new' " +
                    "ORDER BY queue_ord ASC, id ASC " +
                    "LIMIT CAST(? AS INTEGER)"
            out.addAll(querySrsCards(newSql, deckArgs + arrayOf(todayKey, newLimit.toString())))
        }
        return out
    }

    fun queryPendingLearningMeta(
        deckId: String,
        todayKey: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Pair<Int, Long?> {
        val (where, deckArgs) = deckFilterClause(deckId)
        val prefix = if (where.isEmpty()) "" else "$where AND "
        val sql =
            "SELECT COUNT(*), MIN(due_at) FROM srs_cards " +
                "WHERE ${prefix}suspended = 0 " +
                "AND (buried_until_day IS NULL OR buried_until_day != ?) " +
                "AND state IN ('learning', 'relearning') " +
                "AND due_at > CAST(? AS INTEGER)"
        return readableDatabase.rawQuery(sql, deckArgs + arrayOf(todayKey, nowMs.toString())).use { c ->
            if (!c.moveToFirst()) 0 to null
            else c.getInt(0) to if (c.isNull(1)) null else c.getLong(1)
        }
    }

    fun burySiblingsForNote(noteId: String, excludeCardId: String, todayKey: String): Int {
        if (noteId.isBlank()) return 0
        return burySiblingsInternal(writableDatabase, noteId, excludeCardId, todayKey)
    }

    private fun burySiblingsInternal(
        db: SQLiteDatabase,
        noteId: String,
        excludeCardId: String,
        todayKey: String,
    ): Int {
        if (noteId.isBlank()) return 0
        val values = ContentValues().apply { put("buried_until_day", todayKey) }
        return db.update(
            "srs_cards",
            values,
            "note_id = ? AND id != ? AND suspended = 0 AND (buried_until_day IS NULL OR buried_until_day != ?)",
            arrayOf(noteId, excludeCardId, todayKey),
        )
    }

    fun unburySiblingsForNote(noteId: String, excludeCardId: String): Int {
        if (noteId.isBlank()) return 0
        return unburySiblingsInternal(writableDatabase, noteId, excludeCardId)
    }

    private fun unburySiblingsInternal(
        db: SQLiteDatabase,
        noteId: String,
        excludeCardId: String,
    ): Int {
        if (noteId.isBlank()) return 0
        val values = ContentValues().apply { putNull("buried_until_day") }
        return db.update(
            "srs_cards",
            values,
            "note_id = ? AND id != ? AND buried_until_day IS NOT NULL",
            arrayOf(noteId, excludeCardId),
        )
    }

    fun recordReviewGradeAndBurySiblings(
        logEntry: ReviewLogEntry,
        updatedCard: SrsCard,
        todayKey: String,
    ): Long {
        var insertedLogId = -1L
        inTransaction { db ->
            insertedLogId = insertReviewLogInternal(db, logEntry)
            upsertSrsCardInternal(db, updatedCard)
            if (updatedCard.noteId.isNotBlank()) {
                burySiblingsInternal(db, updatedCard.noteId, updatedCard.id, todayKey)
            }
        }
        return insertedLogId
    }

    fun undoReviewAndUnburySiblings(
        restoredCard: SrsCard,
        logId: Long,
    ) {
        inTransaction { db ->
            upsertSrsCardInternal(db, restoredCard)
            if (restoredCard.noteId.isNotBlank()) {
                unburySiblingsInternal(db, restoredCard.noteId, restoredCard.id)
            }
            db.delete("review_log", "id = ?", arrayOf(logId.toString()))
        }
    }

    fun queryReviewStatsSql(
        deckId: String = "all",
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): ReviewStatsSummary {
        val db = readableDatabase
        val (where, deckArgs) = deckFilterClause(deckId)
        val whereClause = if (where.isEmpty()) "" else " WHERE $where"
        val andDeck = if (where.isEmpty()) "" else " AND $where"

        var newCount = 0
        var learningCount = 0
        var youngCount = 0
        var matureCount = 0

        val stageSql =
            "SELECT " +
                "COALESCE(SUM(CASE WHEN state = 'new' THEN 1 ELSE 0 END), 0), " +
                "COALESCE(SUM(CASE WHEN state IN ('learning', 'relearning') THEN 1 ELSE 0 END), 0), " +
                "COALESCE(SUM(CASE WHEN state NOT IN ('new', 'learning', 'relearning') AND scheduled_days < 21.0 THEN 1 ELSE 0 END), 0), " +
                "COALESCE(SUM(CASE WHEN state NOT IN ('new', 'learning', 'relearning') AND scheduled_days >= 21.0 THEN 1 ELSE 0 END), 0) " +
                "FROM srs_cards$whereClause"
        db.rawQuery(stageSql, deckArgs.ifEmpty { null }).use { c ->
            if (c.moveToFirst()) {
                newCount = c.getInt(0)
                learningCount = c.getInt(1)
                youngCount = c.getInt(2)
                matureCount = c.getInt(3)
            }
        }

        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val todayKey = today.toString()
        val day14EndMs = today.plusDays(14).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val forecast = IntArray(14)

        val forecastSql =
            "SELECT due_at FROM srs_cards WHERE suspended = 0 AND state != 'new' AND due_at < CAST(? AS INTEGER)$andDeck"
        db.rawQuery(forecastSql, arrayOf(day14EndMs.toString()) + deckArgs).use { c ->
            while (c.moveToNext()) {
                val dueDate = Instant.ofEpochMilli(c.getLong(0)).atZone(zoneId).toLocalDate()
                val dayOffset = (dueDate.toEpochDay() - today.toEpochDay()).toInt()
                if (dayOffset <= 0) forecast[0] += 1
                else if (dayOffset in 1..13) forecast[dayOffset] += 1
            }
        }

        val weekStartKey = today.minusDays(6).toString()
        val countsByDay = hashMapOf<String, Int>()
        val weeklySql =
            "SELECT day_key, COUNT(*) FROM review_log WHERE day_key >= ?$andDeck GROUP BY day_key"
        db.rawQuery(weeklySql, arrayOf(weekStartKey) + deckArgs).use { c ->
            while (c.moveToNext()) {
                countsByDay[c.getString(0)] = c.getInt(1)
            }
        }
        val reviewsToday = countsByDay[todayKey] ?: 0

        val retentionSql =
            "SELECT COUNT(*), COALESCE(SUM(CASE WHEN grade >= 2 THEN 1 ELSE 0 END), 0) FROM review_log$whereClause"
        val retentionPct = db.rawQuery(retentionSql, deckArgs.ifEmpty { null }).use { c ->
            if (!c.moveToFirst()) null
            else {
                val total = c.getInt(0)
                val passed = c.getInt(1)
                if (total <= 0) null else ((passed.toDouble() / total.toDouble()) * 100.0).roundToInt()
            }
        }

        val weekdayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.US)
        val weeklyActivity = (6 downTo 0).map { offset ->
            val date: LocalDate = today.minusDays(offset.toLong())
            date.format(weekdayFormatter) to (countsByDay[date.toString()] ?: 0)
        }

        return ReviewStatsSummary(
            newCount = newCount,
            learningCount = learningCount,
            youngCount = youngCount,
            matureCount = matureCount,
            reviewsToday = reviewsToday,
            retentionPct = retentionPct,
            weeklyActivity = weeklyActivity,
            forecast14Days = forecast.toList(),
        )
    }

    fun countMatureCards(): Int =
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM srs_cards WHERE state = 'review' AND scheduled_days >= 21.0",
            null,
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    fun loadLeechKanaIds(): List<String> {
        val out = mutableListOf<String>()
        readableDatabase.rawQuery(
            "SELECT id FROM srs_cards WHERE deck_id = 'kana' AND is_leech = 1 ORDER BY id ASC",
            null,
        ).use { c ->
            while (c.moveToNext()) out.add(c.getString(0).removePrefix("kana_"))
        }
        return out
    }

    fun hasAnyReviewLogs(): Boolean =
        readableDatabase.rawQuery("SELECT 1 FROM review_log LIMIT 1", null).use { it.moveToFirst() }

    private fun deckFilterClause(deckId: String): Pair<String, Array<String>> = when (deckId) {
        "all" -> "" to emptyArray()
        "jlpt_all" -> "deck_id LIKE 'jlpt_%'" to emptyArray()
        else -> "deck_id = ?" to arrayOf(deckId)
    }

    private fun querySrsCards(sql: String, args: Array<String>?): List<SrsCard> {
        val out = mutableListOf<SrsCard>()
        readableDatabase.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                out.add(cursorToSrsCard(c))
            }
        }
        return out
    }

    private fun cursorToSrsCard(c: Cursor): SrsCard = SrsCard(
        id = c.getString(0),
        deckId = c.getString(1),
        noteId = c.getString(2) ?: "",
        cardOrd = c.getInt(3),
        queueOrd = c.getInt(4),
        state = c.getString(5) ?: SrsState.NEW.id,
        fsrs = FsrsMemoryState(
            stepIndex = c.getInt(6),
            stability = c.getDouble(7),
            difficulty = c.getDouble(8),
            elapsedDays = c.getDouble(9),
            scheduledDays = c.getDouble(10),
            reps = c.getInt(11),
            lapses = c.getInt(12),
        ),
        dueAt = c.getLong(13),
        lastReviewAt = if (c.isNull(14)) null else c.getLong(14),
        introducedDay = if (c.isNull(15)) null else c.getString(15),
        buriedUntilDay = if (c.isNull(16)) null else c.getString(16),
        suspended = c.getInt(17) != 0,
        isLeech = c.getInt(18) != 0,
        flag = c.getInt(19),
        frontText = c.getString(20) ?: "",
        readingText = c.getString(21) ?: "",
        backText = c.getString(22) ?: "",
        exampleJp = c.getString(23) ?: "",
        exampleReading = c.getString(24) ?: "",
        exampleEn = c.getString(25) ?: "",
        wordAudio = c.getString(26) ?: "",
        sentenceAudio = c.getString(27) ?: "",
    )

    fun upsertSrsCard(card: SrsCard) = upsertSrsCardInternal(writableDatabase, card)

    fun upsertSrsCards(cards: List<SrsCard>) {
        if (cards.isEmpty()) return
        inBulkTransaction(fastSync = cards.size >= BULK_INDEX_DEFER_THRESHOLD) { db ->
            bulkInsertSrsCardsInternal(db, cards, ignoreConflicts = false)
        }
    }

    fun insertSrsCardIgnore(card: SrsCard) {
        inTransaction { db -> bulkInsertSrsCardsInternal(db, listOf(card), ignoreConflicts = true) }
    }

    fun insertSrsCardsIgnore(cards: List<SrsCard>) {
        if (cards.isEmpty()) return
        inBulkTransaction(fastSync = cards.size >= BULK_INDEX_DEFER_THRESHOLD) { db ->
            bulkInsertSrsCardsInternal(db, cards, ignoreConflicts = true)
        }
    }

    private fun upsertSrsCardInternal(db: SQLiteDatabase, card: SrsCard) {
        val stmt = db.compileStatement(INSERT_OR_REPLACE_SRS_SQL)
        try {
            bindSrsCardStatement(stmt, card)
            stmt.executeInsert()
        } finally {
            stmt.close()
        }
    }

    private fun bulkInsertSrsCardsInternal(
        db: SQLiteDatabase,
        cards: List<SrsCard>,
        ignoreConflicts: Boolean,
    ) {
        if (cards.isEmpty()) return
        val deferIndexes = cards.size >= BULK_INDEX_DEFER_THRESHOLD
        if (deferIndexes) {
            SRS_INDEX_NAMES.forEach { idxName -> db.execSQL("DROP INDEX IF EXISTS $idxName") }
        }

        val allPristineNew = cards.all(::isPristineNewCard)
        if (allPristineNew) {
            bulkInsertPristineNewCards(db, cards, ignoreConflicts)
        } else {
            bulkInsertFullCards(db, cards, ignoreConflicts)
        }

        if (deferIndexes) {
            KanaDbSchema.SRS_INDEX_STATEMENTS.forEach(db::execSQL)
        }
    }

    private fun isPristineNewCard(c: SrsCard): Boolean =
        c.state == SrsState.NEW.id &&
            c.cardOrd == 0 &&
            c.fsrs.stepIndex == 0 &&
            c.fsrs.stability == 0.0 &&
            c.fsrs.difficulty == 5.0 &&
            c.fsrs.elapsedDays == 0.0 &&
            c.fsrs.scheduledDays == 0.0 &&
            c.fsrs.reps == 0 &&
            c.fsrs.lapses == 0 &&
            c.lastReviewAt == null &&
            c.introducedDay == null &&
            c.buriedUntilDay == null &&
            !c.suspended &&
            !c.isLeech &&
            c.flag == 0

    private fun bulkInsertPristineNewCards(
        db: SQLiteDatabase,
        cards: List<SrsCard>,
        ignoreConflicts: Boolean,
    ) {
        val verb = if (ignoreConflicts) "INSERT OR IGNORE" else "INSERT OR REPLACE"
        var runStart = 0
        val n = cards.size
        while (runStart < n) {
            val deckId = cards[runStart].deckId
            val dueAt = cards[runStart].dueAt
            var runEnd = runStart + 1
            while (runEnd < n && cards[runEnd].deckId == deckId && cards[runEnd].dueAt == dueAt) {
                runEnd += 1
            }
            bulkInsertUniformNewRun(db, cards, runStart, runEnd, deckId, dueAt, verb)
            runStart = runEnd
        }
    }

    private fun bulkInsertUniformNewRun(
        db: SQLiteDatabase,
        cards: List<SrsCard>,
        start: Int,
        end: Int,
        deckId: String,
        dueAt: Long,
        verb: String,
    ) {
        val count = end - start
        if (count >= BULK_LITERAL_CHUNK_MIN && !hasNulChar(cards, start, end)) {
            val sb = StringBuilder(BULK_LITERAL_CHUNK_SIZE * 240)
            var offset = start
            while (offset < end) {
                val chunkEnd = minOf(offset + BULK_LITERAL_CHUNK_SIZE, end)
                sb.setLength(0)
                sb.append(verb).append(" INTO srs_cards (").append(PRISTINE_NEW_COLUMNS).append(") VALUES ")
                for (i in offset until chunkEnd) {
                    val c = cards[i]
                    if (i > offset) sb.append(',')
                    sb.append('(')
                    appendSqlLiteral(sb, c.id)
                    sb.append(',')
                    appendSqlLiteral(sb, deckId)
                    sb.append(',')
                    appendSqlLiteral(sb, c.noteId)
                    sb.append(',').append(c.queueOrd)
                    sb.append(",'new',").append(dueAt).append(',')
                    appendSqlLiteral(sb, c.frontText)
                    sb.append(',')
                    appendSqlLiteral(sb, c.readingText)
                    sb.append(',')
                    appendSqlLiteral(sb, c.backText)
                    sb.append(',')
                    appendSqlLiteral(sb, c.exampleJp)
                    sb.append(',')
                    appendSqlLiteral(sb, c.exampleReading)
                    sb.append(',')
                    appendSqlLiteral(sb, c.exampleEn)
                    sb.append(',')
                    appendSqlLiteral(sb, c.wordAudio)
                    sb.append(',')
                    appendSqlLiteral(sb, c.sentenceAudio)
                    sb.append(')')
                }
                val stmt = db.compileStatement(sb.toString())
                try {
                    stmt.execute()
                } finally {
                    stmt.close()
                }
                offset = chunkEnd
            }
            return
        }

        val singleSql = "$verb INTO srs_cards ($PRISTINE_NEW_COLUMNS) VALUES (?2,?1,?3,?4,'new',$dueAt,?5,?6,?7,?8,?9,?10,?11,?12)"
        val stmt = db.compileStatement(singleSql)
        try {
            stmt.bindString(1, deckId)
            for (i in start until end) {
                val c = cards[i]
                stmt.bindString(2, c.id)
                stmt.bindString(3, c.noteId)
                stmt.bindLong(4, c.queueOrd.toLong())
                stmt.bindString(5, c.frontText)
                stmt.bindString(6, c.readingText)
                stmt.bindString(7, c.backText)
                stmt.bindString(8, c.exampleJp)
                stmt.bindString(9, c.exampleReading)
                stmt.bindString(10, c.exampleEn)
                stmt.bindString(11, c.wordAudio)
                stmt.bindString(12, c.sentenceAudio)
                stmt.execute()
            }
        } finally {
            stmt.close()
        }
    }

    private fun hasNulChar(cards: List<SrsCard>, start: Int, end: Int): Boolean {
        for (i in start until end) {
            val c = cards[i]
            if (c.id.indexOf('\u0000') >= 0 ||
                c.deckId.indexOf('\u0000') >= 0 ||
                c.noteId.indexOf('\u0000') >= 0 ||
                c.frontText.indexOf('\u0000') >= 0 ||
                c.readingText.indexOf('\u0000') >= 0 ||
                c.backText.indexOf('\u0000') >= 0 ||
                c.exampleJp.indexOf('\u0000') >= 0 ||
                c.exampleReading.indexOf('\u0000') >= 0 ||
                c.exampleEn.indexOf('\u0000') >= 0 ||
                c.wordAudio.indexOf('\u0000') >= 0 ||
                c.sentenceAudio.indexOf('\u0000') >= 0
            ) {
                return true
            }
        }
        return false
    }

    private fun appendSqlLiteral(sb: StringBuilder, value: String) {
        sb.append('\'')
        for (i in 0 until value.length) {
            val ch = value[i]
            if (ch == '\'') sb.append("''") else sb.append(ch)
        }
        sb.append('\'')
    }

    private fun bulkInsertFullCards(
        db: SQLiteDatabase,
        cards: List<SrsCard>,
        ignoreConflicts: Boolean,
    ) {
        val total = cards.size
        var offset = 0
        if (total >= BULK_BATCH_SIZE) {
            val batchSql = if (ignoreConflicts) INSERT_OR_IGNORE_BATCH_SQL else INSERT_OR_REPLACE_BATCH_SQL
            val batchStmt = db.compileStatement(batchSql)
            try {
                while (offset + BULK_BATCH_SIZE <= total) {
                    var paramBase = 0
                    for (j in 0 until BULK_BATCH_SIZE) {
                        bindSrsCardStatement(batchStmt, cards[offset + j], paramBase)
                        paramBase += SRS_COLUMN_COUNT
                    }
                    batchStmt.executeInsert()
                    offset += BULK_BATCH_SIZE
                }
            } finally {
                batchStmt.close()
            }
        }

        if (offset < total) {
            val singleSql = if (ignoreConflicts) INSERT_OR_IGNORE_SRS_SQL else INSERT_OR_REPLACE_SRS_SQL
            val stmt = db.compileStatement(singleSql)
            try {
                while (offset < total) {
                    bindSrsCardStatement(stmt, cards[offset], 0)
                    stmt.executeInsert()
                    offset += 1
                }
            } finally {
                stmt.close()
            }
        }
    }

    private fun bindSrsCardStatement(stmt: SQLiteStatement, card: SrsCard, base: Int = 0) {
        val fsrs = card.fsrs
        stmt.bindString(base + 1, card.id)
        stmt.bindString(base + 2, card.deckId)
        stmt.bindString(base + 3, card.noteId)
        stmt.bindLong(base + 4, card.cardOrd.toLong())
        stmt.bindLong(base + 5, card.queueOrd.toLong())
        stmt.bindString(base + 6, card.state)
        stmt.bindLong(base + 7, fsrs.stepIndex.toLong())
        stmt.bindDouble(base + 8, fsrs.stability)
        stmt.bindDouble(base + 9, fsrs.difficulty)
        stmt.bindDouble(base + 10, fsrs.elapsedDays)
        stmt.bindDouble(base + 11, fsrs.scheduledDays)
        stmt.bindLong(base + 12, fsrs.reps.toLong())
        stmt.bindLong(base + 13, fsrs.lapses.toLong())
        stmt.bindLong(base + 14, card.dueAt)
        val lastReview = card.lastReviewAt
        if (lastReview != null) stmt.bindLong(base + 15, lastReview) else stmt.bindNull(base + 15)
        val introDay = card.introducedDay
        if (introDay != null) stmt.bindString(base + 16, introDay) else stmt.bindNull(base + 16)
        val buriedDay = card.buriedUntilDay
        if (buriedDay != null) stmt.bindString(base + 17, buriedDay) else stmt.bindNull(base + 17)
        stmt.bindLong(base + 18, if (card.suspended) 1L else 0L)
        stmt.bindLong(base + 19, if (card.isLeech) 1L else 0L)
        stmt.bindLong(base + 20, card.flag.toLong())
        stmt.bindString(base + 21, card.frontText)
        stmt.bindString(base + 22, card.readingText)
        stmt.bindString(base + 23, card.backText)
        stmt.bindString(base + 24, card.exampleJp)
        stmt.bindString(base + 25, card.exampleReading)
        stmt.bindString(base + 26, card.exampleEn)
        stmt.bindString(base + 27, card.wordAudio)
        stmt.bindString(base + 28, card.sentenceAudio)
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

    fun loadMasteryById(charId: String): MasteryRecord? =
        readableDatabase.rawQuery("SELECT record_json FROM mastery_records WHERE char_id = ?", arrayOf(charId)).use { c ->
            if (!c.moveToFirst()) null
            else runCatching { json.decodeFromString<MasteryRecord>(c.getString(0)) }.getOrNull()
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

    fun loadCompletedUnitsMap(): Map<String, Long> = loadIdTimestampMap("unit_progress", "unit_id", "completed_at")

    fun markUnitCompleted(unitId: String, nowMs: Long = System.currentTimeMillis()) =
        insertIdRow(writableDatabase, "unit_progress", "unit_id", "completed_at", unitId, nowMs, SQLiteDatabase.CONFLICT_REPLACE)

    fun loadUnlockedBadges(): Set<String> = loadIdSet("unlocked_badges", "badge_id")

    fun loadUnlockedBadgesMap(): Map<String, Long> = loadIdTimestampMap("unlocked_badges", "badge_id", "unlocked_at")

    fun unlockBadge(badgeId: String, nowMs: Long = System.currentTimeMillis()) =
        insertIdRow(writableDatabase, "unlocked_badges", "badge_id", "unlocked_at", badgeId, nowMs, SQLiteDatabase.CONFLICT_IGNORE)

    fun loadUnlockedStickers(): Set<String> = loadIdSet("unlocked_stickers", "sticker_id")

    fun loadUnlockedStickersMap(): Map<String, Long> = loadIdTimestampMap("unlocked_stickers", "sticker_id", "unlocked_at")

    fun unlockSticker(stickerId: String, nowMs: Long = System.currentTimeMillis()) =
        insertIdRow(writableDatabase, "unlocked_stickers", "sticker_id", "unlocked_at", stickerId, nowMs, SQLiteDatabase.CONFLICT_IGNORE)

    private fun loadIdSet(table: String, column: String): Set<String> {
        val out = linkedSetOf<String>()
        readableDatabase.rawQuery("SELECT $column FROM $table", null).use { c ->
            while (c.moveToNext()) out.add(c.getString(0))
        }
        return out
    }

    private fun loadIdTimestampMap(table: String, idCol: String, tsCol: String): Map<String, Long> {
        val out = linkedMapOf<String, Long>()
        readableDatabase.rawQuery("SELECT $idCol, $tsCol FROM $table", null).use { c ->
            while (c.moveToNext()) out[c.getString(0)] = c.getLong(1)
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

    fun insertReviewLog(entry: ReviewLogEntry): Long = insertReviewLogInternal(writableDatabase, entry)

    private fun insertReviewLogInternal(db: SQLiteDatabase, entry: ReviewLogEntry): Long {
        val values = ContentValues().apply {
            put("card_id", entry.cardId)
            put("deck_id", entry.deckId)
            put("grade", entry.grade)
            put("response_ms", entry.responseMs)
            put("reviewed_at", entry.reviewedAt)
            put("day_key", entry.dayKey)
            put("prev_card_json", entry.prevCardJson)
        }
        return db.insert("review_log", null, values)
    }

    fun loadRecentReviewLogs(limit: Int = 5000): List<ReviewLogEntry> {
        val out = mutableListOf<ReviewLogEntry>()
        readableDatabase.rawQuery(
            "SELECT id, card_id, deck_id, grade, response_ms, reviewed_at, day_key, prev_card_json " +
                "FROM review_log ORDER BY reviewed_at DESC, id DESC LIMIT CAST(? AS INTEGER)",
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

    fun exportSnapshot(nowMs: Long = System.currentTimeMillis()): UserBackupSnapshot {
        val unitsMap = loadCompletedUnitsMap()
        val badgesMap = loadUnlockedBadgesMap()
        val stickersMap = loadUnlockedStickersMap()
        return UserBackupSnapshot(
            version = 2,
            exportedAt = nowMs,
            settings = loadSettings(),
            srsCards = loadAllSrsCards(),
            masteryRecords = loadAllMastery().values.toList(),
            confusions = loadConfusions(),
            completedUnitIds = unitsMap.keys.toList(),
            unlockedBadges = badgesMap.keys.toList(),
            unlockedStickers = stickersMap.keys.toList(),
            unitCompletedAt = unitsMap,
            badgeUnlockedAt = badgesMap,
            stickerUnlockedAt = stickersMap,
            customDecks = loadCustomDecks(),
            reviewLogs = loadRecentReviewLogs(limit = 2000),
        )
    }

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
        val normalizedCards = snapshot.srsCards.mapIndexed { idx, card ->
            card.copy(
                noteId = deriveDeterministicNoteId(card),
                queueOrd = if (card.queueOrd != 0) card.queueOrd else idx,
            )
        }
        bulkInsertSrsCardsInternal(db, normalizedCards, ignoreConflicts = false)
        snapshot.masteryRecords.forEach { upsertMasteryInternal(db, it) }
        snapshot.confusions.forEach { insertConfusion(db, it) }
        val unitIds = (snapshot.completedUnitIds + snapshot.unitCompletedAt.keys).distinct()
        unitIds.forEach { id ->
            val ts = snapshot.unitCompletedAt[id] ?: snapshot.exportedAt
            insertIdRow(db, "unit_progress", "unit_id", "completed_at", id, ts, SQLiteDatabase.CONFLICT_REPLACE)
        }
        val badgeIds = (snapshot.unlockedBadges + snapshot.badgeUnlockedAt.keys).distinct()
        badgeIds.forEach { id ->
            val ts = snapshot.badgeUnlockedAt[id] ?: snapshot.exportedAt
            insertIdRow(db, "unlocked_badges", "badge_id", "unlocked_at", id, ts, SQLiteDatabase.CONFLICT_REPLACE)
        }
        val stickerIds = (snapshot.unlockedStickers + snapshot.stickerUnlockedAt.keys).distinct()
        stickerIds.forEach { id ->
            val ts = snapshot.stickerUnlockedAt[id] ?: snapshot.exportedAt
            insertIdRow(db, "unlocked_stickers", "sticker_id", "unlocked_at", id, ts, SQLiteDatabase.CONFLICT_REPLACE)
        }
        snapshot.customDecks.forEach { deck ->
            val values = ContentValues().apply {
                put("id", deck.id)
                put("name", deck.name)
                put("card_count", deck.cardCount)
                put("imported_at", deck.importedAt)
                put("source_file", deck.sourceFile)
            }
            db.insertWithOnConflict("custom_decks", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        }
        snapshot.reviewLogs.sortedBy { it.reviewedAt }.forEach { entry ->
            insertReviewLogInternal(db, entry)
        }
    }

    private fun inBulkTransaction(fastSync: Boolean, block: (SQLiteDatabase) -> Unit) {
        val db = writableDatabase
        val toggleSync = fastSync && !db.inTransaction()
        if (toggleSync) {
            runCatching { db.rawQuery("PRAGMA synchronous = OFF", null).use { it.moveToFirst() } }
        }
        try {
            db.beginTransaction()
            try {
                block(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        } finally {
            if (toggleSync) {
                runCatching { db.rawQuery("PRAGMA synchronous = NORMAL", null).use { it.moveToFirst() } }
            }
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
        const val DB_VERSION = 2

        private const val SRS_COLUMN_COUNT = 28
        private const val BULK_BATCH_SIZE = 32
        private const val BULK_LITERAL_CHUNK_MIN = 32
        private const val BULK_LITERAL_CHUNK_SIZE = 200
        private const val BULK_INDEX_DEFER_THRESHOLD = 1000

        private const val PRISTINE_NEW_COLUMNS =
            "id, deck_id, note_id, queue_ord, state, due_at, " +
                "front_text, reading_text, back_text, example_jp, example_reading, example_en, word_audio, sentence_audio"

        private const val PLACEHOLDERS_28 = "?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?"

        private const val INSERT_OR_REPLACE_SRS_SQL =
            "INSERT OR REPLACE INTO srs_cards (${KanaDbSchema.SRS_CARD_COLUMNS}) VALUES ($PLACEHOLDERS_28)"

        private const val INSERT_OR_IGNORE_SRS_SQL =
            "INSERT OR IGNORE INTO srs_cards (${KanaDbSchema.SRS_CARD_COLUMNS}) VALUES ($PLACEHOLDERS_28)"

        private val BATCH_VALUES_32 = List(BULK_BATCH_SIZE) { "($PLACEHOLDERS_28)" }.joinToString(",")

        private val INSERT_OR_REPLACE_BATCH_SQL =
            "INSERT OR REPLACE INTO srs_cards (${KanaDbSchema.SRS_CARD_COLUMNS}) VALUES $BATCH_VALUES_32"

        private val INSERT_OR_IGNORE_BATCH_SQL =
            "INSERT OR IGNORE INTO srs_cards (${KanaDbSchema.SRS_CARD_COLUMNS}) VALUES $BATCH_VALUES_32"

        private val SRS_INDEX_NAMES = listOf(
            "idx_srs_deck_state_due",
            "idx_srs_deck_intro",
            "idx_srs_note",
            "idx_srs_new_ord",
        )

        internal fun deriveDeterministicNoteId(card: SrsCard): String {
            if (card.noteId.isNotBlank()) return card.noteId
            return when {
                card.deckId == "kana" -> "note_kana_${card.id.removePrefix("kana_")}"
                card.deckId == "core2k6k" -> "note_core_${card.id}"
                card.id.startsWith("kanji_") -> "note_kanji_${card.id.removePrefix("kanji_")}"
                card.id.startsWith("grammar_") -> "note_grammar_${card.id.removePrefix("grammar_")}"
                card.id.startsWith("vocab_") -> "note_vocab_${card.id.removePrefix("vocab_")}"
                card.deckId.startsWith("jlpt_") -> "note_vocab_${card.id}"
                else -> "note_${card.deckId}_${card.id}"
            }
        }
    }
}
