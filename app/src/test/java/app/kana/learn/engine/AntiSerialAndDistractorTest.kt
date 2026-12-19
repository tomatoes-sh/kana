package app.kana.learn.engine

import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.ScriptType
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AntiSerialAndDistractorTest {

    private val repo = TestFixtures.repo

    @Test
    fun repositoryLoadsAllCurriculumAssetsAndLookupMaps() {
        assertEquals(104, repo.kanaCatalog.hiragana.size)
        assertEquals(104, repo.kanaCatalog.katakana.size)
        assertEquals(208, repo.kanaById.size)
        assertEquals(208, repo.kanaByGlyph.size)
        assertEquals(52, repo.clusterById.size)
        assertEquals(71, repo.getGateCharsForScript(ScriptType.HIRAGANA).size)
        assertEquals(71, repo.getGateCharsForScript(ScriptType.KATAKANA).size)
        assertEquals(64, repo.jlptUnitById.size)
        assertEquals(493, repo.kanjiById.size)
        assertEquals(124, repo.grammarById.size)
        assertEquals(192, repo.vocabById.size)
        assertEquals(16, repo.passageById.size)
        assertEquals(5999, repo.coreCards.size)
        assertEquals(4, repo.companionById.size)
    }

    @Test
    fun antiSerialRepairsConsecutiveGojuonInputsWithoutAdjacency() {
        val vowels = listOf("h_a", "h_i", "h_u", "h_e", "h_o").map { repo.kanaById.getValue(it) }
        val fourRow = vowels.take(4)

        for (seed in 1..200) {
            val rng = Random(seed)
            val shuffled5 = AntiSerialShuffler.antiSerialShuffle(vowels, rng)
            assertFalse("5 vowels must not be ascending gojuon", AntiSerialShuffler.isAscendingGojuonOrder(shuffled5))
            assertFalse("5 vowels must not contain 3-run", AntiSerialShuffler.hasGojuonRun(shuffled5, 3))
            assertFalse("5 vowels must repair all |idxA-idxB|==1 pairs", AntiSerialShuffler.hasAdjacentGojuonPair(shuffled5))

            val shuffled4 = AntiSerialShuffler.antiSerialShuffle(fourRow, rng)
            assertFalse("4 consecutive items must repair all adjacent pairs", AntiSerialShuffler.hasAdjacentGojuonPair(shuffled4))
        }
    }

    @Test
    fun antiSerialInvariantsHoldAcross500GeneratedSessions() {
        val units = repo.kanaCatalog.pathUnits
        var checkedOptionLists = 0

        for (i in 0 until 500) {
            val rng = Random(10_000 + i)
            val session = if (i % 4 == 0) {
                SessionBuilders.buildDiagnosticSession(repo, rng)
            } else {
                val unit = units[i % units.size]
                SessionBuilders.buildKanaUnitSession(
                    unit = unit,
                    repo = repo,
                    masteryMap = emptyMap(),
                    confusions = emptyList(),
                    unlockedCharIds = unit.charIds.toSet(),
                    audioEnabled = true,
                    rng = rng,
                )
            }

            val seqChars = session.questions.mapNotNull { it.targetCharId?.let(repo.kanaById::get) }
            if (seqChars.size >= 3) {
                assertFalse("Session $i sequence must never be ascending gojuon", AntiSerialShuffler.isAscendingGojuonOrder(seqChars))
                assertFalse("Session $i sequence must never have a 3-item gojuon run", AntiSerialShuffler.hasGojuonRun(seqChars, 3))
            }

            for (q in session.questions) {
                if (q.options.size == 4 && q.kind != ExerciseKind.ODD_ONE_OUT) {
                    val optChars = q.options.mapNotNull { it.glyphId?.let(repo.kanaById::get) }
                    if (optChars.size == 4) {
                        checkedOptionLists += 1
                        assertFalse("4-option list in session $i must not be gojuon order", AntiSerialShuffler.isAscendingGojuonOrder(optChars))
                        assertFalse("4-option list in session $i must not have 3-run", AntiSerialShuffler.hasGojuonRun(optChars, 3))
                        assertFalse("4-option list in session $i must avoid adjacent gojuon indices", AntiSerialShuffler.hasAdjacentGojuonPair(optChars))
                    }
                }
            }
        }
        assertTrue("Verified hundreds of 4-option lists", checkedOptionLists >= 1500)
    }

    @Test
    fun kanaDistractorsDrawFromConfusionClusterAndConfusableWith() {
        val nu = repo.kanaById.getValue("h_nu")
        val clusterAndSeeded = (nu.confusableWith + repo.clusterById.getValue(nu.clusterId).charIds).toSet()
        val opts = DistractorEngine.buildKanaDistractorOptions(nu, repo, count = 4, rng = Random(42))
        assertEquals(4, opts.size)
        assertTrue("Options must contain target", opts.any { it.id == nu.id })
        assertEquals("Options must have 4 unique romaji", 4, opts.map { it.romaji }.toSet().size)
        val distractors = opts.filter { it.id != nu.id }
        assertTrue(
            "All distractors for ぬ should come from its lookalike/cluster set",
            distractors.all { it.id in clusterAndSeeded },
        )
    }

    @Test
    fun jlptPosNormalizationCoversAllStrictBuckets() {
        assertEquals(CanonicalPos.NOUN, DistractorEngine.normalizePos("Noun"))
        assertEquals(CanonicalPos.NOUN, DistractorEngine.normalizePos("Verbal Noun"))
        assertEquals(CanonicalPos.PRONOUN, DistractorEngine.normalizePos("Pronoun"))
        assertEquals(CanonicalPos.NUMBER, DistractorEngine.normalizePos("Number"))
        assertEquals(CanonicalPos.TIME, DistractorEngine.normalizePos("Time"))
        assertEquals(CanonicalPos.VERB, DistractorEngine.normalizePos("Verb"))
        assertEquals(CanonicalPos.I_ADJECTIVE, DistractorEngine.normalizePos("Adjective"))
        assertEquals(CanonicalPos.I_ADJECTIVE, DistractorEngine.normalizePos("i-Adjective"))
        assertEquals(CanonicalPos.NA_ADJECTIVE, DistractorEngine.normalizePos("Na-adjective"))
        assertEquals(CanonicalPos.NA_ADJECTIVE, DistractorEngine.normalizePos("Adjectival Noun"))
        assertEquals(CanonicalPos.EXPRESSION, DistractorEngine.normalizePos("Adverb"))
        assertEquals(CanonicalPos.EXPRESSION, DistractorEngine.normalizePos("Interjection"))
    }

    @Test
    fun jlptVocabDistractorsStrictlyEnforceLevelAndPosIsolation() {
        val rng = Random(77)
        for (vocab in repo.jlptBundle.vocab) {
            val distractors = DistractorEngine.buildJlptVocabDistractors(vocab, repo, count = 3, rng = rng)
            assertEquals("Must return 3 distractors for ${vocab.id}", 3, distractors.size)
            val expectedPos = DistractorEngine.inferPos(vocab)
            for (d in distractors) {
                assertEquals(
                    "NEVER leak across JLPT levels (${vocab.id} is ${vocab.level}, got ${d.id} ${d.level})",
                    vocab.level,
                    d.level,
                )
                assertEquals(
                    "Tier 1 must preserve exact inferred POS for ${vocab.id} (${vocab.pos} -> $expectedPos)",
                    expectedPos,
                    DistractorEngine.inferPos(d),
                )
            }
        }
    }

    @Test
    fun all64JlptUnitsBuildValidSessionsAndKindAwareHomePreviews() {
        val rng = Random(99)
        assertEquals(64, repo.jlptBundle.units.size)
        for (unit in repo.jlptBundle.units) {
            val session = SessionBuilders.buildJlptUnitSession(unit, repo, rng = rng)
            assertTrue("Unit ${unit.id} must have 8-14 questions (got ${session.questions.size})", session.questions.size in 8..14)
            for (q in session.questions) {
                when (q.kind) {
                    ExerciseKind.STUDY_INTRO -> {
                        assertTrue("STUDY_INTRO ${q.id} must have Got it option", q.options.any { it.id == q.correctOptionId })
                    }
                    ExerciseKind.PAIR_MATCH_4X2 -> {
                        assertEquals("PAIR_MATCH_4X2 ${q.id} must have 4 matchPairs", 4, q.matchPairs.size)
                    }
                    ExerciseKind.SENTENCE_BUILD -> {
                        assertTrue("SENTENCE_BUILD ${q.id} must have >= 3 tiles", q.sentenceTiles.size >= 3)
                        assertEquals(q.expectedTileOrder.sorted(), q.sentenceTiles.sorted())
                    }
                    else -> {
                        assertTrue("Question ${q.id} in ${unit.id} must have options", q.options.size >= 3)
                        assertTrue("Question ${q.id} must include correctOptionId", q.options.any { it.id == q.correctOptionId })
                    }
                }
            }
            val previews = SessionBuilders.buildHomePreviewItems(unit, repo)
            assertTrue("Unit ${unit.id} must produce preview chips", previews.isNotEmpty())
            if (unit.kind == "kanji") {
                val unitKanjiGlyphs = unit.kanjiIds.mapNotNull { repo.kanjiById[it]?.kanji }.toSet()
                assertTrue("Kanji unit previews show unit kanji", previews.all { it.glyph in unitKanjiGlyphs })
            } else if (unit.kind == "grammar") {
                val unitPatterns = unit.grammarIds.mapNotNull { repo.grammarById[it]?.pattern }.toSet()
                assertTrue("Grammar unit previews show unit patterns", previews.all { it.glyph in unitPatterns })
            }
        }
    }
}
