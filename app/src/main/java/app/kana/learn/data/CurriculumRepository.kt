package app.kana.learn.data

import android.content.Context
import app.kana.learn.model.CompanionId
import app.kana.learn.model.CompanionProfile
import app.kana.learn.model.ConfusionCluster
import app.kana.learn.model.CoreCard
import app.kana.learn.model.JlptChapter
import app.kana.learn.model.JlptCurriculumBundle
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.model.JlptReadingPassage
import app.kana.learn.model.JlptTrackMeta
import app.kana.learn.model.JlptUnit
import app.kana.learn.model.JlptVocabWord
import app.kana.learn.model.KanaCatalogBundle
import app.kana.learn.model.KanaChar
import app.kana.learn.model.KanaPathUnit
import app.kana.learn.model.KanaUnitMeta
import app.kana.learn.model.KanaWord
import app.kana.learn.model.ScriptType
import java.io.BufferedInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPInputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val CurriculumJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

@Serializable
private data class RawJlptTrackMeta(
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
    val coreRange: List<Int> = emptyList(),
)

@Serializable
private data class RawJlptUnit(
    val id: String,
    val level: String,
    val index: Int? = null,
    val globalIndex: Int? = null,
    val unitNumber: Int = 1,
    val chapterIndex: Int,
    val chapterTitle: String,
    val title: String,
    val subtitle: String,
    val kind: String,
    val kanjiIds: List<String> = emptyList(),
    val grammarIds: List<String> = emptyList(),
    val vocabIds: List<String> = emptyList(),
    val passageId: String? = null,
    val readingPassage: JlptReadingPassage? = null,
    val coreRange: List<Int>? = null,
    val estimatedMinutes: Int = 4,
    val animal: String = "koala",
)

@Serializable
private data class RawJlptCurriculumBundle(
    val tracks: List<RawJlptTrackMeta>,
    val units: List<RawJlptUnit>,
    val kanji: List<JlptKanji>,
    val grammar: List<JlptGrammarPoint>,
    val vocab: List<JlptVocabWord>,
    val passages: List<JlptReadingPassage>,
)

class CurriculumRepository(
    val kanaCatalog: KanaCatalogBundle,
    val jlptBundle: JlptCurriculumBundle,
    val companions: List<CompanionProfile>,
    val coreCards: List<CoreCard>,
    val unitCoreRanges: Map<String, IntRange> = emptyMap(),
    val trackCoreRanges: Map<String, IntRange> = DEFAULT_TRACK_CORE_RANGES,
) {
    val allKana: List<KanaChar> = kanaCatalog.hiragana + kanaCatalog.katakana
    val kanaById: Map<String, KanaChar> = allKana.associateBy { it.id }
    val kanaByGlyph: Map<String, KanaChar> = allKana.associateBy { it.glyph }
    val clusterById: Map<String, ConfusionCluster> = kanaCatalog.clusters.associateBy { it.id }
    val kanaUnitById: Map<String, KanaPathUnit> = kanaCatalog.pathUnits.associateBy { it.id }
    val kanaUnitMetaById: Map<String, KanaUnitMeta> = kanaCatalog.unitMeta.associateBy { it.unitId }

    val jlptUnitById: Map<String, JlptUnit> = jlptBundle.units.associateBy { it.id }
    val jlptUnitsByLevel: Map<String, List<JlptUnit>> = jlptBundle.units.groupBy { it.level }
    val jlptTrackByLevel: Map<String, JlptTrackMeta> = jlptBundle.tracks.associateBy { it.level }

    val kanjiById: Map<String, JlptKanji> = jlptBundle.kanji.associateBy { it.id }
    val kanjiByLevel: Map<String, List<JlptKanji>> = jlptBundle.kanji.groupBy { it.level }

    val grammarById: Map<String, JlptGrammarPoint> = jlptBundle.grammar.associateBy { it.id }
    val grammarByLevel: Map<String, List<JlptGrammarPoint>> = jlptBundle.grammar.groupBy { it.level }

    val vocabById: Map<String, JlptVocabWord> = jlptBundle.vocab.associateBy { it.id }
    val vocabByLevel: Map<String, List<JlptVocabWord>> = jlptBundle.vocab.groupBy { it.level }

    val passageById: Map<String, JlptReadingPassage> = jlptBundle.passages.associateBy { it.id }
    val coreCardById: Map<String, CoreCard> = coreCards.associateBy { it.id }
    val companionById: Map<String, CompanionProfile> = companions.associateBy { it.id }

    fun resolveCompanion(idOrLegacy: String?): CompanionProfile {
        val canonicalId = CompanionId.fromId(idOrLegacy).id
        return companionById[canonicalId] ?: companions.first()
    }

    val coreVocabByLevel: Map<String, List<JlptVocabWord>> by lazy {
        trackCoreRanges.mapValues { (level, range) ->
            getCoreCardsInRange(range).map { card -> coreCardToJlptVocab(card, level) }
        }
    }

    fun getKanaByScript(
        script: String,
        stages: Set<String> = ALL_KANA_STAGES,
    ): List<KanaChar> {
        val base = when (script.lowercase()) {
            ScriptType.HIRAGANA.id -> kanaCatalog.hiragana
            ScriptType.KATAKANA.id -> kanaCatalog.katakana
            else -> allKana
        }
        return base.filter { it.stage in stages }
    }

    fun getGateCharsForScript(script: ScriptType): List<KanaChar> =
        getKanaByScript(script.id, GATE_STAGES)

    fun getUnlockedWords(
        unlockedCharIds: Set<String>,
        script: String,
    ): List<KanaWord> {
        if (unlockedCharIds.isEmpty()) return emptyList()
        return kanaCatalog.words.filter { word ->
            (script == "cross" || word.script == script) &&
                word.charIds.isNotEmpty() &&
                word.charIds.all { it in unlockedCharIds }
        }
    }

    fun getCoreCardsInRange(range: IntRange?): List<CoreCard> {
        if (range == null || coreCards.isEmpty()) return emptyList()
        return coreCards.filter { it.v in range && it.k.isNotBlank() && it.en.isNotBlank() }
    }

    fun coreCardToJlptVocab(card: CoreCard, level: String): JlptVocabWord {
        val cleanEx = HTML_TAG_REGEX.replace(card.ex, "").trim()
        val cleanKana = HTML_TAG_REGEX.replace(card.sk, "").replace(WHITESPACE_REGEX, "")
        return JlptVocabWord(
            id = "core_${level.lowercase()}_${card.v}",
            level = level,
            word = card.k.ifBlank { card.ka },
            reading = card.ka.ifBlank { card.k },
            romaji = "",
            meaning = card.en,
            pos = card.pos.ifBlank { "Noun" },
            topic = "Core #${card.v}",
            exampleJp = cleanEx.ifBlank { card.k },
            exampleKana = cleanKana.ifBlank { card.ka },
            exampleEn = card.se.ifBlank { card.en },
            audioMp3 = card.va.takeIf { it.isNotBlank() },
            sentenceAudioMp3 = card.sa.takeIf { it.isNotBlank() },
            coreRank = card.v,
        )
    }

    companion object {
        private val ALL_KANA_STAGES = setOf("A", "B", "C")
        private val GATE_STAGES = setOf("A", "B")
        private val HTML_TAG_REGEX = Regex("<[^>]+>")
        private val WHITESPACE_REGEX = Regex("\\s+")

        private val DEFAULT_TRACK_CORE_RANGES = mapOf(
            "N5" to 1..800,
            "N4" to 801..1800,
            "N3" to 1801..3600,
            "N2" to 3601..5999,
        )

        fun fromAssets(context: Context): CurriculumRepository {
            val assets = context.assets
            val coreStream = try {
                assets.open("curriculum/core2k6k.json.gz")
            } catch (_: IOException) {
                assets.open("curriculum/core2k6k.json")
            }
            return fromStreams(
                kanaStream = assets.open("curriculum/kana_catalog.json"),
                jlptStream = assets.open("curriculum/jlpt_curriculum.json"),
                companionsStream = assets.open("curriculum/companions.json"),
                coreGzStream = coreStream,
            )
        }

        fun fromDirectory(curriculumDir: File): CurriculumRepository {
            val coreFile = File(curriculumDir, "core2k6k.json.gz").takeIf { it.exists() }
                ?: File(curriculumDir, "core2k6k.json")
            return fromStreams(
                kanaStream = File(curriculumDir, "kana_catalog.json").inputStream(),
                jlptStream = File(curriculumDir, "jlpt_curriculum.json").inputStream(),
                companionsStream = File(curriculumDir, "companions.json").inputStream(),
                coreGzStream = coreFile.inputStream(),
            )
        }

        fun fromStreams(
            kanaStream: InputStream,
            jlptStream: InputStream,
            companionsStream: InputStream,
            coreGzStream: InputStream,
        ): CurriculumRepository {
            val kanaText = kanaStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val jlptText = jlptStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val companionsText = companionsStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val bufferedCore = BufferedInputStream(coreGzStream)
            bufferedCore.mark(2)
            val b0 = bufferedCore.read()
            val b1 = bufferedCore.read()
            bufferedCore.reset()
            val isGzip = b0 == 0x1F && b1 == 0x8B
            val coreText = (if (isGzip) GZIPInputStream(bufferedCore) else bufferedCore)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            val kanaCatalog = CurriculumJson.decodeFromString<KanaCatalogBundle>(kanaText)
            val rawJlpt = CurriculumJson.decodeFromString<RawJlptCurriculumBundle>(jlptText)
            val companions = CurriculumJson.decodeFromString<List<CompanionProfile>>(companionsText)
            val coreCards = CurriculumJson.decodeFromString<List<CoreCard>>(coreText)

            val trackCoreRanges = buildMap<String, IntRange> {
                putAll(DEFAULT_TRACK_CORE_RANGES)
                rawJlpt.tracks.forEach { track ->
                    if (track.coreRange.size == 2) {
                        put(track.level, track.coreRange[0]..track.coreRange[1])
                    }
                }
            }

            val unitCoreRanges = buildMap<String, IntRange> {
                rawJlpt.units.forEach { unit ->
                    val range = unit.coreRange
                    if (range != null && range.size == 2) {
                        put(unit.id, range[0]..range[1])
                    }
                }
            }

            val passagesById = linkedMapOf<String, JlptReadingPassage>()
            rawJlpt.passages.forEach { passagesById[it.id] = it }
            rawJlpt.units.forEach { unit ->
                unit.readingPassage?.let { passagesById.putIfAbsent(it.id, it) }
            }

            val mappedTracks = rawJlpt.tracks.map { raw ->
                JlptTrackMeta(
                    level = raw.level,
                    title = raw.title,
                    subtitle = raw.subtitle,
                    tagline = raw.tagline,
                    animal = raw.animal,
                    totalUnits = raw.totalUnits,
                    kanjiCount = raw.kanjiCount,
                    grammarCount = raw.grammarCount,
                    curatedVocabCount = raw.curatedVocabCount,
                    coreWordCount = raw.coreWordCount,
                    chapters = raw.chapters,
                )
            }

            val mappedUnits = rawJlpt.units.map { raw ->
                JlptUnit(
                    id = raw.id,
                    level = raw.level,
                    index = raw.index ?: raw.globalIndex ?: raw.unitNumber,
                    chapterIndex = raw.chapterIndex,
                    chapterTitle = raw.chapterTitle,
                    title = raw.title,
                    subtitle = raw.subtitle,
                    kind = raw.kind,
                    kanjiIds = raw.kanjiIds,
                    grammarIds = raw.grammarIds,
                    vocabIds = raw.vocabIds,
                    passageId = raw.passageId ?: raw.readingPassage?.id,
                    estimatedMinutes = raw.estimatedMinutes,
                    animal = raw.animal,
                )
            }

            val jlptBundle = JlptCurriculumBundle(
                tracks = mappedTracks,
                units = mappedUnits,
                kanji = rawJlpt.kanji,
                grammar = rawJlpt.grammar,
                vocab = rawJlpt.vocab,
                passages = passagesById.values.toList(),
            )

            return CurriculumRepository(
                kanaCatalog = kanaCatalog,
                jlptBundle = jlptBundle,
                companions = companions,
                coreCards = coreCards,
                unitCoreRanges = unitCoreRanges,
                trackCoreRanges = trackCoreRanges,
            )
        }
    }
}
