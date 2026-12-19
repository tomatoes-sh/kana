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
    TIME("Time"),
    NUMBER("Number"),
    PRONOUN("Pronoun"),
    EXPRESSION("Expression"),
}

object DistractorEngine {

    private val PRONOUN_DEMONSTRATIVE_WORDS = setOf(
        "これ", "それ", "あれ", "どれ",
        "この", "その", "あの", "どの",
        "ここ", "そこ", "あそこ", "どこ",
        "こちら", "そちら", "あちら", "どちら",
        "こっち", "そっち", "あっち", "どっち",
        "私", "わたし", "わたくし", "僕", "ぼく", "俺", "おれ",
        "あなた", "君", "きみ", "彼", "かれ", "彼女", "かのじょ",
        "彼ら", "私たち", "わたしたち", "僕たち", "みんな", "皆さん", "みなさん",
        "誰", "だれ", "どなた", "何", "なに", "なん", "自分", "じぶん", "お互い",
    )

    private val PRONOUN_MEANING_EXACT = setOf(
        "i", "me", "i, me", "you", "he", "he, him", "she", "she, her",
        "we", "we, us", "they", "they, them", "who", "what", "which", "which one",
        "this", "that", "this, this one", "that, that one", "that over there",
        "here", "there", "over there", "where", "everyone", "everybody", "oneself", "self",
    )

    private val NUMBER_KANJI_CHARS = setOf(
        '一', '二', '三', '四', '五', '六', '七', '八', '九', '十',
        '百', '千', '万', '億', '零', '〇',
    )

    private val NUMBER_COUNTER_WORDS = setOf(
        "一つ", "二つ", "三つ", "四つ", "五つ", "六つ", "七つ", "八つ", "九つ", "十",
        "ひとつ", "ふたつ", "みっつ", "よっつ", "いつつ", "むっつ", "ななつ", "やっつ", "ここのつ", "とお",
        "半分", "はんぶん", "一人", "二人", "三人", "四人", "五人", "六人", "七人", "八人", "九人", "十人",
        "一番", "二番", "三番", "ゼロ", "零", "何人", "いくつ", "いくら",
    )

    private val NUMBER_MEANING_EXACT = setOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "twenty", "hundred", "one hundred", "thousand", "one thousand",
        "ten thousand", "half", "first", "second", "third",
    )

    private val TIME_WORDS = setOf(
        "今日", "きょう", "明日", "あした", "あす", "昨日", "きのう", "一昨日", "明後日",
        "毎日", "まいにち", "毎朝", "まいあさ", "毎晩", "まいばん", "毎週", "まいしゅう", "毎月", "まいつき", "毎年", "まいとし",
        "時間", "じかん", "今", "いま", "今年", "ことし", "来年", "らいねん", "去年", "きょねん", "昨年",
        "来週", "らいしゅう", "先週", "せんしゅう", "今週", "こんしゅう",
        "来月", "らいげつ", "先月", "せんげつ", "今月", "こんげつ",
        "朝", "あさ", "昼", "ひる", "夜", "よる", "夕方", "ゆうがた", "今朝", "けさ", "今晩", "こんばん", "今夜",
        "午前", "ごぜん", "午後", "ごご", "正午",
        "曜日", "月曜日", "火曜日", "水曜日", "木曜日", "金曜日", "土曜日", "日曜日",
        "春", "はる", "夏", "なつ", "秋", "あき", "冬", "ふゆ",
        "時", "とき", "分", "秒", "日", "週", "月", "年",
        "休み", "やすみ", "休日", "週末", "平日", "最近", "さいきん", "昔", "将来", "未来", "現在", "過去", "季節",
        "一日", "二日", "三日", "四日", "五日", "六日", "七日", "八日", "九日", "十日", "二十日",
        "一月", "二月", "三月", "四月", "五月", "六月", "七月", "八月", "九月", "十月", "十一月", "十二月",
    )

    private val TIME_MEANING_PATTERNS = listOf(
        "today", "tomorrow", "yesterday", "every day", "every morning", "every night",
        "every week", "every month", "every year", "this year", "next year", "last year",
        "next week", "last week", "this week", "next month", "last month", "this month",
        "time, hour", "o'clock", "early evening", "recently, lately", "holiday", "day off",
        "day of the month", "morning", "afternoon", "midnight", "weekend",
        "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday",
        "january", "february", "march", "april", "june", "july", "august", "september", "october", "november", "december",
    )

    private val TIME_MEANING_EXACT = setOf(
        "now", "time", "day", "week", "month", "year", "hour", "minute", "second",
        "spring", "summer", "autumn", "fall", "winter", "evening", "night", "noon", "season",
    )

    private val VERB_KANA_ENDINGS = setOf('う', 'く', 'ぐ', 'す', 'つ', 'ぬ', 'ぶ', 'む', 'る')

    /**
     * Normalizes raw part-of-speech labels into strict canonical buckets.
     * Separates PRONOUN, NUMBER, and TIME from generic NOUN so demonstratives
     * ("that, that one") and numerals ("four") never contaminate common nouns.
     */
    fun normalizePos(rawPos: String?): CanonicalPos {
        val s = (rawPos ?: "").trim().lowercase()
        return when {
            s.contains("pronoun") || s.contains("demonstrative") ->
                CanonicalPos.PRONOUN
            s.contains("number") || s.contains("numeral") || s.contains("counter") ->
                CanonicalPos.NUMBER
            s.contains("time") || s.contains("temporal") ->
                CanonicalPos.TIME
            s.contains("na-adj") || s.contains("na_adj") || s.contains("na adj") || s.contains("adjectival noun") ->
                CanonicalPos.NA_ADJECTIVE
            s.contains("verbal noun") || s.contains("noun") ->
                CanonicalPos.NOUN
            s.contains("adverb") || s.contains("interjection") || s.contains("conjunction") || s.contains("particle") ->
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
     * Infers the strict [CanonicalPos] of a [JlptVocabWord] using both its declared
     * [JlptVocabWord.pos] and lexical/surface heuristics.
     * Fixes blank/"None" tags AND Core 2k/6k cards where demonstratives ("これ")
     * or numerals ("四", "一つ") were tagged broadly as "Noun".
     */
    fun inferPos(word: JlptVocabWord): CanonicalPos {
        val raw = word.pos.trim().lowercase()
        val w = word.word.trim()
        val r = word.reading.trim()
        val m = word.meaning.trim().lowercase()

        // 1. Unambiguous explicit non-noun tags
        when {
            raw.contains("pronoun") || raw.contains("demonstrative") -> return CanonicalPos.PRONOUN
            raw.contains("number") || raw.contains("numeral") || raw.contains("counter") -> return CanonicalPos.NUMBER
            raw.contains("time") || raw.contains("temporal") -> return CanonicalPos.TIME
            raw.contains("na-adj") || raw.contains("na_adj") || raw.contains("na adj") || raw.contains("adjectival noun") ->
                return CanonicalPos.NA_ADJECTIVE
            raw.contains("i-adj") || raw.contains("i_adj") || raw.contains("adj") ->
                return CanonicalPos.I_ADJECTIVE
            raw.contains("verb") && !raw.contains("verbal noun") && !raw.contains("adverb") ->
                return CanonicalPos.VERB
            raw.contains("adverb") || raw.contains("interjection") || raw.contains("conjunction") || raw.contains("particle") ->
                return CanonicalPos.EXPRESSION
        }

        // 2. Refine nouns and untagged entries: separate Pronouns, Numbers/Counters, and Time words
        if (isPronounOrDemonstrative(w, r, m)) return CanonicalPos.PRONOUN
        if (isNumberOrCounter(w, r, m)) return CanonicalPos.NUMBER
        if (isTimeWord(w, r, m)) return CanonicalPos.TIME

        // 3. Infer POS cleanly when raw tag is blank or "none"
        if (raw.isBlank() || raw == "none" || raw == "unknown") {
            if (m.startsWith("to ") || (w.lastOrNull() in VERB_KANA_ENDINGS && m.contains("to "))) {
                return CanonicalPos.VERB
            }
            if (w.endsWith("な") || m.contains("(na)") || m.contains("na-adj")) {
                return CanonicalPos.NA_ADJECTIVE
            }
            if ((w.endsWith("い") || r.endsWith("い")) && w.length >= 2 && !m.contains("noun")) {
                return CanonicalPos.I_ADJECTIVE
            }
            return CanonicalPos.NOUN
        }

        return normalizePos(word.pos)
    }

    private fun isPronounOrDemonstrative(word: String, reading: String, meaning: String): Boolean {
        if (word in PRONOUN_DEMONSTRATIVE_WORDS || reading in PRONOUN_DEMONSTRATIVE_WORDS) return true
        if (meaning in PRONOUN_MEANING_EXACT) return true
        return meaning.startsWith("this, this one") ||
            meaning.startsWith("that, that one") ||
            meaning.startsWith("which one")
    }

    private fun isNumberOrCounter(word: String, reading: String, meaning: String): Boolean {
        if (word.isNotEmpty() && word.all { it in NUMBER_KANJI_CHARS }) return true
        if (word in NUMBER_COUNTER_WORDS || reading in NUMBER_COUNTER_WORDS) return true
        if (meaning in NUMBER_MEANING_EXACT) return true
        if (meaning.contains("(thing)") || meaning.contains("(things)")) return true
        return false
    }

    private fun isTimeWord(word: String, reading: String, meaning: String): Boolean {
        if (word in TIME_WORDS || reading in TIME_WORDS) return true
        if (meaning in TIME_MEANING_EXACT) return true
        if (TIME_MEANING_PATTERNS.any { meaning.contains(it) }) return true
        return false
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
     * Tier 1: EXACT same JlptLevel AND EXACT same inferred [CanonicalPos]
     *   (unitPool -> curated level pool -> extra pool -> same-level Core 2k/6k pool).
     * Tier 2: fallback strictly within the EXACT same JlptLevel, STILL excluding
     *   PRONOUN and NUMBER from contaminating Nouns/Time/Verbs/Adjectives.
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
        val targetPos = inferPos(target)
        val targetLevel = target.level
        val targetKey = keySelector(target).trim().lowercase()

        val curatedLevel = repo.vocabByLevel[targetLevel].orEmpty()
        val coreLevel = repo.coreVocabByLevel[targetLevel].orEmpty()
        val safeUnit = unitPool.filter { it.level == targetLevel }
        val safeExtra = extraSameLevelPool.filter { it.level == targetLevel }

        val isolateClosedClass = targetPos != CanonicalPos.PRONOUN && targetPos != CanonicalPos.NUMBER
        val closedClassFilter: (JlptVocabWord) -> Boolean = { cand ->
            if (!isolateClosedClass) {
                true
            } else {
                val p = inferPos(cand)
                p != CanonicalPos.PRONOUN && p != CanonicalPos.NUMBER
            }
        }

        val tiers: List<List<JlptVocabWord>> = listOf(
            // Tier 1: Exact same level + exact same inferred POS
            safeUnit.filter { inferPos(it) == targetPos },
            curatedLevel.filter { inferPos(it) == targetPos },
            safeExtra.filter { inferPos(it) == targetPos },
            coreLevel.filter { inferPos(it) == targetPos },
            // Tier 2: Same-level non-closed-class fallback (never mixes pronouns/numbers with nouns)
            safeUnit.filter(closedClassFilter),
            curatedLevel.filter(closedClassFilter),
            safeExtra.filter(closedClassFilter),
            coreLevel.filter(closedClassFilter),
            // Tier 3: Last-resort same-level fallback (only if level pool exhausted)
            curatedLevel,
            coreLevel,
        )

        val usedKeys = hashSetOf(targetKey)
        val usedWords = hashSetOf(target.word.trim())
        val usedIds = hashSetOf(target.id)
        val picked = mutableListOf<JlptVocabWord>()

        for (tier in tiers) {
            if (picked.size >= count) break
            for (cand in AntiSerialShuffler.fisherYates(tier, rng)) {
                if (cand.level != targetLevel || cand.id in usedIds) continue
                val wordSurface = cand.word.trim()
                if (wordSurface in usedWords) continue
                val key = keySelector(cand).trim().lowercase()
                if (key.isEmpty() || key in usedKeys) continue
                usedIds.add(cand.id)
                usedWords.add(wordSurface)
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
