package app.kana.learn.engine

import app.kana.learn.model.CardFlag
import app.kana.learn.model.FsrsMemoryState
import app.kana.learn.model.ReviewLogEntry
import app.kana.learn.model.ReviewStatsSummary
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsGrade
import app.kana.learn.model.SrsState
import java.time.ZoneId
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class FsrsPreset(
    val desiredRetention: Double = 0.9,
    val maximumIntervalDays: Int = 3650,
    val minimumLapseIntervalDays: Int = 1,
    val learningStepsMin: List<Int> = listOf(1, 10),
    val relearningStepsMin: List<Int> = listOf(10),
    val leechThreshold: Int = Fsrs5Engine.LEECH_THRESHOLD,
    val enableFuzz: Boolean = true,
    val learnAheadLimitMin: Int = 20,
) {
    companion object {
        val DEFAULT = FsrsPreset()
    }
}

object Fsrs5Engine {
    const val ONE_MINUTE_MS = 60_000L
    const val ONE_DAY_MS = 86_400_000L
    const val LEECH_THRESHOLD = 4
    const val FSRS_DECAY = Fsrs5Math.FSRS_DECAY
    const val FSRS_FACTOR = Fsrs5Math.FSRS_FACTOR

    val FSRS5_DEFAULT_WEIGHTS: DoubleArray = Fsrs5Math.DEFAULT_WEIGHTS

    fun forgettingCurve(elapsedDays: Double, stability: Double): Double =
        Fsrs5Math.forgettingCurve(elapsedDays, stability)

    fun nextIntervalFromStability(
        stability: Double,
        desiredRetention: Double = 0.9,
        maxInterval: Int = 3650,
    ): Int = Fsrs5Math.nextIntervalFromStability(stability, desiredRetention, maxInterval)

    fun initStability(grade: SrsGrade, weights: DoubleArray = FSRS5_DEFAULT_WEIGHTS): Double =
        Fsrs5Math.initStability(grade, weights)

    fun initDifficulty(grade: SrsGrade, weights: DoubleArray = FSRS5_DEFAULT_WEIGHTS): Double =
        Fsrs5Math.initDifficulty(grade, weights)

    fun nextDifficulty(difficulty: Double, grade: SrsGrade, weights: DoubleArray = FSRS5_DEFAULT_WEIGHTS): Double =
        Fsrs5Math.nextDifficulty(difficulty, grade, weights)

    fun nextRecallStability(
        difficulty: Double,
        stability: Double,
        retrievability: Double,
        grade: SrsGrade,
        weights: DoubleArray = FSRS5_DEFAULT_WEIGHTS,
    ): Double = Fsrs5Math.nextRecallStability(difficulty, stability, retrievability, grade, weights)

    fun nextForgetStability(
        difficulty: Double,
        stability: Double,
        retrievability: Double,
        weights: DoubleArray = FSRS5_DEFAULT_WEIGHTS,
    ): Double = Fsrs5Math.nextForgetStability(difficulty, stability, retrievability, weights)

    fun sameDayStability(stability: Double, grade: SrsGrade, weights: DoubleArray = FSRS5_DEFAULT_WEIGHTS): Double =
        Fsrs5Math.sameDayStability(stability, grade, weights)

    fun applyAnkiFuzz(days: Int, seed: Long, maxInterval: Int = 3650): Int =
        Fsrs5Math.applyAnkiFuzz(days, seed, maxInterval)

    fun computeCurrentRetrievability(card: SrsCard, nowMs: Long = System.currentTimeMillis()): Double {
        if (card.state == SrsState.NEW.id) return 0.0
        val lastAt = card.lastReviewAt ?: return 0.0
        val stability = if (card.fsrs.stability > 0.0) card.fsrs.stability else FSRS5_DEFAULT_WEIGHTS[0]
        val elapsedDays = max(0.0, (nowMs - lastAt).toDouble() / ONE_DAY_MS)
        return forgettingCurve(elapsedDays, stability)
    }

    fun deriveAutoGrade(
        correct: Boolean,
        responseMs: Long,
        hadSocraticHelp: Boolean = false,
    ): SrsGrade = when {
        !correct -> SrsGrade.AGAIN
        hadSocraticHelp || responseMs >= 4200L -> SrsGrade.HARD
        responseMs < 1800L -> SrsGrade.EASY
        else -> SrsGrade.GOOD
    }

    private fun computeHardStepDelayMin(steps: List<Int>, stepIndex: Int): Double = when {
        steps.isEmpty() -> 0.0
        stepIndex == 0 && steps.size > 1 -> (steps[0] + steps[1]) / 2.0
        steps.size == 1 -> steps[0] * 1.5
        else -> steps[min(stepIndex, steps.lastIndex)].toDouble()
    }

    private fun computeNextFsrsMemory(
        card: SrsCard,
        grade: SrsGrade,
        nowMs: Long,
        preset: FsrsPreset,
    ): FsrsMemoryState {
        val isFirst = card.state == SrsState.NEW.id && card.fsrs.stability <= 0.0
        if (isFirst) {
            val s = initStability(grade)
            val d = initDifficulty(grade)
            val scheduled = nextIntervalFromStability(s, preset.desiredRetention, preset.maximumIntervalDays)
            return card.fsrs.copy(stability = s, difficulty = d, elapsedDays = 0.0, scheduledDays = scheduled.toDouble())
        }
        val prev = card.fsrs
        val lastAt = card.lastReviewAt ?: nowMs
        val elapsedDays = max(0.0, (nowMs - lastAt).toDouble() / ONE_DAY_MS)
        val d = nextDifficulty(prev.difficulty, grade)
        val prevS = if (prev.stability > 0.0) prev.stability else FSRS5_DEFAULT_WEIGHTS[0]
        val s = if (elapsedDays < 1.0) {
            sameDayStability(prevS, grade)
        } else {
            val r = forgettingCurve(elapsedDays, prevS)
            if (grade == SrsGrade.AGAIN) nextForgetStability(prev.difficulty, prevS, r)
            else nextRecallStability(prev.difficulty, prevS, r, grade)
        }
        val scheduled = nextIntervalFromStability(s, preset.desiredRetention, preset.maximumIntervalDays)
        return prev.copy(stability = s, difficulty = d, elapsedDays = elapsedDays, scheduledDays = scheduled.toDouble())
    }

    private fun finalizeDays(days: Int, preset: FsrsPreset, seed: Long): Int {
        val clamped = days.coerceIn(1, max(1, preset.maximumIntervalDays))
        return if (preset.enableFuzz) applyAnkiFuzz(clamped, seed, preset.maximumIntervalDays) else clamped
    }

    private fun computeMonotonicReview(
        card: SrsCard,
        grade: SrsGrade,
        nowMs: Long,
        preset: FsrsPreset,
        seed: Long,
    ): Pair<Int, FsrsMemoryState> {
        val maxIvl = max(1, preset.maximumIntervalDays)
        val hardMem = computeNextFsrsMemory(card, SrsGrade.HARD, nowMs, preset)
        val goodMem = computeNextFsrsMemory(card, SrsGrade.GOOD, nowMs, preset)
        val easyMem = computeNextFsrsMemory(card, SrsGrade.EASY, nowMs, preset)

        val hardRaw = hardMem.scheduledDays.roundToInt().coerceIn(1, maxIvl)
        val goodRaw = max(goodMem.scheduledDays.roundToInt(), if (hardRaw < maxIvl) hardRaw + 1 else hardRaw).coerceIn(1, maxIvl)
        val easyRaw = max(easyMem.scheduledDays.roundToInt(), if (goodRaw < maxIvl) goodRaw + 1 else goodRaw).coerceIn(1, maxIvl)

        val hardFinal = finalizeDays(hardRaw, preset, seed)
        var goodFinal = finalizeDays(goodRaw, preset, seed)
        if (goodFinal <= hardFinal && hardFinal < maxIvl) goodFinal = hardFinal + 1
        var easyFinal = finalizeDays(easyRaw, preset, seed)
        if (easyFinal <= goodFinal && goodFinal < maxIvl) easyFinal = goodFinal + 1

        return when (grade) {
            SrsGrade.HARD -> hardFinal to hardMem
            SrsGrade.GOOD -> goodFinal to goodMem
            else -> easyFinal to easyMem
        }
    }

    fun scheduleCard(
        card: SrsCard,
        grade: SrsGrade,
        nowMs: Long = System.currentTimeMillis(),
        preset: FsrsPreset = FsrsPreset.DEFAULT,
    ): SrsCard {
        val maxIvl = max(1, preset.maximumIntervalDays)
        val minLapse = max(1, preset.minimumLapseIntervalDays)
        val currentStep = max(0, card.fsrs.stepIndex)
        val seed = Fsrs5Math.hashFuzzSeed("${card.id}:${card.fsrs.reps}:${card.fsrs.lapses}:${card.fsrs.scheduledDays.roundToInt()}")

        var nextState = card.state
        var reps = card.fsrs.reps
        var lapses = card.fsrs.lapses
        var stepIndex = currentStep
        var scheduledDays = card.fsrs.scheduledDays
        var nextMem = card.fsrs
        val dueAt: Long

        when (card.state) {
            SrsState.NEW.id, SrsState.LEARNING.id, SrsState.RELEARNING.id -> {
                val isRelearning = card.state == SrsState.RELEARNING.id
                nextMem = computeNextFsrsMemory(card, grade, nowMs, preset)
                val steps = if (isRelearning) preset.relearningStepsMin else preset.learningStepsMin
                val stayState = if (isRelearning) SrsState.RELEARNING.id else SrsState.LEARNING.id
                when (grade) {
                    SrsGrade.AGAIN -> {
                        if (isRelearning) lapses += 1
                        nextState = stayState
                        stepIndex = 0
                        if (!isRelearning) scheduledDays = 0.0
                        dueAt = nowMs + (steps.firstOrNull() ?: if (isRelearning) 10 else 1) * ONE_MINUTE_MS
                    }
                    SrsGrade.HARD -> if (steps.isEmpty()) {
                        nextState = SrsState.REVIEW.id
                        stepIndex = 0
                        reps = max(1, reps + 1)
                        val baseDays = if (isRelearning) max(minLapse, nextMem.scheduledDays.roundToInt()) else nextMem.scheduledDays.roundToInt()
                        val days = finalizeDays(baseDays, preset, seed)
                        scheduledDays = days.toDouble()
                        dueAt = nowMs + days * ONE_DAY_MS
                    } else {
                        nextState = stayState
                        if (!isRelearning) scheduledDays = 0.0
                        dueAt = nowMs + (computeHardStepDelayMin(steps, currentStep) * ONE_MINUTE_MS).roundToLong()
                    }
                    SrsGrade.GOOD -> {
                        val nextStep = currentStep + 1
                        if (nextStep < steps.size) {
                            nextState = stayState
                            stepIndex = nextStep
                            if (!isRelearning) scheduledDays = 0.0
                            dueAt = nowMs + steps[nextStep] * ONE_MINUTE_MS
                        } else {
                            nextState = SrsState.REVIEW.id
                            stepIndex = 0
                            reps = max(1, reps + 1)
                            val baseDays = if (isRelearning) max(minLapse, nextMem.scheduledDays.roundToInt()) else nextMem.scheduledDays.roundToInt()
                            val days = finalizeDays(baseDays, preset, seed)
                            scheduledDays = days.toDouble()
                            dueAt = nowMs + days * ONE_DAY_MS
                        }
                    }
                    SrsGrade.EASY -> {
                        nextState = SrsState.REVIEW.id
                        stepIndex = 0
                        reps = max(1, reps + 1)
                        val baseDays = if (isRelearning) max(minLapse + 1, nextMem.scheduledDays.roundToInt()) else nextMem.scheduledDays.roundToInt()
                        val days = finalizeDays(baseDays, preset, seed)
                        scheduledDays = days.toDouble()
                        dueAt = nowMs + days * ONE_DAY_MS
                    }
                }
            }
            else -> if (grade == SrsGrade.AGAIN) {
                lapses += 1
                nextMem = computeNextFsrsMemory(card, SrsGrade.AGAIN, nowMs, preset)
                val target = nextMem.scheduledDays.roundToInt().coerceIn(minLapse, maxIvl)
                if (preset.relearningStepsMin.isNotEmpty()) {
                    nextState = SrsState.RELEARNING.id
                    stepIndex = 0
                    scheduledDays = target.toDouble()
                    dueAt = nowMs + preset.relearningStepsMin[0] * ONE_MINUTE_MS
                } else {
                    nextState = SrsState.REVIEW.id
                    stepIndex = 0
                    val days = finalizeDays(target, preset, seed)
                    scheduledDays = days.toDouble()
                    dueAt = nowMs + days * ONE_DAY_MS
                }
            } else {
                nextState = SrsState.REVIEW.id
                stepIndex = 0
                reps += 1
                val (days, mem) = computeMonotonicReview(card, grade, nowMs, preset, seed)
                nextMem = mem
                scheduledDays = days.toDouble()
                dueAt = nowMs + days * ONE_DAY_MS
            }
        }

        return card.copy(
            state = nextState,
            fsrs = nextMem.copy(scheduledDays = scheduledDays, reps = reps, lapses = lapses, stepIndex = stepIndex),
            dueAt = dueAt,
            lastReviewAt = nowMs,
            isLeech = lapses >= preset.leechThreshold,
        )
    }

    fun formatIntervalDuration(diffMs: Long): String {
        val safeMs = max(0L, diffMs)
        val mins = (safeMs.toDouble() / ONE_MINUTE_MS).roundToLong()
        if (mins < 60L) return "${max(1L, mins)}m"
        val hours = (mins.toDouble() / 60.0).roundToLong()
        if (hours < 24L) return "${hours}h"
        val days = (safeMs.toDouble() / ONE_DAY_MS).roundToLong()
        if (days < 14L) return "${max(1L, days)}d"
        if (days < 30L) return "${trimZero(days / 7.0)}w"
        if (days < 365L) return "${trimZero(days / 30.0)}mo"
        return "${trimZero(days / 365.0)}y"
    }

    private fun trimZero(value: Double): String = String.format(Locale.US, "%.1f", value).removeSuffix(".0")

    fun projectedIntervalLabels(
        card: SrsCard,
        nowMs: Long = System.currentTimeMillis(),
        preset: FsrsPreset = FsrsPreset.DEFAULT,
    ): Map<SrsGrade, String> = SrsGrade.entries.associateWith { grade ->
        formatIntervalDuration(scheduleCard(card, grade, nowMs, preset).dueAt - nowMs)
    }

    fun createReviewLog(prevCard: SrsCard, grade: SrsGrade, responseMs: Long, nowMs: Long, dayKey: String): ReviewLogEntry =
        FsrsAnalytics.createReviewLog(prevCard, grade, responseMs, nowMs, dayKey)

    fun restoreCardFromUndo(logEntry: ReviewLogEntry): SrsCard? = FsrsAnalytics.restoreCardFromUndo(logEntry)

    fun selectAnkiQueue(
        cards: List<SrsCard>,
        todayDayKey: String,
        newPerDay: Int = 10,
        introducedTodayCount: Int = 0,
        nowMs: Long = System.currentTimeMillis(),
        preset: FsrsPreset = FsrsPreset.DEFAULT,
    ): ReviewQueueSelection = FsrsAnalytics.selectAnkiQueue(cards, todayDayKey, newPerDay, introducedTodayCount, nowMs, preset)

    fun computeReviewStats(
        cards: List<SrsCard>,
        logs: List<ReviewLogEntry>,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): ReviewStatsSummary = FsrsAnalytics.computeReviewStats(cards, logs, nowMs, zoneId)

    fun buryCard(card: SrsCard, todayDayKey: String): SrsCard = card.copy(buriedUntilDay = todayDayKey)
    fun toggleSuspendCard(card: SrsCard): SrsCard = card.copy(suspended = !card.suspended)
    fun setCardFlag(card: SrsCard, flag: CardFlag): SrsCard = card.copy(flag = flag.code)
}
