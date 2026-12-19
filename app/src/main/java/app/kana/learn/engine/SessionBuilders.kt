package app.kana.learn.engine

import app.kana.learn.data.CurriculumRepository
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.HomeUnitPreviewItem
import app.kana.learn.model.JlptUnit
import app.kana.learn.model.KanaChar
import app.kana.learn.model.KanaPathUnit
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.ScriptType
import app.kana.learn.model.SrsCard
import kotlin.random.Random

/**
 * Unified entry point for building all Kana, Diagnostic, Leech, Speed,
 * Katakana Gate, and JLPT N5-N2 sessions plus kind-aware Home unit preview chips.
 */
object SessionBuilders {

    fun buildDiagnosticSession(
        repo: CurriculumRepository,
        rng: Random = Random.Default,
    ): LessonSessionState = KanaSessionBuilder.buildDiagnosticSession(repo, rng)

    fun computeDiagnosticSummary(
        answers: List<DiagnosticAnswer>,
        existingMastery: Map<String, MasteryRecord>,
        nowMs: Long = System.currentTimeMillis(),
    ): DiagnosticOutcome = KanaSessionBuilder.computeDiagnosticSummary(answers, existingMastery, nowMs)

    fun buildKanaUnitSession(
        unit: KanaPathUnit,
        repo: CurriculumRepository,
        masteryMap: Map<String, MasteryRecord>,
        confusions: List<ConfusionEntry>,
        unlockedCharIds: Set<String>,
        audioEnabled: Boolean = true,
        rng: Random = Random.Default,
    ): LessonSessionState = KanaSessionBuilder.buildUnitSession(
        unit = unit,
        repo = repo,
        masteryMap = masteryMap,
        confusions = confusions,
        unlockedCharIds = unlockedCharIds,
        audioEnabled = audioEnabled,
        rng = rng,
    )

    fun buildKanaQuestion(
        char: KanaChar,
        kind: ExerciseKind,
        repo: CurriculumRepository,
        confusions: List<ConfusionEntry> = emptyList(),
        rng: Random = Random.Default,
    ): LessonQuestion = KanaSessionBuilder.buildQuestionForChar(char, kind, repo, confusions, rng = rng)

    fun buildSpeedSwipeSession(
        repo: CurriculumRepository,
        charIds: List<String>,
        title: String = "60s Speed Round",
        rng: Random = Random.Default,
    ): LessonSessionState = KanaSessionBuilder.buildSpeedSwipeSession(repo, charIds, title, rng)

    fun buildLeechDrillSession(
        leechCharId: String,
        repo: CurriculumRepository,
        confusions: List<ConfusionEntry>,
        audioEnabled: Boolean = true,
        rng: Random = Random.Default,
    ): LessonSessionState = KanaSessionBuilder.buildLeechDrillSession(
        leechCharId = leechCharId,
        repo = repo,
        confusions = confusions,
        audioEnabled = audioEnabled,
        rng = rng,
    )

    fun buildKanaRetryQuestion(
        char: KanaChar,
        previousKind: ExerciseKind,
        repo: CurriculumRepository,
        confusions: List<ConfusionEntry>,
        rng: Random = Random.Default,
    ): LessonQuestion = KanaSessionBuilder.buildRetryQuestion(char, previousKind, repo, confusions, rng)

    fun buildKatakanaGateSession(
        repo: CurriculumRepository,
        masteryMap: Map<String, MasteryRecord>,
        confusions: List<ConfusionEntry>,
        script: ScriptType = ScriptType.HIRAGANA,
        allowBypassReadiness: Boolean = false,
        rng: Random = Random.Default,
    ): LessonSessionState? = KanaSessionBuilder.buildGateSession(
        repo = repo,
        masteryMap = masteryMap,
        confusions = confusions,
        script = script,
        allowBypassReadiness = allowBypassReadiness,
        rng = rng,
    )

    fun checkGateProgressStatus(
        repo: CurriculumRepository,
        masteryMap: Map<String, MasteryRecord>,
        katakanaUnlocked: Boolean,
        crossScriptUnlocked: Boolean,
    ): GateProgressStatus = MasteryEngine.computeGateProgressStatus(
        repo = repo,
        masteryMap = masteryMap,
        katakanaUnlocked = katakanaUnlocked,
        crossScriptUnlocked = crossScriptUnlocked,
    )

    fun evaluateGateSession(answers: List<GateAnswer>): GateEvaluationResult =
        KanaSessionBuilder.evaluateGateSession(answers)

    fun buildJlptUnitSession(
        unit: JlptUnit,
        repo: CurriculumRepository,
        audioEnabled: Boolean = true,
        targetLength: Int = if (unit.kind == "checkpoint") 11 else 10,
        rng: Random = Random.Default,
    ): LessonSessionState = JlptSessionBuilder.buildUnitSession(
        unit = unit,
        repo = repo,
        audioEnabled = audioEnabled,
        targetLength = targetLength,
        rng = rng,
    )

    fun buildGrammarDrillSession(
        grammarId: String,
        repo: CurriculumRepository,
        rng: Random = Random.Default,
    ): LessonSessionState = JlptSessionBuilder.buildGrammarDrillSession(grammarId, repo, rng)

    fun buildHomePreviewItems(
        unit: JlptUnit,
        repo: CurriculumRepository,
    ): List<HomeUnitPreviewItem> = JlptSessionBuilder.buildHomePreviewItemsForJlptUnit(unit, repo)

    fun buildHomePreviewItems(
        unit: KanaPathUnit,
        repo: CurriculumRepository,
    ): List<HomeUnitPreviewItem> = KanaSessionBuilder.buildHomePreviewItemsForKanaUnit(unit, repo)

    fun enrollCardsForJlptUnit(
        unit: JlptUnit,
        repo: CurriculumRepository,
        nowMs: Long = System.currentTimeMillis(),
    ): List<SrsCard> = JlptSessionBuilder.enrollCardsForJlptUnit(unit, repo, nowMs)
}
