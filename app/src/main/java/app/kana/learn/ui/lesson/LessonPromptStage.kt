package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily

@Composable
internal fun LessonPromptStage(
    session: LessonSessionState,
    question: LessonQuestion,
    showFurigana: Boolean,
    slowMode: Boolean,
    onPlayAudio: (String, Boolean) -> Unit,
    onTypedInputChange: (String) -> Unit,
    onSubmitTyped: () -> Unit,
    onSpeedSwipe: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (question.kind) {
        ExerciseKind.SPEED_SWIPE -> SpeedSwipeStage(
            session = session,
            question = question,
            onSpeedSwipe = onSpeedSwipe,
            modifier = modifier,
        )

        ExerciseKind.AUDIO_TO_GLYPH,
        ExerciseKind.JLPT_VOCAB_AUDIO,
        -> AudioPromptStage(
            question = question,
            slowMode = slowMode,
            onPlayAudio = onPlayAudio,
            modifier = modifier,
        )

        ExerciseKind.JLPT_READING_PASSAGE -> ReadingPassageStage(
            question = question,
            showFurigana = showFurigana,
            modifier = modifier,
        )

        ExerciseKind.GLYPH_TO_ROMAJI_TYPED -> TypedGlyphStage(
            session = session,
            question = question,
            onTypedInputChange = onTypedInputChange,
            onSubmitTyped = onSubmitTyped,
            modifier = modifier,
        )

        ExerciseKind.WORD_READING -> {
            if (question.options.isEmpty()) {
                TypedGlyphStage(session, question, onTypedInputChange, onSubmitTyped, modifier)
            } else {
                HeroGlyphStudyStage(question, showFurigana, modifier)
            }
        }

        else -> HeroGlyphStudyStage(question, showFurigana, modifier)
    }
}

@Composable
private fun HeroGlyphStudyStage(
    question: LessonQuestion,
    showFurigana: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val heroText = question.heroGlyph
    val isSingleGlyph = heroText.length <= 2 &&
        question.kind != ExerciseKind.ROMAJI_TO_GLYPH &&
        question.kind != ExerciseKind.JLPT_GRAMMAR_CLOZE
    val isSentence = question.kind == ExerciseKind.JLPT_GRAMMAR_CLOZE || heroText.length > 8
    val innerTileRadius = concentricRadius(24.dp, 8.dp)

    StudyPlate(
        elevated = false,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 20.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            PromptHeaderTag(label = question.promptLabel, isReask = question.isReask)
            Spacer(modifier = Modifier.height(20.dp))

            when {
                isSingleGlyph -> Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(innerTileRadius))
                        .background(palette.canvasAlt)
                        .padding(horizontal = 36.dp, vertical = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = heroText,
                        color = palette.inkPrimary,
                        fontFamily = glyphFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (heroText.length == 1) 112.sp else 92.sp,
                        lineHeight = if (heroText.length == 1) 122.sp else 102.sp,
                        textAlign = TextAlign.Center,
                    )
                }

                question.kind == ExerciseKind.ROMAJI_TO_GLYPH -> Text(
                    text = heroText,
                    color = palette.inkPrimary,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 60.sp,
                    lineHeight = 68.sp,
                    textAlign = TextAlign.Center,
                )

                isSentence -> FuriganaText(
                    raw = heroText,
                    showFurigana = showFurigana,
                    fontSize = 24.sp,
                    color = palette.inkPrimary,
                    centerAligned = true,
                )

                else -> FuriganaText(
                    raw = heroText,
                    showFurigana = showFurigana,
                    fontSize = if (heroText.length <= 4) 56.sp else 38.sp,
                    color = palette.inkPrimary,
                    fontWeight = FontWeight.Bold,
                    centerAligned = true,
                )
            }

            if (question.subPrompt.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = question.subPrompt,
                    color = palette.inkSecondary,
                    style = KanaType.subhead,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun TypedGlyphStage(
    session: LessonSessionState,
    question: LessonQuestion,
    onTypedInputChange: (String) -> Unit,
    onSubmitTyped: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val isSingle = question.heroGlyph.length <= 2

    StudyPlate(
        elevated = false,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            PromptHeaderTag(label = question.promptLabel, isReask = question.isReask)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = question.heroGlyph,
                color = palette.inkPrimary,
                fontFamily = glyphFont,
                fontWeight = FontWeight.Bold,
                fontSize = if (isSingle) 104.sp else 52.sp,
                lineHeight = if (isSingle) 114.sp else 62.sp,
                textAlign = TextAlign.Center,
            )
            if (question.subPrompt.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = question.subPrompt,
                    color = palette.inkSecondary,
                    style = KanaType.subhead,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Romaji reading",
                    color = palette.inkSecondary,
                    style = KanaType.footnote,
                )
                OutlinedTextField(
                    value = session.typedInput,
                    onValueChange = onTypedInputChange,
                    enabled = session.phase == AnswerPhase.ASKING,
                    singleLine = true,
                    textStyle = KanaType.body.copy(color = palette.inkPrimary),
                    placeholder = {
                        Text(
                            text = "e.g. nu",
                            color = palette.inkMuted,
                            style = KanaType.body,
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (session.typedInput.isNotBlank() && session.phase == AnswerPhase.ASKING) {
                                onSubmitTyped()
                            }
                        },
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.canvasAlt,
                        unfocusedContainerColor = palette.canvasAlt,
                        focusedBorderColor = palette.vermilion,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = palette.inkPrimary,
                        unfocusedTextColor = palette.inkPrimary,
                        cursorColor = palette.vermilion,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun AudioPromptStage(
    question: LessonQuestion,
    slowMode: Boolean,
    onPlayAudio: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    StudyPlate(
        elevated = false,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(22.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            PromptHeaderTag(label = question.promptLabel, isReask = question.isReask)
            Spacer(modifier = Modifier.height(22.dp))

            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(palette.vermilionSoft)
                    .clickable(role = Role.Button) {
                        question.audioKey?.let { onPlayAudio(it, slowMode) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KanaIcons.Speaker,
                    contentDescription = "Play studio audio",
                    tint = palette.vermilion,
                    modifier = Modifier.size(44.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (slowMode) "Tap to hear again (0.75x)" else "Tap to hear again",
                color = palette.inkSecondary,
                style = KanaType.subhead,
            )
            if (question.subPrompt.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = question.subPrompt,
                    color = palette.inkMuted,
                    style = KanaType.subhead,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
