package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.art.LookalikeHookArtForGlyph
import app.kana.learn.ui.art.lookalikeClusterForGlyph
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.LookalikeStrokeCanvas
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.components.TactileOptionKeycap
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tactileColors

/**
 * Kana-only Socratic lookalike reveal sheet:
 * Step 1: 2-option distinguishing feature probe BEFORE revealing the answer.
 * Step 2: Side-by-side large glyph reveal ("You picked X. This was Y.") + visual cue.
 * Step 3 (after 3 daily misses): User-written personal mnemonic prompt (never AI-generated).
 */
@Composable
fun SocraticRevealSheet(
    session: LessonSessionState,
    question: LessonQuestion,
    slowMode: Boolean,
    onAnswerSocratic: (pickedCorrectFeature: Boolean) -> Unit,
    onContinue: () -> Unit,
    onMnemonicDraftChange: (String) -> Unit,
    onSaveMnemonic: (charId: String, note: String) -> Unit,
    onSkipMnemonic: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val innerRadius = KanaRadii.concentric(KanaRadii.sheet, KanaSpacing.lg)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.reduceMotionDarkenTarget.copy(alpha = KanaAlphas.modalScrim)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        StudyPlate(
            elevated = false,
            cornerRadius = KanaRadii.sheet,
            borderColor = Color.Transparent,
            contentPadding = PaddingValues(KanaSpacing.lg),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(KanaSpacing.smPlus),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
            ) {
                IosSheetGrabber(verticalPadding = KanaSpacing.xs)
                when (session.phase) {
                    AnswerPhase.SOCRATIC_PROBE -> SocraticProbeBody(question, innerRadius, onAnswerSocratic)
                    AnswerPhase.MNEMONIC_PROMPT -> MnemonicPromptBody(session, question, innerRadius, onMnemonicDraftChange, onSaveMnemonic, onSkipMnemonic)
                    else -> RevealedKanaLookalikeBody(session, question, slowMode, innerRadius, onContinue, onPlayAudio)
                }
            }
        }
    }
}

@Composable
private fun SocraticProbeBody(question: LessonQuestion, innerRadius: Dp, onAnswerSocratic: (Boolean) -> Unit) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val probe = question.socraticProbe ?: return
    val speaker = CastMember.fromId(question.speakerId)
    val ordered = remember(question.id, probe.correctOption, probe.distractorOption) {
        if ((question.id.hashCode() and 1) == 0) {
            listOf(probe.correctOption to true, probe.distractorOption to false)
        } else {
            listOf(probe.distractorOption to false, probe.correctOption to true)
        }
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
        AdaptiveAccessibilityRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalSpacing = KanaSpacing.md,
            verticalSpacing = KanaSpacing.sm,
            leadingContent = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(innerRadius))
                            .background(palette.elevatedL2)
                            .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.sm),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = question.explainJp.ifBlank { question.heroGlyph },
                            color = palette.inkPrimary,
                            style = KanaStudyGlyphType.wordLg.copy(fontFamily = glyphFont),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                        Text("Look closely first", color = palette.brandInk, style = KanaType.footnote, modifier = Modifier.semantics { heading() })
                        Text(probe.question, color = palette.inkPrimary, style = KanaType.headline)
                    }
                }
            },
            trailingContent = {
                CastStageView(
                    member = speaker,
                    reaction = CastReaction.MISS,
                    modifier = Modifier.size(KanaSpacing.castAvatarCompact),
                    contentDescription = "${speaker.displayName} asking a hint question",
                )
            },
        )

        ordered.forEach { (label, isCorrectFeature) ->
            TactileOptionKeycap(
                onClick = { onAnswerSocratic(isCorrectFeature) },
                colors = palette.tactileColors(KanaButtonTone.SURFACE_ELEVATED),
                cornerRadius = innerRadius,
                lipDepth = KanaSpacing.bevelLipKeycap,
                minHeight = KanaSpacing.topHeaderBarHeight,
                contentPadding = PaddingValues(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
                modifier = Modifier.fillMaxWidth(),
            ) { fg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
                ) {
                    Text(label, color = fg, style = KanaType.body, textAlign = TextAlign.Start, modifier = Modifier.weight(1f))
                    Icon(KanaIcons.ChevronRight, null, tint = palette.inkMuted, modifier = Modifier.size(KanaSpacing.iconSm))
                }
            }
        }
    }
}

@Composable
private fun RevealedKanaLookalikeBody(
    session: LessonSessionState,
    question: LessonQuestion,
    slowMode: Boolean,
    innerRadius: Dp,
    onContinue: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val expected = cleanSocraticPunctuation(question.explainJp.ifBlank { question.heroGlyph })
    val picked = session.pickedCharGlyph?.let(::cleanSocraticPunctuation)
    val canShowStrokeCanvas = question.isKanaLookalike && !picked.isNullOrBlank() && picked.length <= 2 && expected.length <= 2 && picked != expected
    val hookCluster = remember(expected, picked, question.isKanaLookalike) {
        if (!question.isKanaLookalike) null else lookalikeClusterForGlyph(expected) ?: picked?.let(::lookalikeClusterForGlyph)
    }
    val pickedReading = remember(question.options, session.selectedOptionId, picked) {
        val opt = question.options.firstOrNull { it.id == session.selectedOptionId }
        val raw = opt?.subText?.ifBlank { opt.primaryText }.orEmpty()
        if (raw.isNotBlank() && raw != picked) raw else ""
    }
    val readingAns = cleanSocraticPunctuation(question.explainReading.ifBlank { question.explainEn.ifBlank { expected } })
    val headline = when {
        canShowStrokeCanvas -> "You picked $picked. This was $expected."
        session.typedInput.isNotBlank() -> "You typed \"${cleanSocraticPunctuation(session.typedInput)}\". Answer: $readingAns."
        else -> "Answer: $expected ($readingAns)."
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(headline, color = palette.inkPrimary, style = KanaType.headline, modifier = Modifier.weight(1f).padding(end = KanaSpacing.sm).semantics { heading() })
            question.audioKey?.takeIf { it.isNotBlank() }?.let { key ->
                val audioInt = remember { MutableInteractionSource() }
                val audioPressed by audioInt.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .size(KanaSpacing.minTouchTarget)
                        .iosPressScale(pressed = audioPressed, reduceMotion = reduceMotion)
                        .clip(CircleShape)
                        .background(palette.brandSoft)
                        .clickable(interactionSource = audioInt, indication = null, role = Role.Button) { onPlayAudio(key, slowMode) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KanaIcons.Speaker, "Play answer audio", tint = palette.brandInk, modifier = Modifier.size(KanaSpacing.inlineIconSize))
                }
            }
        }

        if (canShowStrokeCanvas) {
            val chosenGlyph = picked.orEmpty()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
                LookalikeTagPill(if (pickedReading.isNotBlank()) "You picked $chosenGlyph ($pickedReading)" else "You picked $chosenGlyph", palette.ankiLearnRedSoft, palette.ankiLearnRed, Modifier.weight(1f))
                LookalikeTagPill(if (question.explainReading.isNotBlank()) "This was $expected (${question.explainReading})" else "This was $expected", palette.matchaSoft, palette.matcha, Modifier.weight(1f))
            }
            LookalikeStrokeCanvas(
                leftGlyph = chosenGlyph,
                rightGlyph = expected,
                accentLeft = palette.ankiLearnRed,
                accentRight = palette.matcha,
                highlightCue = "",
                height = KanaSpacing.strokeCanvasHeight,
                cornerRadius = innerRadius,
            )
        }

        if (hookCluster != null) {
            LookalikeHookArtForGlyph(
                glyph = expected,
                compact = true,
                cornerRadius = innerRadius,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        val cue = question.socraticProbe?.visualCue?.ifBlank { null } ?: question.nuanceNote.ifBlank { null } ?: question.explainNote.ifBlank { null }
        if (cue != null) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(innerRadius)).background(palette.elevatedL2).padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.smPlus),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
            ) {
                CastStageView(CastMember.POKO, Modifier.size(KanaSpacing.minTouchTarget), CastReaction.IDLE, contentDescription = "Poko visual hint")
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                    Text("What to look for", color = palette.ankiNewBlue, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold))
                    Text(cue, color = palette.inkPrimary, style = KanaType.subhead)
                }
            }
        }
        TactileBevelTextButton("Continue", onContinue, Modifier.fillMaxWidth(), KanaButtonTone.BRAND_YUZU, cornerRadius = innerRadius)
    }
}
