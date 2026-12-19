package app.kana.learn.model

enum class NavTab(val label: String) {
    HOME("Home"),
    PATH("Path"),
    REVIEW("Review"),
    LIBRARY("Library"),
}

enum class LessonMode {
    KANA_UNIT,
    JLPT_UNIT,
    DIAGNOSTIC,
    KATAKANA_GATE,
    SPEED_ROUND,
    LEECH_DRILL,
    GRAMMAR_DRILL,
}

enum class ExerciseKind {
    GLYPH_TO_ROMAJI,
    GLYPH_TO_ROMAJI_TYPED,
    ROMAJI_TO_GLYPH,
    CONTRAST_PAIR,
    ODD_ONE_OUT,
    AUDIO_TO_GLYPH,
    WORD_READING,
    SPEED_SWIPE,
    JLPT_KANJI_MEANING,
    JLPT_KANJI_READING,
    JLPT_VOCAB_MEANING,
    JLPT_VOCAB_AUDIO,
    JLPT_GRAMMAR_CLOZE,
    JLPT_READING_PASSAGE,
}

data class LessonOption(
    val id: String,
    val primaryText: String,
    val subText: String = "",
    val glyphId: String? = null,
)

data class LessonQuestion(
    val id: String,
    val kind: ExerciseKind,
    val promptLabel: String,
    val heroGlyph: String,
    val subPrompt: String = "",
    val audioKey: String? = null,
    val correctOptionId: String,
    val acceptedTypedAnswers: List<String> = emptyList(),
    val options: List<LessonOption> = emptyList(),
    val targetCharId: String? = null,
    val socraticProbe: SocraticProbe? = null,
    val explainJp: String = "",
    val explainReading: String = "",
    val explainEn: String = "",
    val explainNote: String = "",
    val passage: JlptReadingPassage? = null,
    val isReask: Boolean = false,
)

enum class AnswerPhase {
    ASKING,
    SOCRATIC_PROBE,
    REVEALED_CORRECT,
    REVEALED_WRONG,
    MNEMONIC_PROMPT,
}

data class LessonSessionState(
    val mode: LessonMode,
    val title: String,
    val subtitle: String,
    val unitId: String? = null,
    val chapterIndex: Int = 1,
    val questions: List<LessonQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val phase: AnswerPhase = AnswerPhase.ASKING,
    val selectedOptionId: String? = null,
    val pickedCharGlyph: String? = null,
    val typedInput: String = "",
    val socraticPickedCorrect: Boolean? = null,
    val mnemonicCharId: String? = null,
    val mnemonicDraft: String = "",
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val combo: Int = 0,
    val responseTimesMs: List<Long> = emptyList(),
    val questionStartedAtMs: Long = 0L,
    val missesSummary: List<Pair<String, String>> = emptyList(),
    val speedSecondsLeft: Int = 60,
    val finished: Boolean = false,
    val gatePassed: Boolean? = null,
    val newlyUnlockedBadgeIds: List<String> = emptyList(),
    val newlyUnlockedSticker: String? = null,
    val enrolledCardLabels: List<Pair<String, String>> = emptyList(),
)

data class DiagnosticSummary(
    val totalPrompts: Int,
    val correctCount: Int,
    val medianMs: Long,
    val rankedConfusions: List<Triple<String, String, Int>>,
    val levelCounts: Map<Int, Int>,
)

data class DeckSummary(
    val id: String,
    val title: String,
    val dueCount: Int,
    val newCount: Int,
    val totalCount: Int,
    val isCustom: Boolean = false,
    val learningCount: Int = 0,
    val reviewDueCount: Int = 0,
)

data class ReviewStatsSummary(
    val newCount: Int = 0,
    val learningCount: Int = 0,
    val youngCount: Int = 0,
    val matureCount: Int = 0,
    val reviewsToday: Int = 0,
    val retentionPct: Int? = null,
    val weeklyActivity: List<Pair<String, Int>> = emptyList(),
    val forecast14Days: List<Int> = List(14) { 0 },
)

data class ReviewUiState(
    val activeDeckId: String = "all",
    val decks: List<DeckSummary> = emptyList(),
    val currentCard: SrsCard? = null,
    val nextPeekCard: SrsCard? = null,
    val isRevealed: Boolean = false,
    val dueRemaining: Int = 0,
    val canUndo: Boolean = false,
    val intervalLabels: Map<SrsGrade, String> = emptyMap(),
    val stats: ReviewStatsSummary = ReviewStatsSummary(),
    val showStatsSheet: Boolean = false,
    val showFurigana: Boolean = true,
    val newCount: Int = 0,
    val learningCount: Int = 0,
    val reviewCount: Int = 0,
    val activeQueueBucket: String = "new",
    val cardStageBadge: String = "",
    val gradeActionSubtitles: Map<SrsGrade, String> = emptyMap(),
    val nextLearningReadyAtMs: Long? = null,
    val learningPendingCount: Int = 0,
    val undoToastLabel: String? = null,
)

data class HomeUnitPreviewItem(
    val glyph: String,
    val reading: String,
    val meaning: String,
    val audioKey: String?,
)

data class GateProgressStatus(
    val hiraganaReadyCount: Int,
    val hiraganaTotalRequired: Int = 71,
    val katakanaUnlocked: Boolean,
    val crossScriptUnlocked: Boolean,
    val canAttemptGateNow: Boolean,
)

data class AppUiState(
    val isLoading: Boolean = true,
    val activeTab: NavTab = NavTab.HOME,
    val settings: UserSettings = UserSettings(),
    val companion: CompanionProfile = CompanionProfile(
        id = "koala",
        name = "Koko",
        jpName = "ココ",
        role = "Calm",
        tagline = "Quiet, dry, allergic to cramming.",
        personality = "Steady and blunt when something slips.",
    ),
    val completedUnitIds: Set<String> = emptySet(),
    val unlockedBadgeIds: Set<String> = emptySet(),
    val unlockedStickers: Set<String> = emptySet(),
    val masteryByCharId: Map<String, MasteryRecord> = emptyMap(),
    val confusions: List<ConfusionEntry> = emptyList(),
    val dueKanaCount: Int = 0,
    val dueDeckCount: Int = 0,
    val leechCharIds: List<String> = emptyList(),
    val gateStatus: GateProgressStatus = GateProgressStatus(0, 71, false, false, false),
    val activeLesson: LessonSessionState? = null,
    val lastDiagnostic: DiagnosticSummary? = null,
    val reviewState: ReviewUiState = ReviewUiState(),
    val showSettingsSheet: Boolean = false,
    val showCapsuleSheet: Boolean = false,
    val activeGrammarDetail: JlptGrammarPoint? = null,
    val activeKanjiDetail: JlptKanji? = null,
    val activeKanaDetailId: String? = null,
    val milestoneUnlockDrawable: String? = null,
    val milestoneUnlockTitle: String? = null,
    val milestoneUnlockBody: String? = null,
    val importStatusMessage: String? = null,
    val importInProgress: Boolean = false,
    val importErrorKind: String? = null,
)
