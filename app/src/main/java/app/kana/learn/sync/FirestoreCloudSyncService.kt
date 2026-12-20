package app.kana.learn.sync

import android.content.Context
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.CustomDeck
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.ReviewLogEntry
import app.kana.learn.model.SrsCard
import app.kana.learn.model.UserBackupSnapshot
import app.kana.learn.model.UserSettings
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.pipeline.AggregateFunction
import com.google.firebase.firestore.pipeline.Ordering
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class CloudChunkSummary(
    val srsChunkCount: Int = 0,
    val srsCardCount: Int = 0,
)

interface CloudSyncService {
    suspend fun fetchCloudSnapshot(uid: String): Result<UserBackupSnapshot?>
    suspend fun uploadCloudSnapshot(user: KanaAuthUser, snapshot: UserBackupSnapshot): Result<CloudChunkSummary>
    suspend fun deleteAllCloudData(uid: String): Result<Unit>
}

object NoOpCloudSyncService : CloudSyncService {
    override suspend fun fetchCloudSnapshot(uid: String): Result<UserBackupSnapshot?> = Result.success(null)
    override suspend fun uploadCloudSnapshot(user: KanaAuthUser, snapshot: UserBackupSnapshot): Result<CloudChunkSummary> =
        Result.success(CloudChunkSummary())
    override suspend fun deleteAllCloudData(uid: String): Result<Unit> = Result.success(Unit)
}

/**
 * Cloud Firestore Enterprise Native Mode (`kana-db`) chunked progress sync service.
 * Uses server-side `db.pipeline()` stages (`.collection()`, `.sort()`, `.select()`,
 * `.aggregate()`, `.delete()`) for ordered chunk retrieval, item aggregation, and
 * cleanup while keeping every document far below the 1 MiB Firestore ceiling.
 */
class FirestoreCloudSyncService(
    private val db: FirebaseFirestore,
) : CloudSyncService {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    override suspend fun fetchCloudSnapshot(uid: String): Result<UserBackupSnapshot?> = runCatching {
        val rootSnap = userDocRef(uid).get().await()
        if (!rootSnap.exists()) return@runCatching null

        val updatedAt = rootSnap.getLong("updatedAt") ?: System.currentTimeMillis()
        val settingsJson = rootSnap.getString("settingsJson").orEmpty()
        val completedUnitsJson = rootSnap.getString("completedUnitsJson").orEmpty()
        val unlockedBadgesJson = rootSnap.getString("unlockedBadgesJson").orEmpty()
        val unlockedStickersJson = rootSnap.getString("unlockedStickersJson").orEmpty()
        val customDecksJson = rootSnap.getString("customDecksJson").orEmpty()
        val confusionsJson = rootSnap.getString("confusionsJson").orEmpty()

        val settings = decodeOrDefault(settingsJson) { UserSettings() }
        val unitMap = decodeOrDefault<Map<String, Long>>(completedUnitsJson) { emptyMap() }
        val badgeMap = decodeOrDefault<Map<String, Long>>(unlockedBadgesJson) { emptyMap() }
        val stickerMap = decodeOrDefault<Map<String, Long>>(unlockedStickersJson) { emptyMap() }
        val customDecks = decodeOrDefault<List<CustomDeck>>(customDecksJson) { emptyList() }
        val confusions = decodeOrDefault<List<ConfusionEntry>>(confusionsJson) { emptyList() }

        val masteryRecords = readOrderedChunks<MasteryRecord>(uid, SUB_MASTERY)
        val srsCards = readOrderedChunks<SrsCard>(uid, SUB_SRS)
        val reviewLogs = readOrderedChunks<ReviewLogEntry>(uid, SUB_REVIEW_LOGS)

        UserBackupSnapshot(
            version = (rootSnap.getLong("schemaVersion") ?: 2L).toInt(),
            exportedAt = updatedAt,
            settings = settings,
            srsCards = srsCards,
            masteryRecords = masteryRecords,
            confusions = confusions,
            completedUnitIds = unitMap.keys.toList(),
            unlockedBadges = badgeMap.keys.toList(),
            unlockedStickers = stickerMap.keys.toList(),
            unitCompletedAt = unitMap,
            badgeUnlockedAt = badgeMap,
            stickerUnlockedAt = stickerMap,
            customDecks = customDecks,
            reviewLogs = reviewLogs,
        )
    }

    override suspend fun uploadCloudSnapshot(
        user: KanaAuthUser,
        snapshot: UserBackupSnapshot,
    ): Result<CloudChunkSummary> = runCatching {
        val nowMs = snapshot.exportedAt.coerceAtLeast(System.currentTimeMillis())
        val syncableCards = CloudSyncMerger.filterSyncableSrsCards(snapshot.srsCards)
        val preparedLogs = CloudSyncMerger.prepareReviewLogsForCloud(snapshot.reviewLogs)

        val masteryChunks = CloudSyncMerger.chunkItemsByJsonBudget(
            items = snapshot.masteryRecords,
            maxItemsPerChunk = CloudSyncMerger.MASTERY_CHUNK_SIZE,
            maxJsonChars = MAX_CHUNK_JSON_CHARS,
            encodeItem = { json.encodeToString(it) },
        ).take(20)
        val srsChunks = CloudSyncMerger.chunkItemsByJsonBudget(
            items = syncableCards,
            maxItemsPerChunk = CloudSyncMerger.SRS_CHUNK_SIZE,
            maxJsonChars = MAX_CHUNK_JSON_CHARS,
            encodeItem = { json.encodeToString(it) },
        ).take(200)
        val logChunks = CloudSyncMerger.chunkItemsByJsonBudget(
            items = preparedLogs,
            maxItemsPerChunk = CloudSyncMerger.REVIEW_LOG_CHUNK_SIZE,
            maxJsonChars = MAX_CHUNK_JSON_CHARS,
            encodeItem = { json.encodeToString(it) },
        ).take(50)

        val prevRoot = runCatching { userDocRef(user.uid).get().await() }.getOrNull()
        val prevMasteryCount = prevRoot?.getLong("masteryChunkCount")?.toInt() ?: 0
        val prevSrsCount = prevRoot?.getLong("srsChunkCount")?.toInt() ?: 0
        val prevLogCount = prevRoot?.getLong("reviewLogChunkCount")?.toInt() ?: 0

        writeEncodedChunks(user.uid, SUB_MASTERY, masteryChunks, prevMasteryCount, nowMs)
        writeEncodedChunks(user.uid, SUB_SRS, srsChunks, prevSrsCount, nowMs)
        writeEncodedChunks(user.uid, SUB_REVIEW_LOGS, logChunks, prevLogCount, nowMs)

        val unitMap = snapshot.unitCompletedAt.ifEmpty { snapshot.completedUnitIds.associateWith { nowMs } }
        val badgeMap = snapshot.badgeUnlockedAt.ifEmpty { snapshot.unlockedBadges.associateWith { nowMs } }
        val stickerMap = snapshot.stickerUnlockedAt.ifEmpty { snapshot.unlockedStickers.associateWith { nowMs } }

        val safePhotoUrl = user.photoUrl
            ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
            ?.take(512)
            .orEmpty()
        val safeEmail = user.email.take(254)
        val customDecksJson = CloudSyncMerger.encodeListWithinJsonBudget(
            items = snapshot.customDecks,
            maxJsonChars = 65_000,
            encodeItem = { json.encodeToString(it) },
        )
        val confusionsJson = CloudSyncMerger.encodeListWithinJsonBudget(
            items = snapshot.confusions.sortedByDescending { it.count },
            maxJsonChars = 130_000,
            encodeItem = { json.encodeToString(it) },
        )
        val rootPayload = hashMapOf<String, Any>(
            "uid" to user.uid,
            "displayName" to user.displayName.take(160),
            "email" to safeEmail,
            "photoUrl" to safePhotoUrl,
            "schemaVersion" to SCHEMA_VERSION,
            "updatedAt" to nowMs,
            "settingsJson" to json.encodeToString(snapshot.settings),
            "completedUnitsJson" to json.encodeToString(unitMap),
            "unlockedBadgesJson" to json.encodeToString(badgeMap),
            "unlockedStickersJson" to json.encodeToString(stickerMap),
            "customDecksJson" to customDecksJson,
            "confusionsJson" to confusionsJson,
            "srsChunkCount" to srsChunks.size,
            "masteryChunkCount" to masteryChunks.size,
            "reviewLogChunkCount" to logChunks.size,
        )
        userDocRef(user.uid).set(rootPayload).await()

        val uploadedCards = srsChunks.sumOf { it.first }
        queryCloudChunkSummary(user.uid, fallbackChunks = srsChunks.size, fallbackCards = uploadedCards)
    }

    override suspend fun deleteAllCloudData(uid: String): Result<Unit> = runCatching {
        for (sub in listOf(SUB_MASTERY, SUB_SRS, SUB_REVIEW_LOGS)) {
            val pipelineOk = runCatching {
                db.pipeline()
                    .collection("users/$uid/$sub")
                    .delete()
                    .execute()
                    .await()
            }.isSuccess
            if (!pipelineOk) {
                deleteSubcollectionWithBatches(uid, sub)
            }
        }
        userDocRef(uid).delete().await()
    }

    private suspend fun deleteSubcollectionWithBatches(uid: String, subcollection: String) {
        val docs = userDocRef(uid).collection(subcollection).get().await().documents
        for (group in docs.chunked(400)) {
            val batch = db.batch()
            group.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }

    private suspend inline fun <reified T> readOrderedChunks(uid: String, subcollection: String): List<T> {
        val snap = db.pipeline()
            .collection("users/$uid/$subcollection")
            .sort(Ordering.ascending("chunkIndex"))
            .select("chunkIndex", "itemsJson")
            .execute()
            .await()

        val out = mutableListOf<T>()
        for (row in snap.results) {
            val raw = row.get("itemsJson") as? String ?: continue
            if (raw.isBlank()) continue
            val items = decodeOrDefault<List<T>>(raw) { emptyList() }
            out.addAll(items)
        }
        return out
    }

    private suspend fun queryCloudChunkSummary(
        uid: String,
        fallbackChunks: Int,
        fallbackCards: Int,
    ): CloudChunkSummary {
        return runCatching {
            val aggSnap = db.pipeline()
                .collection("users/$uid/$SUB_SRS")
                .aggregate(
                    AggregateFunction.countAll().alias("chunkCount"),
                    AggregateFunction.sum("itemCount").alias("cardCount"),
                )
                .execute()
                .await()
            val first = aggSnap.results.firstOrNull()
            val chunks = (first?.get("chunkCount") as? Number)?.toInt() ?: fallbackChunks
            val cards = (first?.get("cardCount") as? Number)?.toInt() ?: fallbackCards
            CloudChunkSummary(srsChunkCount = chunks, srsCardCount = cards)
        }.getOrElse {
            CloudChunkSummary(srsChunkCount = fallbackChunks, srsCardCount = fallbackCards)
        }
    }

    private suspend fun writeEncodedChunks(
        uid: String,
        subcollection: String,
        chunks: List<Pair<Int, String>>,
        previousCount: Int,
        nowMs: Long,
    ) {
        val col = userDocRef(uid).collection(subcollection)
        val ops = mutableListOf<Pair<DocumentReference, Map<String, Any>?>>()
        chunks.forEachIndexed { index, (itemCount, encodedJson) ->
            val payload = hashMapOf<String, Any>(
                "uid" to uid,
                "chunkIndex" to index,
                "itemCount" to itemCount,
                "updatedAt" to nowMs,
                "itemsJson" to encodedJson,
            )
            ops.add(col.document("chunk_$index") to payload)
        }
        if (previousCount > chunks.size) {
            for (staleIdx in chunks.size until previousCount) {
                ops.add(col.document("chunk_$staleIdx") to null)
            }
        }
        // Firestore WriteBatch allows up to 500 writes; commit safely in batches of 400.
        for (batchOps in ops.chunked(400)) {
            val batch = db.batch()
            for ((ref, payload) in batchOps) {
                if (payload != null) batch.set(ref, payload) else batch.delete(ref)
            }
            batch.commit().await()
        }
    }

    private fun userDocRef(uid: String): DocumentReference =
        db.collection(COLLECTION_USERS).document(uid)

    private inline fun <reified T> decodeOrDefault(raw: String, fallback: () -> T): T {
        if (raw.isBlank()) return fallback()
        return runCatching { json.decodeFromString<T>(raw) }.getOrElse { fallback() }
    }

    companion object {
        const val FIRESTORE_DATABASE_ID = "kana-db"
        private const val SCHEMA_VERSION = 2
        private const val MAX_CHUNK_JSON_CHARS = CloudSyncMerger.SAFE_CHUNK_JSON_CHARS
        private const val COLLECTION_USERS = "users"
        private const val SUB_MASTERY = "mastery_chunks"
        private const val SUB_SRS = "srs_chunks"
        private const val SUB_REVIEW_LOGS = "review_log_chunks"

        fun createOrNoOp(context: Context): CloudSyncService = runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                NoOpCloudSyncService
            } else {
                FirestoreCloudSyncService(Firebase.firestore(FIRESTORE_DATABASE_ID))
            }
        }.getOrDefault(NoOpCloudSyncService)
    }
}
