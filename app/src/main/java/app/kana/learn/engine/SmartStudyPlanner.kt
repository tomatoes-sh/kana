package app.kana.learn.engine

import app.kana.learn.data.CurriculumRepository
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonSessionState
import java.util.Locale

enum class FocusAction {
    REVIEW_FIRST,
    TAME_LEECH,
    NEXT_UNIT,
}

/**
 * Adaptive Home recommendation linking FSRS-5 due backlog, repeat-lapse leeches,
 * empirical kana lookalike mix-ups, and the active learning Path unit.
 */
data class DailyFocusPlan(
    val action: FocusAction,
    val headline: String,
    val rationale: String,
    val ctaLabel: String,
    val dueTotal: Int,
    val leechCharId: String?,
    val topConfusionPair: Pair<String, String>?,
    val speakerId: String,
)

/**
 * Transparent post-lesson summary showing exact FSRS-5 spaced-review scheduling
 * so learners always understand what happens after finishing a session.
 */
data class LessonGraduationSummary(
    val newlyQueuedCount: Int,
    val nextCheckLabel: String,
    val accuracyPct: Int,
    val medianSecondsLabel: String,
    val confusionClearedPair: Pair<String, String>?,
    val graduationNote: String,
)

object SmartStudyPlanner {
    const val REVIEW_FIRST_THRESHOLD = 12

    fun buildDailyFocusPlan(
        dueKanaCount: Int,
        dueDeckCount: Int,
        leechCharIds: List<String>,
        confusions: List<ConfusionEntry>,
        nextUnitNumber: Int,
        nextUnitTitle: String,
        estimatedMinutes: Int,
        repo: CurriculumRepository,
        preferredSpeakerId: String = "hachi",
    ): DailyFocusPlan {
        val dueTotal = (dueKanaCount + dueDeckCount).coerceAtLeast(0)
        val topConfusion = resolveTopConfusionGlyphPair(confusions, repo)

        if (dueTotal >= REVIEW_FIRST_THRESHOLD) {
            return DailyFocusPlan(
                action = FocusAction.REVIEW_FIRST,
                headline = "Clear $dueTotal due reviews",
                rationale = "Sweeping overdue cards before starting new ones keeps retention high.",
                ctaLabel = "Start reviews",
                dueTotal = dueTotal,
                leechCharId = leechCharIds.firstOrNull(),
                topConfusionPair = topConfusion,
                speakerId = "rei",
            )
        }

        val firstLeechId = leechCharIds.firstOrNull()?.substringBefore("::")
        val leechChar = firstLeechId?.let { repo.kanaById[it] }
        if (leechChar != null) {
            val partnerId = KanaQuestionFactory.empiricalConfusionsFor(leechChar.id, confusions).firstOrNull()
                ?: leechChar.confusableWith.firstOrNull()
            val partnerChar = partnerId?.let { repo.kanaById[it] }
            val pairTitle = if (partnerChar != null) {
                "Untangle ${leechChar.glyph} and ${partnerChar.glyph}"
            } else {
                "Drill tricky kana ${leechChar.glyph}"
            }
            return DailyFocusPlan(
                action = FocusAction.TAME_LEECH,
                headline = pairTitle,
                rationale = "This shape slipped 4+ times. A 2-minute contrast drill locks the visual hook.",
                ctaLabel = "Practice mix-ups",
                dueTotal = dueTotal,
                leechCharId = leechChar.id,
                topConfusionPair = partnerChar?.let { leechChar.glyph to it.glyph } ?: topConfusion,
                speakerId = "poko",
            )
        }

        val rationale = when {
            topConfusion != null ->
                "$estimatedMinutes min · includes a check on your ${topConfusion.first} and ${topConfusion.second} mix-up."
            dueTotal > 0 ->
                "$estimatedMinutes min · $dueTotal review ${if (dueTotal == 1) "card" else "cards"} waiting after this unit."
            else ->
                "$estimatedMinutes min · new cards move straight into FSRS-5 spaced review."
        }
        val safeTitle = nextUnitTitle.ifBlank { "Unit $nextUnitNumber" }
        return DailyFocusPlan(
            action = FocusAction.NEXT_UNIT,
            headline = safeTitle,
            rationale = rationale,
            ctaLabel = "Start Unit $nextUnitNumber",
            dueTotal = dueTotal,
            leechCharId = null,
            topConfusionPair = topConfusion,
            speakerId = preferredSpeakerId.ifBlank { "hachi" },
        )
    }

    fun buildGraduationSummary(
        session: LessonSessionState,
        repo: CurriculumRepository? = null,
        confusions: List<ConfusionEntry> = emptyList(),
    ): LessonGraduationSummary {
        val totalAnswered = (session.correctCount + session.wrongCount).coerceAtLeast(1)
        val accuracyPct = ((session.correctCount * 100.0) / totalAnswered).toInt().coerceIn(0, 100)
        val medianMs = MasteryEngine.computeMedian(session.responseTimesMs) ?: 0L
        val medianSec = if (medianMs > 0L) {
            String.format(Locale.US, "%.1fs", medianMs / 1000.0)
        } else {
            "0.0s"
        }

        val uniqueKanaCount = session.questions.mapNotNull { it.targetCharId }.distinct().size
        // Strictly report newly enrolled FSRS-5 sibling cards only on enrolling unit/drill modes
        val newlyQueuedCount = when (session.mode) {
            LessonMode.JLPT_UNIT, LessonMode.GRAMMAR_DRILL -> session.enrolledCardLabels.size * 2
            LessonMode.KANA_UNIT -> uniqueKanaCount * 2
            LessonMode.SPEED_ROUND,
            LessonMode.DIAGNOSTIC,
            LessonMode.LEECH_DRILL,
            LessonMode.KATAKANA_GATE -> 0
        }

        val nextCheckLabel = when {
            session.wrongCount > 0 -> "In 10m"
            newlyQueuedCount > 0 -> "Today"
            else -> "Ready now"
        }

        val clearedPair = findClearedConfusionPair(session, repo, confusions)
        val graduationNote = when (session.mode) {
            LessonMode.SPEED_ROUND ->
                "Speed check logged. Slow or missed shapes stay weighted toward your next contrast drill."
            LessonMode.DIAGNOSTIC ->
                "Diagnostic mapped your baseline levels and lookalike pairs across 30 prompts."
            LessonMode.LEECH_DRILL -> if (session.wrongCount == 0) {
                "Mix-up drill cleared cleanly. Those lookalikes stay active in your FSRS-5 review queue."
            } else {
                "Missed lookalikes return in 10m while the stroke hook is still fresh."
            }
            LessonMode.KATAKANA_GATE -> if (session.gatePassed == true) {
                "Gate passed under 3.0s median at 95%+ accuracy. Next script stage is open on Path."
            } else {
                "Missed gate characters returned to your review queue for targeted practice."
            }
            LessonMode.KANA_UNIT, LessonMode.JLPT_UNIT, LessonMode.GRAMMAR_DRILL -> when {
                newlyQueuedCount > 0 && session.wrongCount > 0 ->
                    "$newlyQueuedCount FSRS-5 cards queued in Review. Missed items return in 10m while the memory is fresh."
                newlyQueuedCount > 0 && clearedPair != null ->
                    "$newlyQueuedCount FSRS-5 cards queued in Review. Held steady on ${clearedPair.first} vs ${clearedPair.second}."
                newlyQueuedCount > 0 ->
                    "$newlyQueuedCount FSRS-5 cards moved into Review. First spaced pass is ready today."
                else ->
                    "Practice pass logged. Existing FSRS-5 review intervals stay on schedule."
            }
        }

        return LessonGraduationSummary(
            newlyQueuedCount = newlyQueuedCount,
            nextCheckLabel = nextCheckLabel,
            accuracyPct = accuracyPct,
            medianSecondsLabel = medianSec,
            confusionClearedPair = clearedPair,
            graduationNote = graduationNote,
        )
    }

    private fun resolveTopConfusionGlyphPair(
        confusions: List<ConfusionEntry>,
        repo: CurriculumRepository,
    ): Pair<String, String>? {
        val top = confusions
            .filter { it.count >= 1 && it.shownId != it.pickedId }
            .maxByOrNull { it.count }
            ?: return null
        val a = repo.kanaById[top.shownId]?.glyph ?: return null
        val b = repo.kanaById[top.pickedId]?.glyph ?: return null
        return a to b
    }

    private fun findClearedConfusionPair(
        session: LessonSessionState,
        repo: CurriculumRepository?,
        confusions: List<ConfusionEntry>,
    ): Pair<String, String>? {
        if (repo == null || session.wrongCount > 0 || confusions.isEmpty()) return null
        val sessionCharIds = session.questions.mapNotNull { it.targetCharId }.toSet()
        val match = confusions
            .filter { it.shownId in sessionCharIds && it.shownId != it.pickedId }
            .maxByOrNull { it.count }
            ?: return null
        val a = repo.kanaById[match.shownId]?.glyph ?: return null
        val b = repo.kanaById[match.pickedId]?.glyph ?: return null
        return a to b
    }
}
