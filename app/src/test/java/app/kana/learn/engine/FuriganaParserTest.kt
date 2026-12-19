package app.kana.learn.engine

import app.kana.learn.data.CurriculumRepository
import app.kana.learn.ui.components.extractReadingFromRuby
import app.kana.learn.ui.components.parseFuriganaTokens
import app.kana.learn.ui.components.stripFuriganaTags
import app.kana.learn.ui.lesson.buildInlineKanjiRuby
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FuriganaParserTest {

    @Test
    fun core2k6kSentenceWithBoldAndSpaceRubyParsesCleanlyWithoutStrayBracketsOrOrphanPeriod() {
        val raw = "<b>それ</b>はとってもいい 話[はなし]だ。"
        val tokens = parseFuriganaTokens(raw)

        assertTrue("No token base may contain brackets", tokens.none { it.base.contains("[") || it.base.contains("]") })
        assertTrue("No token reading may contain brackets", tokens.none { it.reading?.contains("[") == true || it.reading?.contains("]") == true })

        val hanashi = tokens.firstOrNull { it.base == "話" }
        assertEquals("はなし", hanashi?.reading)
        assertTrue("それ must be highlighted", tokens.take(2).all { it.highlighted })
        assertEquals("そ", tokens[0].base)
        assertEquals("れ", tokens[1].base)

        // Kinsoku: closing period attaches to previous plain token ("だ。") and never stands alone
        assertEquals("だ。", tokens.last().base)
        assertFalse("Period must not be an orphan standalone token", tokens.any { it.base == "。" })
    }

    @Test
    fun core2k6kBoldWrappedRubyParsesWithoutLeadingGap() {
        val raw = "それを<b> 一[ひと]つ</b>ください。"
        val tokens = parseFuriganaTokens(raw)

        val ichi = tokens.firstOrNull { it.base == "一" }
        assertEquals("ひと", ichi?.reading)
        assertEquals(true, ichi?.highlighted)
        assertEquals("い。", tokens.last().base)
        assertEquals("それを一つください。", stripFuriganaTags(raw))
    }

    @Test
    fun unspacedInlineKanjiRubyAlignsStrictlyOverKanjiRun() {
        val raw = "お兄[にい]さんは今日[きょう]来[き]た。"
        val tokens = parseFuriganaTokens(raw)

        assertEquals("お", tokens[0].base)
        assertEquals(null, tokens[0].reading)
        assertEquals("兄", tokens[1].base)
        assertEquals("にい", tokens[1].reading)
        assertTrue(tokens.any { it.base == "今日" && it.reading == "きょう" })
        assertTrue(tokens.any { it.base == "来" && it.reading == "き" })
        assertEquals("た。", tokens.last().base)
    }

    @Test
    fun extractReadingFromRubyReturnsPureKanaAndPreservesKanjiSeparators() {
        assertEquals("ひとつ", extractReadingFromRuby("一[ひと]つ"))
        assertEquals("いちからはじめましょう。", extractReadingFromRuby("<b> 一[いち]</b>から 始[はじ]めましょう。"))
        assertEquals("ニチ · ひ", extractReadingFromRuby("ニチ · ひ"))
    }

    @Test
    fun buildInlineKanjiRubyIsIdempotentOnAlreadyBracketedInput() {
        val ex = "<b>それ</b>はとってもいい話だ。"
        val rd = "<b>それ</b>はとってもいい 話[はなし]だ。"
        val out = buildInlineKanjiRuby(ex, rd)
        assertEquals(rd, out)
        val tokens = parseFuriganaTokens(out)
        assertTrue(tokens.none { it.base.contains("[") || it.base.contains("]") })
        assertEquals("はなし", tokens.firstOrNull { it.base == "話" }?.reading)
    }

    @Test
    fun kanjiFollowedBySameInitialKanaAnchorAlignsCleanly() {
        val jp = "八時に電車で会社へ行きます。"
        val kana = "はちじにでんしゃでかいしゃへいきます。"
        val ruby = buildInlineKanjiRuby(jp, kana)
        val tokens = parseFuriganaTokens(ruby)

        assertEquals("はちじ", tokens.firstOrNull { it.base == "八時" }?.reading)
        assertEquals("でんしゃ", tokens.firstOrNull { it.base == "電車" }?.reading)
        assertEquals("かいしゃ", tokens.firstOrNull { it.base == "会社" }?.reading)
        assertEquals("い", tokens.firstOrNull { it.base == "行" }?.reading)
        assertTrue(tokens.none { it.base.contains("[") || it.base.contains("]") })
    }

    @Test
    fun allReadingPassagesAndGrammarExamplesAlignWithoutStrayBracketsOrEmptyKanji() {
        val curriculumDir = listOf(File("src/main/assets/curriculum"), File("app/src/main/assets/curriculum"))
            .first { it.isDirectory }
        val repo = CurriculumRepository.fromDirectory(curriculumDir)
        val offenders = mutableListOf<String>()

        repo.jlptBundle.passages.forEach { p ->
            p.lines.forEach { line ->
                val ruby = buildInlineKanjiRuby(line.jp, line.kana)
                val tokens = parseFuriganaTokens(ruby)
                if (tokens.any { it.base.contains("[") || it.base.contains("]") || it.reading?.contains("[") == true }) {
                    offenders += "passage:${p.id}:${line.jp}"
                }
            }
        }
        repo.jlptBundle.grammar.forEach { g ->
            g.examples.forEach { ex ->
                val ruby = buildInlineKanjiRuby(ex.jp, ex.kana)
                val tokens = parseFuriganaTokens(ruby)
                if (tokens.any { it.base.contains("[") || it.base.contains("]") || it.reading?.contains("[") == true }) {
                    offenders += "grammar:${g.id}:${ex.jp}"
                }
            }
        }
        assertEquals("Broken ruby in curriculum: $offenders", emptyList<String>(), offenders)
    }
}
