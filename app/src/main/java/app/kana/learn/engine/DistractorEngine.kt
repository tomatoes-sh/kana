package app.kana.learn.engine

import app.kana.learn.data.CurriculumRepository
import app.kana.learn.model.JlptGrammarPoint
import app.kana.learn.model.JlptKanji
import app.kana.learn.model.JlptVocabWord
import app.kana.learn.model.KanaChar
import kotlin.math.abs
import kotlin.random.Random

enum class CanonicalPos(val label: String) {
    NOUN("Noun"),
    VERB("Verb"),
    I_ADJECTIVE("i-Adjective"),
    NA_ADJECTIVE("na-Adjective"),
    EXPRESSION("Expression"),
}

object DistractorEngine {

    /**
     * Normalizes raw part-of-speech strings into 5 strict buckets:
     * Noun, Verb, i-Adjective, na-Adjective, Expression.
     */
    fun normalizePos(rawPos: String?): CanonicalPos {
        val s = (rawPos ?: "").trim().lowercase()
        return when {
            s.contains("na-adj") || s.contains("na_adj") || s.contains("na adj") || s.contains("adjectival noun") ->
                CanonicalPos.NA_ADJECTIVE
            s.contains("verbal noun") || s.contains("noun") || s.contains("pronoun") ->
                CanonicalPos.NOUN
            s.contains("adverb") ->
                CanonicalPos.EXPRESSION
            s.contains("verb") ->
                CanonicalPos.VERB
            s.contains("i-adj") || s.contains("i_adj") || s.contains("adj") ->
                CanonicalPos.I_ADJECTIVE
            else ->
                CanonicalPos.EXPRESSION
        }
    }

    /**
     * Builds a 4-option Kana list drawn heavily from empirical confusions,
     * target.confusableWith, and target's ConfusionCluster. Always anti-serial shuffled.
     */
    fun buildKanaDistractorOptions(
        target: KanaChar,
        repo: CurriculumRepository,
        count: Int = 4,
        empiricalConfusions: List<String> = emptyList(),
        priorityIds: List<String> = emptyList(),
        rng: Random = Random.Default,
    ): List<KanaChar> {
        val chosen = mutableListOf(target)
        val usedIds = hashSetOf(target.id)
        val usedRomaji = hashSetOf(target.romaji)

        fun tryAdd(id: String) {
            if (chosen.size >= count || id in usedIds) return
            val candidate = repo.kanaById[id] ?: return
            if (candidate.script == target.script && candidate.romaji in usedRomaji) return
            usedIds.add(id)
            usedRomaji.add(candidate.romaji)
            chosen.add(candidate)
        }

        // 1. Priority minimal pairs & user's actual empirical confusions
        for (id in AntiSerialShuffler.fisherYates(priorityIds, rng)) {
            val c = repo.kanaById[id]
            if (c != null && c.script == target.script) tryAdd(id)
        }
        for (id in AntiSerialShuffler.fisherYates(empiricalConfusions, rng)) {
            val c = repo.kanaById[id]
            if (c != null && c.script == target.script) tryAdd(id)
        }

        // 2. Seeded lookalikes from target.confusableWith
        for (id in AntiSerialShuffler.fisherYates(target.confusableWith, rng)) {
            val c = repo.kanaById[id]
            if (c != null && c.script == target.script) tryAdd(id)
        }

        // 3. Same ConfusionCluster peers
        val clusterPeers = repo.clusterById[target.clusterId]?.charIds
            ?.filter { it != target.id }
            .orEmpty()
        for (id in AntiSerialShuffler.fisherYates(clusterPeers, rng)) {
            tryAdd(id)
        }

        // 4. Second-hop confusables
        val secondHop = target.confusableWith
            .mapNotNull { repo.kanaById[it] }
            .flatMap { it.confusableWith }
        for (id in AntiSerialShuffler.fisherYates(secondHop, rng)) {
            val c = repo.kanaById[id]
            if (c != null && c.script == target.script) tryAdd(id)
        }

        // 5. Same-script same-stage fallback avoiding gojuon neighbors first
        val sameStagePool = repo.getKanaByScript(target.script, setOf(target.stage))
        val distant = sameStagePool.filter { abs(it.gojuonIndex - target.gojuonIndex) > 1 }
        for (c in AntiSerialShuffler.fisherYates(distant, rng)) tryAdd(c.id)
        for (c in AntiSerialShuffler.fisherYates(sameStagePool, rng)) tryAdd(c.id)

        // 6. All same-script fallback
        val allSameScript = repo.getKanaByScript(target.script)
        for (c in AntiSerialShuffler.fisherYates(allSameScript, rng)) tryAdd(c.id)

        return AntiSerialShuffler.antiSerialShuffle(chosen.take(count), rng)
    }

    /**
     * Picks the single strongest lookalike partner for Contrast Pair / Odd One Out.
     */
    fun pickContrastPartner(
        target: KanaChar,
        repo: CurriculumRepository,
        empiricalConfusions: List<String> = emptyList(),
        priorityIds: List<String> = emptyList(),
        rng: Random = Random.Default,
    ): KanaChar {
        val preferred = priorityIds + empiricalConfusions
        for (id in preferred) {
            val c = repo.kanaById[id]
            if (c != null && c.id != target.id && c.romaji != target.romaji) return c
        }
        val seeded = target.confusableWith
            .mapNotNull { repo.kanaById[it] }
            .filter { it.id != target.id && it.romaji != target.romaji }
        if (seeded.isNotEmpty()) return seeded[rng.nextInt(seeded.size)]

        val clusterPeers = repo.clusterById[target.clusterId]?.charIds
            ?.mapNotNull { repo.kanaById[it] }
            ?.filter { it.id != target.id && it.romaji != target.romaji }
            .orEmpty()
        if (clusterPeers.isNotEmpty()) return clusterPeers[rng.nextInt(clusterPeers.size)]

        val fallback = repo.getKanaByScript(target.script, setOf(target.stage))
            .filter { it.id != target.id && it.romaji != target.romaji && abs(it.gojuonIndex - target.gojuonIndex) > 1 }
            .ifEmpty { repo.getKanaByScript(target.script).filter { it.id != target.id } }
        return fallback[rng.nextInt(fallback.size)]
    }

    /**
     * Strict tiered JLPT vocab distractors:
     * Tier 1: EXACT same JlptLevel AND EXACT same normalized CanonicalPos
     *   (unitPool -> curated level pool -> same-level Core 2k/6k pool).
     * Tier 2: fallback strictly within the EXACT same JlptLevel.
     * NEVER leaks words from another JLPT level.
     */
    fun buildJlptVocabDistractors(
        target: JlptVocabWord,
        repo: CurriculumRepository,
        count: Int = 3,
        unitPool: List<JlptVocabWord> = emptyList(),
        extraSameLevelPool: List<JlptVocabWord> = emptyList(),
        keySelector: (JlptVocabWord) -> String = { it.meaning },
        rng: Random = Random.Default,
    ): List<JlptVocabWord> {
        val targetPos = normalizePos(target.pos)
        val targetLevel = target.level
        val targetKey = keySelector(target).trim().lowercase()

        val curatedLevel = repo.vocabByLevel[targetLevel].orEmpty()
        val coreLevel = repo.coreVocabByLevel[targetLevel].orEmpty()
        val safeUnit = unitPool.filter { it.level == targetLevel }
        val safeExtra = extraSameLevelPool.filter { it.level == targetLevel }

        val tiers: List<List<JlptVocabWord>> = listOf(
            // Tier 1: Exact same level + exact same normalized POS
            safeUnit.filter { normalizePos(it.pos) == targetPos },
            curatedLevel.filter { normalizePos(it.pos) == targetPos },
            safeExtra.filter { normalizePos(it.pos) == targetPos },
            coreLevel.filter { normalizePos(it.pos) == targetPos },
            // Tier 2: Fallback strictly within same JLPT level ONLY
            safeUnit,
            curatedLevel,
            safeExtra,
            coreLevel,
        )

        val usedKeys = hashSetOf(targetKey)
        val usedIds = hashSetOf(target.id)
        val picked = mutableListOf<JlptVocabWord>()

        for (tier in tiers) {
            if (picked.size >= count) break
            for (cand in AntiSerialShuffler.fisherYates(tier, rng)) {
                if (cand.level != targetLevel || cand.id in usedIds) continue
                val key = keySelector(cand).trim().lowercase()
                if (key.isEmpty() || key in usedKeys) continue
                usedIds.add(cand.id)
                usedKeys.add(key)
                picked.add(cand)
                if (picked.size >= count) break
            }
        }
        return picked
    }

    /**
     * Strict same-level JLPT kanji distractors (never leaks across JLPT levels).
     */
    fun buildJlptKanjiDistractors(
        target: JlptKanji,
        repo: CurriculumRepository,
        count: Int = 3,
        unitPool: List<JlptKanji> = emptyList(),
        keySelector: (JlptKanji) -> String = { it.meaning },
        rng: Random = Random.Default,
    ): List<JlptKanji> {
        val targetLevel = target.level
        val targetKey = keySelector(target).trim().lowercase()
        val sameLevel = repo.kanjiByLevel[targetLevel].orEmpty()
        val tiers = listOf(unitPool.filter { it.level == targetLevel }, sameLevel)

        val usedKeys = hashSetOf(targetKey)
        val usedIds = hashSetOf(target.id)
        val picked = mutableListOf<JlptKanji>()

        for (tier in tiers) {
            if (picked.size >= count) break
            for (cand in AntiSerialShuffler.fisherYates(tier, rng)) {
                if (cand.level != targetLevel || cand.id in usedIds) continue
                val key = keySelector(cand).trim().lowercase()
                if (key.isEmpty() || key in usedKeys) continue
                usedIds.add(cand.id)
                usedKeys.add(key)
                picked.add(cand)
                if (picked.size >= count) break
            }
        }
        return picked
    }

    /**
     * Strict same-level JLPT grammar distractors (never leaks across JLPT levels).
     */
    fun buildJlptGrammarDistractors(
        target: JlptGrammarPoint,
        repo: CurriculumRepository,
        count: Int = 3,
        unitPool: List<JlptGrammarPoint> = emptyList(),
        rng: Random = Random.Default,
    ): List<JlptGrammarPoint> {
        val targetLevel = target.level
        val sameLevel = repo.grammarByLevel[targetLevel].orEmpty()
        val tiers = listOf(unitPool.filter { it.level == targetLevel }, sameLevel)

        val usedPatterns = hashSetOf(target.pattern.trim().lowercase())
        val usedIds = hashSetOf(target.id)
        val picked = mutableListOf<JlptGrammarPoint>()

        for (tier in tiers) {
            if (picked.size >= count) break
            for (cand in AntiSerialShuffler.fisherYates(tier, rng)) {
                if (cand.level != targetLevel || cand.id in usedIds) continue
                val pat = cand.pattern.trim().lowercase()
                if (pat.isEmpty() || pat in usedPatterns) continue
                usedIds.add(cand.id)
                usedPatterns.add(pat)
                picked.add(cand)
                if (picked.size >= count) break
            }
        }
        return picked
    }
}
