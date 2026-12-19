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
        usedHint: Boolean = false,
    ): SrsGrade = when {
        !correct -> SrsGrade.AGAIN
        hadSocraticHelp || usedHint || responseMs >= 4200L -> SrsGrade.HARD
        responseMs < 1800L -> SrsGrade.EASY
        else -> SrsGrade.GOOD
    }

    private fun computeHardStepDelayMin(steps: List<Int>, stepIndex: Int): Double = when {
        steps.isEmpty() -> 0.0
        stepIndex == 0 && steps.size > 1 -> ((steps[0] + steps[1]) / 2.0).roundToInt().toDouble()
        steps.size == 1 -> steps[0] * 1.5
        else -> steps[min(stepIndex, steps.lastIndex)].toDouble()
    }

    private fun computeReviewRecallMemory(
        card: SrsCard,
        grade: SrsGrade,
        nowMs: Long,
        preset: FsrsPreset,
    ): FsrsMemoryState {
        val prev = card.fsrs
        val lastAt = card.lastReviewAt ?: nowMs
        val elapsedDays = max(0.0, (nowMs - lastAt).toDouble() / ONE_DAY_MS)
        val d = nextDifficulty(prev.difficulty, grade)
        val prevS = if (prev.stability > 0.0) prev.stability else initStability(SrsGrade.GOOD)
        val s = if (elapsedDays < 1.0) {
            sameDayStability(prevS, grade)
        } else {
            val r = forgettingCurve(elapsedDays, prevS)
            nextRecallStability(prev.difficulty, prevS, r, grade)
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
        val hardMem = computeReviewRecallMemory(card, SrsGrade.HARD, nowMs, preset)
        val goodMem = computeReviewRecallMemory(card, SrsGrade.GOOD, nowMs, preset)
        val easyMem = computeReviewRecallMemory(card, SrsGrade.EASY, nowMs, preset)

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
        todayDayKey: String? = null,
    ): SrsCard {
        val maxIvl = max(1, preset.maximumIntervalDays)
        val minLapse = max(1, preset.minimumLapseIntervalDays)
        val currentStep = max(0, card.fsrs.stepIndex)
        val seed = Fsrs5Math.hashFuzzSeed("${card.id}:${card.fsrs.reps}:${card.fsrs.lapses}:${card.fsrs.scheduledDays.roundToInt()}")

        val nextIntroducedDay = if (card.state == SrsState.NEW.id && card.introducedDay == null) {
            todayDayKey ?: MasteryEngine.getLocalDayKey(nowMs)
        } else {
            card.introducedDay
        }

        var nextState = card.state
        var reps = card.fsrs.reps
        var lapses = card.fsrs.lapses
        var stepIndex = currentStep
        var scheduledDays = card.fsrs.scheduledDays
        var nextMem = card.fsrs
        val dueAt: Long

        when (card.state) {
            SrsState.NEW.id -> {
                val steps = preset.learningStepsMin
                val s0 = initStability(grade)
                val d0 = initDifficulty(grade)
                nextMem = card.fsrs.copy(stability = s0, difficulty = d0, elapsedDays = 0.0, scheduledDays = 0.0)
                when (grade) {
                    SrsGrade.AGAIN -> if (steps.isNotEmpty()) {
                        nextState = SrsState.LEARNING.id
                        stepIndex = 0
                        scheduledDays = 0.0
                        dueAt = nowMs + steps[0] * ONE_MINUTE_MS
                    } else {
                        nextState = SrsState.REVIEW.id
                        stepIndex = 0
                        reps = 1
                        val days = finalizeDays(1, preset, seed)
                        scheduledDays = days.toDouble()
                        dueAt = nowMs + days * ONE_DAY_MS
                    }

                    SrsGrade.HARD -> if (steps.isNotEmpty()) {
                        nextState = SrsState.LEARNING.id
                        stepIndex = 0
                        scheduledDays = 0.0
                        dueAt = nowMs + (computeHardStepDelayMin(steps, 0) * ONE_MINUTE_MS).roundToLong()
                    } else {
                        nextState = SrsState.REVIEW.id
                        stepIndex = 0
                        reps = 1
                        val days = finalizeDays(nextIntervalFromStability(s0, preset.desiredRetention, maxIvl), preset, seed)
                        scheduledDays = days.toDouble()
                        dueAt = nowMs + days * ONE_DAY_MS
                    }

                    SrsGrade.GOOD -> if (steps.size > 1) {
                        nextState = SrsState.LEARNING.id
                        stepIndex = 1
                        scheduledDays = 0.0
                        dueAt = nowMs + steps[1] * ONE_MINUTE_MS
                    } else {
                        nextState = SrsState.REVIEW.id
                        stepIndex = 0
                        reps = 1
                        val days = finalizeDays(max(1, nextIntervalFromStability(s0, preset.desiredRetention, maxIvl)), preset, seed)
                        scheduledDays = days.toDouble()
                        dueAt = nowMs + days * ONE_DAY_MS
                    }

                    SrsGrade.EASY -> {
                        nextState = SrsState.REVIEW.id
                        stepIndex = 0
                        reps = 1
                        val easyIvl = nextIntervalFromStability(s0, preset.desiredRetention, maxIvl)
                        val days = max(4, finalizeDays(easyIvl, preset, seed)).coerceAtMost(maxIvl)
                        scheduledDays = days.toDouble()
                        dueAt = nowMs + days * ONE_DAY_MS
                    }
                }
            }

            SrsState.LEARNING.id -> {
                val steps = preset.learningStepsMin
                val prevS = if (card.fsrs.stability > 0.0) card.fsrs.stability else initStability(SrsGrade.GOOD)
                val prevD = card.fsrs.difficulty
                val elapsedDays = card.lastReviewAt?.let { max(0.0, (nowMs - it).toDouble() / ONE_DAY_MS) } ?: 0.0
                val hadAgainInLearning = prevS <= initStability(SrsGrade.AGAIN) + 0.5
                val goodGradDays = if (hadAgainInLearning) {
                    1
                } else {
                    finalizeDays(
                        max(1, nextIntervalFromStability(max(prevS, initStability(SrsGrade.GOOD)), preset.desiredRetention, maxIvl)),
                        preset,
                        seed,
                    )
                }

                when (grade) {
                    SrsGrade.AGAIN -> {
                        nextState = SrsState.LEARNING.id
                        stepIndex = 0
                        scheduledDays = 0.0
                        nextMem = card.fsrs.copy(
                            stability = initStability(SrsGrade.AGAIN),
                            difficulty = nextDifficulty(prevD, SrsGrade.AGAIN),
                            elapsedDays = elapsedDays,
                            scheduledDays = 0.0,
                        )
                        dueAt = nowMs + (steps.firstOrNull() ?: 1) * ONE_MINUTE_MS
                    }

                    SrsGrade.HARD -> if (steps.isEmpty()) {
                        nextState = SrsState.REVIEW.id
                        stepIndex = 0
                        reps = max(1, reps + 1)
                        val gradS = if (hadAgainInLearning) max(prevS, 1.0) else max(prevS, initStability(SrsGrade.HARD))
                        val days = finalizeDays(max(1, nextIntervalFromStability(gradS, preset.desiredRetention, maxIvl)), preset, seed)
                        nextMem = card.fsrs.copy(
                            stability = gradS,
                            difficulty = nextDifficulty(prevD, SrsGrade.HARD),
                            elapsedDays = elapsedDays,
                            scheduledDays = days.toDouble(),
                        )
                        scheduledDays = days.toDouble()
                        dueAt = nowMs + days * ONE_DAY_MS
                    } else {
                        nextState = SrsState.LEARNING.id
                        stepIndex = currentStep
                        scheduledDays = 0.0
                        nextMem = card.fsrs.copy(
                            stability = prevS,
                            difficulty = nextDifficulty(prevD, SrsGrade.HARD),
                            elapsedDays = elapsedDays,
                            scheduledDays = 0.0,
                        )
                        dueAt = nowMs + (computeHardStepDelayMin(steps, currentStep) * ONE_MINUTE_MS).roundToLong()
                    }

                    SrsGrade.GOOD -> {
                        val nextStep = currentStep + 1
                        if (nextStep < steps.size) {
                            nextState = SrsState.LEARNING.id
                            stepIndex = nextStep
                            scheduledDays = 0.0
                            nextMem = card.fsrs.copy(
                                stability = prevS,
                                difficulty = nextDifficulty(prevD, SrsGrade.GOOD),
                                elapsedDays = elapsedDays,
                                scheduledDays = 0.0,
                            )
                            dueAt = nowMs + steps[nextStep] * ONE_MINUTE_MS
                        } else {
                            nextState = SrsState.REVIEW.id
                            stepIndex = 0
                            reps = max(1, reps + 1)
                            val gradS = if (hadAgainInLearning) max(prevS, 1.0) else max(prevS, initStability(SrsGrade.GOOD))
                            nextMem = card.fsrs.copy(
                                stability = gradS,
                                difficulty = nextDifficulty(prevD, SrsGrade.GOOD),
                                elapsedDays = elapsedDays,
                                scheduledDays = goodGradDays.toDouble(),
                            )
                            scheduledDays = goodGradDays.toDouble()
                            dueAt = nowMs + goodGradDays * ONE_DAY_MS
                        }
                    }

                    SrsGrade.EASY -> {
                        nextState = SrsState.REVIEW.id
                        stepIndex = 0
                        reps = max(1, reps + 1)
                        val easyS = max(prevS, initStability(SrsGrade.EASY))
                        val easyIvl = max(4, nextIntervalFromStability(easyS, preset.desiredRetention, maxIvl))
                        val days = max(goodGradDays + 1, finalizeDays(easyIvl, preset, seed)).coerceIn(1, maxIvl)
                        nextMem = card.fsrs.copy(
                            stability = easyS,
                            difficulty = nextDifficulty(prevD, SrsGrade.EASY),
                            elapsedDays = elapsedDays,
                            scheduledDays = days.toDouble(),
                        )
                        scheduledDays = days.toDouble()
                        dueAt = nowMs + days * ONE_DAY_MS
                    }
                }
            }

            SrsState.RELEARNING.id -> {
                val steps = preset.relearningStepsMin
                val prevMem = card.fsrs
                val elapsedDays = card.lastReviewAt?.let { max(0.0, (nowMs - it).toDouble() / ONE_DAY_MS) } ?: 0.0
                val storedTarget = max(minLapse, prevMem.scheduledDays.roundToInt()).coerceIn(minLapse, maxIvl)

                when (grade) {
                    SrsGrade.AGAIN -> {
                        nextState = SrsState.RELEARNING.id
                        stepIndex = 0
                        scheduledDays = storedTarget.toDouble()
                        nextMem = prevMem.copy(
                            difficulty = nextDifficulty(prevMem.difficulty, SrsGrade.AGAIN),
                            elapsedDays = elapsedDays,
                            scheduledDays = storedTarget.toDouble(),
                        )
                        dueAt = nowMs + (steps.firstOrNull() ?: 10) * ONE_MINUTE_MS
                    }

                    SrsGrade.HARD -> if (steps.isEmpty()) {
                        nextState = SrsState.REVIEW.id
                        stepIndex = 0
                        reps = max(1, reps + 1)
                        val days = finalizeDays(storedTarget, preset, seed)
                        nextMem = prevMem.copy(
                            difficulty = nextDifficulty(prevMem.difficulty, SrsGrade.HARD),
                            elapsedDays = elapsedDays,
                            scheduledDays = days.toDouble(),
                        )
                        scheduledDays = days.toDouble()
                        dueAt = nowMs + days * ONE_DAY_MS
                    } else {
                        nextState = SrsState.RELEARNING.id
                        stepIndex = currentStep
                        scheduledDays = storedTarget.toDouble()
                        nextMem = prevMem.copy(
                            difficulty = nextDifficulty(prevMem.difficulty, SrsGrade.HARD),
                            elapsedDays = elapsedDays,
                            scheduledDays = storedTarget.toDouble(),
                        )
                        dueAt = nowMs + (computeHardStepDelayMin(steps, currentStep) * ONE_MINUTE_MS).roundToLong()
                    }

                    SrsGrade.GOOD -> {
                        val nextStep = currentStep + 1
                        if (nextStep < steps.size) {
                            nextState = SrsState.RELEARNING.id
                            stepIndex = nextStep
                            scheduledDays = storedTarget.toDouble()
                            nextMem = prevMem.copy(
                                elapsedDays = elapsedDays,
                                scheduledDays = storedTarget.toDouble(),
                            )
                            dueAt = nowMs + steps[nextStep] * ONE_MINUTE_MS
                        } else {
                            nextState = SrsState.REVIEW.id
                            stepIndex = 0
                            reps = max(1, reps + 1)
                            val days = finalizeDays(storedTarget, preset, seed)
                            nextMem = prevMem.copy(
                                elapsedDays = elapsedDays,
                                scheduledDays = days.toDouble(),
                            )
                            scheduledDays = days.toDouble()
                            dueAt = nowMs + days * ONE_DAY_MS
                        }
                    }

                    SrsGrade.EASY -> {
                        nextState = SrsState.REVIEW.id
                        stepIndex = 0
                        reps = max(1, reps + 1)
                        val goodDays = finalizeDays(storedTarget, preset, seed)
                        val easyBase = max(prevMem.scheduledDays.roundToInt() + 1, minLapse + 1)
                        val days = max(goodDays + 1, finalizeDays(easyBase, preset, seed)).coerceIn(1, maxIvl)
                        nextMem = prevMem.copy(
                            difficulty = nextDifficulty(prevMem.difficulty, SrsGrade.EASY),
                            elapsedDays = elapsedDays,
                            scheduledDays = days.toDouble(),
                        )
                        scheduledDays = days.toDouble()
                        dueAt = nowMs + days * ONE_DAY_MS
                    }
                }
            }

            else -> if (grade == SrsGrade.AGAIN) {
                lapses += 1
                val prevS = if (card.fsrs.stability > 0.0) card.fsrs.stability else initStability(SrsGrade.GOOD)
                val prevD = card.fsrs.difficulty
                val lastAt = card.lastReviewAt ?: nowMs
                val elapsedDays = max(0.0, (nowMs - lastAt).toDouble() / ONE_DAY_MS)
                val r = forgettingCurve(elapsedDays, prevS)
                val sForget = nextForgetStability(prevD, prevS, r)
                val dNew = nextDifficulty(prevD, SrsGrade.AGAIN)
                val target = nextIntervalFromStability(sForget, preset.desiredRetention, maxIvl).coerceIn(minLapse, maxIvl)
                nextMem = card.fsrs.copy(
                    stability = sForget,
                    difficulty = dNew,
                    elapsedDays = elapsedDays,
                    scheduledDays = target.toDouble(),
                )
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
            introducedDay = nextIntroducedDay,
        )
    }

    fun formatCardStageBadge(
        card: SrsCard,
        nowMs: Long = System.currentTimeMillis(),
        preset: FsrsPreset = FsrsPreset.DEFAULT,
    ): String = when (card.state) {
        SrsState.NEW.id -> {
            val total = max(1, preset.learningStepsMin.size)
            "New \u00B7 Step 1 of $total"
        }
        SrsState.LEARNING.id -> {
            val total = max(1, preset.learningStepsMin.size)
            val step = (card.fsrs.stepIndex + 1).coerceIn(1, total)
            "Learning \u00B7 Step $step of $total"
        }
        SrsState.RELEARNING.id -> {
            if (preset.relearningStepsMin.size > 1) {
                val total = preset.relearningStepsMin.size
                val step = (card.fsrs.stepIndex + 1).coerceIn(1, total)
                "Relearning \u00B7 Step $step of $total"
            } else {
                "Relearning \u00B7 Lapse"
            }
        }
        else -> {
            val pct = (computeCurrentRetrievability(card, nowMs) * 100.0).roundToInt().coerceIn(1, 100)
            "Review \u00B7 $pct% recall"
        }
    }

    fun gradeActionSubtitles(
        card: SrsCard,
        preset: FsrsPreset = FsrsPreset.DEFAULT,
    ): Map<SrsGrade, String> = when (card.state) {
        SrsState.NEW.id -> mapOf(
            SrsGrade.AGAIN to "Reset",
            SrsGrade.HARD to "Hold step",
            SrsGrade.GOOD to if (preset.learningStepsMin.size > 1) "Step 2" else "Graduate",
            SrsGrade.EASY to "Graduate",
        )
        SrsState.LEARNING.id -> {
            val nextStep = max(0, card.fsrs.stepIndex) + 1
            mapOf(
                SrsGrade.AGAIN to "Reset",
                SrsGrade.HARD to "Hold step",
                SrsGrade.GOOD to if (nextStep < preset.learningStepsMin.size) "Step ${nextStep + 1}" else "Graduate",
                SrsGrade.EASY to "Graduate",
            )
        }
        SrsState.RELEARNING.id -> {
            val nextStep = max(0, card.fsrs.stepIndex) + 1
            mapOf(
                SrsGrade.AGAIN to "Reset",
                SrsGrade.HARD to "Hold step",
                SrsGrade.GOOD to if (nextStep < preset.relearningStepsMin.size) "Step ${nextStep + 1}" else "Graduate",
                SrsGrade.EASY to "Graduate",
            )
        }
        else -> mapOf(
            SrsGrade.AGAIN to "Relearn",
            SrsGrade.HARD to "Closer",
            SrsGrade.GOOD to "Target 90%",
            SrsGrade.EASY to "Boost",
        )
    }

    fun activeQueueBucket(card: SrsCard?, learningPendingCount: Int = 0): String = when (card?.state) {
        SrsState.NEW.id -> "new"
        SrsState.LEARNING.id, SrsState.RELEARNING.id -> "learning"
        SrsState.REVIEW.id -> "review"
        else -> if (learningPendingCount > 0) "learning" else "new"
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
        lastReviewedCardId: String? = null,
        lastReviewedAtMs: Long? = null,
        forceLearnAhead: Boolean = false,
    ): ReviewQueueSelection = FsrsAnalytics.selectAnkiQueue(
        cards = cards,
        todayDayKey = todayDayKey,
        newPerDay = newPerDay,
        introducedTodayCount = introducedTodayCount,
        nowMs = nowMs,
        preset = preset,
        lastReviewedCardId = lastReviewedCardId,
        lastReviewedAtMs = lastReviewedAtMs,
        forceLearnAhead = forceLearnAhead,
    )

    fun computeReviewStats(
        cards: List<SrsCard>,
        logs: List<ReviewLogEntry>,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): ReviewStatsSummary = FsrsAnalytics.computeReviewStats(cards, logs, nowMs, zoneId)

    fun buryCard(card: SrsCard, todayDayKey: String): SrsCard = card.copy(buriedUntilDay = todayDayKey)

    /**
     * Anki sibling burying: given a graded card and a collection of cards, buries all
     * non-suspended sibling cards sharing the same non-blank [SrsCard.noteId] until after
     * [todayDayKey], so reviewing Recognition today automatically buries Production until tomorrow.
     */
    fun burySiblingsForNote(
        cards: List<SrsCard>,
        gradedCard: SrsCard,
        todayDayKey: String,
    ): List<SrsCard> {
        val noteId = gradedCard.noteId
        if (noteId.isBlank()) return cards
        return cards.map { card ->
            if (card.id != gradedCard.id && card.noteId == noteId && !card.suspended) {
                card.copy(buriedUntilDay = todayDayKey)
            } else {
                card
            }
        }
    }

    /**
     * Pure Anki scheduling + automatic sibling burying for a single review grade.
     */
    fun scheduleCardAndBurySiblings(
        cards: List<SrsCard>,
        cardId: String,
        grade: SrsGrade,
        nowMs: Long = System.currentTimeMillis(),
        preset: FsrsPreset = FsrsPreset.DEFAULT,
        todayDayKey: String = MasteryEngine.getLocalDayKey(nowMs),
    ): Pair<SrsCard?, List<SrsCard>> {
        val target = cards.firstOrNull { it.id == cardId } ?: return null to cards
        val updated = scheduleCard(target, grade, nowMs, preset, todayDayKey)
        val replaced = cards.map { if (it.id == cardId) updated else it }
        return updated to burySiblingsForNote(replaced, updated, todayDayKey)
    }

    fun toggleSuspendCard(card: SrsCard): SrsCard = card.copy(suspended = !card.suspended)
    fun setCardFlag(card: SrsCard, flag: CardFlag): SrsCard = card.copy(flag = flag.code)
}
