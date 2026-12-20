package app.kana.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.kana.learn.ui.components.KanaDangerBanner
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.components.TactileOptionKeycap
import app.kana.learn.ui.components.TactilePuckButton
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaPalette
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaTheme
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.KyotoLanternPalette
import app.kana.learn.ui.theme.SunlitWashiPalette
import app.kana.learn.ui.theme.tabular
import app.kana.learn.ui.theme.tactileColors
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h840dp-normal-notlong-notround-any-xhdpi-keyshidden-nonav")
class TokenAndTactileShowcaseTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun linearize(channel: Float): Double {
        val c = channel.toDouble()
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double =
        0.2126 * linearize(color.red) + 0.7152 * linearize(color.green) + 0.0722 * linearize(color.blue)

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = luminance(fg)
        val l2 = luminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun assertPaletteMeetsWcag(label: String, p: KanaPalette) {
        val surfaces = listOf("canvas" to p.canvas, "L1" to p.elevatedL1, "L2" to p.elevatedL2, "L3" to p.elevatedL3)
        for ((sName, bg) in surfaces) {
            assertTrue("$label inkPrimary on $sName < 4.5:1", contrastRatio(p.inkPrimary, bg) >= 4.5)
            assertTrue("$label inkSecondary on $sName < 4.5:1", contrastRatio(p.inkSecondary, bg) >= 4.5)
            assertTrue("$label inkMuted on $sName < 4.5:1 (${contrastRatio(p.inkMuted, bg)})", contrastRatio(p.inkMuted, bg) >= 4.5)
            assertTrue("$label statusGreen on $sName < 4.5:1", contrastRatio(p.statusGreen, bg) >= 4.5)
            assertTrue("$label statusBlue on $sName < 4.5:1", contrastRatio(p.statusBlue, bg) >= 4.5)
            assertTrue("$label statusRed on $sName < 4.5:1 (${contrastRatio(p.statusRed, bg)})", contrastRatio(p.statusRed, bg) >= 4.5)
            assertTrue("$label plum on $sName < 4.5:1 (${contrastRatio(p.plum, bg)})", contrastRatio(p.plum, bg) >= 4.5)
        }
        // Inline brandInk verified on canvas + L1
        assertTrue("$label brandInk on canvas < 4.5:1", contrastRatio(p.brandInk, p.canvas) >= 4.5)
        assertTrue("$label brandInk on L1 < 4.5:1", contrastRatio(p.brandInk, p.elevatedL1) >= 4.5)
        // Danger banner: inkPrimary text >= 10:1 and statusRed icon/border >= 3.0:1 on dangerSurfaceTint
        assertTrue("$label inkPrimary on dangerSurfaceTint < 10:1", contrastRatio(p.inkPrimary, p.dangerSurfaceTint) >= 10.0)
        assertTrue("$label statusRed icon on dangerSurfaceTint < 3.0:1", contrastRatio(p.statusRed, p.dangerSurfaceTint) >= 3.0)

        // Neutral bevel lip visibly separates from canvas/L1 (including OLED Dark!)
        assertTrue(
            "$label surfaceNeutralLip must be visually distinct from canvas",
            contrastRatio(p.surfaceNeutralLip, p.canvas) >= 1.35,
        )

        // All R3.1 Tactile 3D Button tones clear >= 4.5:1 foreground on fill
        for (tone in KanaButtonTone.entries) {
            val c = p.tactileColors(tone)
            val ratio = contrastRatio(c.onFill, c.fill)
            assertTrue("$label tone $tone contrast was $ratio (< 4.5:1)", ratio >= 4.5)
        }
    }

    @Test
    fun allLightAndOledDarkTokensClearWcagConcentricMathAndFourSizeCap() {
        assertPaletteMeetsWcag("SunlitWashi Light", SunlitWashiPalette)
        assertPaletteMeetsWcag("KyotoLantern OLED Dark", KyotoLanternPalette)

        // A05: <= 4 distinct UI font sizes across KanaType
        val distinctUiSizes = KanaType.allUiStyles.map { it.fontSize }.toSet()
        assertTrue("Expected <= 4 distinct UI sizes, got $distinctUiSizes", distinctUiSizes.size <= 4)

        // A04: exact concentric radius math
        assertEquals(4.dp, KanaRadii.concentric(KanaRadii.card, KanaSpacing.lg))
        assertEquals(8.dp, KanaRadii.concentric(KanaRadii.sheet, KanaSpacing.lg))
        assertEquals(4.dp, KanaRadii.concentric(16.dp, 12.dp))
        assertEquals(0.dp, KanaRadii.concentric(10.dp, 12.dp))
    }

    @Test
    fun captureTask1TokenAndTactile3DProofSheets() {
        val brainDir = File("""C:\Users\gpart\.gemini\antigravity\brain\7c5c095f-3052-4442-b611-37334b0df60b\critic_proofs\task1""")
        brainDir.mkdirs()

        val modeState = mutableStateOf(Pair(false, false))
        composeRule.setContent {
            val (dark, rm) = modeState.value
            KanaTheme(darkTheme = dark, reduceMotion = rm) {
                Task1ProofCanvas(dark = dark, reduceMotion = rm)
            }
        }

        val opts = RoborazziOptions(taskType = RoborazziTaskType.Record)
        val cases = listOf(
            Triple(false, false, "task1_tokens_light.png"),
            Triple(true, false, "task1_tokens_oled_dark.png"),
            Triple(false, true, "task1_tokens_reduce_motion.png"),
        )
        for ((dark, rm, fileName) in cases) {
            modeState.value = dark to rm
            composeRule.waitForIdle()
            val outFile = File(brainDir, fileName)
            composeRule.onRoot().captureRoboImage(file = outFile, roborazziOptions = opts)
            assertTrue("Missing proof PNG: ${outFile.absolutePath}", outFile.exists() && outFile.length() > 8_000L)
        }
    }
}

@Composable
private fun Task1ProofCanvas(dark: Boolean, reduceMotion: Boolean) {
    val palette = KanaThemeTokens.palette
    val innerTileRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.lg)

    // Strictly <= 3 UI sizes on this screen: title2 (22sp), headline/subhead (16sp), footnote/caption1 (13sp)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .padding(KanaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
    ) {
        Text(
            text = when {
                reduceMotion -> "Task 1 · Reduce Motion"
                dark -> "Task 1 · OLED Dark"
                else -> "Task 1 · Warm Paper Light"
            },
            color = palette.inkPrimary,
            style = KanaType.title2,
        )
        Text(
            text = "Sunny Yuzu-Amber brand, R3.1 4dp bevel, concentric radii, WCAG AA",
            color = palette.inkSecondary,
            style = KanaType.subhead,
        )

        StudyPlate(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = KanaRadii.card,
            contentPadding = PaddingValues(KanaSpacing.lg),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
                Text("Concentric L1 -> L2 study plate (20 - 16 = 4dp)", color = palette.brandInk, style = KanaType.footnote)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                ) {
                    listOf("ぬ" to "nu", "め" to "me", "シ" to "shi").forEach { (glyph, reading) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(innerTileRadius))
                                .background(palette.elevatedL2)
                                .padding(KanaSpacing.md),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(glyph, color = palette.inkPrimary, style = KanaType.title2)
                            Text(reading, color = palette.inkMuted, style = KanaType.caption1)
                        }
                    }
                }
            }
        }

        // Rest vs Pressed Primary Yuzu R3.1 CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
        ) {
            TactileBevelTextButton(
                text = "Start Unit 1",
                onClick = {},
                tone = KanaButtonTone.BRAND_YUZU,
                forcePressedPreview = false,
                modifier = Modifier.weight(1f),
            )
            TactileBevelTextButton(
                text = if (reduceMotion) "Pressed (tint)" else "Pressed +4dp",
                onClick = {},
                tone = KanaButtonTone.BRAND_YUZU,
                forcePressedPreview = true,
                modifier = Modifier.weight(1f),
            )
        }

        // Neutral Quiz Keycap Pair (Rest vs Pressed) proving OLED Dark + Light neutral bevel visibility
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
        ) {
            TactileOptionKeycap(
                onClick = {},
                colors = palette.tactileColors(KanaButtonTone.SURFACE_NEUTRAL),
                forcePressedPreview = false,
                modifier = Modifier.weight(1f),
            ) { fg ->
                Text("め · Rest", color = fg, style = KanaType.headline)
            }
            TactileOptionKeycap(
                onClick = {},
                colors = palette.tactileColors(KanaButtonTone.SURFACE_NEUTRAL),
                forcePressedPreview = true,
                modifier = Modifier.weight(1f),
            ) { fg ->
                Text(if (reduceMotion) "ぬ · Tint" else "ぬ · Pressed", color = fg, style = KanaType.headline)
            }
        }

        // 4-Way Gamified FSRS R3.1 Grading Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
        ) {
            val grades = listOf(
                Triple("Again", "1m", KanaButtonTone.AGAIN_CORAL),
                Triple("Hard", "6m", KanaButtonTone.HARD_TANGERINE),
                Triple("Good", "4d", KanaButtonTone.GOOD_GREEN),
                Triple("Easy", "11d", KanaButtonTone.SKY_BLUE),
            )
            grades.forEach { (label, ivl, tone) ->
                TactileOptionKeycap(
                    onClick = {},
                    colors = palette.tactileColors(tone),
                    cornerRadius = KanaRadii.control,
                    lipDepth = KanaSpacing.bevelLipButton,
                    minHeight = KanaSpacing.gradeButtonMinHeight,
                    contentPadding = PaddingValues(horizontal = KanaSpacing.xs, vertical = KanaSpacing.sm),
                    modifier = Modifier.weight(1f),
                ) { fg ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, color = fg, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                        Text(ivl, color = fg, style = KanaType.caption1.tabular(), maxLines = 1)
                    }
                }
            }
        }

        // Path 3D Cylinder Pucks (Active, Pressed, Cleared, Gate, Disabled)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TactilePuckButton(onClick = {}, colors = palette.tactileColors(KanaButtonTone.BRAND_YUZU)) { fg ->
                Text("1", color = fg, style = KanaType.title2.tabular())
            }
            TactilePuckButton(onClick = {}, colors = palette.tactileColors(KanaButtonTone.BRAND_YUZU), forcePressedPreview = true) { fg ->
                Text("1", color = fg, style = KanaType.title2.tabular())
            }
            TactilePuckButton(onClick = {}, colors = palette.tactileColors(KanaButtonTone.GOOD_GREEN)) { fg ->
                Text("済", color = fg, style = KanaType.title2)
            }
            TactilePuckButton(onClick = {}, colors = palette.tactileColors(KanaButtonTone.BERRY_PLUM), enabled = false) { fg ->
                Text("門", color = fg, style = KanaType.title2)
            }
        }

        // Compliant Danger Banner: dangerSurfaceTint + statusRed border + leading statusRed icon + inkPrimary text
        KanaDangerBanner(
            message = "Could not read that deck file. Pick a standard .apkg or Kana JSON backup.",
        )
    }
}
