package app.kana.learn.engine

import app.kana.learn.data.CurriculumRepository
import app.kana.learn.model.KanaAssets
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.GZIPInputStream
import org.junit.Assert.assertEquals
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
    fun all93RequiredBlenderAndIndieDrawablesExistOnDisk() {
        val drawableDir = File(appMainDir(), "res/drawable-nodpi")
        val required = KanaAssets.allRequiredDrawableNames()
        assertEquals("Expected 93 registered drawables", 93, required.size)
        val missing = required.filter { name ->
            val f = File(drawableDir, "$name.png")
            !f.exists() || f.length() < 512L
        }
        assertEquals("Missing or empty drawables: $missing", emptyList<String>(), missing)
    }

    @Test
    fun bothBlenderCelebrationMp4sAnd2005StudioMp3sExist() {
        val assetsDir = File(appMainDir(), "assets")
        val kokoVideo = File(assetsDir, KanaAssets.VIDEO_CELEBRATE_KOKO)
        val castVideo = File(assetsDir, KanaAssets.VIDEO_CELEBRATE_CAST)
        assertTrue("celebrate_koko.mp4 missing", kokoVideo.exists() && kokoVideo.length() > 50_000L)
        assertTrue("celebrate_cast.mp4 missing", castVideo.exists() && castVideo.length() > 50_000L)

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
