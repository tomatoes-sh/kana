package app.kana.learn.engine

import app.kana.learn.data.CurriculumRepository
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.ScriptType
import kotlin.math.max
import kotlin.math.roundToInt

data class GateReadiness(
    val totalRequired: Int,
    val atLevel4Plus: Int,
    val readyForAssessment: Boolean,
    val missingCharIds: List<String>,
)

data class GateEvaluationResult(
    val passed: Boolean,
    val scorePct: Double,
    val medianMs: Long,
    val misses: List<Pair<String, String>>,
)

object GateEvaluator {
    const val GATE_MIN_SCORE_PCT = 95.0

    fun checkGateReadiness(
        script: ScriptType,
        repo: CurriculumRepository,
        masteryMap: Map<String, MasteryRecord>,
    ): GateReadiness {
        val gateChars = repo.getGateCharsForScript(script)
        val missing = mutableListOf<String>()
        var readyCount = 0
        for (ch in gateChars) {
            if ((masteryMap[ch.id]?.level ?: 0) >= 4) readyCount += 1 else missing.add(ch.id)
        }
        return GateReadiness(
            totalRequired = gateChars.size,
            atLevel4Plus = readyCount,
            readyForAssessment = missing.isEmpty() && gateChars.isNotEmpty(),
            missingCharIds = missing,
        )
    }

    fun computeGateProgressStatus(
        repo: CurriculumRepository,
        masteryMap: Map<String, MasteryRecord>,
        katakanaUnlocked: Boolean,
        crossScriptUnlocked: Boolean,
    ): GateProgressStatus {
        val readiness = checkGateReadiness(ScriptType.HIRAGANA, repo, masteryMap)
        return GateProgressStatus(
            hiraganaReadyCount = readiness.atLevel4Plus,
            hiraganaTotalRequired = readiness.totalRequired,
            katakanaUnlocked = katakanaUnlocked,
            crossScriptUnlocked = crossScriptUnlocked,
            canAttemptGateNow = readiness.readyForAssessment,
        )
    }

    fun evaluateGateResult(
        totalItems: Int,
        correctItems: Int,
        responseTimesMs: List<Long>,
        misses: List<Pair<String, String>> = emptyList(),
    ): GateEvaluationResult {
        val scorePct = if (totalItems > 0) {
            ((correctItems.toDouble() / totalItems.toDouble()) * 1000.0).roundToInt() / 10.0
        } else {
            0.0
        }
        val medianMs = MasteryEngine.computeMedian(responseTimesMs) ?: Long.MAX_VALUE
        val passed = scorePct >= GATE_MIN_SCORE_PCT && medianMs in 1L until MasteryEngine.FAST_RECALL_MS
        return GateEvaluationResult(
            passed = passed,
            scorePct = scorePct,
            medianMs = medianMs,
            misses = misses,
        )
    }

    fun describeNextLevelRequirement(record: MasteryRecord): String = when (record.level) {
        0 -> "Next (L1): 2 correct recognitions separated by a gap."
        1 -> "Next (L2): 2 correct picks among lookalike distractors after a gap."
        2 -> "Next (L3): 2 typed romaji recalls separated by a gap."
        3 -> "Next (L4): Type correctly in under 3.0s after a 1-day gap."
        4 -> {
            val missing = buildList {
                if (!record.contrastPassed) add("contrast")
                if (!record.audioPassed) add("audio")
                if (!record.speedPassed) add("speed")
                val daysLeft = max(0, 3 - record.distinctCorrectDays.size)
                if (daysLeft > 0) add("$daysLeft more ${if (daysLeft == 1) "day" else "days"}")
            }
            if (missing.isNotEmpty()) "Next (L5): Pass ${missing.joinToString(", ")}."
            else "Next (L5): One more verified check."
        }
        else -> "Mastered across contrast, audio, and speed over 3+ days."
    }

    fun getMasteryLabel(level: Int): String = when (level) {
        0 -> "Unseen"
        1 -> "Recognized"
        2 -> "Lookalike-safe"
        3 -> "Typed"
        4 -> "Instant (<3s)"
        else -> "Mastered"
    }
}
