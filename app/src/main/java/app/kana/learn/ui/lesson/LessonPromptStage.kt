package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.art.AnimalMood
import app.kana.learn.ui.art.MarkerAnimal
import app.kana.learn.ui.art.MarkerAnimalRig
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.CardDealContainer
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*

/**
 * Main prompt stage wrapped in CardDealContainer.
 * Zero spoilers: hides question.hintReading unless furiganaRevealed is true, never draws
 * an empty hero glyph box when heroGlyph is blank (ODD_ONE_OUT), and removes OutlinedTextField
 * on typed kana prompts so ThumbRomajiPad handles input without Gboard slamming up.
 */
@Composable
internal fun LessonPromptStage(
    session: LessonSessionState,
    question: LessonQuestion,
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

            ExerciseKind.AUDIO_TO_GLYPH,
            ExerciseKind.JLPT_VOCAB_AUDIO,
            -> AudioPromptStage(question, furiganaRevealed, slowMode, onToggleSlow, onPlayAudio, Modifier.fillMaxSize())

            ExerciseKind.JLPT_READING_PASSAGE -> ReadingPassageStage(question, furiganaRevealed, Modifier.fillMaxSize())

            ExerciseKind.GLYPH_TO_ROMAJI_TYPED -> TypedGlyphPromptStage(question, slowMode, onPlayAudio, Modifier.fillMaxSize())

            ExerciseKind.WORD_READING -> {
                if (question.options.isEmpty()) {
                    TypedGlyphPromptStage(question, slowMode, onPlayAudio, Modifier.fillMaxSize())
                } else {
                    HeroGlyphStudyStage(question, furiganaRevealed, Modifier.fillMaxSize())
                }
            }

            else -> HeroGlyphStudyStage(question, furiganaRevealed, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun HeroGlyphStudyStage(
    question: LessonQuestion,
    furiganaRevealed: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val heroText = question.heroGlyph.trim()
    val isRomajiPrompt = question.kind == ExerciseKind.ROMAJI_TO_GLYPH || question.kind == ExerciseKind.CONTRAST_PAIR
    val isSingleGlyph = heroText.isNotEmpty() && heroText.length <= 2 && !isRomajiPrompt && question.kind != ExerciseKind.JLPT_GRAMMAR_CLOZE
    val isSentence = question.kind == ExerciseKind.JLPT_GRAMMAR_CLOZE || heroText.length > 8
    val innerTileRadius = concentricRadius(20.dp, 8.dp)

    StudyPlate(
        elevated = false,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            PromptHeaderTag(question.promptLabel, question.isReask, question.isSpiralReview)

            if (heroText.isBlank()) {
                // Clean ODD_ONE_OUT focus plate with zero empty hero glyph box
                Spacer(modifier = Modifier.height(16.dp))
                MarkerAnimalRig(MarkerAnimal.TANUKI, mood = AnimalMood.THINKING, size = 76.dp, contentDescription = "Spot the odd character")
            } else {
                Spacer(modifier = Modifier.height(18.dp))
                when {
                    isSingleGlyph -> Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(innerTileRadius))
                            .background(palette.elevatedL2)
                            .padding(horizontal = 36.dp, vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = heroText,
                            color = palette.inkPrimary,
                            fontFamily = glyphFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (heroText.length == 1) 104.sp else 84.sp,
                            lineHeight = if (heroText.length == 1) 114.sp else 94.sp,
                            textAlign = TextAlign.Center,
                        )
                    }

                    isRomajiPrompt -> Text(
                        text = heroText,
                        color = palette.inkPrimary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 58.sp,
                        lineHeight = 66.sp,
                        textAlign = TextAlign.Center,
                    )

                    isSentence -> FuriganaText(
                        raw = heroText,
                        showFurigana = furiganaRevealed,
                        fontSize = 23.sp,
                        color = palette.inkPrimary,
                        centerAligned = true,
                    )

                    else -> FuriganaText(
                        raw = heroText,
                        showFurigana = furiganaRevealed,
                        fontSize = if (heroText.length <= 4) 52.sp else 36.sp,
                        color = palette.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        centerAligned = true,
                    )
                }
            }

            // Reading hint appears ONLY when user explicitly taps [ふ]
            if (furiganaRevealed && question.hintReading.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.indigoSoft)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = question.hintReading,
                        color = palette.indigo,
                        style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold),
                    )
                }
            }

            if (question.subPrompt.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(question.subPrompt, color = palette.inkSecondary, style = KanaType.subhead, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun TypedGlyphPromptStage(
    question: LessonQuestion,
    slowMode: Boolean,
    onPlayAudio: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val isSingle = question.heroGlyph.length <= 2
    val tileRadius = concentricRadius(20.dp, 8.dp)

    StudyPlate(
        elevated = false,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            PromptHeaderTag(question.promptLabel, question.isReask, question.isSpiralReview)
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(tileRadius))
                    .background(palette.elevatedL2)
                    .clickable(enabled = !question.audioKey.isNullOrBlank(), role = Role.Button) {
                        question.audioKey?.let { onPlayAudio(it, slowMode) }
                    }
                    .padding(horizontal = 32.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = question.heroGlyph,
                    color = palette.inkPrimary,
                    fontFamily = glyphFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isSingle) 92.sp else 46.sp,
                    lineHeight = if (isSingle) 102.sp else 54.sp,
                    textAlign = TextAlign.Center,
                )
            }
            if (question.subPrompt.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(question.subPrompt, color = palette.inkSecondary, style = KanaType.subhead, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun AudioPromptStage(
    question: LessonQuestion,
    furiganaRevealed: Boolean,
    slowMode: Boolean,
    onToggleSlow: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val playInt = remember { MutableInteractionSource() }
    val playPressed by playInt.collectIsPressedAsState()
    val slowInt = remember { MutableInteractionSource() }
    val slowPressed by slowInt.collectIsPressedAsState()

    StudyPlate(
        elevated = false,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(20.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            PromptHeaderTag(question.promptLabel, question.isReask, question.isSpiralReview)
            Spacer(modifier = Modifier.height(22.dp))
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .iosPressScale(pressed = playPressed)
                    .clip(CircleShape)
                    .background(palette.vermilionSoft)
                    .clickable(interactionSource = playInt, indication = null, role = Role.Button) {
                        question.audioKey?.let { onPlayAudio(it, slowMode) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(KanaIcons.Speaker, "Play studio audio", tint = palette.vermilion, modifier = Modifier.size(44.dp))
            }
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .iosPressScale(pressed = slowPressed)
                    .clip(CircleShape)
                    .background(if (slowMode) palette.vermilionSoft else palette.elevatedL2)
                    .clickable(interactionSource = slowInt, indication = null, role = Role.Button, onClick = onToggleSlow)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (slowMode) "0.75x slow on" else "0.75x slow",
                    color = if (slowMode) palette.vermilion else palette.inkSecondary,
                    style = KanaType.footnote.copy(fontWeight = FontWeight.Bold).tabular(),
                )
            }
            if (furiganaRevealed && question.hintReading.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(question.hintReading, color = palette.indigo, style = KanaType.subhead.copy(fontWeight = FontWeight.Bold))
            }
            if (question.subPrompt.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(question.subPrompt, color = palette.inkMuted, style = KanaType.subhead, textAlign = TextAlign.Center)
            }
        }
    }
}
