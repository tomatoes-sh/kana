package app.kana.learn.ui.lesson

/**
 * Splits contrast grammar formations cleanly into separate lines (e.g. "Noun + は / Noun + が").
 */
internal fun splitContrastFormation(raw: String): List<String> {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return emptyList()
    val bySemi = trimmed.split(";").map { it.trim() }.filter { it.isNotEmpty() }
    val expanded = bySemi.flatMap { segment ->
        val slashParts = segment.split(" / ").map { it.trim() }.filter { it.isNotEmpty() }
        if (slashParts.size >= 2) slashParts else listOf(segment)
    }
    return expanded.ifEmpty { listOf(trimmed) }
}

/**
 * Builds kanji-only inline ruby notation ("漢字[かんじ]") from a Japanese sentence and its kana reading.
 */
internal fun buildInlineKanjiRuby(jp: String, kana: String): String {
    if (jp.contains("[") && jp.contains("]")) return jp
    if (kana.contains("[") && kana.contains("]")) return kana
    val cleanKana = Regex("""<[^>]+>""").replace(kana, "")
    if (cleanKana.isBlank() || cleanKana == jp) return jp
    if (!jp.any { isKanjiChar(it) }) return jp

    val result = StringBuilder()
    var j = 0
    var k = 0
    while (j < jp.length) {
        if (!isKanjiChar(jp[j])) {
            result.append(jp[j])
            if (k < cleanKana.length && cleanKana[k] == jp[j]) k++
            j++
        } else {
            val kanjiStart = j
            while (j < jp.length && isKanjiChar(jp[j])) j++
            val kanjiRun = jp.substring(kanjiStart, j)

            val anchorStart = j
            while (j < jp.length && !isKanjiChar(jp[j])) j++
            val anchor = jp.substring(anchorStart, j)

            val reading = if (anchor.isEmpty()) {
                val r = if (k < cleanKana.length) cleanKana.substring(k) else ""
                k = cleanKana.length
                r
            } else {
                // Enforce minimum 1 kana per kanji char so an identical leading kana (e.g. 電車で -> でんしゃで) never yields an empty reading.
                val preferredStart = (k + kanjiRun.length).coerceAtMost(cleanKana.length)
                val minStart = (k + 1).coerceAtMost(cleanKana.length)
                val matchIdx = cleanKana.indexOf(anchor, startIndex = preferredStart).let { idx ->
                    if (idx >= preferredStart) idx else cleanKana.indexOf(anchor, startIndex = minStart)
                }
                if (matchIdx >= minStart) {
                    val r = cleanKana.substring(k, matchIdx)
                    k = matchIdx + anchor.length
                    r
                } else {
                    val fallbackEnd = (k + kanjiRun.length * 2).coerceAtMost(cleanKana.length)
                    val r = cleanKana.substring(k, fallbackEnd)
                    k = fallbackEnd
                    r
                }
            }
            if (reading.isNotBlank()) {
                result.append(kanjiRun).append('[').append(reading).append(']')
            } else {
                result.append(kanjiRun)
            }
            result.append(anchor)
        }
    }
    return result.toString()
}

private fun isKanjiChar(ch: Char): Boolean {
    val code = ch.code
    return (code in 0x4E00..0x9FFF) || (code in 0x3400..0x4DBF) || ch == '々'
}
