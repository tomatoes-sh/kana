package app.kana.learn.engine

import app.kana.learn.data.CurriculumRepository
import app.kana.learn.model.KanaAssets
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.GZIPInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssetAndCopyAuditTest {

    private fun appMainDir(): File {
        val candidates = listOf(
            File("src/main"),
            File("app/src/main"),
        )
        return candidates.first { it.isDirectory }
    }

    @Test
    fun vectorArtPipelineManifestAndAdaptiveIconsAreCompleteWithZeroRasterBloat() {
        val mainDir = appMainDir()
        val required = KanaAssets.allRequiredDrawableNames()
        assertTrue("Manifest must register all marker vector art keys", required.size >= 80)
        listOf(
            KanaAssets.ANIMAL_SHIBA,
            KanaAssets.ANIMAL_KURAMA,
            KanaAssets.ANIMAL_TANUKI,
            KanaAssets.ANIMAL_MANEKI,
            KanaAssets.ANIMAL_TSURU,
        ).forEach { animalKey ->
            assertTrue("Missing canonical marker animal key: $animalKey", animalKey in required)
        }

        // Legacy AI raster PNGs and celebration MP4s must stay purged in v3.0.0
        val nodpiDir = File(mainDir, "res/drawable-nodpi")
        val legacyPngs = if (nodpiDir.isDirectory) {
            nodpiDir.listFiles { f -> f.isFile && f.extension.equals("png", ignoreCase = true) }.orEmpty().toList()
        } else {
            emptyList()
        }
        assertEquals("Legacy raster PNGs must be purged for 2D vector pipeline", emptyList<File>(), legacyPngs)

        val videoDir = File(mainDir, "assets/videos")
        val legacyMp4s = if (videoDir.isDirectory) {
            videoDir.listFiles { f -> f.isFile && f.extension.equals("mp4", ignoreCase = true) }.orEmpty().toList()
        } else {
            emptyList()
        }
        assertEquals("Legacy celebration MP4 videos must be purged", emptyList<File>(), legacyMp4s)

        // Adaptive vector launcher icons exist on disk
        listOf(
            "res/drawable/ic_launcher_background.xml",
            "res/drawable/ic_launcher_foreground.xml",
            "res/mipmap-anydpi-v26/ic_launcher.xml",
            "res/mipmap-anydpi-v26/ic_launcher_round.xml",
        ).forEach { rel ->
            val f = File(mainDir, rel)
            assertTrue("Missing adaptive launcher icon: $rel", f.exists() && f.length() > 100L)
        }
    }

    @Test
    fun all2005StudioMp3sAndAudioManifestExist() {
        val assetsDir = File(appMainDir(), "assets")
        val audioDir = File(assetsDir, "audio")
        assertTrue("audio/manifest.json missing", File(audioDir, "manifest.json").exists())
        val mp3Count = audioDir.walkTopDown().count { it.isFile && it.extension == "mp3" }
        assertEquals("Expected all 2,005 studio/neural Japanese MP3s", 2005, mp3Count)
    }

    @Test
    fun allNineJapaneseTtfFontsBundled() {
        val fontDir = File(appMainDir(), "res/font")
        val ttfs = fontDir.listFiles { f -> f.extension == "ttf" && f.length() > 500_000L }.orEmpty()
        assertEquals("Expected 9 authentic Japanese TTF fonts", 9, ttfs.size)
    }

    @Test
    fun zeroEmOrEnDashesInKotlinSourceAndCurriculumJson() {
        val mainDir = appMainDir()
        val offenders = mutableListOf<String>()
        File(mainDir, "java").walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { f ->
            val txt = f.readText()
            if (txt.contains('\u2014') || txt.contains('\u2013')) {
                offenders += f.name
            }
        }
        listOf("kana_catalog.json", "jlpt_curriculum.json", "companions.json").forEach { name ->
            val f = File(mainDir, "assets/curriculum/$name")
            val txt = f.readText()
            if (txt.contains('\u2014') || txt.contains('\u2013')) {
                offenders += name
            }
        }
        assertEquals("Em/en dashes found in: $offenders", emptyList<String>(), offenders)
        assertFalse(KanaAssets.VIDEO_CELEBRATE_KOKO.endsWith(".mp4"))
    }

    @Test
    fun curriculumRepositoryLoadsBothGzipAndPlainCore2k6kStreams() {
        val dir = File(appMainDir(), "assets/curriculum")
        val plainBytes = GZIPInputStream(File(dir, "core2k6k.json.gz").inputStream()).use { it.readBytes() }
        val repoPlain = CurriculumRepository.fromStreams(
            kanaStream = File(dir, "kana_catalog.json").inputStream(),
            jlptStream = File(dir, "jlpt_curriculum.json").inputStream(),
            companionsStream = File(dir, "companions.json").inputStream(),
            coreGzStream = ByteArrayInputStream(plainBytes),
        )
        assertEquals(5999, repoPlain.coreCards.size)
        val repoGz = CurriculumRepository.fromDirectory(dir)
        assertEquals(5999, repoGz.coreCards.size)
    }
}
