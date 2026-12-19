package app.kana.learn.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import app.kana.learn.model.CustomDeck
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsState
import app.kana.learn.model.UserBackupSnapshot
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

enum class ApkgErrorKind(val code: String) {
    CORRUPT_APKG("corrupt_apkg"),
    STORAGE_FULL("storage_full"),
    EMPTY_DECK("empty_deck"),
}

sealed class ApkgImportResult {
    data class Success(
        val deck: CustomDeck,
        val cards: List<SrsCard>,
        val extractedMediaCount: Int,
    ) : ApkgImportResult()

    data class Failure(
        val kind: ApkgErrorKind,
        val message: String,
    ) : ApkgImportResult()
}

object BackupAndApkgImporter {
    private const val MAX_MEDIA_FILES = 400
    private const val MIN_FREE_BYTES = 8L * 1024L * 1024L
    private val DIGITS_ONLY = Regex("""^\d+$""")

    private val backupJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
        isLenient = true
    }

    fun exportBackupJson(
        db: KanaDatabase,
        nowMs: Long = System.currentTimeMillis(),
    ): String = backupJson.encodeToString(db.exportSnapshot(nowMs))

    fun importBackupJson(
        db: KanaDatabase,
        jsonText: String,
    ): Result<UserBackupSnapshot> = runCatching {
        val snapshot = backupJson.decodeFromString<UserBackupSnapshot>(jsonText)
        db.restoreSnapshot(snapshot)
        snapshot
    }

    fun cleanAnkiHtmlPreservingRuby(raw: String): String =
        ApkgParserHelpers.cleanAnkiHtmlPreservingRuby(raw)

    fun parseMediaManifestBytes(rawBytes: ByteArray?): Map<String, String> =
        ApkgParserHelpers.parseMediaManifestBytes(rawBytes)

    fun importApkg(
        context: Context,
        inputStream: InputStream,
        fileName: String,
        db: KanaDatabase? = null,
        nowMs: Long = System.currentTimeMillis(),
    ): ApkgImportResult {
        if (context.filesDir.usableSpace < MIN_FREE_BYTES) {
            return ApkgImportResult.Failure(
                ApkgErrorKind.STORAGE_FULL,
                "Not enough storage space to unpack this deck.",
            )
        }

        val deckId = "deck_${nowMs.toString(36)}"
        val stagingDir = File(context.cacheDir, "apkg_stage_$deckId").apply { mkdirs() }
        val mediaStageDir = File(stagingDir, "raw_media").apply { mkdirs() }
        var dbFileRaw: File? = null
        var dbPriority = -1
        var mediaManifestBytes: ByteArray? = null

        return try {
            var entryCount = 0
            ZipInputStream(inputStream).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entryCount += 1
                    val name = entry.name.substringAfterLast('/')
                    if (!entry.isDirectory) {
                        when (name) {
                            "collection.anki21b" -> if (dbPriority < 3) {
                                dbPriority = 3
                                dbFileRaw = ApkgParserHelpers.writeStreamToFile(zip, File(stagingDir, "col_raw"))
                            }
                            "collection.anki21" -> if (dbPriority < 2) {
                                dbPriority = 2
                                dbFileRaw = ApkgParserHelpers.writeStreamToFile(zip, File(stagingDir, "col_raw"))
                            }
                            "collection.anki2" -> if (dbPriority < 1) {
                                dbPriority = 1
                                dbFileRaw = ApkgParserHelpers.writeStreamToFile(zip, File(stagingDir, "col_raw"))
                            }
                            "media" -> mediaManifestBytes = zip.readBytes()
                            else -> if (DIGITS_ONLY.matches(name)) {
                                ApkgParserHelpers.writeStreamToFile(zip, File(mediaStageDir, name))
                            }
                        }
                    }
                    zip.closeEntry()
                }
            }

            if (entryCount == 0 || dbFileRaw == null) {
                return ApkgImportResult.Failure(
                    ApkgErrorKind.CORRUPT_APKG,
                    "No Anki collection database was found inside this .apkg archive.",
                )
            }

            val sqliteFile = File(stagingDir, "collection.sqlite")
            ApkgParserHelpers.decompressIfZstd(dbFileRaw!!, sqliteFile)
            if (!ApkgParserHelpers.hasSqliteHeader(sqliteFile)) {
                return ApkgImportResult.Failure(
                    ApkgErrorKind.CORRUPT_APKG,
                    "The collection database inside this .apkg file is unreadable.",
                )
            }

            val parsed = parseAnkiSqlite(sqliteFile, deckId, fileName, nowMs)
            if (parsed.cards.isEmpty()) {
                return ApkgImportResult.Failure(
                    ApkgErrorKind.EMPTY_DECK,
                    "This .apkg file contains zero readable cards.",
                )
            }

            val mediaDir = File(context.filesDir, "apkg_media/$deckId").apply { mkdirs() }
            val indexToFilename = ApkgParserHelpers.parseMediaManifestBytes(mediaManifestBytes)
            val filenameToIndex = indexToFilename.entries.associate { (k, v) -> v to k }
            var extractedMedia = 0
            for (fname in parsed.referencedMedia) {
                if (extractedMedia >= MAX_MEDIA_FILES) break
                val idxName = filenameToIndex[fname] ?: continue
                val staged = File(mediaStageDir, idxName)
                if (!staged.exists()) continue
                val dest = File(mediaDir, ApkgParserHelpers.sanitizeMediaFilename(fname))
                ApkgParserHelpers.decompressIfZstd(staged, dest)
                extractedMedia += 1
            }

            val deck = CustomDeck(
                id = deckId,
                name = parsed.deckName,
                cardCount = parsed.cards.size,
                importedAt = nowMs,
                sourceFile = fileName,
            )

            db?.let { database ->
                database.upsertCustomDeck(deck)
                database.upsertSrsCards(parsed.cards)
            }

            ApkgImportResult.Success(deck, parsed.cards, extractedMedia)
        } catch (e: IOException) {
            val msg = (e.message ?: "").lowercase()
            if (e is ZipException) {
                ApkgImportResult.Failure(ApkgErrorKind.CORRUPT_APKG, "This .apkg archive appears damaged.")
            } else if (msg.contains("enospc") || msg.contains("no space") || msg.contains("disk full")) {
                ApkgImportResult.Failure(ApkgErrorKind.STORAGE_FULL, "Storage ran out while importing the deck.")
            } else {
                ApkgImportResult.Failure(ApkgErrorKind.CORRUPT_APKG, "Unable to read this .apkg file.")
            }
        } catch (_: SQLiteException) {
            ApkgImportResult.Failure(ApkgErrorKind.CORRUPT_APKG, "The SQLite deck database is corrupt.")
        } catch (_: Exception) {
            ApkgImportResult.Failure(ApkgErrorKind.CORRUPT_APKG, "Could not parse this .apkg archive.")
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    private data class ParsedDeck(
        val deckName: String,
        val cards: List<SrsCard>,
        val referencedMedia: Set<String>,
    )

    private fun parseAnkiSqlite(
        sqliteFile: File,
        deckId: String,
        fileName: String,
        nowMs: Long,
    ): ParsedDeck {
        val fallbackName = fileName
            .removeSuffix(".apkg")
            .removeSuffix(".APKG")
            .replace(Regex("[_-]+"), " ")
            .trim()
            .ifBlank { "Imported Deck" }

        val db = SQLiteDatabase.openDatabase(sqliteFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        return try {
            val deckName = readDeckName(db) ?: fallbackName
            val cards = mutableListOf<SrsCard>()
            val referencedMedia = linkedSetOf<String>()

            db.rawQuery("SELECT id, tags, flds FROM notes ORDER BY id", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val nid = cursor.getString(0) ?: cards.size.toString()
                    val flds = cursor.getString(2) ?: ""
                    val fields = flds.split('\u001F')

                    val sounds = ApkgParserHelpers.SOUND_REGEX.findAll(flds).map { it.groupValues[1] }.distinct().toList()
                    val audio1 = sounds.getOrNull(0)
                    val audio2 = sounds.getOrNull(1)
                    if (audio1 != null) referencedMedia.add(audio1)
                    if (audio2 != null) referencedMedia.add(audio2)

                    val cleaned = fields.map(ApkgParserHelpers::cleanAnkiHtmlPreservingRuby).filter { it.isNotBlank() }
                    if (cleaned.isEmpty()) continue

                    val isRichJapanese = fields.size >= 10 && ApkgParserHelpers.cleanAnkiHtmlPreservingRuby(fields[3]).isNotBlank()
                    val frontText: String
                    val readingText: String
                    val backText: String
                    val exampleJp: String
                    val exampleEn: String

                    if (isRichJapanese) {
                        frontText = ApkgParserHelpers.cleanAnkiHtmlPreservingRuby(fields[0]).ifBlank { cleaned[0] }
                        readingText = ApkgParserHelpers.cleanAnkiHtmlPreservingRuby(fields[2].ifBlank { fields[1] })
                        backText = ApkgParserHelpers.cleanAnkiHtmlPreservingRuby(fields[3]).ifBlank { cleaned.getOrElse(1) { cleaned[0] } }
                        exampleJp = ApkgParserHelpers.cleanAnkiHtmlPreservingRuby(fields.getOrElse(7) { "" })
                        exampleEn = ApkgParserHelpers.cleanAnkiHtmlPreservingRuby(fields.getOrElse(10) { fields.getOrElse(8) { "" } })
                    } else if (cleaned.size >= 3) {
                        frontText = cleaned[0]
                        readingText = cleaned[1]
                        backText = cleaned[2]
                        exampleJp = ""
                        exampleEn = cleaned.getOrElse(3) { "" }
                    } else {
                        frontText = cleaned[0]
                        readingText = ""
                        backText = cleaned.getOrElse(1) { cleaned[0] }
                        exampleJp = ""
                        exampleEn = ""
                    }

                    cards.add(
                        SrsCard(
                            id = "${deckId}_$nid",
                            deckId = deckId,
                            state = SrsState.NEW.id,
                            dueAt = nowMs,
                            frontText = frontText,
                            readingText = readingText,
                            backText = backText,
                            exampleJp = exampleJp,
                            exampleEn = exampleEn,
                            wordAudio = audio1?.let { "apkg_media/$deckId/${ApkgParserHelpers.sanitizeMediaFilename(it)}" } ?: "",
                            sentenceAudio = audio2?.let { "apkg_media/$deckId/${ApkgParserHelpers.sanitizeMediaFilename(it)}" } ?: "",
                            noteId = "note_${deckId}_$nid",
                            cardOrd = 0,
                            queueOrd = cards.size,
                        ),
                    )
                }
            }
            ParsedDeck(deckName, cards, referencedMedia)
        } finally {
            db.close()
        }
    }

    private fun readDeckName(db: SQLiteDatabase): String? {
        runCatching {
            db.rawQuery("SELECT name FROM decks WHERE id != 1 LIMIT 1", null).use { c ->
                if (c.moveToFirst()) {
                    val found = c.getString(0)?.replace('\u001F', '/')?.trim()
                    if (!found.isNullOrBlank()) return found
                }
            }
        }
        runCatching {
            db.rawQuery("SELECT decks FROM col LIMIT 1", null).use { c ->
                if (c.moveToFirst()) {
                    val raw = c.getString(0) ?: return@runCatching
                    val obj = backupJson.parseToJsonElement(raw).jsonObject
                    for ((_, v) in obj) {
                        val name = (v as? JsonObject)?.get("name")?.jsonPrimitive?.content
                        if (!name.isNullOrBlank() && name != "Default") return name
                    }
                }
            }
        }
        return null
    }
}
