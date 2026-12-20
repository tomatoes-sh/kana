package app.kana.learn.model

import kotlinx.serialization.Serializable

@Serializable
data class FsrsMemoryState(
    val stability: Double = 0.0,
    val difficulty: Double = 5.0,
    val elapsedDays: Double = 0.0,
    val scheduledDays: Double = 0.0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val stepIndex: Int = 0,
)

@Serializable
data class SrsCard(
    val id: String,
    val deckId: String,
    val state: String = SrsState.NEW.id,
    val fsrs: FsrsMemoryState = FsrsMemoryState(),
    val dueAt: Long = 0L,
    val lastReviewAt: Long? = null,
    val isLeech: Boolean = false,
    val flag: Int = 0,
    val buriedUntilDay: String? = null,
    val suspended: Boolean = false,
    val frontText: String = "",
    val readingText: String = "",
    val backText: String = "",
    val exampleJp: String = "",
    val exampleReading: String = "",
    val exampleEn: String = "",
    val wordAudio: String = "",
    val sentenceAudio: String = "",
    val noteId: String = "",
    val cardOrd: Int = 0,
    val queueOrd: Int = 0,
    val introducedDay: String? = null,
) {
    /**
     * Bidirectional Anki sibling card direction derived deterministically from
     * [cardOrd] and [id] so it persists losslessly across SQLite v2 without schema drift:
     * - "recognition" (cardOrd = 0, suffix "::rec"): JP -> Reading + Meaning
     * - "recall" (cardOrd = 1, suffix "::prod"): Meaning / Audio -> JP
     */
    val cardDirection: String
        get() = if (cardOrd == 1 || id.endsWith("::prod")) DIRECTION_RECALL else DIRECTION_RECOGNITION

    val isProductionCard: Boolean
        get() = cardDirection == DIRECTION_RECALL

    companion object {
        const val DIRECTION_RECOGNITION = "recognition"
        const val DIRECTION_RECALL = "recall"
    }
}

@Serializable
data class EvidenceCheck(
    val timestamp: Long,
    val dayKey: String,
    val format: String,
    val responseMs: Long,
    val withLookalikes: Boolean,
    val typed: Boolean,
)

@Serializable
data class MasteryRecord(
    val charId: String,
    val level: Int = 0,
    val checksAtCurrentLevel: List<EvidenceCheck> = emptyList(),
    val distinctCorrectDays: List<String> = emptyList(),
    val contrastPassed: Boolean = false,
    val audioPassed: Boolean = false,
    val speedPassed: Boolean = false,
    val typedPassed: Boolean = false,
    val lookalikePassed: Boolean = false,
    val typedFastAfterGap: Boolean = false,
    val lastCorrectAt: Long? = null,
    val lastWrongAt: Long? = null,
    val totalShown: Int = 0,
    val totalCorrect: Int = 0,
    val totalWrong: Int = 0,
    val medianMs: Long? = null,
    val recentMs: List<Long> = emptyList(),
    val dailyMisses: Map<String, Int> = emptyMap(),
    val mnemonic: String = "",
)

@Serializable
data class ConfusionEntry(
    val shownId: String,
    val pickedId: String,
    val count: Int,
    val lastAt: Long,
)

@Serializable
data class ReviewLogEntry(
    val id: Long = 0L,
    val cardId: String,
    val deckId: String,
    val grade: Int,
    val responseMs: Long,
    val reviewedAt: Long,
    val dayKey: String,
    val prevCardJson: String = "",
)

@Serializable
data class CustomDeck(
    val id: String,
    val name: String,
    val cardCount: Int,
    val importedAt: Long,
    val sourceFile: String = "",
)

@Serializable
data class UserSettings(
    val activeTrack: String = StudyTrack.KANA.code,
    val activeCompanion: String = CompanionId.HACHI.id,
    val avatarId: String = "avatar_hachi",
    val themeMode: String = ThemeMode.SYSTEM.id,
    val dailyGoalSessions: Int = 1,
    val newKanaPerDay: Int = 5,
    val newDeckCardsPerDay: Int = 10,
    val audioAutoPlay: Boolean = true,
    val slowAudioDefault: Boolean = false,
    val soundFxEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val handwritingFont: Boolean = false,
    val reduceMotion: Boolean = false,
    val onboardingDone: Boolean = false,
    val katakanaUnlocked: Boolean = false,
    val crossScriptUnlocked: Boolean = false,
    val streakDays: Int = 0,
    val lastStudyDay: String? = null,
    val sessionsToday: Int = 0,
    val sessionsTodayKey: String? = null,
    val totalXp: Int = 0,
    val darumaEyesByTrack: Map<String, Int> = emptyMap(),
    val authPromptSeen: Boolean = false,
    val settingsUpdatedAt: Long = 0L,
)

@Serializable
data class UserBackupSnapshot(
    val version: Int = 2,
    val exportedAt: Long,
    val settings: UserSettings,
    val srsCards: List<SrsCard>,
    val masteryRecords: List<MasteryRecord>,
    val confusions: List<ConfusionEntry>,
    val completedUnitIds: List<String>,
    val unlockedBadges: List<String>,
    val unlockedStickers: List<String>,
    val unitCompletedAt: Map<String, Long> = emptyMap(),
    val badgeUnlockedAt: Map<String, Long> = emptyMap(),
    val stickerUnlockedAt: Map<String, Long> = emptyMap(),
    val customDecks: List<CustomDeck> = emptyList(),
    val reviewLogs: List<ReviewLogEntry> = emptyList(),
)
