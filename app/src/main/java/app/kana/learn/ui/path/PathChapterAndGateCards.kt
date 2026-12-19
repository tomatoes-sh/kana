package app.kana.learn.ui.path

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.art.AnimalMood
import app.kana.learn.ui.art.MarkerAnimal
import app.kana.learn.ui.art.MarkerAnimalRig
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.ToriiGateBadge
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.tabular

private val CHAPTER_ANIMAL_ROTATION = listOf(
    MarkerAnimal.SHIBA,
    MarkerAnimal.KURAMA,
    MarkerAnimal.TANUKI,
    MarkerAnimal.MANEKI,
    MarkerAnimal.TSURU,
)

internal fun chapterAnimalFor(chapterIndex: Int): MarkerAnimal =
    CHAPTER_ANIMAL_ROTATION[(chapterIndex.coerceAtLeast(1) - 1) % CHAPTER_ANIMAL_ROTATION.size]

@Composable
internal fun ChapterTrailheadBanner(
    chapter: PathChapterUi,
    revealIndex: Int = 0,
    onOpenGuide: () -> Unit = {},
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val stampKey = KanaAssets.stickerForChapter(chapter.chapterIndex)
    val animal = chapterAnimalFor(chapter.chapterIndex)
    val animalMood = if (chapter.units.isNotEmpty() && chapter.units.all { it.completed }) AnimalMood.PROUD else AnimalMood.IDLE
    val guideInteraction = remember { MutableInteractionSource() }
    val guidePressed by guideInteraction.collectIsPressedAsState()

    StudyPlate(
        modifier = Modifier.fillMaxWidth().staggeredSpringReveal(index = revealIndex, key = "ch_banner_${chapter.id}"),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KanaAssetImage(
                    drawableName = stampKey,
                    contentDescription = "Chapter ${chapter.chapterIndex} stamp",
                    contentScale = ContentScale.Fit,
                    cornerRadius = 12.dp,
                    modifier = Modifier.size(54.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val cleanTitle = remember(chapter.title) {
                        chapter.title.replace(Regex("^Chapter\\s+\\d+:\\s*", RegexOption.IGNORE_CASE), "")
                    }
                    Text(
                        text = "Chapter ${chapter.chapterIndex}",
                        color = palette.vermilion,
                        style = KanaType.caption1.copy(fontWeight = FontWeight.Bold).tabular(),
                    )
                    Text(
                        text = cleanTitle,
                        color = palette.inkPrimary,
                        style = KanaType.title3,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = chapter.subtitle,
                        color = palette.inkSecondary,
                        style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                MarkerAnimalRig(
                    animal = animal,
                    mood = animalMood,
                    size = 58.dp,
                    contentDescription = "${animal.name.lowercase().replaceFirstChar { it.uppercase() }} mascot",
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = palette.divider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = chapter.trailheadTip,
                    color = palette.inkSecondary,
                    style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                        .iosPressScale(pressed = guidePressed, reduceMotion = reduceMotion)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.elevatedL2)
                        .clickable(interactionSource = guideInteraction, indication = null, role = Role.Button, onClick = onOpenGuide)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Guide", color = palette.inkPrimary, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun ToriiProgressionGateCard(
    gateKind: PathGateKind,
    gateStatus: GateProgressStatus,
    revealIndex: Int = 0,
    onStartGate: () -> Unit,
    onStartSkipCheck: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val unlocked = when (gateKind) {
        PathGateKind.KATAKANA -> gateStatus.katakanaUnlocked
        PathGateKind.CROSS_SCRIPT -> gateStatus.crossScriptUnlocked
    }
    val title = if (gateKind == PathGateKind.KATAKANA) "Katakana Torii Gate" else "Cross-Script Torii Gate"
    val requirement = if (gateKind == PathGateKind.KATAKANA) {
        "Pass 95% or higher under 3.0s across shuffled Hiragana A+B to open Katakana."
    } else {
        "Clear Katakana A+B at L4+ and pass the Katakana gate to mix both scripts."
    }
    val gateInteraction = remember { MutableInteractionSource() }
    val gatePressed by gateInteraction.collectIsPressedAsState()
    val skipInteraction = remember { MutableInteractionSource() }
    val skipPressed by skipInteraction.collectIsPressedAsState()

    StudyPlate(
        modifier = Modifier.fillMaxWidth().staggeredSpringReveal(index = revealIndex, key = "torii_gate_${gateKind.name}"),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AdaptiveAccessibilityRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = 12.dp,
                verticalSpacing = 8.dp,
                leadingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        KanaAssetImage(
                            drawableName = "badge3d_hiragana_gate",
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            cornerRadius = 10.dp,
                            fallbackLabel = "Gate",
                            modifier = Modifier.size(46.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(title, color = palette.inkPrimary, style = KanaType.title3, modifier = Modifier.semantics { heading() })
                            if (gateKind == PathGateKind.KATAKANA) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val c = if (unlocked) palette.matcha else palette.vermilion
                                    RollingNumberText(gateStatus.hiraganaReadyCount, color = c, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold))
                                    Text(" of ${gateStatus.hiraganaTotalRequired} Hiragana at L4+", color = c, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold).tabular())
                                }
                            }
                        }
                    }
                },
                trailingContent = { ToriiGateBadge(unlocked = unlocked, label = if (unlocked) "Open" else "Locked") },
            )

            if (gateKind == PathGateKind.KATAKANA && !unlocked) {
                val frac = (gateStatus.hiraganaReadyCount.toFloat() / gateStatus.hiraganaTotalRequired.coerceAtLeast(1)).coerceIn(0.05f, 1f)
                Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)).background(palette.wakeUnlit)) {
                    Box(modifier = Modifier.fillMaxWidth(frac).height(8.dp).clip(RoundedCornerShape(999.dp)).background(palette.vermilion))
                }
            }

            Text(requirement, color = palette.inkSecondary, style = KanaType.subhead.tabular())

            if (!unlocked) {
                val rem = (gateStatus.hiraganaTotalRequired - gateStatus.hiraganaReadyCount).coerceAtLeast(0)
                val primaryText = when {
                    gateKind == PathGateKind.KATAKANA && gateStatus.canAttemptGateNow -> "Start Katakana Gate"
                    gateKind == PathGateKind.KATAKANA -> "$rem Hiragana left to unlock"
                    else -> "Finish Katakana gate first"
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .iosPressScale(pressed = gatePressed, reduceMotion = reduceMotion)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (gateStatus.canAttemptGateNow) palette.vermilion else palette.elevatedL2)
                            .clickable(interactionSource = gateInteraction, indication = null, role = Role.Button, onClick = onStartGate),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(primaryText, color = if (gateStatus.canAttemptGateNow) Color.White else palette.inkPrimary, style = KanaType.headline.tabular(), maxLines = 1)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .iosPressScale(pressed = skipPressed, reduceMotion = reduceMotion)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.elevatedL2)
                            .clickable(interactionSource = skipInteraction, indication = null, role = Role.Button, onClick = onStartSkipCheck),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("2-min skip check", color = palette.indigo, style = KanaType.subhead.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                }
            }
        }
    }
}
