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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.kana.learn.model.LessonQuestion
import app.kana.learn.ui.art.LookalikeHookArtForGlyph
import app.kana.learn.ui.art.lookalikeClusterForGlyph
import app.kana.learn.ui.components.FuriganaText
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.CardDealContainer
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily

/**
 * Study Intro card shown before testing unseen Kana, Kanji, Vocab, or Grammar items.
 * Auto-plays native studio Japanese audio on appear on an opaque >= 10:1 StudyPlate.
 */
@Composable
internal fun StudyIntroCard(
    question: LessonQuestion,
    slowMode: Boolean,
    audioAutoPlay: Boolean,
    onPlayAudio: (audioKey: String, slow: Boolean) -> Unit,
    onAcknowledgeIntro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val isKana = question.isKanaLookalike || question.targetCharId != null
    val isGrammar = question.grammarBadge.isNotBlank() ||
        question.introHookLabel.contains("Grammar", ignoreCase = true)
    val heroText = question.heroGlyph.ifBlank { question.targetWord }
    val readingText = question.targetReading.ifBlank { question.subPrompt }
    val meaningText = question.targetMeaning.ifBlank { question.explainEn }
    val showMeaning = meaningText.isNotBlank() && !meaningText.trim().equals(readingText.trim(), ignoreCase = true)
    val hookNote = question.nuanceNote.ifBlank {
        question.strokeHookCue.ifBlank {
            question.explainNote.ifBlank { "Notice the shape and sound before your first recall." }
        }
    }
    val hookCluster = remember(heroText, isKana) { if (isKana) lookalikeClusterForGlyph(heroText) else null }
    val formationLines = remember(isGrammar, readingText) { if (isGrammar) splitContrastFormation(readingText) else emptyList() }
    val speaker = CastMember.fromId(question.speakerId)
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    LaunchedEffect(question.id) {
        val key = question.audioKey
        if (audioAutoPlay && !key.isNullOrBlank()) onPlayAudio(key, slowMode)
    }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
        CardDealContainer(cardKey = question.id, modifier = Modifier.weight(1f).fillMaxWidth()) {
            StudyPlate(
                elevated = false,
                cornerRadius = KanaRadii.card,
                contentPadding = PaddingValues(KanaSpacing.md),
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                ) {
                    IntroHeaderRow(
                        hookLabel = question.introHookLabel.ifBlank { question.promptLabel },
                        audioKey = question.audioKey,
                        slowMode = slowMode,
                        onPlayAudio = onPlayAudio,
                    )

                    IntroHeroBlock(
                        heroText = heroText,
                        readingText = if (isGrammar) "" else readingText,
                        meaningText = if (showMeaning) meaningText else "",
                        isGrammar = isGrammar,
                        glyphFont = glyphFont,
                    )

                    if (formationLines.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(innerRadius))
                                .background(palette.elevatedL2)
                                .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.smPlus),
                            verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                        ) {
                            Text("Formation", color = palette.ankiNewBlue, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold))
                            formationLines.forEach { line ->
                                Text(line, color = palette.inkPrimary, style = KanaType.subhead.copy(fontWeight = FontWeight.Medium))
                            }
                        }
                    }

                    if (hookCluster != null) {
                        LookalikeHookArtForGlyph(glyph = heroText, compact = true, cornerRadius = innerRadius, modifier = Modifier.fillMaxWidth())
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(innerRadius))
                            .background(palette.elevatedL2)
                            .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.smPlus),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
                    ) {
                        CastStageView(
                            member = speaker,
                            reaction = CastReaction.IDLE,
                            modifier = Modifier.size(KanaSpacing.minTouchTarget),
                            contentDescription = "${speaker.displayName} study note",
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                            Text(
                                text = if (isKana) "Memory hook" else "Study note",
                                color = palette.brandInk,
                                style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(text = hookNote, color = palette.inkPrimary, style = KanaType.subhead)
                        }
                    }

                    if (question.exampleJp.isNotBlank()) {
                        IntroExampleTile(question.exampleJp, question.exampleReading, question.exampleEn, question.sentenceAudio ?: question.exampleJp, slowMode, innerRadius, onPlayAudio)
                    }
                }
            }
        }

        TactileBevelTextButton("Start practice", onAcknowledgeIntro, Modifier.fillMaxWidth(), KanaButtonTone.BRAND_YUZU)
    }
}

@Composable
private fun IntroHeaderRow(
    hookLabel: String,
    audioKey: String?,
    slowMode: Boolean,
    onPlayAudio: (String, Boolean) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = KanaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(palette.brandSoft)
                .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.xs),
        ) {
            Text(
                text = hookLabel,
                color = palette.brandInk,
                style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                maxLines = if (isAx) Int.MAX_VALUE else 1,
            )
        }
        if (!audioKey.isNullOrBlank()) {
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            Box(
                modifier = Modifier
                    .size(KanaSpacing.minTouchTarget)
                    .iosPressScale(pressed = pressed, reduceMotion = reduceMotion)
                    .clip(CircleShape)
                    .background(palette.elevatedL2)
                    .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                        onPlayAudio(audioKey, slowMode)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KanaIcons.Speaker,
                    contentDescription = "Play pronunciation",
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(KanaSpacing.inlineIconSize),
                )
            }
        }
    }
}

@Composable
private fun IntroHeroBlock(
    heroText: String,
    readingText: String,
    meaningText: String,
    isGrammar: Boolean,
    glyphFont: FontFamily,
) {
    val palette = KanaThemeTokens.palette
    val isSingleOrPair = heroText.length <= 2 && !isGrammar
    val heroStyle = when {
        isSingleOrPair && heroText.length == 1 -> KanaStudyGlyphType.hero
        isSingleOrPair -> KanaStudyGlyphType.heroLg
        heroText.length <= 5 -> KanaStudyGlyphType.wordMd
        else -> KanaStudyGlyphType.preview.copy(fontWeight = FontWeight.Bold)
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = KanaSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
    ) {
        Text(
            text = heroText,
            color = palette.inkPrimary,
            style = heroStyle.copy(fontFamily = glyphFont),
            textAlign = TextAlign.Center,
        )
        if (readingText.isNotBlank()) {
            Text(
                text = readingText,
                color = palette.brandInk,
                style = KanaType.title2.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
        }
        if (meaningText.isNotBlank()) {
            Text(text = meaningText, color = palette.inkSecondary, style = KanaType.headline, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun IntroExampleTile(
    exampleJp: String,
    exampleReading: String,
    exampleEn: String,
    audioKey: String,
    slowMode: Boolean,
    innerRadius: androidx.compose.ui.unit.Dp,
    onPlayAudio: (String, Boolean) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val rubyRaw = remember(exampleJp, exampleReading) { buildInlineKanjiRuby(exampleJp, exampleReading) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(innerRadius))
            .background(palette.elevatedL2)
            .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.smPlus),
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                Text("In context", color = palette.ankiReviewGreen, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold))
                FuriganaText(
                    raw = rubyRaw,
                    showFurigana = true,
                    fontSize = KanaStudyGlyphType.rubyInline.fontSize,
                    color = palette.inkPrimary,
                )
                if (exampleReading.isNotBlank() && !rubyRaw.contains("[") && exampleReading != exampleJp) {
                    Text(exampleReading, color = palette.inkMuted, style = KanaType.footnote.copy(fontWeight = FontWeight.Normal))
                }
            }
            Box(
                modifier = Modifier
                    .size(KanaSpacing.minTouchTarget)
                    .iosPressScale(pressed = pressed, reduceMotion = reduceMotion)
                    .clip(CircleShape)
                    .background(palette.brandSoft)
                    .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                        onPlayAudio(audioKey, slowMode)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KanaIcons.Speaker,
                    contentDescription = "Play example audio",
                    tint = palette.brandInk,
                    modifier = Modifier.size(KanaSpacing.inlineIconSize),
                )
            }
        }
        if (exampleEn.isNotBlank()) {
            HorizontalDivider(thickness = KanaSpacing.hairline, color = palette.divider)
            Text(text = exampleEn, color = palette.inkSecondary, style = KanaType.subhead)
        }
    }
}
