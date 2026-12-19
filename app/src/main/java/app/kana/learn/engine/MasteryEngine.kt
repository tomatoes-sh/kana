package app.kana.learn.engine

import app.kana.learn.data.CurriculumRepository
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.EvidenceCheck
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.ScriptType
import java.time.Instant
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.roundToLong

data class MasteryUpdateInput(
    val correct: Boolean,
    val responseMs: Long,
    val format: String,
    val withLookalikes: Boolean,
    val typed: Boolean,
    val pickedCharId: String? = null,
    val nowMs: Long = System.currentTimeMillis(),
)

data class MasteryUpdateResult(
    val record: MasteryRecord,
    val previousLevel: Int,
    val newLevel: Int,
    val shouldPromptMnemonic: Boolean,
    val todayMissCount: Int,
    val confusionEntry: ConfusionEntry? = null,
)

object MasteryEngine {
    const val ONE_DAY_MS = 86_400_000L
    const val EARLY_GAP_MS = 60_000L
    const val FAST_RECALL_MS = 3000L
    const val GATE_MIN_SCORE_PCT = GateEvaluator.GATE_MIN_SCORE_PCT

    fun getLocalDayKey(
        timestampMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = Instant.ofEpochMilli(timestampMs).atZone(zoneId).toLocalDate().toString()

    fun createInitialMastery(charId: String): MasteryRecord = MasteryRecord(charId = charId)

    fun computeMedian(values: List<Long>): Long? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            ((sorted[mid - 1] + sorted[mid]) / 2.0).roundToLong()
        } else {
            sorted[mid]
        }
    }

    private fun hasTwoIndependentChecksWithGap(
        checks: List<EvidenceCheck>,
        minGapMs: Long,
    ): Boolean {
        if (checks.size < 2) return false
        val sorted = checks.sortedBy { it.timestamp }
        return sorted.last().timestamp - sorted.first().timestamp >= minGapMs
    }

    fun applyOutcome(
        existing: MasteryRecord,
        input: MasteryUpdateInput,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): MasteryUpdateResult {
        val now = input.nowMs
        val dayKey = getLocalDayKey(now, zoneId)
        val previousLevel = existing.level
        val clampedMs = max(100L, input.responseMs)
        val recentMs = (existing.recentMs + clampedMs).takeLast(20)
        val medianMs = computeMedian(recentMs)

        if (!input.correct) {
            val droppedLevel = max(0, existing.level - 1)
            val todayMissCount = (existing.dailyMisses[dayKey] ?: 0) + 1
            val nextRecord = existing.copy(
                level = droppedLevel,
                checksAtCurrentLevel = emptyList(),
                lastWrongAt = now,
                totalShown = existing.totalShown + 1,
                totalWrong = existing.totalWrong + 1,
                recentMs = recentMs,
                medianMs = medianMs,
                dailyMisses = existing.dailyMisses + (dayKey to todayMissCount),
            )
            val confusion = if (input.pickedCharId != null && input.pickedCharId != existing.charId) {
                ConfusionEntry(existing.charId, input.pickedCharId, 1, now)
            } else {
                null
            }
            return MasteryUpdateResult(
                record = nextRecord,
                previousLevel = previousLevel,
                newLevel = droppedLevel,
                shouldPromptMnemonic = todayMissCount >= 3 && todayMissCount % 3 == 0,
                todayMissCount = todayMissCount,
                confusionEntry = confusion,
            )
        }

        val check = EvidenceCheck(
            timestamp = now,
            dayKey = dayKey,
            format = input.format,
            responseMs = input.responseMs,
            withLookalikes = input.withLookalikes,
            typed = input.typed,
        )

        val distinctDays = if (dayKey in existing.distinctCorrectDays) {
            existing.distinctCorrectDays
        } else {
            existing.distinctCorrectDays + dayKey
        }

        val prevCorrectAt = existing.lastCorrectAt
        val elapsedSinceLast = if (prevCorrectAt != null) now - prevCorrectAt else 0L

        val normFmt = input.format.lowercase()
        val contrastPassed = existing.contrastPassed ||
            normFmt == "contrast_pair" ||
            normFmt == "odd_one_out" ||
            normFmt == ExerciseKind.CONTRAST_PAIR.name.lowercase() ||
            normFmt == ExerciseKind.ODD_ONE_OUT.name.lowercase()
        val audioPassed = existing.audioPassed ||
            normFmt == "audio_to_glyph" ||
            normFmt == ExerciseKind.AUDIO_TO_GLYPH.name.lowercase()
        val speedPassed = existing.speedPassed ||
            normFmt == "speed_swipe" ||
            normFmt == "speed_round" ||
            normFmt == ExerciseKind.SPEED_SWIPE.name.lowercase() ||
            input.responseMs < FAST_RECALL_MS
        val typedPassed = existing.typedPassed || input.typed
        val lookalikePassed = existing.lookalikePassed || input.withLookalikes
        val typedFastAfterGap = existing.typedFastAfterGap || (
            input.typed &&
                input.responseMs < FAST_RECALL_MS &&
                prevCorrectAt != null &&
                elapsedSinceLast >= ONE_DAY_MS
            )

        val checksAtCurrentLevel = (existing.checksAtCurrentLevel + check).takeLast(12)
        var nextLevel = existing.level

        when (existing.level) {
            0 -> if (hasTwoIndependentChecksWithGap(checksAtCurrentLevel, EARLY_GAP_MS)) nextLevel = 1
            1 -> {
                val lookalikeChecks = checksAtCurrentLevel.filter { c ->
                    val f = c.format.lowercase()
                    c.withLookalikes ||
                        f == "contrast_pair" ||
                        f == "romaji_to_glyph" ||
                        f == ExerciseKind.CONTRAST_PAIR.name.lowercase() ||
                        f == ExerciseKind.ROMAJI_TO_GLYPH.name.lowercase()
                }
                if (lookalikePassed && hasTwoIndependentChecksWithGap(lookalikeChecks, EARLY_GAP_MS)) {
                    nextLevel = 2
                }
            }
            2 -> {
                val typedChecks = checksAtCurrentLevel.filter { it.typed }
                if (typedPassed && hasTwoIndependentChecksWithGap(typedChecks, EARLY_GAP_MS)) {
                    nextLevel = 3
                }
            }
            3 -> {
                val fastTyped = checksAtCurrentLevel.filter { it.typed && it.responseMs < FAST_RECALL_MS }
                val qualifies = hasTwoIndependentChecksWithGap(fastTyped, ONE_DAY_MS) ||
                    (fastTyped.isNotEmpty() && checksAtCurrentLevel.size >= 2 && elapsedSinceLast >= ONE_DAY_MS)
                if (typedFastAfterGap && qualifies) nextLevel = 4
            }
            4 -> if (
                contrastPassed &&
                audioPassed &&
                speedPassed &&
                distinctDays.size >= 3 &&
                checksAtCurrentLevel.size >= 2
            ) {
                nextLevel = 5
            }
        }

        val nextRecord = existing.copy(
            level = nextLevel,
            checksAtCurrentLevel = if (nextLevel > existing.level) listOf(check) else checksAtCurrentLevel,
            distinctCorrectDays = distinctDays,
            contrastPassed = contrastPassed,
            audioPassed = audioPassed,
            speedPassed = speedPassed,
            typedPassed = typedPassed,
            lookalikePassed = lookalikePassed,
            typedFastAfterGap = typedFastAfterGap,
            lastCorrectAt = now,
            totalShown = existing.totalShown + 1,
            totalCorrect = existing.totalCorrect + 1,
            recentMs = recentMs,
            medianMs = medianMs,
        )

        return MasteryUpdateResult(
            record = nextRecord,
            previousLevel = previousLevel,
            newLevel = nextLevel,
            shouldPromptMnemonic = false,
            todayMissCount = existing.dailyMisses[dayKey] ?: 0,
            confusionEntry = null,
        )
    }

    fun applyDiagnosticPlacement(
        existing: MasteryRecord,
        correct: Boolean,
        responseMs: Long,
        withLookalikes: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): MasteryRecord {
        val dayKey = getLocalDayKey(nowMs, zoneId)
        val clampedMs = max(100L, responseMs)
        val recentMs = (existing.recentMs + clampedMs).takeLast(20)
        val medianMs = computeMedian(recentMs)

        if (!correct) {
            return existing.copy(
                level = 0,
                totalShown = existing.totalShown + 1,
                totalWrong = existing.totalWrong + 1,
                lastWrongAt = nowMs,
                recentMs = recentMs,
                medianMs = medianMs,
            )
        }

        val placedLevel = when {
            withLookalikes && responseMs < 2200L -> 2
            responseMs < 4000L -> 1
            else -> 0
        }
        val check = EvidenceCheck(nowMs, dayKey, "diagnostic", responseMs, withLookalikes, typed = false)
        val distinctDays = if (dayKey in existing.distinctCorrectDays) existing.distinctCorrectDays else existing.distinctCorrectDays + dayKey

        return existing.copy(
            level = max(existing.level, placedLevel),
            checksAtCurrentLevel = (existing.checksAtCurrentLevel + check).takeLast(6),
            distinctCorrectDays = distinctDays,
            lookalikePassed = existing.lookalikePassed || (withLookalikes && responseMs < 2200L),
            lastCorrectAt = nowMs,
            totalShown = existing.totalShown + 1,
            totalCorrect = existing.totalCorrect + 1,
            recentMs = recentMs,
            medianMs = medianMs,
        )
    }

    fun recordConfusionInList(
        existing: List<ConfusionEntry>,
        shownId: String,
        pickedId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): List<ConfusionEntry> {
        if (shownId == pickedId) return existing
        val idx = existing.indexOfFirst { it.shownId == shownId && it.pickedId == pickedId }
        val updated = if (idx >= 0) {
            existing.mapIndexed { i, e -> if (i == idx) e.copy(count = e.count + 1, lastAt = nowMs) else e }
        } else {
            existing + ConfusionEntry(shownId, pickedId, 1, nowMs)
        }
        return updated.sortedWith(compareByDescending<ConfusionEntry> { it.count }.thenByDescending { it.lastAt })
    }

    fun saveMnemonic(record: MasteryRecord, mnemonic: String): MasteryRecord = record.copy(mnemonic = mnemonic.trim())

    fun checkGateReadiness(script: ScriptType, repo: CurriculumRepository, masteryMap: Map<String, MasteryRecord>): GateReadiness =
        GateEvaluator.checkGateReadiness(script, repo, masteryMap)

    fun computeGateProgressStatus(
        repo: CurriculumRepository,
        masteryMap: Map<String, MasteryRecord>,
        katakanaUnlocked: Boolean,
        crossScriptUnlocked: Boolean,
    ): GateProgressStatus = GateEvaluator.computeGateProgressStatus(repo, masteryMap, katakanaUnlocked, crossScriptUnlocked)

    fun evaluateGateResult(
        totalItems: Int,
        correctItems: Int,
        responseTimesMs: List<Long>,
        misses: List<Pair<String, String>> = emptyList(),
    ): GateEvaluationResult = GateEvaluator.evaluateGateResult(totalItems, correctItems, responseTimesMs, misses)

    fun describeNextLevelRequirement(record: MasteryRecord): String = GateEvaluator.describeNextLevelRequirement(record)
    fun getMasteryLabel(level: Int): String = GateEvaluator.getMasteryLabel(level)
}
