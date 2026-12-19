package app.kana.learn.engine

import app.kana.learn.model.SrsGrade
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

object Fsrs5Math {
    const val FSRS_DECAY = -0.5
    const val FSRS_FACTOR = 19.0 / 81.0
    private const val MIN_STABILITY = 0.1
    private const val MIN_DIFFICULTY = 1.0
    private const val MAX_DIFFICULTY = 10.0

    val DEFAULT_WEIGHTS: DoubleArray = doubleArrayOf(
        0.40255, 1.18385, 3.173, 15.69105,
        7.1949, 0.5345, 1.4604, 0.0046,
        1.54575, 0.1192, 1.01925, 1.9395,
        0.11, 0.29605, 2.2698, 0.2315,
        2.9898, 0.51655, 0.6621,
    )

    /**
     * FSRS-5 power forgetting curve: R(t, S) = (1 + (19 / 81) * (t / S)) ^ -0.5.
     * Satisfies R(S, S) = 0.90 exactly.
     */
    fun forgettingCurve(elapsedDays: Double, stability: Double): Double {
        if (!stability.isFinite() || stability <= 0.0) return 0.0
        if (!elapsedDays.isFinite() || elapsedDays <= 0.0) return 1.0
        val r = (1.0 + FSRS_FACTOR * (elapsedDays / stability)).pow(FSRS_DECAY)
        return r.coerceIn(0.0, 1.0)
    }

    /**
     * Exact analytical inverse: t(S, R) = (S / (19 / 81)) * (R ^ -2 - 1),
     * rounded and clamped to [1, maxInterval].
     */
    fun nextIntervalFromStability(
        stability: Double,
        desiredRetention: Double = 0.9,
        maxInterval: Int = 3650,
    ): Int {
        val safeMax = max(1, maxInterval)
        val safeR = desiredRetention.coerceIn(0.01, 0.999)
        val safeS = max(MIN_STABILITY, stability)
        val raw = (safeS / FSRS_FACTOR) * (safeR.pow(-2.0) - 1.0)
        return raw.roundToInt().coerceIn(1, safeMax)
    }

    fun initStability(
        grade: SrsGrade,
        weights: DoubleArray = DEFAULT_WEIGHTS,
    ): Double = max(MIN_STABILITY, weights[grade.value - 1])

    fun initDifficulty(
        grade: SrsGrade,
        weights: DoubleArray = DEFAULT_WEIGHTS,
    ): Double {
        val raw = weights[4] - exp(weights[5] * (grade.value - 1)) + 1.0
        return raw.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)
    }

    fun nextDifficulty(
        difficulty: Double,
        grade: SrsGrade,
        weights: DoubleArray = DEFAULT_WEIGHTS,
    ): Double {
        val safeD = difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)
        val deltaD = -weights[6] * (grade.value - 3)
        val dampedD = safeD + deltaD * ((10.0 - safeD) / 9.0)
        val meanTarget = initDifficulty(SrsGrade.EASY, weights)
        val reverted = weights[7] * meanTarget + (1.0 - weights[7]) * dampedD
        return reverted.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)
    }

    fun nextRecallStability(
        difficulty: Double,
        stability: Double,
        retrievability: Double,
        grade: SrsGrade,
        weights: DoubleArray = DEFAULT_WEIGHTS,
    ): Double {
        val safeD = difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)
        val safeS = max(MIN_STABILITY, stability)
        val safeR = retrievability.coerceIn(0.0, 1.0)
        val hardPenalty = if (grade == SrsGrade.HARD) weights[15] else 1.0
        val easyBonus = if (grade == SrsGrade.EASY) weights[16] else 1.0
        val sInc = exp(weights[8]) *
            (11.0 - safeD) *
            safeS.pow(-weights[9]) *
            (exp((1.0 - safeR) * weights[10]) - 1.0) *
            hardPenalty *
            easyBonus
        return max(MIN_STABILITY, safeS * (1.0 + sInc))
    }

    fun nextForgetStability(
        difficulty: Double,
        stability: Double,
        retrievability: Double,
        weights: DoubleArray = DEFAULT_WEIGHTS,
    ): Double {
        val safeD = difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)
        val safeS = max(MIN_STABILITY, stability)
        val safeR = retrievability.coerceIn(0.0, 1.0)
        val raw = weights[11] *
            safeD.pow(-weights[12]) *
            ((safeS + 1.0).pow(weights[13]) - 1.0) *
            exp((1.0 - safeR) * weights[14])
        return raw.coerceIn(MIN_STABILITY, safeS)
    }

    fun sameDayStability(
        stability: Double,
        grade: SrsGrade,
        weights: DoubleArray = DEFAULT_WEIGHTS,
    ): Double {
        val safeS = max(MIN_STABILITY, stability)
        return max(MIN_STABILITY, safeS * exp(weights[17] * (grade.value - 3 + weights[18])))
    }

    fun hashFuzzSeed(key: String): Long {
        var hash = 2166136261L
        for (ch in key) {
            hash = hash xor ch.code.toLong()
            hash = (hash * 16777619L) and 0xFFFFFFFFL
        }
        return hash
    }

    private fun seededUnitDouble(seed: Long): Double {
        var t = (seed.toInt() + 0x6D2B79F5)
        t = (t xor (t ushr 15)) * (t or 1)
        t = t xor (t + (t xor (t ushr 7)) * (t or 61))
        val unsigned = (t xor (t ushr 14)).toLong() and 0xFFFFFFFFL
        return unsigned.toDouble() / 4294967296.0
    }

    fun applyAnkiFuzz(days: Int, seed: Long, maxInterval: Int = 3650): Int {
        val safeMax = max(1, maxInterval)
        val rounded = days.coerceIn(1, safeMax)
        if (rounded < 3) return rounded
        val delta = max(1, floor(rounded * 0.05).toInt())
        val minDays = max(2, rounded - delta)
        val maxDays = min(safeMax, rounded + delta)
        if (minDays >= maxDays) return minDays
        val span = maxDays - minDays + 1
        val offset = min(span - 1, floor(seededUnitDouble(seed) * span).toInt())
        return minDays + offset
    }
}
