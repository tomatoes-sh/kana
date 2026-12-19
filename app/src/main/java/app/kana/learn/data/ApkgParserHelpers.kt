package app.kana.learn.data

import com.github.luben.zstd.ZstdInputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal object ApkgParserHelpers {
    private val ZSTD_MAGIC = byteArrayOf(0x28, 0xB5.toByte(), 0x2F, 0xFD.toByte())
    private val SQLITE_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

    val SOUND_REGEX = Regex("""\[sound:([^\]]+)]""")
    private val RUBY_REGEX = Regex("""<ruby[^>]*>(.*?)</ruby>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val RT_REGEX = Regex("""<rt[^>]*>(.*?)</rt>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val RP_REGEX = Regex("""<rp[^>]*>.*?</rp>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val STYLE_SCRIPT_REGEX = Regex("""<(style|script)[^>]*>.*?</\1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val BLOCK_TAG_REGEX = Regex("""<(br|div|p|li|tr)[^>]*>""", RegexOption.IGNORE_CASE)
    private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
    private val WHITESPACE_REGEX = Regex("""\s+""")

    private val manifestJson = Json { ignoreUnknownKeys = true; isLenient = true }

    fun cleanAnkiHtmlPreservingRuby(raw: String): String {
        if (raw.isBlank()) return ""
        var text = STYLE_SCRIPT_REGEX.replace(raw, " ")
        text = SOUND_REGEX.replace(text, "")
        text = RUBY_REGEX.replace(text) { match ->
            val inner = RP_REGEX.replace(match.groupValues[1], "")
            val reading = RT_REGEX.find(inner)?.groupValues?.get(1)?.trim().orEmpty()
            val base = HTML_TAG_REGEX.replace(RT_REGEX.replace(inner, ""), "").trim()
            if (base.isNotEmpty() && reading.isNotEmpty()) "$base[$reading]" else base
        }
        text = BLOCK_TAG_REGEX.replace(text, " ")
        text = HTML_TAG_REGEX.replace(text, "")
        text = text
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
        return WHITESPACE_REGEX.replace(text, " ").trim()
    }

    fun parseMediaManifestBytes(rawBytes: ByteArray?): Map<String, String> {
        if (rawBytes == null || rawBytes.isEmpty()) return emptyMap()
        val data = maybeDecompressBytes(rawBytes)
        if (data.isEmpty()) return emptyMap()

        if (data[0] == '{'.code.toByte()) {
            runCatching {
                val obj = manifestJson.parseToJsonElement(data.toString(Charsets.UTF_8)).jsonObject
                return obj.mapValues { it.value.jsonPrimitive.content }
            }
        }

        val out = linkedMapOf<String, String>()
        var i = 0
        var idx = 0
        while (i < data.size) {
            val (tag, nextI) = readVarint(data, i)
            i = nextI
            val wire = tag and 7
            if (wire == 2) {
                val (len, afterLen) = readVarint(data, i)
                val end = (afterLen + len).coerceAtMost(data.size)
                val msg = data.copyOfRange(afterLen, end)
                i = end
                var j = 0
                var name = ""
                while (j < msg.size) {
                    val (ftag, nextJ) = readVarint(msg, j)
                    j = nextJ
                    val fnum = ftag ushr 3
                    val fwire = ftag and 7
                    if (fwire == 2) {
                        val (flen, afterF) = readVarint(msg, j)
                        val fend = (afterF + flen).coerceAtMost(msg.size)
                        if (fnum == 1) name = msg.copyOfRange(afterF, fend).toString(Charsets.UTF_8)
                        j = fend
                    } else if (fwire == 0) {
                        val (_, afterV) = readVarint(msg, j)
                        j = afterV
                    } else {
                        break
                    }
                }
                if (name.isNotEmpty()) out[idx.toString()] = name
                idx += 1
            } else if (wire == 0) {
                val (_, afterV) = readVarint(data, i)
                i = afterV
            } else {
                break
            }
        }
        return out
    }

    private fun readVarint(buf: ByteArray, start: Int): Pair<Int, Int> {
        var shift = 0
        var value = 0
        var i = start
        while (i < buf.size) {
            val b = buf[i++].toInt() and 0xFF
            value = value or ((b and 0x7F) shl shift)
            if ((b and 0x80) == 0) return value to i
            shift += 7
        }
        return value to i
    }

    fun isZstdBytes(header: ByteArray, len: Int = header.size): Boolean =
        len >= 4 &&
            header[0] == ZSTD_MAGIC[0] &&
            header[1] == ZSTD_MAGIC[1] &&
            header[2] == ZSTD_MAGIC[2] &&
            header[3] == ZSTD_MAGIC[3]

    fun maybeDecompressBytes(raw: ByteArray): ByteArray =
        if (isZstdBytes(raw)) {
            ZstdInputStream(ByteArrayInputStream(raw)).use { it.readBytes() }
        } else {
            raw
        }

    fun decompressIfZstd(source: File, dest: File) {
        val header = ByteArray(4)
        val read = FileInputStream(source).use { it.read(header) }
        if (isZstdBytes(header, read)) {
            ZstdInputStream(FileInputStream(source)).use { zis ->
                FileOutputStream(dest).use { out -> zis.copyTo(out) }
            }
        } else {
            FileInputStream(source).use { fis ->
                FileOutputStream(dest).use { out -> fis.copyTo(out) }
            }
        }
    }

    fun hasSqliteHeader(file: File): Boolean {
        if (!file.exists() || file.length() < SQLITE_MAGIC.size) return false
        val header = ByteArray(SQLITE_MAGIC.size)
        val read = FileInputStream(file).use { it.read(header) }
        return read == SQLITE_MAGIC.size && header.contentEquals(SQLITE_MAGIC)
    }

    fun writeStreamToFile(input: InputStream, target: File): File {
        FileOutputStream(target).use { out -> input.copyTo(out) }
        return target
    }

    fun sanitizeMediaFilename(name: String): String =
        name.substringAfterLast('/').substringAfterLast('\\').replace(Regex("""[^a-zA-Z0-9._-]"""), "_")
}
