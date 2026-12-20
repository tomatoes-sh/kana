package app.kana.learn

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import app.kana.learn.ui.components.HankoStamp
import app.kana.learn.ui.components.KanaWordmark
import app.kana.learn.ui.icons.CandyEmblem
import app.kana.learn.ui.icons.CandyEmblemKind
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.KanaLottieAssets
import app.kana.learn.ui.lottie.KanaLottieCompositionView
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
@Config(sdk = [34], qualifiers = "w960dp-h1120dp-normal-notlong-notround-any-xhdpi-keyshidden-nonav")
class Task2ArtMotionVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun lottieAssetsDir(): File = listOf(
        File("src/main/assets/lottie"),
        File("app/src/main/assets/lottie"),
    ).first { it.isDirectory }

    private fun proofDir(): File {
        val dir = File("""C:\Users\gpart\.gemini\antigravity\brain\7c5c095f-3052-4442-b611-37334b0df60b\critic_proofs\task2""")
        dir.mkdirs()
        return dir
    }

    private fun parseAndAudit(assetName: String, maxBytes: Long, requiredMarkers: List<String>): LottieComposition {
        val file = File(lottieAssetsDir(), assetName)
        assertTrue("Missing v4 Lottie asset: ${file.absolutePath}", file.exists())
        assertTrue(
            "M11 byte budget exceeded for $assetName: ${file.length()} B > $maxBytes B",
            file.length() <= maxBytes,
        )
        val result = file.inputStream().use { input ->
            LottieCompositionFactory.fromJsonInputStreamSync(input, assetName)
        }
        assertNotNull("Lottie parse failed for $assetName: ${result.exception}", result.value)
        val comp = result.value!!
        assertTrue("Lottie warnings for $assetName: ${comp.warnings}", comp.warnings.isEmpty())
        requiredMarkers.forEach { marker ->
            assertNotNull("Missing Bodymovin marker '$marker' in $assetName", comp.getMarker(marker))
        }
        return comp
    }

    @Test
    fun verifyAllEightV4LottiesAndCaptureTask2CriticProofs() {
        val microComps = KanaLottieAssets.v4MicroBursts.associateWith { asset ->
            parseAndAudit(asset, maxBytes = 5_120L, requiredMarkers = emptyList())
        }
        val castComps = CastMember.entries.associateWith { member ->
            parseAndAudit(
                member.lottieAsset,
                maxBytes = 30_720L,
                requiredMarkers = listOf(
                    KanaLottieAssets.MARKER_IDLE,
                    KanaLottieAssets.MARKER_SPEAK,
                    KanaLottieAssets.MARKER_CELEBRATE,
                    KanaLottieAssets.MARKER_MISS,
                ),
            )
        }
        val chestComp = parseAndAudit(
            KanaLottieAssets.REWARD_TREASURE_CHEST,
            maxBytes = 30_720L,
            requiredMarkers = listOf(
                KanaLottieAssets.MARKER_IDLE,
                KanaLottieAssets.MARKER_CELEBRATE,
                KanaLottieAssets.MARKER_MISS,
            ),
        )
        // M14 assertion: Reduce Motion open-chest progress MUST sit strictly inside `celebrate` (48..80), never closed `miss` (81..93)
        val celebrateMarker = chestComp.getMarker(KanaLottieAssets.MARKER_CELEBRATE)!!
        val openFrame = KanaLottieAssets.REWARD_CHEST_OPEN_PROGRESS * chestComp.endFrame
        assertTrue(
            "M14 FAIL: REWARD_CHEST_OPEN_PROGRESS ($openFrame) outside celebrate [${celebrateMarker.startFrame}..${celebrateMarker.startFrame + celebrateMarker.durationFrames}]",
            openFrame >= celebrateMarker.startFrame + 6f &&
                openFrame <= celebrateMarker.startFrame + celebrateMarker.durationFrames - 4f,
        )

        // Verify legacy companion ID mapping stays seamless
        assertEquals(CastMember.HACHI, CastMember.fromId("koala"))
        assertEquals(CastMember.HACHI, CastMember.fromId("shiba"))
        assertEquals(CastMember.POKO, CastMember.fromId("tanuki"))
        assertEquals(CastMember.REI, CastMember.fromId("mikan"))
        assertEquals(CastMember.MINA, CastMember.fromId("mina"))
        assertEquals(CastMember.KENJI, CastMember.fromId("kenji"))

        val mode = mutableStateOf("cast_light")
        val options = RoborazziOptions(taskType = RoborazziTaskType.Record)
        val out = proofDir()

        composeRule.setContent {
            val current = mode.value
            val isDark = current.endsWith("_dark")
            KanaTheme(darkTheme = isDark) {
                when {
                    current.startsWith("cast_") -> CastContactSheet(castComps, isDark)
                    current.startsWith("bursts_") -> BurstsAndChestSheet(
                        sparkle = microComps.getValue(KanaLottieAssets.CORRECT_SPARKLE_BURST),
                        halo = microComps.getValue(KanaLottieAssets.STREAK_HALO_BURST),
                        chest = chestComp,
                        isDark = isDark,
                    )
                    else -> IconsEmblemsBrandSheet(isDark)
                }
            }
        }

        val captures = listOf(
            "cast_light" to "task2_cast_5_light.png",
            "cast_dark" to "task2_cast_5_oled_dark.png",
            "bursts_light" to "task2_bursts_and_chest_light.png",
            "bursts_dark" to "task2_bursts_and_chest_oled_dark.png",
            "icons_light" to "task2_icons_emblems_brand_light.png",
            "icons_dark" to "task2_icons_emblems_brand_oled_dark.png",
        )

        captures.forEach { (key, filename) ->
            mode.value = key
            composeRule.waitForIdle()
            val target = File(out, filename)
            composeRule.onRoot().captureRoboImage(
                filePath = target.absolutePath,
                roborazziOptions = options,
            )
            assertTrue("Proof not written: ${target.absolutePath}", target.exists() && target.length() > 10_000L)
        }
    }
}

@Composable
private fun CastContactSheet(
    castComps: Map<CastMember, LottieComposition>,
    isDark: Boolean,
) {
    val palette = KanaThemeTokens.palette
    val beats = listOf(
        "Idle (f0)" to 0f / 135f,
        "Speak (f76)" to 76f / 135f,
        "Celebrate (f106)" to 106f / 135f,
        "Miss (f126)" to 126f / 135f,
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .padding(KanaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
    ) {
        Text(
            text = "Task 2: 5 Duolingo-Formula Cast Rigs (${if (isDark) "OLED Dark" else "Warm Paper Light"})",
            style = KanaType.title2,
            color = palette.inkPrimary,
        )
        CastMember.entries.forEach { member ->
            val comp = castComps.getValue(member)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.width(112.dp)) {
                    Text(member.displayName, style = KanaType.headline, color = palette.inkPrimary)
                    Text(member.roleLabel, style = KanaType.caption1, color = palette.inkSecondary)
                }
                beats.forEach { (label, progress) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(KanaRadii.keycap))
                            .background(palette.studyPlate)
                            .border(KanaSpacing.strokeStandard, palette.studyPlateBorder, RoundedCornerShape(KanaRadii.keycap))
                            .padding(KanaSpacing.sm),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f, matchHeightConstraintsFirst = true)
                                .clip(RoundedCornerShape(KanaRadii.badge))
                                .background(palette.elevatedL2),
                            contentAlignment = Alignment.Center,
                        ) {
                            KanaLottieCompositionView(
                                composition = comp,
                                progress = { progress },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(Modifier.height(KanaSpacing.xs))
                        Text(label, style = KanaType.caption1, color = palette.inkSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun BurstsAndChestSheet(
    sparkle: LottieComposition,
    halo: LottieComposition,
    chest: LottieComposition,
    isDark: Boolean,
) {
    val palette = KanaThemeTokens.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .padding(KanaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.lg),
    ) {
        Text(
            text = "Task 2: Micro-Bursts & Reward Chest (${if (isDark) "OLED Dark" else "Warm Paper Light"})",
            style = KanaType.title2,
            color = palette.inkPrimary,
        )
        LottieRowStrip(
            title = "R4.1 Correct Sparkle Burst (60fps, 3.95 KB)",
            comp = sparkle,
            beats = listOf("Pop f5" to 5f / 24f, "Spread f10" to 10f / 24f, "Settle f14" to 14f / 24f, "Exit f19" to 19f / 24f),
            modifier = Modifier.weight(1f),
        )
        LottieRowStrip(
            title = "R6.1 Streak Halo Burst (60fps, 4.60 KB)",
            comp = halo,
            beats = listOf("Coil f4" to 4f / 40f, "Expand f12" to 12f / 40f, "Apex f22" to 22f / 40f, "Fade f30" to 30f / 40f),
            modifier = Modifier.weight(1f),
        )
        LottieRowStrip(
            title = "R6.2 Reward Treasure Chest (30fps, 17.98 KB)",
            comp = chest,
            beats = listOf("Idle f0" to 0f / 93f, "Squash f51" to 51f / 93f, "Lid + Gems f62" to 62f / 93f, "Miss Rattle f84" to 84f / 93f),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LottieRowStrip(
    title: String,
    comp: LottieComposition,
    beats: List<Pair<String, Float>>,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
    ) {
        Text(title, style = KanaType.headline, color = palette.inkPrimary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
        ) {
            beats.forEach { (label, p) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(KanaRadii.keycap))
                        .background(palette.studyPlate)
                        .border(KanaSpacing.strokeStandard, palette.studyPlateBorder, RoundedCornerShape(KanaRadii.keycap))
                        .padding(KanaSpacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f, matchHeightConstraintsFirst = true)
                            .clip(RoundedCornerShape(KanaRadii.badge))
                            .background(palette.elevatedL2),
                        contentAlignment = Alignment.Center,
                    ) {
                        KanaLottieCompositionView(composition = comp, progress = { p }, modifier = Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.height(KanaSpacing.xs))
                    Text(label, style = KanaType.caption1, color = palette.inkSecondary)
                }
            }
        }
    }
}

@Composable
private fun IconsEmblemsBrandSheet(isDark: Boolean) {
    val palette = KanaThemeTokens.palette
    val tabPairs: List<Triple<String, ImageVector, ImageVector>> = listOf(
        Triple("Home", KanaIcons.Home, KanaIcons.HomeFilled),
        Triple("Path", KanaIcons.Path, KanaIcons.PathFilled),
        Triple("Review", KanaIcons.Review, KanaIcons.ReviewFilled),
        Triple("Library", KanaIcons.Library, KanaIcons.LibraryFilled),
        Triple("Search", KanaIcons.Search, KanaIcons.SearchFilled),
    )
    val utilityIcons: List<Pair<String, ImageVector>> = listOf(
        "ChevronLeft" to KanaIcons.ChevronLeft,
        "AlertCircle" to KanaIcons.AlertCircle,
        "Settings" to KanaIcons.Settings,
        "Speaker" to KanaIcons.Speaker,
        "Slow075" to KanaIcons.Slow075,
        "Undo" to KanaIcons.Undo,
        "More" to KanaIcons.More,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .padding(KanaSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.xl),
    ) {
        Text(
            text = "Task 2: Two-Tier Icons, Candy Emblems & Brand (${if (isDark) "OLED Dark" else "Warm Paper Light"})",
            style = KanaType.title2,
            color = palette.inkPrimary,
        )

        // Tier 1: Outlined -> Filled Tab Pairs + Utilities
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(KanaRadii.card))
                .background(palette.studyPlate)
                .border(KanaSpacing.strokeStandard, palette.studyPlateBorder, RoundedCornerShape(KanaRadii.card))
                .padding(KanaSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.lg),
        ) {
            Text("Tier 1: Liquid Glass Outlined -> Filled Tab Icons & iOS Chrome", style = KanaType.headline, color = palette.inkPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                tabPairs.forEach { (label, outline, filled) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                            Icon(outline, contentDescription = null, tint = palette.inkSecondary, modifier = Modifier.size(28.dp))
                            Icon(filled, contentDescription = null, tint = palette.brandInk, modifier = Modifier.size(28.dp))
                        }
                        Text(label, style = KanaType.caption1, color = palette.inkSecondary)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                utilityIcons.forEach { (label, vec) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                        Icon(vec, contentDescription = null, tint = palette.inkPrimary, modifier = Modifier.size(24.dp))
                        Text(label, style = KanaType.caption1, color = palette.inkMuted)
                    }
                }
            }
        }

        // Tier 2: 10 Lineless 2.5D Duolingo Candy Emblems
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(KanaRadii.card))
                .background(palette.studyPlate)
                .border(KanaSpacing.strokeStandard, palette.studyPlateBorder, RoundedCornerShape(KanaRadii.card))
                .padding(KanaSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.lg),
        ) {
            Text("Tier 2: Lineless Multi-Tone 2.5D Candy Emblems", style = KanaType.headline, color = palette.inkPrimary)
            CandyEmblemKind.entries.chunked(5).forEach { rowKinds ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    rowKinds.forEach { kind ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                            modifier = Modifier.width(140.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(KanaRadii.keycap))
                                    .background(palette.elevatedL2),
                                contentAlignment = Alignment.Center,
                            ) {
                                CandyEmblem(kind = kind, size = 48.dp)
                            }
                            Text(kind.name.lowercase().replace('_', ' '), style = KanaType.caption1, color = palette.inkSecondary)
                        }
                    }
                }
            }
        }

        // Brand Identity: Adaptive Vector Icon, Wordmark, & Hanko Stamp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(KanaRadii.card))
                .background(palette.studyPlate)
                .border(KanaSpacing.strokeStandard, palette.studyPlateBorder, RoundedCornerShape(KanaRadii.card))
                .padding(KanaSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.lg),
        ) {
            Text("Brand Identity: Close-Up Sunny Yuzu Hachi Icon, Wordmark & Hanko", style = KanaType.headline, color = palette.inkPrimary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Adaptive Icon clipped to exact Android 72/108 (1.5x) Circle mask (Pixel / MIUI)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = 108f / 72f
                                    scaleY = 108f / 72f
                                },
                        ) {
                            Image(painterResource(id = R.drawable.ic_launcher_background), null, Modifier.fillMaxSize())
                            Image(painterResource(id = R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize())
                        }
                    }
                    Text("72/108 Circle", style = KanaType.caption1, color = palette.inkSecondary)
                }

                // Adaptive Icon clipped to exact Android 72/108 (1.5x) Squircle mask
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(24.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = 108f / 72f
                                    scaleY = 108f / 72f
                                },
                        ) {
                            Image(painterResource(id = R.drawable.ic_launcher_background), null, Modifier.fillMaxSize())
                            Image(painterResource(id = R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize())
                        }
                    }
                    Text("72/108 Squircle", style = KanaType.caption1, color = palette.inkSecondary)
                }

                // Standalone Android 12+ Splash Emblem foreground clipped to 72/108 Circle
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(palette.canvas)
                            .border(KanaSpacing.strokeStandard, palette.divider, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = 108f / 72f
                                    scaleY = 108f / 72f
                                },
                        )
                    }
                    Text("Splash Circle", style = KanaType.caption1, color = palette.inkSecondary)
                }

                Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
                    KanaWordmark(compact = false, showSubtitle = true)
                    KanaWordmark(compact = true, showSubtitle = false)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                    HankoStamp(text = "済", animateIn = false)
                    HankoStamp(text = "合格", animateIn = false)
                }
            }
        }
    }
}
