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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactilePuckButton
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.CardDealContainer
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tabular
import app.kana.learn.ui.theme.tactileColors

/**
 * Duolingo-style Lesson prompt stage:
 * Live CastStageView speaker + speech bubble prompt above a >= 10:1 opaque StudyPlate glyph specimen.
 */
@Composable
internal fun LessonPromptStage(
    session: LessonSessionState,
    question: LessonQuestion,
    reaction: CastReaction,
    reactionKey: Int,
    furiganaRevealed: Boolean,
    slowMode: Boolean,
    onToggleSlow: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    onSpeedSwipe: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    CardDealContainer(cardKey = question.id, modifier = modifier.fillMaxSize()) {
        when (question.kind) {
            ExerciseKind.SPEED_SWIPE -> SpeedSwipeStage(session, question, onSpeedSwipe, Modifier.fillMaxSize())
            ExerciseKind.AUDIO_TO_GLYPH, ExerciseKind.JLPT_VOCAB_AUDIO -> AudioPromptStage(question, reaction, reactionKey, furiganaRevealed, slowMode, onToggleSlow, onPlayAudio, Modifier.fillMaxSize())
            ExerciseKind.JLPT_READING_PASSAGE -> ReadingPassageStage(question, furiganaRevealed, Modifier.fillMaxSize())
            ExerciseKind.GLYPH_TO_ROMAJI_TYPED -> TypedGlyphPromptStage(question, reaction, reactionKey, slowMode, onPlayAudio, Modifier.fillMaxSize())
            ExerciseKind.WORD_READING -> if (question.options.isEmpty()) {
                TypedGlyphPromptStage(question, reaction, reactionKey, slowMode, onPlayAudio, Modifier.fillMaxSize())
            } else {
                HeroGlyphStudyStage(question, reaction, reactionKey, furiganaRevealed, Modifier.fillMaxSize())
            }
            else -> HeroGlyphStudyStage(question, reaction, reactionKey, furiganaRevealed, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun CastPromptBanner(question: LessonQuestion, reaction: CastReaction, reactionKey: Int, bubbleRadius: Dp) {
    val palette = KanaThemeTokens.palette
    val speaker = CastMember.fromId(question.speakerId)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
        CastStageView(speaker, Modifier.size(KanaSpacing.castAvatarCompact), reaction, reactionKey, contentDescription = "${speaker.displayName} prompt guide")
        Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(bubbleRadius)).background(palette.elevatedL2).padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.smPlus)) {
            PromptHeaderTag(question.promptLabel, question.isReask, question.isSpiralReview)
        }
    }
}

@Composable
private fun HeroGlyphStudyStage(
    question: LessonQuestion,
    reaction: CastReaction,
    reactionKey: Int,
    furiganaRevealed: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val heroText = question.heroGlyph.trim()
    val isRomajiPrompt = question.kind == ExerciseKind.ROMAJI_TO_GLYPH || question.kind == ExerciseKind.CONTRAST_PAIR
    val isSingleGlyph = heroText.isNotEmpty() && heroText.length <= 2 && !isRomajiPrompt && question.kind != ExerciseKind.JLPT_GRAMMAR_CLOZE
    val isSentence = question.kind == ExerciseKind.JLPT_GRAMMAR_CLOZE || heroText.length > 8
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    StudyPlate(elevated = false, cornerRadius = KanaRadii.card, contentPadding = PaddingValues(KanaSpacing.md), modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            CastPromptBanner(question, reaction, reactionKey, innerRadius)
            Column(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                if (heroText.isBlank()) {
                    CastStageView(CastMember.POKO, Modifier.size(KanaSpacing.castAvatarHero), reaction, reactionKey, contentDescription = "Spot the odd character")
                } else {
                    when {
                        isSingleGlyph -> Box(
                            modifier = Modifier.clip(RoundedCornerShape(innerRadius)).background(palette.elevatedL2).padding(horizontal = KanaSpacing.section, vertical = KanaSpacing.lg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = heroText,
                                color = palette.inkPrimary,
                                style = (if (heroText.length == 1) KanaStudyGlyphType.heroXl else KanaStudyGlyphType.heroLg).copy(fontFamily = glyphFont),
                                textAlign = TextAlign.Center,
                            )
                        }
                        isRomajiPrompt -> Text(heroText, color = palette.inkPrimary, style = KanaStudyGlyphType.romajiHero.copy(fontFamily = ZenMaruFamily), textAlign = TextAlign.Center)
                        isSentence -> FuriganaText(heroText, showFurigana = furiganaRevealed, fontSize = KanaStudyGlyphType.sentencePrompt.fontSize, color = palette.inkPrimary, centerAligned = true)
                        else -> FuriganaText(
                            raw = heroText,
                            showFurigana = furiganaRevealed,
                            fontSize = if (heroText.length <= 4) KanaStudyGlyphType.wordLg.fontSize else KanaStudyGlyphType.preview.fontSize,
                            color = palette.inkPrimary,
                            fontWeight = FontWeight.Bold,
                            centerAligned = true,
                        )
                    }
                }
                if (furiganaRevealed && question.hintReading.isNotBlank()) {
                    Spacer(modifier = Modifier.height(KanaSpacing.md))
                    Box(modifier = Modifier.clip(CircleShape).background(palette.indigoSoft).padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.xs)) {
                        Text(question.hintReading, color = palette.indigo, style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold))
                    }
                }
                if (question.subPrompt.isNotBlank()) {
                    Spacer(modifier = Modifier.height(KanaSpacing.md))
                    Text(question.subPrompt, color = palette.inkSecondary, style = KanaType.subhead, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun TypedGlyphPromptStage(
    question: LessonQuestion,
    reaction: CastReaction,
    reactionKey: Int,
    slowMode: Boolean,
    onPlayAudio: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val isSingle = question.heroGlyph.length <= 2
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    StudyPlate(elevated = false, cornerRadius = KanaRadii.card, contentPadding = PaddingValues(KanaSpacing.md), modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            CastPromptBanner(question, reaction, reactionKey, innerRadius)
            Column(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(innerRadius))
                        .background(palette.elevatedL2)
                        .clickable(enabled = !question.audioKey.isNullOrBlank(), role = Role.Button) { question.audioKey?.let { onPlayAudio(it, slowMode) } }
                        .padding(horizontal = KanaSpacing.section, vertical = KanaSpacing.md),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(question.heroGlyph, color = palette.inkPrimary, style = (if (isSingle) KanaStudyGlyphType.hero else KanaStudyGlyphType.wordMd).copy(fontFamily = glyphFont), textAlign = TextAlign.Center)
                }
                if (question.subPrompt.isNotBlank()) {
                    Spacer(modifier = Modifier.height(KanaSpacing.smPlus))
                    Text(question.subPrompt, color = palette.inkSecondary, style = KanaType.subhead, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun AudioPromptStage(
    question: LessonQuestion,
    reaction: CastReaction,
    reactionKey: Int,
    furiganaRevealed: Boolean,
    slowMode: Boolean,
    onToggleSlow: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val slowInt = remember { MutableInteractionSource() }
    val slowPressed by slowInt.collectIsPressedAsState()
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    StudyPlate(elevated = false, cornerRadius = KanaRadii.card, contentPadding = PaddingValues(KanaSpacing.md), modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            CastPromptBanner(question, reaction, reactionKey, innerRadius)
            Column(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                TactilePuckButton(
                    onClick = { question.audioKey?.let { onPlayAudio(it, slowMode) } },
                    colors = palette.tactileColors(KanaButtonTone.BRAND_YUZU),
                    diameter = KanaSpacing.audioHeroOrbSize,
                    lipDepth = KanaSpacing.bevelLipPuck,
                ) { fg ->
                    Icon(KanaIcons.Speaker, "Play studio audio", tint = fg, modifier = Modifier.size(KanaSpacing.emblemTileSize))
                }
                Spacer(modifier = Modifier.height(KanaSpacing.md))
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = KanaSpacing.minTouchTarget)
                        .iosPressScale(pressed = slowPressed, reduceMotion = reduceMotion)
                        .clip(CircleShape)
                        .background(if (slowMode) palette.brandSoft else palette.elevatedL2)
                        .clickable(interactionSource = slowInt, indication = null, role = Role.Button, onClick = onToggleSlow)
                        .padding(horizontal = KanaSpacing.lg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (slowMode) "0.75x slow on" else "0.75x slow", color = if (slowMode) palette.brandInk else palette.inkSecondary, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold).tabular())
                }
                if (furiganaRevealed && question.hintReading.isNotBlank()) {
                    Spacer(modifier = Modifier.height(KanaSpacing.smPlus))
                    Text(question.hintReading, color = palette.indigo, style = KanaType.subhead.copy(fontWeight = FontWeight.Bold))
                }
                if (question.subPrompt.isNotBlank()) {
                    Spacer(modifier = Modifier.height(KanaSpacing.sm))
                    Text(question.subPrompt, color = palette.inkMuted, style = KanaType.subhead, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
