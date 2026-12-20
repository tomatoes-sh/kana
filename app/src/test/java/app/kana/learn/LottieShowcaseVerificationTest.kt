package app.kana.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.unit.sp
import app.kana.learn.ui.lottie.KanaLottieAssets
import app.kana.learn.ui.lottie.KanaLottieCompositionView
import app.kana.learn.ui.theme.KanaTheme
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieCompositionFactory
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Verifies all 5 Stage-1 Duolingo-grade Lottie JSON files parse cleanly with official
 * com.airbnb.android:lottie-compose (zero warnings, >= 3800ms / 240f @ 60fps, all 4 state
 * markers present) and renders high-resolution 8-Frame Storyboard Contact Sheets (2x4 grid)
 * per rig for our independent Principal Duolingo Motion Critic hill-climb loop.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h620dp-normal-notlong-notround-any-xhdpi-keyshidden-nonav")
class LottieShowcaseVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun roundName(): String {
        val raw = System.getProperty("lottieRound")?.trim().orEmpty()
            .ifBlank { System.getProperty("roboShotDir")?.trim().orEmpty() }
        return if (raw.isNotBlank()) File(raw).name else "round_1"
    }

    private fun lottieAssetsDir(): File {
        return listOf(
            File("src/main/assets/lottie"),
            File("app/src/main/assets/lottie"),
        ).first { it.isDirectory }
    }

    private fun outDir(round: String): File {
        val buildBase = if (File("build").isDirectory || File("src/main").isDirectory) {
            File("build/outputs/roborazzi/lottie_showcase/$round")
        } else {
            File("app/build/outputs/roborazzi/lottie_showcase/$round")
        }
        buildBase.mkdirs()
        return buildBase
    }

    private fun brainRootDir(): File {
        val dir = File("""C:\Users\gpart\.gemini\antigravity\brain\7c5c095f-3052-4442-b611-37334b0df60b\lottie_showcase""")
        dir.mkdirs()
        return dir
    }

    private fun parseComposition(assetName: String): LottieComposition {
        val file = File(lottieAssetsDir(), assetName)
        assertTrue("Missing Lottie file: ${file.absolutePath}", file.exists() && file.length() > 3000L)
        val result = file.inputStream().use { input ->
            LottieCompositionFactory.fromJsonInputStreamSync(input, assetName)
        }
        assertNotNull("Lottie parse failed for $assetName: ${result.exception}", result.value)
        val comp = result.value!!
        assertTrue(
            "Lottie warnings for $assetName: ${comp.warnings}",
            comp.warnings.isEmpty(),
        )
        assertTrue(
            "Expected square positive bounds for $assetName, was ${comp.bounds}",
            comp.bounds.width() >= 512 && comp.bounds.width() == comp.bounds.height(),
        )
        assertTrue(
            "Expected duration >= 3800ms (240f@60fps) for $assetName, was ${comp.duration}",
            comp.duration >= 3800f,
        )
        listOf(
            KanaLottieAssets.MARKER_TURN,
            KanaLottieAssets.MARKER_SPEAK,
            KanaLottieAssets.MARKER_CELEBRATE,
            KanaLottieAssets.MARKER_MISS,
        ).forEach { marker ->
            assertNotNull("Missing Bodymovin marker '$marker' in $assetName", comp.getMarker(marker))
        }
        return comp
    }

    private data class ProofSpec(
        val asset: String,
        val title: String,
        val darkTheme: Boolean,
        val beats: List<Pair<String, Float>>,
    )

    @Test
    fun allFiveDuolingoLottiesParseWithZeroWarningsAndRenderEightFrameContactSheets() {
        val f240: (Int) -> Float = { frame -> frame.toFloat() / 240f }
        val specs = listOf(
            ProofSpec(
                asset = KanaLottieAssets.SHIBA_DUO_RIG,
                title = "1. Hachi the Shiba (2.5D Morph + Eye-Lead + Articulated Jump)",
                darkTheme = false,
                beats = listOf(
                    "Turn L (f14)" to f240(14),
                    "Turn R (f38)" to f240(38),
                    "Speak A (f72)" to f240(72),
                    "Coil Crouch (f116)" to f240(116),
                    "Launch Stretch (f125)" to f240(125),
                    "Apex Asym (f140)" to f240(140),
                    "Impact + Lag (f158)" to f240(158),
                    "Miss / Hmm (f206)" to f240(206),
                ),
            ),
            ProofSpec(
                asset = KanaLottieAssets.KURAMA_STREAK_PHOENIX,
                title = "2. Phoenix Kurama (9 S-Wave Morph Tails + Streak Ignition)",
                darkTheme = true,
                beats = listOf(
                    "Calm Sway L (f14)" to f240(14),
                    "Calm Sway R (f38)" to f240(38),
                    "Speak Cheer (f74)" to f240(74),
                    "Coil Tuck (f116)" to f240(116),
                    "Ignition Burst (f126)" to f240(126),
                    "Phoenix Hover (f144)" to f240(144),
                    "Touchdown Lag (f164)" to f240(164),
                    "Dim / Miss (f208)" to f240(208),
                ),
            ),
            ProofSpec(
                asset = KanaLottieAssets.SKILL_LOOP_TRAP,
                title = "3. Loop Trap: Me -> Nu (2.5D Puck + Noodle Knot Morph)",
                darkTheme = false,
                beats = listOf(
                    "Clean Me (f14)" to f240(14),
                    "Chopstick Swoop (f40)" to f240(40),
                    "Pinch & Press (f74)" to f240(74),
                    "Knot Coil (f116)" to f240(116),
                    "Loop Lift Pop (f128)" to f240(128),
                    "Nu + Naruto! (f146)" to f240(146),
                    "Sheen Settle (f164)" to f240(164),
                    "Untie / Miss (f208)" to f240(208),
                ),
            ),
            ProofSpec(
                asset = KanaLottieAssets.LESSON_COMPLETE_HANKO,
                title = "4. Unit Clear 2.5D Chest & Authentic Vector Hanko Seal",
                darkTheme = false,
                beats = listOf(
                    "Idle Chest (f14)" to f240(14),
                    "Rattle Tease (f38)" to f240(38),
                    "Glow Pulse (f74)" to f240(74),
                    "Squash Coil (f116)" to f240(116),
                    "2.5D Lid Flip (f126)" to f240(126),
                    "Seal Launch (f140)" to f240(140),
                    "Stamp Slam! (f158)" to f240(158),
                    "Locked Rattle (f206)" to f240(206),
                ),
            ),
            ProofSpec(
                asset = KanaLottieAssets.STORY_KONBINI_ONIGIRI,
                title = "5. Konbini Onigiri (Rubber-Hose Arms + Nori Lag + Ume Pop)",
                darkTheme = true,
                beats = listOf(
                    "Wave Waddle L (f14)" to f240(14),
                    "Wave Waddle R (f38)" to f240(38),
                    "Chatting (f74)" to f240(74),
                    "Squish Coil (f116)" to f240(116),
                    "Kick Launch (f126)" to f240(126),
                    "Ume Crown Pop (f142)" to f240(142),
                    "Hop Landing (f160)" to f240(160),
                    "Shy / Miss (f208)" to f240(208),
                ),
            ),
        )

        val round = roundName()
        val buildOut = outDir(round)
        val brainRoot = brainRootDir()
        val brainRound = File(brainRoot, round).apply { mkdirs() }
        val options = RoborazziOptions(taskType = RoborazziTaskType.Record)

        val parsed = specs.map { spec -> spec to parseComposition(spec.asset) }
        val activeState = mutableStateOf(parsed.first())

        composeRule.setContent {
            val (spec, comp) = activeState.value
            KanaTheme(darkTheme = spec.darkTheme) {
                LottieEightFrameContactSheet(
                    title = "${spec.title}  [$round]",
                    composition = comp,
                    beats = spec.beats,
                )
            }
        }

        parsed.forEach { pair ->
            val (spec, _) = pair
            activeState.value = pair
            composeRule.waitForIdle()
            val pngName = spec.asset.removeSuffix(".json") + "_proof.png"
            val target = File(buildOut, pngName)
            composeRule.onRoot().captureRoboImage(
                filePath = target.absolutePath,
                roborazziOptions = options,
            )
            assertTrue("Roborazzi proof not written: ${target.absolutePath}", target.exists() && target.length() > 10_000L)
            target.copyTo(File(brainRound, pngName), overwrite = true)
            target.copyTo(File(brainRoot, pngName), overwrite = true)
        }
    }
}

@Composable
private fun LottieEightFrameContactSheet(
    title: String,
    composition: LottieComposition,
    beats: List<Pair<String, Float>>,
) {
    val palette = KanaThemeTokens.palette
    val row1 = beats.take(4)
    val row2 = beats.drop(4).take(4)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            style = KanaType.title3,
            color = palette.inkPrimary,
        )
        listOf(row1, row2).forEach { rowBeats ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowBeats.forEach { (label, progress) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.studyPlate)
                            .border(1.dp, palette.studyPlateBorder, RoundedCornerShape(18.dp))
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .aspectRatio(1f, matchHeightConstraintsFirst = true)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (palette.isDark) Color(0xFF141416) else Color(0xFFF6F3EC)),
                            contentAlignment = Alignment.Center,
                        ) {
                            KanaLottieCompositionView(
                                composition = composition,
                                progress = { progress },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = label,
                            style = KanaType.caption1.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                            color = palette.inkSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
