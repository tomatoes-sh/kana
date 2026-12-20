package app.kana.learn

import app.kana.learn.engine.AntiSerialShuffler
import app.kana.learn.engine.FocusAction
import app.kana.learn.engine.JlptSessionBuilder
import app.kana.learn.engine.KanaSessionBuilder
import app.kana.learn.engine.SmartStudyPlanner
import app.kana.learn.engine.TestFixtures
import app.kana.learn.model.CompanionId
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartLearningAndCopyAuditTest {

    private val repo = TestFixtures.repo

    /** Full 22/22 banned AI copy check from production-app-design + robotic prompt checks. */
    private val bannedSubstrings = listOf(
        "unlock",
        "elevate",
        "seamless",
        "supercharge",
        "effortlessly",
        "revolutionize",
        "your all-in-one",
        "welcome to",
        "oops!",
        "something went wrong",
        "click here",
        "dive in",
        "next level",
        "get started",
        "ai-powered",
        "ready to crush",
        "you're doing amazing",
        "limited time offer",
        "priority 24/7",
        "loading...",
        "user 1",
        "john doe",
        "encode this",
        "got it ->",
        "spiral review:",
    )

    private val bannedWordRegex = Regex("\\b(submit|alex)\\b", RegexOption.IGNORE_CASE)

    private fun assertHumanCopyClean(context: String, text: String) {
        val lower = text.lowercase()
        assertFalse("Em dash found in $context: $text", text.contains('\u2014'))
        assertFalse("En dash found in $context: $text", text.contains('\u2013'))
        assertFalse("ASCII arrow '->' found in $context: $text", text.contains("->"))
        assertFalse("Mid-sentence capital bug in $context: $text", text.contains("opens In ") || text.contains("opens Tomorrow"))
        assertFalse("Banned word found in $context: $text", bannedWordRegex.containsMatchIn(text))
        bannedSubstrings.forEach { banned ->
            assertFalse("Banned phrase '$banned' found in $context: $text", lower.contains(banned))
        }
    }

    @Test
    fun allFiveCastVoicesLoadWithDistinctHumanLinesAndCanonicalStickers() {
        val expectedIds = setOf("hachi", "rei", "mina", "kenji", "poko")
        assertEquals(expectedIds, repo.companionById.keys)

        // Legacy compatibility checks
        assertEquals("hachi", repo.resolveCompanion("koala").id)
        assertEquals("hachi", repo.resolveCompanion("shiba").id)
        assertEquals("poko", repo.resolveCompanion("tanuki").id)
        assertEquals("rei", repo.resolveCompanion("cat").id)
        assertEquals("rei", repo.resolveCompanion("mikan").id)
        assertEquals("mina", repo.resolveCompanion("mina").id)
        assertEquals("kenji", repo.resolveCompanion("kenji").id)
        assertEquals(5, CompanionId.entries.size)

        // Verify Rei and Poko share 0 identical correctNotes
        val reiNotes = repo.resolveCompanion("rei").voice.correctNotes.toSet()
        val pokoNotes = repo.resolveCompanion("poko").voice.correctNotes.toSet()
        assertTrue("Rei and Poko correctNotes must be distinct", reiNotes.intersect(pokoNotes).isEmpty())

        repo.companions.forEach { profile ->
            val allLines = buildList {
                add(profile.name)
                add(profile.role)
                add(profile.tagline)
                add(profile.personality)
                addAll(profile.voice.greetings.dueWaiting)
                addAll(profile.voice.greetings.queueClear)
                addAll(profile.voice.greetings.returningStreak)
                addAll(profile.voice.greetings.freshStart)
                addAll(profile.voice.pathQuips)
                addAll(profile.voice.correctNotes)
                addAll(profile.voice.missLeadins)
                addAll(profile.voice.finishQuips.strong)
                addAll(profile.voice.finishQuips.steady)
                addAll(profile.voice.finishQuips.rough)
                addAll(profile.voice.studyTips)
            }
            assertTrue("${profile.id} should have rich voice lines", allLines.size >= 35)
            allLines.forEach { line ->
                assertHumanCopyClean("companion:${profile.id}", line)
                assertFalse("Stiff 'Let us' non-contraction in ${profile.id}: $line", line.contains("Let us "))
                if (profile.id == "rei" || profile.id == "poko") {
                    assertFalse("Deadpan/unhurried cast ${profile.id} must have 0 exclamation marks: $line", line.contains('!'))
                }
            }
        }
    }

    @Test
    fun kanaAndJlptSessionsRotateCastSpeakersAndUseCleanHumanCopy() {
        val validSpeakers = setOf("hachi", "rei", "mina", "kenji", "poko")
        val unlockedHiragana = repo.kanaCatalog.hiragana.filter { it.stage == "A" }.map { it.id }.toSet()

        val kanaUnit = repo.kanaCatalog.pathUnits.first()
        val kanaSession = KanaSessionBuilder.buildUnitSession(
            unit = kanaUnit,
            repo = repo,
            masteryMap = emptyMap(),
            confusions = emptyList(),
            unlockedCharIds = unlockedHiragana,
            audioEnabled = true,
            rng = Random(42),
        )
        assertHumanCopyClean("kanaSession.title", kanaSession.title)
        assertHumanCopyClean("kanaSession.subtitle", kanaSession.subtitle)
        val kanaSpeakers = kanaSession.questions.map { it.speakerId }.toSet()
        assertTrue("Kana speakers must be valid cast IDs: $kanaSpeakers", validSpeakers.containsAll(kanaSpeakers))
        assertTrue("Kana unit should rotate >= 2 cast speakers, got $kanaSpeakers", kanaSpeakers.size >= 2)
        kanaSession.questions.forEach { q ->
            assertHumanCopyClean("kanaQ:${q.id}:prompt", q.promptLabel)
            assertHumanCopyClean("kanaQ:${q.id}:intro", q.introHookLabel)
            q.options.forEach { opt -> assertHumanCopyClean("kanaQ:${q.id}:opt", opt.primaryText) }
        }

        // Verify Hachi speaks on N5 vocab + all 4 JLPT unit kinds have clean copy
        val n5VocabUnit = repo.jlptBundle.units.first { it.level == "N5" && it.kind == "vocab" }
        val n5Session = JlptSessionBuilder.buildUnitSession(n5VocabUnit, repo, audioEnabled = true, rng = Random(11))
        assertTrue("Hachi must appear on N5 vocab unit", n5Session.questions.any { it.speakerId == "hachi" })

        listOf("vocab", "kanji", "grammar", "reading").forEach { kind ->
            val unit = repo.jlptBundle.units.first { it.kind == kind }
            val session = JlptSessionBuilder.buildUnitSession(
                unit = unit,
                repo = repo,
                audioEnabled = true,
                spiralReviewItemIds = repo.vocabByLevel[unit.level].orEmpty().take(3).map { it.id },
                rng = Random(99),
            )
            val speakers = session.questions.map { it.speakerId }.toSet()
            assertTrue("JLPT $kind speakers must be valid: $speakers", validSpeakers.containsAll(speakers))
            session.questions.forEach { q ->
                assertHumanCopyClean("jlpt:$kind:prompt", q.promptLabel)
                assertHumanCopyClean("jlpt:$kind:intro", q.introHookLabel)
                q.options.forEach { opt -> assertHumanCopyClean("jlpt:$kind:opt", opt.primaryText) }
            }
        }
    }

    @Test
    fun empiricalConfusionsFilterCrossScriptAndSameRomajiAndPreserveAntiSerialOrder() {
        val unlockedHiragana = repo.kanaCatalog.hiragana.filter { it.stage == "A" }.map { it.id }.toSet()
        val unit = repo.kanaCatalog.pathUnits.first { it.script == "hiragana" && "h_nu" !in it.charIds && "h_wa" !in it.charIds }
        val confusions = listOf(
            // Cross-script / same-romaji confusion MUST be filtered out of a pure Hiragana unit!
            ConfusionEntry(shownId = "h_shi", pickedId = "k_shi", count = 9, lastAt = 1_700_000_000_000L),
            ConfusionEntry(shownId = "h_he", pickedId = "k_he", count = 7, lastAt = 1_700_000_000_000L),
            // Valid same-script distinct-romaji confusions MUST be injected
            ConfusionEntry(shownId = "h_nu", pickedId = "h_me", count = 4, lastAt = 1_700_000_000_000L),
            ConfusionEntry(shownId = "h_wa", pickedId = "h_re", count = 3, lastAt = 1_700_000_000_000L),
        )

        for (seed in 1..25) {
            val session = KanaSessionBuilder.buildUnitSession(
                unit = unit,
                repo = repo,
                masteryMap = emptyMap(),
                confusions = confusions,
                unlockedCharIds = unlockedHiragana,
                audioEnabled = true,
                rng = Random(seed),
            )

            // Zero Katakana options leaked into Hiragana unit
            session.questions.forEach { q ->
                q.options.mapNotNull { it.glyphId?.let(repo.kanaById::get) }.forEach { optChar ->
                    assertEquals("Katakana leaked into Hiragana unit on seed $seed", "hiragana", optChar.script)
                }
            }

            val contrastTrap = session.questions.firstOrNull { q ->
                q.kind == ExerciseKind.CONTRAST_PAIR &&
                    q.targetCharId == "h_nu" &&
                    q.options.any { it.glyphId == "h_me" }
            }
            assertNotNull("Expected empirical ぬ vs め CONTRAST_PAIR trap on seed $seed", contrastTrap)
            assertEquals("poko", contrastTrap?.speakerId)

            val nuIndices = session.questions.mapIndexedNotNull { idx, q ->
                if (q.targetCharId == "h_nu" && q.kind != ExerciseKind.STUDY_INTRO) idx else null
            }
            assertTrue("Expected delayed Step 2 recall check for ぬ on seed $seed", nuIndices.size >= 2)
            assertTrue("Expected >= 3 slot gap for ぬ on seed $seed", nuIndices.last() - nuIndices.first() >= 3)

            val charSeq = session.questions.mapNotNull { it.targetCharId?.let(repo.kanaById::get) }
            assertFalse("Gojuon 3-run survived repair on seed $seed", AntiSerialShuffler.hasGojuonRun(charSeq, 3))
        }
    }

    @Test
    fun smartStudyPlannerPrioritiesAndModeTruthfulFsrsGraduation() {
        val confusions = listOf(
            ConfusionEntry(shownId = "h_nu", pickedId = "h_me", count = 4, lastAt = 1_700_000_000_000L),
        )

        val reviewFirst = SmartStudyPlanner.buildDailyFocusPlan(
            dueKanaCount = 6,
            dueDeckCount = 9,
            leechCharIds = listOf("h_nu"),
            confusions = confusions,
            nextUnitNumber = 2,
            nextUnitTitle = "Loop & tail traps",
            estimatedMinutes = 3,
            repo = repo,
        )
        assertEquals(FocusAction.REVIEW_FIRST, reviewFirst.action)
        assertEquals("Start reviews", reviewFirst.ctaLabel)
        assertHumanCopyClean("reviewFirst.headline", reviewFirst.headline)
        assertHumanCopyClean("reviewFirst.rationale", reviewFirst.rationale)

        val tameLeech = SmartStudyPlanner.buildDailyFocusPlan(
            dueKanaCount = 3,
            dueDeckCount = 2,
            leechCharIds = listOf("h_nu"),
            confusions = confusions,
            nextUnitNumber = 2,
            nextUnitTitle = "Loop & tail traps",
            estimatedMinutes = 3,
            repo = repo,
        )
        assertEquals(FocusAction.TAME_LEECH, tameLeech.action)
        assertTrue(tameLeech.headline.contains("ぬ") && tameLeech.headline.contains("め"))
        assertEquals("Practice mix-ups", tameLeech.ctaLabel)
        assertHumanCopyClean("tameLeech.rationale", tameLeech.rationale)

        val nextUnit = SmartStudyPlanner.buildDailyFocusPlan(
            dueKanaCount = 2,
            dueDeckCount = 0,
            leechCharIds = emptyList(),
            confusions = confusions,
            nextUnitNumber = 3,
            nextUnitTitle = "Open & closed loops",
            estimatedMinutes = 4,
            repo = repo,
        )
        assertEquals(FocusAction.NEXT_UNIT, nextUnit.action)
        assertEquals("Start Unit 3", nextUnit.ctaLabel)
        assertTrue(nextUnit.rationale.contains("ぬ") && nextUnit.rationale.contains("め"))
        assertHumanCopyClean("nextUnit.rationale", nextUnit.rationale)

        // 1. JLPT_UNIT enrolls bidirectional siblings & reports truthful "Today" check
        val jlptSession = LessonSessionState(
            mode = LessonMode.JLPT_UNIT,
            title = "Conbini essentials",
            subtitle = "Everyday requests",
            correctCount = 10,
            wrongCount = 0,
            responseTimesMs = listOf(1400L, 1800L, 2100L),
            enrolledCardLabels = listOf("水" to "water", "お茶" to "tea", "ください" to "please give me"),
        )
        val jlptGrad = SmartStudyPlanner.buildGraduationSummary(jlptSession, repo, confusions)
        assertEquals(6, jlptGrad.newlyQueuedCount)
        assertEquals(100, jlptGrad.accuracyPct)
        assertEquals("1.8s", jlptGrad.medianSecondsLabel)
        assertEquals("Today", jlptGrad.nextCheckLabel)
        assertHumanCopyClean("jlptGrad.note", jlptGrad.graduationNote)

        // 2. KANA_UNIT with misses -> enrolls siblings & reports "In 10m"
        val mockKanaQs = listOf("h_nu", "h_me").map { cid ->
            LessonQuestion(id = cid, kind = ExerciseKind.CONTRAST_PAIR, promptLabel = "Which?", heroGlyph = "nu", correctOptionId = cid, targetCharId = cid)
        }
        val kanaMissGrad = SmartStudyPlanner.buildGraduationSummary(
            LessonSessionState(mode = LessonMode.KANA_UNIT, title = "Unit 1", subtitle = "Loops", questions = mockKanaQs, correctCount = 7, wrongCount = 2),
            repo,
            confusions,
        )
        assertEquals(4, kanaMissGrad.newlyQueuedCount)
        assertEquals("In 10m", kanaMissGrad.nextCheckLabel)
        assertHumanCopyClean("kanaMissGrad.note", kanaMissGrad.graduationNote)

        // 3. Non-enrolling modes (SPEED_ROUND, DIAGNOSTIC, LEECH_DRILL, KATAKANA_GATE) MUST report 0 newly queued cards!
        listOf(LessonMode.SPEED_ROUND, LessonMode.DIAGNOSTIC, LessonMode.LEECH_DRILL, LessonMode.KATAKANA_GATE).forEach { mode ->
            val nonEnrolling = LessonSessionState(
                mode = mode,
                title = mode.name,
                subtitle = "",
                questions = mockKanaQs,
                correctCount = 24,
                wrongCount = 0,
                responseTimesMs = listOf(1200L, 1500L),
                gatePassed = true,
            )
            val grad = SmartStudyPlanner.buildGraduationSummary(nonEnrolling, repo, confusions)
            assertEquals("Non-enrolling mode $mode must report 0 newly queued cards", 0, grad.newlyQueuedCount)
            assertEquals("Ready now", grad.nextCheckLabel)
            assertHumanCopyClean("grad:$mode", grad.graduationNote)
        }
    }
}
