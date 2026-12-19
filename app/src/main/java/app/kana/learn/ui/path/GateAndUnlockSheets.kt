package app.kana.learn.ui.path

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.art.AnimalMood
import app.kana.learn.ui.art.MarkerAnimalRig
import app.kana.learn.ui.components.*
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.tabular
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToriiGateDetailSheet(
    gateKind: PathGateKind,
    gateStatus: GateProgressStatus,
    onStartGate: () -> Unit,
    onStartSkipCheck: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isKatakana = gateKind == PathGateKind.KATAKANA
    val unlocked = if (isKatakana) gateStatus.katakanaUnlocked else gateStatus.crossScriptUnlocked
    val readyRatio = (gateStatus.hiraganaReadyCount.toFloat() / gateStatus.hiraganaTotalRequired.coerceAtLeast(1)).coerceIn(0f, 1f)
    val canStart = isKatakana && gateStatus.canAttemptGateNow

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { IosSheetGrabber(verticalPadding = 10.dp) },
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AdaptiveAccessibilityRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = 12.dp,
                verticalSpacing = 8.dp,
                leadingContent = {
                    Text(
                        text = if (isKatakana) "Katakana Torii Gate" else "Cross-Script Torii Gate",
                        color = palette.inkPrimary,
                        style = KanaType.title2,
                        modifier = Modifier.semantics { heading() },
                    )
                },
                trailingContent = { ToriiGateBadge(unlocked = unlocked, label = if (unlocked) "Open" else "Locked") },
            )
            StudyPlate(elevated = false, borderColor = Color.Transparent, cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isKatakana) "${gateStatus.hiraganaReadyCount} of ${gateStatus.hiraganaTotalRequired} Hiragana at L4+" else "Requires Katakana unlocked and mastered at L4+",
                        color = palette.inkPrimary,
                        style = KanaType.headline.tabular(),
                    )
                    if (isKatakana) WakeBars(progress = readyRatio, bars = 24, height = 18.dp)
                    Text(
                        text = "Gate rules: shuffled check across all 71 base and voiced glyphs, 95% accuracy or higher, median speed under 3.0s.",
                        color = palette.inkSecondary,
                        style = KanaType.subhead,
                    )
                }
            }
            SheetPillCta(
                label = if (canStart) "Start Katakana Gate" else "Reach 71 Hiragana L4+ to unlock",
                bg = if (canStart) palette.vermilion else palette.elevatedL2,
                fg = if (canStart) Color.White else palette.inkMuted,
                enabled = canStart,
                onClick = onStartGate,
            )
            SheetPillCta(
                label = "30-prompt skip check",
                bg = palette.studyPlate,
                fg = palette.indigo,
                heightDp = 50,
                onClick = onStartSkipCheck,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChapterGuideSheet(
    chapter: PathChapterUi,
    onStartUnit: (String) -> Unit,
    onInspectGate: (PathGateKind) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { IosSheetGrabber(verticalPadding = 10.dp) },
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KanaAssetImage(
                    drawableName = KanaAssets.stickerForChapter(chapter.chapterIndex),
                    contentDescription = "Chapter ${chapter.chapterIndex} stamp",
                    contentScale = ContentScale.Fit,
                    cornerRadius = 12.dp,
                    modifier = Modifier.size(54.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Chapter ${chapter.chapterIndex} Guide", color = palette.vermilion, style = KanaType.footnote)
                    Text(chapter.title, color = palette.inkPrimary, style = KanaType.title2, modifier = Modifier.semantics { heading() })
                }
                MarkerAnimalRig(chapterAnimalFor(chapter.chapterIndex), mood = AnimalMood.PROUD, size = 54.dp)
            }
            StudyPlate(elevated = false, borderColor = Color.Transparent, cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Study tip", color = palette.inkPrimary, style = KanaType.headline)
                    Text(chapter.trailheadTip, color = palette.inkSecondary, style = KanaType.subhead)
                }
            }
            InsetGroupedSection(header = "Units in this chapter", cornerRadius = 20.dp) {
                chapter.units.forEachIndexed { idx, u ->
                    InsetGroupedRow(
                        title = "Unit ${u.number} · ${u.title}",
                        subtitle = "${u.focusLabel} · ${u.estimatedMinutes} min",
                        titleColor = if (u.isLocked) palette.inkMuted else palette.inkPrimary,
                        showChevron = !u.isLocked,
                        showDivider = idx < chapter.units.lastIndex,
                        trailing = if (u.completed) ({ Text("Done", color = palette.matcha, style = KanaType.footnote) }) else null,
                        onClick = {
                            if (u.isLocked && u.lockedGate != null) onInspectGate(u.lockedGate)
                            else onStartUnit(u.id)
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun MilestoneUnlockDialog(
    drawableName: String,
    title: String,
    body: String,
    onDismiss: () -> Unit,
    trackCode: String = StudyTrack.KANA.code,
    initialDarumaEyes: Int = 1,
    onPaintRightEye: ((String) -> Unit)? = null,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val outerRadius = 24.dp
    val trackLabel = StudyTrack.fromCode(trackCode).label
    var paintedEyes by remember(trackCode, initialDarumaEyes) { mutableIntStateOf(initialDarumaEyes.coerceIn(1, 2)) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            StudyPlate(modifier = Modifier.fillMaxWidth(), elevated = false, borderColor = Color.Transparent, cornerRadius = outerRadius, contentPadding = PaddingValues(0.dp)) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Box(modifier = Modifier.fillMaxWidth().height(174.dp)) {
                        KanaAssetImage(
                            drawableName = drawableName,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            cornerRadius = 0.dp,
                            fallbackLabel = title,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (!reduceMotion) UnlockConfettiBurst(modifier = Modifier.fillMaxSize())
                        HankoStamp("合格", size = 56.dp, animateIn = true, rotationDeg = -10f, modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp))
                    }
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(title, color = palette.inkPrimary, style = KanaType.title2, modifier = Modifier.semantics { heading() })
                            Text(body, color = palette.inkSecondary, style = KanaType.subhead)
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(concentricRadius(outerRadius, 12.dp))).background(palette.elevatedL2).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AdaptiveAccessibilityRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalSpacing = 14.dp,
                                verticalSpacing = 10.dp,
                                leadingContent = {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = if (paintedEyes >= 2) "Daruma complete" else "Paint the right eye",
                                            color = if (paintedEyes >= 2) palette.matcha else palette.inkPrimary,
                                            style = KanaType.headline,
                                        )
                                        Text(
                                            text = if (paintedEyes >= 2) "Both sumi eyes are sealed for $trackLabel." else "Brush the second sumi eye to seal your $trackLabel milestone.",
                                            color = palette.inkSecondary,
                                            style = KanaType.subhead,
                                        )
                                    }
                                },
                                trailingContent = {
                                    DarumaEyeCanvas(eyesPainted = paintedEyes, trackLabel = trackLabel, size = 72.dp, animateLatestEye = true)
                                },
                            )
                            if (paintedEyes < 2 && onPaintRightEye != null) {
                                SheetPillCta("Paint right eye", palette.vermilion, Color.White, heightDp = 48) {
                                    paintedEyes = 2
                                    onPaintRightEye(trackCode)
                                }
                            }
                        }
                        val donePrimary = paintedEyes >= 2 || onPaintRightEye == null
                        SheetPillCta(
                            label = "Continue",
                            bg = if (donePrimary) palette.vermilion else palette.elevatedL2,
                            fg = if (donePrimary) Color.White else palette.inkPrimary,
                            onClick = onDismiss,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetPillCta(
    label: String,
    bg: Color,
    fg: Color,
    enabled: Boolean = true,
    heightDp: Int = 52,
    onClick: () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .iosPressScale(pressed = pressed && enabled, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = fg, style = if (heightDp >= 52) KanaType.headline else KanaType.subhead.copy(fontWeight = FontWeight.Bold), maxLines = 1)
    }
}

@Composable
private fun UnlockConfettiBurst(modifier: Modifier = Modifier) {
    val palette = KanaThemeTokens.palette
    val colors = remember(palette) { listOf(palette.vermilion, palette.amber, palette.matcha, palette.indigo, Color(0xFFFFE082)) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (elapsedSec < 3.0f) {
            val now = withFrameNanos { it }
            elapsedSec = ((now - startNanos) / 1_000_000_000f).coerceAtLeast(0f)
        }
    }
    if (elapsedSec >= 2.95f) return

    Canvas(modifier = modifier) {
        val t = elapsedSec
        val fade = 1f - ((t - 1.8f) / 1.15f).coerceIn(0f, 1f)
        for (i in 0 until 24) {
            val angle = -Math.PI * 0.15 - ((i % 12) / 11.0) * Math.PI * 0.70
            val speed = 0.30f + ((i * 29) % 55) / 100f
            val x = (0.14f + ((i * 31) % 72) / 100f + (cos(angle) * speed * 0.42f * t).toFloat()) * size.width
            val y = (0.36f + (sin(angle) * speed * t).toFloat() + 0.34f * t * t) * size.height
            if (y in -16f..(size.height + 16f)) {
                val sz = (5f + (i % 4) * 2f).dp.toPx()
                rotate(degrees = (if (i % 2 == 0) 160f else -160f) * t, pivot = Offset(x, y)) {
                    drawRoundRect(colors[i % colors.size].copy(alpha = fade * 0.92f), Offset(x - sz * 0.55f, y - sz * 0.28f), Size(sz * 1.1f, sz * 0.56f), CornerRadius(2.dp.toPx()))
                }
            }
        }
    }
}
