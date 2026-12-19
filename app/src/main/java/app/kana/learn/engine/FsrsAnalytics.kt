package app.kana.learn.engine

import app.kana.learn.model.ReviewLogEntry
import app.kana.learn.model.ReviewStatsSummary
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsGrade
import app.kana.learn.model.SrsState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class ReviewQueueSelection(
    val dueLearning: List<SrsCard>,
    val dueReviews: List<SrsCard>,
    val newBatch: List<SrsCard>,
    val learnAhead: List<SrsCard>,
    val orderedQueue: List<SrsCard>,
    val nextCard: SrsCard? = orderedQueue.firstOrNull(),
    val peekCard: SrsCard? = orderedQueue.getOrNull(1),
    val nextLearningReadyAtMs: Long? = null,
    val learningPendingCount: Int = learnAhead.size,
) {
    val newCount: Int get() = newBatch.size
    val learningCount: Int get() = dueLearning.size + learnAhead.size
    val reviewCount: Int get() = dueReviews.size
    val totalDue: Int get() = newCount + learningCount + reviewCount
}

object FsrsAnalytics {
    const val LEARN_AHEAD_COOLDOWN_MS = 45_000L
    const val REVIEWS_PER_NEW_INTERLEAVE = 4

    private val undoJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val weekdayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.US)

    fun createReviewLog(
        prevCard: SrsCard,
        grade: SrsGrade,
        responseMs: Long,
        nowMs: Long,
        dayKey: String,
    ): ReviewLogEntry = ReviewLogEntry(
        cardId = prevCard.id,
        deckId = prevCard.deckId,
        grade = grade.value,
        responseMs = responseMs,
        reviewedAt = nowMs,
        dayKey = dayKey,
        prevCardJson = undoJson.encodeToString(prevCard),
    )

    fun restoreCardFromUndo(logEntry: ReviewLogEntry): SrsCard? {
        if (logEntry.prevCardJson.isBlank()) return null
        return runCatching { undoJson.decodeFromString<SrsCard>(logEntry.prevCardJson) }.getOrNull()
    }

    fun interleaveReviewsAndNew(
        dueReviews: List<SrsCard>,
        newBatch: List<SrsCard>,
        reviewsPerNew: Int = REVIEWS_PER_NEW_INTERLEAVE,
    ): List<SrsCard> {
        if (dueReviews.isEmpty()) return newBatch
        if (newBatch.isEmpty()) return dueReviews
        val stride = max(1, reviewsPerNew)
        val out = ArrayList<SrsCard>(dueReviews.size + newBatch.size)
        var rIdx = 0
        var nIdx = 0
        while (rIdx < dueReviews.size || nIdx < newBatch.size) {
            var taken = 0
            while (taken < stride && rIdx < dueReviews.size) {
                out.add(dueReviews[rIdx++])
                taken += 1
            }
            if (nIdx < newBatch.size) {
                out.add(newBatch[nIdx++])
            }
        }
        return out
    }

    fun selectAnkiQueue(
        cards: List<SrsCard>,
        todayDayKey: String,
        newPerDay: Int = 10,
        introducedTodayCount: Int = 0,
        nowMs: Long = System.currentTimeMillis(),
        preset: FsrsPreset = FsrsPreset.DEFAULT,
        lastReviewedCardId: String? = null,
        lastReviewedAtMs: Long? = null,
        forceLearnAhead: Boolean = false,
    ): ReviewQueueSelection {
        val active = cards.filter { !it.suspended && it.buriedUntilDay != todayDayKey }
        val isIntraday: (SrsCard) -> Boolean = {
            it.state == SrsState.LEARNING.id || it.state == SrsState.RELEARNING.id
        }
        val dueLearning = active
            .filter { isIntraday(it) && it.dueAt <= nowMs }
            .sortedBy { it.dueAt }
        val pendingLearningAll = active
            .filter { isIntraday(it) && it.dueAt > nowMs }
            .sortedBy { it.dueAt }
        val learnAheadCutoff = nowMs + max(0, preset.learnAheadLimitMin) * Fsrs5Engine.ONE_MINUTE_MS
        val learnAhead = pendingLearningAll.filter { it.dueAt <= learnAheadCutoff }
        val dueReviews = active
            .filter { it.state == SrsState.REVIEW.id && it.dueAt <= nowMs }
            .sortedWith(compareByDescending<SrsCard> { it.isLeech }.thenBy { it.dueAt })
        val remainingNew = max(0, newPerDay - introducedTodayCount)
        val newBatch = active
            .filter { it.state == SrsState.NEW.id }
            .sortedBy { it.queueOrd }
            .take(remainingNew)

        val interleaved = interleaveReviewsAndNew(dueReviews, newBatch, REVIEWS_PER_NEW_INTERLEAVE)
        val primaryQueue = dueLearning + interleaved
        val isWithinCooldown = lastReviewedCardId != null &&
            lastReviewedAtMs != null &&
            (nowMs - lastReviewedAtMs) in 0 until LEARN_AHEAD_COOLDOWN_MS

        if (primaryQueue.isNotEmpty()) {
            return ReviewQueueSelection(
                dueLearning = dueLearning,
                dueReviews = dueReviews,
                newBatch = newBatch,
                learnAhead = learnAhead,
                orderedQueue = primaryQueue + learnAhead,
                nextCard = primaryQueue.first(),
                peekCard = primaryQueue.getOrNull(1),
                nextLearningReadyAtMs = null,
                learningPendingCount = pendingLearningAll.size,
            )
        }

        if (learnAhead.isEmpty()) {
            return ReviewQueueSelection(
                dueLearning = dueLearning,
                dueReviews = dueReviews,
                newBatch = newBatch,
                learnAhead = learnAhead,
                orderedQueue = emptyList(),
                nextCard = null,
                peekCard = null,
                nextLearningReadyAtMs = pendingLearningAll.firstOrNull()?.dueAt,
                learningPendingCount = pendingLearningAll.size,
            )
        }

        if (isWithinCooldown && !forceLearnAhead && learnAhead.first().id == lastReviewedCardId) {
            if (learnAhead.size == 1) {
                return ReviewQueueSelection(
                    dueLearning = dueLearning,
                    dueReviews = dueReviews,
                    newBatch = newBatch,
                    learnAhead = learnAhead,
                    orderedQueue = emptyList(),
                    nextCard = null,
                    peekCard = null,
                    nextLearningReadyAtMs = learnAhead.first().dueAt,
                    learningPendingCount = pendingLearningAll.size,
                )
            }
            val rotated = learnAhead.filter { it.id != lastReviewedCardId } +
                learnAhead.filter { it.id == lastReviewedCardId }
            return ReviewQueueSelection(
                dueLearning = dueLearning,
                dueReviews = dueReviews,
                newBatch = newBatch,
                learnAhead = learnAhead,
                orderedQueue = rotated,
                nextCard = rotated.first(),
                peekCard = rotated.getOrNull(1),
                nextLearningReadyAtMs = null,
                learningPendingCount = pendingLearningAll.size,
            )
        }

        return ReviewQueueSelection(
            dueLearning = dueLearning,
            dueReviews = dueReviews,
            newBatch = newBatch,
            learnAhead = learnAhead,
            orderedQueue = learnAhead,
            nextCard = learnAhead.first(),
            peekCard = learnAhead.getOrNull(1),
            nextLearningReadyAtMs = null,
            learningPendingCount = pendingLearningAll.size,
        )
    }

    fun computeReviewStats(
        cards: List<SrsCard>,
        logs: List<ReviewLogEntry>,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): ReviewStatsSummary {
        var newCount = 0
        var learningCount = 0
        var youngCount = 0
        var matureCount = 0
        val forecast = IntArray(14)

        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val todayKey = today.toString()

        for (card in cards) {
            when (card.state) {
                SrsState.NEW.id -> newCount += 1
                SrsState.LEARNING.id, SrsState.RELEARNING.id -> learningCount += 1
                else -> if (card.fsrs.scheduledDays >= 21.0) matureCount += 1 else youngCount += 1
            }
            if (!card.suspended && card.state != SrsState.NEW.id) {
                val dueDate = Instant.ofEpochMilli(card.dueAt).atZone(zoneId).toLocalDate()
                val dayOffset = (dueDate.toEpochDay() - today.toEpochDay()).toInt()
                if (dayOffset <= 0) forecast[0] += 1
                else if (dayOffset in 1..13) forecast[dayOffset] += 1
            }
        }

        val countsByDay = logs.groupingBy { it.dayKey }.eachCount()
        val reviewsToday = countsByDay[todayKey] ?: 0

        val retentionPct = if (logs.isEmpty()) {
            null
        } else {
            val passed = logs.count { it.grade >= SrsGrade.HARD.value }
            ((passed.toDouble() / logs.size.toDouble()) * 100.0).roundToInt()
        }

        val weeklyActivity = (6 downTo 0).map { offset ->
            val date: LocalDate = today.minusDays(offset.toLong())
            val label = date.format(weekdayFormatter)
            label to (countsByDay[date.toString()] ?: 0)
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
}
