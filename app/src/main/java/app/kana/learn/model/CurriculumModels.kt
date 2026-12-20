package app.kana.learn.model

import kotlinx.serialization.Serializable

enum class StudyTrack(val code: String, val label: String, val defaultReviewDeckId: String) {
    KANA("kana", "Kana", "kana"),
    N5("N5", "JLPT N5", "jlpt_n5"),
    N4("N4", "JLPT N4", "jlpt_n4"),
    N3("N3", "JLPT N3", "jlpt_n3"),
    N2("N2", "JLPT N2", "jlpt_n2"),
    ;

    companion object {
        fun fromCode(code: String?): StudyTrack =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: KANA
    }
}

enum class ScriptType(val id: String) {
    HIRAGANA("hiragana"),
    KATAKANA("katakana"),
}

enum class CompanionId(val id: String, val displayName: String, val jpName: String, val role: String) {
    HACHI("hachi", "Hachi", "ハチ", "Shiba guide"),
    REI("rei", "Rei", "レイ", "Night clerk"),
    MINA("mina", "Mina", "ミナ", "Tokyo commuter"),
    KENJI("kenji", "Kenji", "ケンジ", "Ramen chef"),
    POKO("poko", "Poko", "ポコ", "Tea tanuki");

    companion object {
        // Legacy compatibility aliases for existing persisted preferences & v3 callers
        val KOALA: CompanionId = HACHI
        val SHIBA: CompanionId = HACHI
        val TANUKI: CompanionId = POKO
        val CAT: CompanionId = REI

        fun fromId(raw: String?): CompanionId = when (raw?.trim()?.lowercase()) {
            "hachi", "koala", "koko", "shiba", "kurama", "fox", "kitsune" -> HACHI
            "rei", "cat", "mikan", "maneki" -> REI
            "mina", "tsuru", "crane" -> MINA
            "kenji", "chef" -> KENJI
            "poko", "tanuki" -> POKO
            else -> HACHI
        }
    }
}

enum class ThemeMode(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
}

enum class SrsGrade(val value: Int, val label: String) {
    AGAIN(1, "Again"),
    HARD(2, "Hard"),
    GOOD(3, "Good"),
    EASY(4, "Easy"),
}

enum class SrsState(val id: String) {
    NEW("new"),
    LEARNING("learning"),
    REVIEW("review"),
    RELEARNING("relearning"),
}

enum class CardFlag(val code: Int, val label: String) {
    NONE(0, "None"),
    RED(1, "Red"),
    ORANGE(2, "Orange"),
    GREEN(3, "Green"),
    BLUE(4, "Blue"),
}

@Serializable
data class SocraticProbe(
    val question: String,
    val correctOption: String,
    val distractorOption: String,
    val visualCue: String,
    val featureTag: String = "loop",
)

@Serializable
data class KanaChar(
    val id: String,
    val glyph: String,
    val romaji: String,
    val acceptedRomaji: List<String> = emptyList(),
    val script: String,
    val stage: String,
    val gojuonIndex: Int,
    val clusterId: String,
    val confusableWith: List<String> = emptyList(),
    val socratic: SocraticProbe,
)

@Serializable
data class ConfusionCluster(
    val id: String,
    val title: String,
    val script: String,
    val stage: String,
    val charIds: List<String>,
    val shortNote: String,
)

@Serializable
data class KanaPathChapter(
    val id: String,
    val sectionId: String,
    val order: Int,
    val title: String,
    val subtitle: String,
    val unitIds: List<String>,
)

@Serializable
data class KanaPathSection(
    val id: String,
    val order: Int,
    val title: String,
    val subtitle: String,
    val script: String,
    val stages: List<String>,
    val chapters: List<KanaPathChapter>,
)

@Serializable
data class KanaPathUnit(
    val id: String,
    val title: String,
    val subtitle: String,
    val script: String,
    val stage: String,
    val kind: String = "cluster",
    val clusterId: String? = null,
    val charIds: List<String> = emptyList(),
    val exerciseCount: Int = 10,
)

@Serializable
data class KanaUnitMeta(
    val unitId: String,
    val order: Int,
    val sectionId: String,
    val sectionTitle: String,
    val chapterId: String,
    val chapterTitle: String,
    val shortTitle: String,
    val drillFocus: String,
    val focusLabel: String,
    val estimatedMinutes: Int = 3,
    val pedagogicalGoal: String = "",
    val minimalPairs: List<List<String>> = emptyList(),
)

@Serializable
data class KanaWord(
    val id: String,
    val text: String,
    val romaji: String,
    val acceptedRomaji: List<String> = emptyList(),
    val meaning: String,
    val script: String,
    val charIds: List<String>,
)

@Serializable
data class KanaCatalogBundle(
    val hiragana: List<KanaChar>,
    val katakana: List<KanaChar>,
    val clusters: List<ConfusionCluster>,
    val pathSections: List<KanaPathSection>,
    val pathUnits: List<KanaPathUnit>,
    val unitMeta: List<KanaUnitMeta>,
    val words: List<KanaWord>,
)

@Serializable
data class KanjiExampleWord(
    val word: String,
    val reading: String,
    val meaning: String,
    val audioMp3: String? = null,
)

@Serializable
data class JlptKanji(
    val id: String,
    val kanji: String,
    val level: String,
    val meaning: String,
    val onyomi: List<String> = emptyList(),
    val kunyomi: List<String> = emptyList(),
    val strokes: Int = 4,
    val radicalHint: String = "",
    val examples: List<KanjiExampleWord> = emptyList(),
    val chapterIndex: Int? = null,
)

@Serializable
data class GrammarExampleSentence(
    val jp: String,
    val kana: String,
    val en: String,
    val audioMp3: String? = null,
)

@Serializable
data class GrammarQuizPrompt(
    val sentence: String,
    val reading: String,
    val translation: String,
    val answer: String,
    val options: List<String>,
    val explanation: String,
)

@Serializable
data class JlptGrammarPoint(
    val id: String,
    val level: String,
    val pattern: String,
    val meaning: String,
    val formation: String,
    val nuanceNote: String,
    val examples: List<GrammarExampleSentence> = emptyList(),
    val quizPrompts: List<GrammarQuizPrompt> = emptyList(),
    val chapterIndex: Int? = null,
)

@Serializable
data class JlptVocabWord(
    val id: String,
    val level: String,
    val word: String,
    val reading: String,
    val romaji: String = "",
    val meaning: String,
    val pos: String = "Noun",
    val topic: String = "",
    val exampleJp: String = "",
    val exampleKana: String = "",
    val exampleEn: String = "",
    val audioMp3: String? = null,
    val sentenceAudioMp3: String? = null,
    val coreRank: Int? = null,
)

@Serializable
data class ReadingPassageLine(
    val speaker: String? = null,
    val jp: String,
    val kana: String,
    val en: String,
)

@Serializable
data class ReadingQuestion(
    val id: String,
    val question: String,
    val questionJp: String? = null,
    val answer: String,
    val options: List<String>,
    val explanation: String,
)

@Serializable
data class JlptReadingPassage(
    val id: String,
    val level: String,
    val title: String,
    val setting: String,
    val lines: List<ReadingPassageLine>,
    val questions: List<ReadingQuestion>,
)

@Serializable
data class JlptChapter(
    val id: String,
    val level: String,
    val index: Int,
    val title: String,
    val subtitle: String,
    val unitIds: List<String>,
)

@Serializable
data class JlptTrackMeta(
    val level: String,
    val title: String,
    val subtitle: String,
    val tagline: String,
    val animal: String = "koala",
    val totalUnits: Int = 16,
    val kanjiCount: Int = 0,
    val grammarCount: Int = 0,
    val curatedVocabCount: Int = 0,
    val coreWordCount: Int = 0,
    val chapters: List<JlptChapter> = emptyList(),
)

@Serializable
data class JlptUnit(
    val id: String,
    val level: String,
    val index: Int,
    val chapterIndex: Int,
    val chapterTitle: String,
    val title: String,
    val subtitle: String,
    val kind: String,
    val kanjiIds: List<String> = emptyList(),
    val grammarIds: List<String> = emptyList(),
    val vocabIds: List<String> = emptyList(),
    val passageId: String? = null,
    val estimatedMinutes: Int = 4,
    val animal: String = "koala",
)

@Serializable
data class JlptCurriculumBundle(
    val tracks: List<JlptTrackMeta>,
    val units: List<JlptUnit>,
    val kanji: List<JlptKanji>,
    val grammar: List<JlptGrammarPoint>,
    val vocab: List<JlptVocabWord>,
    val passages: List<JlptReadingPassage>,
)

@Serializable
data class CoreCard(
    val id: String,
    val v: Int,
    val c: Int,
    val k: String,
    val f: String,
    val ka: String,
    val en: String,
    val va: String = "",
    val pos: String = "Noun",
    val ex: String = "",
    val rd: String = "",
    val sk: String = "",
    val se: String = "",
    val sa: String = "",
    val nt: String = "",
)

@Serializable
data class CompanionVoiceGreetings(
    val dueWaiting: List<String> = emptyList(),
    val queueClear: List<String> = emptyList(),
    val returningStreak: List<String> = emptyList(),
    val freshStart: List<String> = emptyList(),
)

@Serializable
data class CompanionFinishQuips(
    val strong: List<String> = emptyList(),
    val steady: List<String> = emptyList(),
    val rough: List<String> = emptyList(),
)

@Serializable
data class CompanionVoice(
    val greetings: CompanionVoiceGreetings = CompanionVoiceGreetings(),
    val pathQuips: List<String> = emptyList(),
    val correctNotes: List<String> = emptyList(),
    val missLeadins: List<String> = emptyList(),
    val finishQuips: CompanionFinishQuips = CompanionFinishQuips(),
    val studyTips: List<String> = emptyList(),
)

@Serializable
data class CompanionProfile(
    val id: String,
    val name: String,
    val jpName: String,
    val role: String,
    val tagline: String,
    val personality: String,
    val primaryTracks: List<String> = emptyList(),
    val voice: CompanionVoice = CompanionVoice(),
)
