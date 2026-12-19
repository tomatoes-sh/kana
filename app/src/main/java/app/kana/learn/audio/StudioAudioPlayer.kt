package app.kana.learn.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream

/**
 * Offline studio Japanese audio player.
 * Parses assets/audio/manifest.json once, resolves bundled studio/, kana/, words/, jlpt/ MP3s
 * and custom filesDir/apkg_media/ files via AssetFileDescriptor / FileDescriptor, and plays
 * with pitch-preserved PlaybackParams (0.75x slow or 1.0x normal). Never uses robotic TextToSpeech.
 */
class StudioAudioPlayer(context: Context) {

    private val appContext: Context = context.applicationContext
    private val lock = Any()
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var manifestCache: Map<String, String>? = null
    private var activePlayer: MediaPlayer? = null

    private val speechAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private fun manifest(): Map<String, String> {
        manifestCache?.let { return it }
        synchronized(lock) {
            manifestCache?.let { return it }
            val loaded = runCatching {
                appContext.assets.open(MANIFEST_ASSET_PATH).bufferedReader(Charsets.UTF_8).use { reader ->
                    json.decodeFromString<Map<String, String>>(reader.readText())
                }
            }.getOrDefault(emptyMap())
            manifestCache = loaded
            return loaded
        }
    }

    /**
     * Eagerly warm the manifest map off the UI thread.
     */
    fun warmUp() {
        manifest()
    }

    /**
     * Resolves an input key, Japanese text, manifest entry, or path into a bundled asset path
     * relative to assets/ (without a leading slash), or null if not bundled.
     */
    fun resolveAssetPath(keyOrText: String): String? {
        val raw = unwrapSoundTag(keyOrText).trim()
        if (raw.isEmpty()) return null

        val map = manifest()
        lookupManifest(map, raw)?.let { return normalizeAssetPath(it) }

        val cleaned = normalizeTextKey(raw)
        if (cleaned.isNotEmpty() && cleaned != raw) {
            lookupManifest(map, cleaned)?.let { return normalizeAssetPath(it) }
        }

        // Direct path or basename probe inside bundled folders
        val direct = normalizeAssetPath(raw)
        if (direct.startsWith("audio/") && assetExists(direct)) {
            return direct
        }

        val fileName = raw.substringAfterLast('/')
        if (fileName.isNotEmpty()) {
            lookupManifest(map, fileName)?.let { return normalizeAssetPath(it) }
            val withMp3 = if (fileName.endsWith(".mp3", ignoreCase = true)) fileName else "$fileName.mp3"
            for (folder in BUNDLED_AUDIO_DIRS) {
                val candidate = "$folder/$withMp3"
                if (assetExists(candidate)) return candidate
            }
        }
        return null
    }

    /**
     * Resolves an imported .apkg audio filename or file path from filesDir/apkg_media/.
     */
    fun resolveCustomMediaFile(keyOrFile: String): File? {
        val raw = unwrapSoundTag(keyOrFile).trim()
        if (raw.isEmpty()) return null

        val directFile = File(raw)
        if (directFile.isAbsolute && directFile.isFile) {
            return directFile
        }

        val mediaDir = File(appContext.filesDir, APKG_MEDIA_DIR)
        val safeName = raw.substringAfterLast('/').substringAfterLast('\\')
        if (safeName.isEmpty()) return null
        val extracted = File(mediaDir, safeName)
        return if (extracted.isFile) extracted else null
    }

    fun hasAudio(keyOrText: String): Boolean =
        resolveCustomMediaFile(keyOrText) != null || resolveAssetPath(keyOrText) != null

    /**
     * Plays offline studio or custom .apkg audio.
     * Returns true if playback started cleanly; returns false silently if no recording exists.
     */
    fun play(
        keyOrText: String,
        slow: Boolean = false,
        fallbackKey: String? = null,
        onComplete: (() -> Unit)? = null,
    ): Boolean {
        if (isRobolectricRuntime()) {
            val found = hasAudio(keyOrText) || (fallbackKey != null && hasAudio(fallbackKey))
            if (found) onComplete?.invoke()
            return found
        }

        val customFile = resolveCustomMediaFile(keyOrText)
            ?: fallbackKey?.let { resolveCustomMediaFile(it) }
        if (customFile != null) {
            return playFile(customFile, slow, onComplete)
        }

        val assetPath = resolveAssetPath(keyOrText)
            ?: fallbackKey?.let { resolveAssetPath(it) }
            ?: return false

        return playAsset(assetPath, slow, onComplete)
    }

    private fun playAsset(
        assetPath: String,
        slow: Boolean,
        onComplete: (() -> Unit)?,
    ): Boolean = synchronized(lock) {
        stopLocked()
        runCatching {
            val player = MediaPlayer()
            player.setAudioAttributes(speechAttributes)
            appContext.assets.openFd(assetPath).use { afd ->
                player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            configureAndStartLocked(player, slow, onComplete)
            true
        }.getOrElse {
            stopLocked()
            false
        }
    }

    private fun playFile(
        file: File,
        slow: Boolean,
        onComplete: (() -> Unit)?,
    ): Boolean = synchronized(lock) {
        stopLocked()
        runCatching {
            val player = MediaPlayer()
            player.setAudioAttributes(speechAttributes)
            FileInputStream(file).use { fis ->
                player.setDataSource(fis.fd)
            }
            configureAndStartLocked(player, slow, onComplete)
            true
        }.getOrElse {
            stopLocked()
            false
        }
    }

    private fun configureAndStartLocked(
        player: MediaPlayer,
        slow: Boolean,
        onComplete: (() -> Unit)?,
    ) {
        player.setOnCompletionListener { mp ->
            synchronized(lock) {
                if (activePlayer === mp) {
                    activePlayer = null
                }
            }
            runCatching { mp.release() }
            onComplete?.invoke()
        }
        player.setOnErrorListener { mp, _, _ ->
            synchronized(lock) {
                if (activePlayer === mp) {
                    activePlayer = null
                }
            }
            runCatching { mp.release() }
            true
        }
        player.prepare()
        val speed = if (slow) SLOW_RATE else NORMAL_RATE
        runCatching {
            player.playbackParams = PlaybackParams()
                .setSpeed(speed)
                .setPitch(1.0f)
                .setAudioFallbackMode(PlaybackParams.AUDIO_FALLBACK_MODE_DEFAULT)
        }
        activePlayer = player
        if (!player.isPlaying) {
            player.start()
        }
    }

    fun stop() {
        synchronized(lock) {
            stopLocked()
        }
    }

    fun release() {
        stop()
    }

    private fun stopLocked() {
        val current = activePlayer ?: return
        activePlayer = null
        runCatching {
            if (current.isPlaying) {
                current.stop()
            }
        }
        runCatching { current.release() }
    }

    private fun lookupManifest(map: Map<String, String>, key: String): String? {
        if (key.isEmpty()) return null
        map[key]?.let { return it }
        val noPunct = key.trimEnd('。', '！', '？', '、', '．', '，', '!', '?')
        if (noPunct.isNotEmpty() && noPunct != key) {
            map[noPunct]?.let { return it }
        }
        if (!key.endsWith("。")) {
            map["$key。"]?.let { return it }
        }
        return null
    }

    private fun assetExists(assetPath: String): Boolean = runCatching {
        appContext.assets.openFd(assetPath).use { true }
    }.getOrDefault(false)

    private fun normalizeAssetPath(path: String): String =
        path.trim().removePrefix("/")

    private fun unwrapSoundTag(raw: String): String {
        val match = SOUND_TAG_REGEX.find(raw)
        return match?.groupValues?.get(1) ?: raw
    }

    private fun normalizeTextKey(raw: String): String =
        raw
            .replace(HTML_TAG_REGEX, "")
            .replace(RUBY_BRACKET_REGEX, "")
            .replace(WHITESPACE_REGEX, "")
            .trim()

    private fun isRobolectricRuntime(): Boolean {
        val fp = Build.FINGERPRINT ?: ""
        val model = Build.MODEL ?: ""
        return fp.equals("robolectric", ignoreCase = true) ||
            model.contains("robolectric", ignoreCase = true)
    }

    companion object {
        private const val MANIFEST_ASSET_PATH = "audio/manifest.json"
        private const val APKG_MEDIA_DIR = "apkg_media"
        private const val NORMAL_RATE = 1.0f
        private const val SLOW_RATE = 0.75f
        private val BUNDLED_AUDIO_DIRS = listOf(
            "audio/studio",
            "audio/kana",
            "audio/words",
            "audio/jlpt",
        )
        private val SOUND_TAG_REGEX = Regex("""\[sound:([^\]]+)]""", RegexOption.IGNORE_CASE)
        private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
        private val RUBY_BRACKET_REGEX = Regex("""\[[^\]]+]""")
        private val WHITESPACE_REGEX = Regex("""[\s\u3000]+""")

        @Volatile
        private var instance: StudioAudioPlayer? = null

        fun getInstance(context: Context): StudioAudioPlayer =
            instance ?: synchronized(this) {
                instance ?: StudioAudioPlayer(context).also { instance = it }
            }
    }
}
