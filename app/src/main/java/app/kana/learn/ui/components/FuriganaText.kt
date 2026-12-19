package app.kana.learn.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.studyGlyphFontFamily

@Immutable
data class FuriganaToken(
    val base: String,
    val reading: String? = null,
    val highlighted: Boolean = false,
)

private val BOLD_SPLIT_REGEX = Regex("""(<b>[\s\S]*?</b>)""", RegexOption.IGNORE_CASE)
private val BOLD_CAPTURE_REGEX = Regex("""^<b>([\s\S]*?)</b>$""", RegexOption.IGNORE_CASE)
private val RUBY_SEGMENT_REGEX = Regex("""(?:[ \t]+([^\s\[\]<>]+)|([\u4E00-\u9FFF\u3400-\u4DBF々]+|[^\s\[\]<>\u3040-\u309F\u30A0-\u30FF]+))\[([^\]]+)]""")
private val ANY_HTML_TAG_REGEX = Regex("""<[^>]+>""")
private val RUBY_BRACKET_REGEX = Regex("""\[[^\]]+]""")
private const val CLOSING_PUNCTUATION = "。、！？!?.,」）]・"

private fun isClosingPunct(ch: Char): Boolean = ch in CLOSING_PUNCTUATION

/**
 * Parses Japanese ruby strings such as "<b>それ</b>はとってもいい 話[はなし]だ。"
 * Consumes the Anki separator space preceding "話[はなし]" so zero visual gap appears,
 * aligns ruby strictly over kanji/target runs, maps <b>...</b> to highlighted tokens,
 * and enforces Kinsoku Shori so closing punctuation never wraps onto an orphan line.
 */
fun parseFuriganaTokens(raw: String): List<FuriganaToken> {
    if (raw.isEmpty()) return emptyList()
    val tokens = mutableListOf<FuriganaToken>()

    fun appendSegment(segment: String, highlighted: Boolean) {
        val cleaned = ANY_HTML_TAG_REGEX.replace(segment, "")
        var lastIndex = 0
        for (match in RUBY_SEGMENT_REGEX.findAll(cleaned)) {
            if (match.range.first > lastIndex) {
                val plain = cleaned.substring(lastIndex, match.range.first)
                if (plain.isNotEmpty()) {
                    appendPlainChars(plain, highlighted, tokens)
                }
            }
            val base = match.groupValues[1].ifEmpty { match.groupValues[2] }
            val reading = match.groupValues[3]
            if (base.isNotEmpty()) {
                tokens.add(FuriganaToken(base = base, reading = reading, highlighted = highlighted))
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < cleaned.length) {
            val tail = cleaned.substring(lastIndex)
            if (tail.isNotEmpty()) {
                appendPlainChars(tail, highlighted, tokens)
            }
        }
    }

    var cursor = 0
    for (boldMatch in BOLD_SPLIT_REGEX.findAll(raw)) {
        if (boldMatch.range.first > cursor) {
            appendSegment(raw.substring(cursor, boldMatch.range.first), highlighted = false)
        }
        val inner = BOLD_CAPTURE_REGEX.find(boldMatch.value)?.groupValues?.get(1) ?: boldMatch.value
        appendSegment(inner, highlighted = true)
        cursor = boldMatch.range.last + 1
    }
    if (cursor < raw.length) {
        appendSegment(raw.substring(cursor), highlighted = false)
    }
    return tokens
}

private fun appendPlainChars(
    text: String,
    highlighted: Boolean,
    out: MutableList<FuriganaToken>,
) {
    // Split plain runs by char for natural CJK wrapping, attaching closing punctuation (Kinsoku).
    for (ch in text) {
        if (isClosingPunct(ch) && out.isNotEmpty() && out.last().reading == null) {
            val prev = out.last()
            out[out.lastIndex] = prev.copy(base = prev.base + ch)
        } else {
            out.add(FuriganaToken(base = ch.toString(), reading = null, highlighted = highlighted))
        }
    }
}

fun stripFuriganaTags(raw: String): String =
    RUBY_BRACKET_REGEX.replace(ANY_HTML_TAG_REGEX.replace(raw, ""), "")
        .replace(Regex("""[ \t]+"""), "")
        .trim()

/**
 * Extracts pure reading text from bracketed ruby notation (e.g. "一[ひと]つ" -> "ひとつ")
 * while leaving non-ruby reading labels like "ニチ · ひ" intact.
 */
fun extractReadingFromRuby(raw: String): String {
    val noHtml = ANY_HTML_TAG_REGEX.replace(raw, "")
    if (!noHtml.contains("[")) return noHtml.trim()
    return RUBY_SEGMENT_REGEX.replace(noHtml) { it.groupValues[3] }
        .replace(Regex("""[ \t]+"""), "")
        .trim()
}

private data class RubyRenderCluster(
    val primary: FuriganaToken,
    val trailingPunct: List<FuriganaToken> = emptyList(),
)

private fun groupKinsokuClusters(tokens: List<FuriganaToken>): List<RubyRenderCluster> {
    val clusters = mutableListOf<RubyRenderCluster>()
    var idx = 0
    while (idx < tokens.size) {
        val current = tokens[idx]
        val trailing = mutableListOf<FuriganaToken>()
        var nextIdx = idx + 1
        while (
            nextIdx < tokens.size &&
            tokens[nextIdx].reading == null &&
            tokens[nextIdx].base.isNotEmpty() &&
            tokens[nextIdx].base.all(::isClosingPunct)
        ) {
            trailing += tokens[nextIdx]
            nextIdx++
        }
        clusters += RubyRenderCluster(primary = current, trailingPunct = trailing)
        idx = nextIdx
    }
    return clusters
}

/**
 * Cat 23: Japanese Furigana ruby renderer.
 * Parses "話[はなし]" with zero preceding whitespace gap, converts <b>...</b> into clean
 * accent highlights, enforces Kinsoku Shori punctuation grouping, and toggles ruby cleanly.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FuriganaText(
    raw: String,
    modifier: Modifier = Modifier,
    showFurigana: Boolean = true,
    fontSize: TextUnit = 20.sp,
    furiganaFontSize: TextUnit = (fontSize.value * 0.38f).coerceIn(8.5f, 13.5f).sp,
    color: Color = KanaThemeTokens.palette.inkPrimary,
    furiganaColor: Color = KanaThemeTokens.palette.inkMuted,
    highlightColor: Color = KanaThemeTokens.palette.vermilion,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight = FontWeight.Medium,
    centerAligned: Boolean = false,
) {
    val handwriting = LocalHandwritingFont.current
    val resolvedFamily = fontFamily ?: studyGlyphFontFamily(handwriting)
    val tokens = remember(raw) { parseFuriganaTokens(raw) }
    val clusters = remember(tokens) { groupKinsokuClusters(tokens) }
    val hasRuby = remember(tokens) { tokens.any { !it.reading.isNullOrEmpty() } }

    if (!showFurigana || !hasRuby) {
        val annotated = remember(tokens, color, highlightColor, fontWeight) {
            buildAnnotatedString {
                tokens.forEach { token ->
                    if (token.highlighted) {
                        withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)) {
                            append(token.base)
                        }
                    } else {
                        withStyle(SpanStyle(color = color, fontWeight = fontWeight)) {
                            append(token.base)
                        }
                    }
                }
            }
        }
        Text(
            text = annotated,
            modifier = modifier,
            fontSize = fontSize,
            fontFamily = resolvedFamily,
            lineHeight = (fontSize.value * 1.45f).sp,
            textAlign = if (centerAligned) TextAlign.Center else TextAlign.Start,
        )
        return
    }

    FlowRow(
        modifier = modifier,
        horizontalArrangement = if (centerAligned) Arrangement.Center else Arrangement.Start,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        clusters.forEach { cluster ->
            if (cluster.trailingPunct.isEmpty()) {
                RubyTokenColumn(
                    token = cluster.primary,
                    resolvedFamily = resolvedFamily,
                    fontSize = fontSize,
                    furiganaFontSize = furiganaFontSize,
                    color = color,
                    furiganaColor = furiganaColor,
                    highlightColor = highlightColor,
                    fontWeight = fontWeight,
                    modifier = Modifier.align(Alignment.Bottom),
                )
            } else {
                Row(
                    modifier = Modifier.align(Alignment.Bottom),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    RubyTokenColumn(
                        token = cluster.primary,
                        resolvedFamily = resolvedFamily,
                        fontSize = fontSize,
                        furiganaFontSize = furiganaFontSize,
                        color = color,
                        furiganaColor = furiganaColor,
                        highlightColor = highlightColor,
                        fontWeight = fontWeight,
                    )
                    cluster.trailingPunct.forEach { punct ->
                        RubyTokenColumn(
                            token = punct,
                            resolvedFamily = resolvedFamily,
                            fontSize = fontSize,
                            furiganaFontSize = furiganaFontSize,
                            color = color,
                            furiganaColor = furiganaColor,
                            highlightColor = highlightColor,
                            fontWeight = fontWeight,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RubyTokenColumn(
    token: FuriganaToken,
    resolvedFamily: FontFamily,
    fontSize: TextUnit,
    furiganaFontSize: TextUnit,
    color: Color,
    furiganaColor: Color,
    highlightColor: Color,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier,
) {
    val baseColor = if (token.highlighted) highlightColor else color
    val baseWeight = if (token.highlighted) FontWeight.Bold else fontWeight
    val tightPlatformStyle = remember {
        TextStyle(
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.Both,
            ),
        )
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        val reading = token.reading
        if (!reading.isNullOrEmpty()) {
            val tightSpacing = if (reading.length > token.base.length * 2) (-0.7).sp else (-0.4).sp
            Text(
                text = reading,
                color = if (token.highlighted) highlightColor.copy(alpha = 0.85f) else furiganaColor,
                fontFamily = resolvedFamily,
                fontSize = furiganaFontSize,
                letterSpacing = tightSpacing,
                lineHeight = (furiganaFontSize.value * 1.0f).sp,
                fontWeight = FontWeight.Medium,
                style = tightPlatformStyle,
                maxLines = 1,
            )
        }
        Text(
            text = token.base,
            color = baseColor,
            fontFamily = resolvedFamily,
            fontSize = fontSize,
            lineHeight = (fontSize.value * 1.08f).sp,
            fontWeight = baseWeight,
            style = tightPlatformStyle,
            maxLines = 1,
        )
    }
}
