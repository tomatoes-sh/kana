package app.kana.learn.sync

import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.CustomDeck
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.ReviewLogEntry
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsState
import app.kana.learn.model.UserBackupSnapshot
import app.kana.learn.model.UserSettings

/**
 * Pure, deterministic cloud-sync snapshot preparation and non-destructive merge engine.
 * Keeps every Firestore document far below the 1 MiB limit by filtering untouched built-in
 * Core 6k defaults and chunking subcollections (`<= 120` mastery, `<= 250` SRS, `<= 400` logs).
 */
object CloudSyncMerger {
    const val MASTERY_CHUNK_SIZE = 120
    const val SRS_CHUNK_SIZE = 250
    const val REVIEW_LOG_CHUNK_SIZE = 400
    const val MAX_SYNCED_REVIEW_LOGS = 2000
    const val SAFE_CHUNK_JSON_CHARS = 600_000

    fun filterSyncableSrsCards(cards: List<SrsCard>): List<SrsCard> = cards.filter { card ->
        if (card.deckId != "core2k6k") {
            true
        } else {
            card.state != SrsState.NEW.id ||
                card.fsrs.reps > 0 ||
                card.fsrs.lapses > 0 ||
                card.lastReviewAt != null ||
                card.introducedDay != null ||
                card.flag != 0 ||
                card.suspended ||
                card.buriedUntilDay != null ||
                card.isLeech
        }
    }

    fun prepareReviewLogsForCloud(logs: List<ReviewLogEntry>): List<ReviewLogEntry> = logs
        .sortedByDescending { it.reviewedAt }
        .take(MAX_SYNCED_REVIEW_LOGS)
        .reversed()
        .map { it.copy(id = 0L, prevCardJson = "") }

    fun <T> chunkItems(items: List<T>, chunkSize: Int): List<List<T>> =
        if (items.isEmpty()) emptyList() else items.chunked(chunkSize.coerceAtLeast(1))

    /** Splits [items] into valid JSON array chunks obeying both [maxItemsPerChunk] and [maxJsonChars]. */
    fun <T> chunkItemsByJsonBudget(
        items: List<T>,
        maxItemsPerChunk: Int,
        maxJsonChars: Int = SAFE_CHUNK_JSON_CHARS,
        encodeItem: (T) -> String,
    ): List<Pair<Int, String>> {
        if (items.isEmpty()) return emptyList()
        val limitItems = maxItemsPerChunk.coerceAtLeast(1)
        val limitChars = maxJsonChars.coerceAtLeast(32)
        val out = mutableListOf<Pair<Int, String>>()
        val current = StringBuilder("[")
        var count = 0
        for (item in items) {
            val encoded = encodeItem(item)
            if (encoded.length + 2 > limitChars) continue
            val sep = if (count == 0) 0 else 1
            if (count > 0 && (count >= limitItems || current.length + sep + encoded.length + 1 > limitChars)) {
                current.append(']')
                out.add(count to current.toString())
                current.setLength(0)
                current.append('[')
                count = 0
            }
            if (count > 0) current.append(',')
            current.append(encoded)
            count += 1
        }
        if (count > 0) {
            current.append(']')
            out.add(count to current.toString())
        }
        return out
    }

    /** Encodes as many leading elements of [items] as fit cleanly inside [maxJsonChars] as valid JSON. */
    fun <T> encodeListWithinJsonBudget(items: List<T>, maxJsonChars: Int, encodeItem: (T) -> String): String {
        if (items.isEmpty()) return "[]"
        val sb = StringBuilder("[")
        var count = 0
        for (item in items) {
            val encoded = encodeItem(item)
            val sep = if (count == 0) 0 else 1
            if (sb.length + sep + encoded.length + 1 > maxJsonChars) break
            if (count > 0) sb.append(',')
            sb.append(encoded)
            count += 1
        }
        return sb.append(']').toString()
    }

    fun hasMeaningfulProgress(snapshot: UserBackupSnapshot): Boolean {
        val s = snapshot.settings
        if (s.totalXp > 0 || s.streakDays > 0 || s.katakanaUnlocked || s.crossScriptUnlocked) return true
        if (snapshot.completedUnitIds.isNotEmpty() || snapshot.unitCompletedAt.isNotEmpty()) return true
        if (snapshot.unlockedBadges.isNotEmpty() || snapshot.unlockedStickers.isNotEmpty()) return true
        if (snapshot.customDecks.isNotEmpty() || snapshot.reviewLogs.isNotEmpty()) return true
        if (snapshot.confusions.isNotEmpty()) return true
        if (snapshot.masteryRecords.any { it.level > 0 || it.totalShown > 0 || it.mnemonic.isNotBlank() }) return true
        if (filterSyncableSrsCards(snapshot.srsCards).any {
                it.state != SrsState.NEW.id || it.fsrs.reps > 0 || it.lastReviewAt != null || it.flag != 0 || it.suspended
            }
        ) return true
        return false
    }

    fun mergeSnapshots(
        local: UserBackupSnapshot,
        remote: UserBackupSnapshot,
        nowMs: Long = System.currentTimeMillis(),
    ): UserBackupSnapshot {
        val mergedUnits = mergeTimestampMaps(
            buildTimestampMap(local.completedUnitIds, local.unitCompletedAt, local.exportedAt),
            buildTimestampMap(remote.completedUnitIds, remote.unitCompletedAt, remote.exportedAt),
        )
        val mergedBadges = mergeTimestampMaps(
            buildTimestampMap(local.unlockedBadges, local.badgeUnlockedAt, local.exportedAt),
            buildTimestampMap(remote.unlockedBadges, remote.badgeUnlockedAt, remote.exportedAt),
        )
        val mergedStickers = mergeTimestampMaps(
            buildTimestampMap(local.unlockedStickers, local.stickerUnlockedAt, local.exportedAt),
            buildTimestampMap(remote.unlockedStickers, remote.stickerUnlockedAt, remote.exportedAt),
        )
        val mergedCustomDecks = mergeCustomDecks(local.customDecks, remote.customDecks)
        val mergedMastery = mergeMasteryRecords(local.masteryRecords, remote.masteryRecords)
        val mergedCards = mergeSrsCards(local.srsCards, remote.srsCards)
        val mergedConfusions = mergeConfusions(local.confusions, remote.confusions)
        val mergedLogs = mergeReviewLogs(local.reviewLogs, remote.reviewLogs)
        val mergedSettings = mergeSettings(local.settings, remote.settings, local.exportedAt, remote.exportedAt)

        return UserBackupSnapshot(
            version = 2,
            exportedAt = maxOf(nowMs, local.exportedAt, remote.exportedAt),
            settings = mergedSettings,
            srsCards = mergedCards,
            masteryRecords = mergedMastery,
            confusions = mergedConfusions,
            completedUnitIds = mergedUnits.keys.toList(),
            unlockedBadges = mergedBadges.keys.toList(),
            unlockedStickers = mergedStickers.keys.toList(),
            unitCompletedAt = mergedUnits,
            badgeUnlockedAt = mergedBadges,
            stickerUnlockedAt = mergedStickers,
            customDecks = mergedCustomDecks,
            reviewLogs = mergedLogs,
        )
    }

    private fun buildTimestampMap(ids: List<String>, map: Map<String, Long>, fallbackTs: Long): Map<String, Long> {
        val out = linkedMapOf<String, Long>()
        for (id in ids) out[id] = map[id] ?: fallbackTs
        for ((id, ts) in map) out[id] = out[id]?.let { minOf(it, ts) } ?: ts
        return out
    }

    private fun mergeTimestampMaps(a: Map<String, Long>, b: Map<String, Long>): Map<String, Long> {
        val out = linkedMapOf<String, Long>().apply { putAll(a) }
        for ((k, ts) in b) out[k] = out[k]?.let { minOf(it, ts) } ?: ts
        return out
    }

    private fun mergeCustomDecks(local: List<CustomDeck>, remote: List<CustomDeck>): List<CustomDeck> {
        val byId = linkedMapOf<String, CustomDeck>().apply { local.forEach { put(it.id, it) } }
        for (d in remote) {
            val prev = byId[d.id]
            if (prev == null || d.importedAt > prev.importedAt) byId[d.id] = d
        }
        return byId.values.sortedByDescending { it.importedAt }
    }

    private fun mergeMasteryRecords(
        local: List<MasteryRecord>,
        remote: List<MasteryRecord>,
    ): List<MasteryRecord> {
        val byChar = linkedMapOf<String, MasteryRecord>()
        for (rec in local) byChar[rec.charId] = rec
        for (rem in remote) {
            val loc = byChar[rem.charId]
            if (loc == null) {
                byChar[rem.charId] = rem
            } else {
                val locTouch = maxOf(loc.lastCorrectAt ?: 0L, loc.lastWrongAt ?: 0L)
                val remTouch = maxOf(rem.lastCorrectAt ?: 0L, rem.lastWrongAt ?: 0L)
                val primary = when {
                    rem.level != loc.level -> if (rem.level > loc.level) rem else loc
                    remTouch != locTouch -> if (remTouch > locTouch) rem else loc
                    else -> if (rem.totalCorrect > loc.totalCorrect) rem else loc
                }
                val secondary = if (primary === rem) loc else rem
                val mergedMnemonic = when {
                    rem.mnemonic.isNotBlank() && loc.mnemonic.isNotBlank() ->
                        if (remTouch >= locTouch) rem.mnemonic else loc.mnemonic
                    rem.mnemonic.isNotBlank() -> rem.mnemonic
                    else -> loc.mnemonic
                }
                val mergedDailyMisses = linkedMapOf<String, Int>().apply {
                    putAll(loc.dailyMisses)
                    rem.dailyMisses.forEach { (day, cnt) -> put(day, maxOf(get(day) ?: 0, cnt)) }
                }
                val mergedDays = (loc.distinctCorrectDays + rem.distinctCorrectDays).distinct().sorted()
                val mergedChecks = (primary.checksAtCurrentLevel + secondary.checksAtCurrentLevel)
                    .distinctBy { Triple(it.timestamp, it.format, it.responseMs) }
                    .sortedBy { it.timestamp }
                    .takeLast(12)
                byChar[rem.charId] = primary.copy(
                    checksAtCurrentLevel = mergedChecks,
                    distinctCorrectDays = mergedDays,
                    contrastPassed = loc.contrastPassed || rem.contrastPassed,
                    audioPassed = loc.audioPassed || rem.audioPassed,
                    speedPassed = loc.speedPassed || rem.speedPassed,
                    typedPassed = loc.typedPassed || rem.typedPassed,
                    lookalikePassed = loc.lookalikePassed || rem.lookalikePassed,
                    typedFastAfterGap = loc.typedFastAfterGap || rem.typedFastAfterGap,
                    lastCorrectAt = maxNullable(loc.lastCorrectAt, rem.lastCorrectAt),
                    lastWrongAt = maxNullable(loc.lastWrongAt, rem.lastWrongAt),
                    totalShown = maxOf(loc.totalShown, rem.totalShown),
                    totalCorrect = maxOf(loc.totalCorrect, rem.totalCorrect),
                    totalWrong = maxOf(loc.totalWrong, rem.totalWrong),
                    dailyMisses = mergedDailyMisses,
                    mnemonic = mergedMnemonic,
                )
            }
        }
        return byChar.values.toList()
    }

    private fun mergeSrsCards(local: List<SrsCard>, remote: List<SrsCard>): List<SrsCard> {
        val byId = linkedMapOf<String, SrsCard>().apply { local.forEach { put(it.id, it) } }
        for (rem in remote) byId[rem.id] = byId[rem.id]?.let { pickFresherCard(it, rem) } ?: rem
        return byId.values.toList()
    }

    private fun pickFresherCard(a: SrsCard, b: SrsCard): SrsCard {
        val aRev = a.lastReviewAt ?: 0L
        val bRev = b.lastReviewAt ?: 0L
        if (aRev != bRev) return if (bRev > aRev) b else a
        val aTouched = a.state != SrsState.NEW.id || a.fsrs.reps > 0 || a.flag != 0 || a.suspended
        val bTouched = b.state != SrsState.NEW.id || b.fsrs.reps > 0 || b.flag != 0 || b.suspended
        if (aTouched != bTouched) return if (bTouched) b else a
        if (a.fsrs.reps != b.fsrs.reps) return if (b.fsrs.reps > a.fsrs.reps) b else a
        return if (b.dueAt > a.dueAt) b else a
    }

    private fun mergeConfusions(
        local: List<ConfusionEntry>,
        remote: List<ConfusionEntry>,
    ): List<ConfusionEntry> {
        val byPair = linkedMapOf<Pair<String, String>, ConfusionEntry>()
        for (c in local) byPair[c.shownId to c.pickedId] = c
        for (r in remote) {
            val key = r.shownId to r.pickedId
            val l = byPair[key]
            byPair[key] = if (l == null) r else ConfusionEntry(
                shownId = r.shownId,
                pickedId = r.pickedId,
                count = maxOf(l.count, r.count),
                lastAt = maxOf(l.lastAt, r.lastAt),
            )
        }
        return byPair.values.sortedByDescending { it.count }
    }

    private fun mergeReviewLogs(
        local: List<ReviewLogEntry>,
        remote: List<ReviewLogEntry>,
    ): List<ReviewLogEntry> = (local + remote)
        .distinctBy { Triple(it.cardId, it.reviewedAt, it.grade) }
        .sortedByDescending { it.reviewedAt }
        .take(MAX_SYNCED_REVIEW_LOGS)
        .reversed()

    private fun mergeSettings(
        local: UserSettings,
        remote: UserSettings,
        localExportedAt: Long,
        remoteExportedAt: Long,
    ): UserSettings {
        val localTs = if (local.settingsUpdatedAt > 0L) local.settingsUpdatedAt else localExportedAt
        val remoteTs = if (remote.settingsUpdatedAt > 0L) remote.settingsUpdatedAt else remoteExportedAt
        val base = if (remoteTs > localTs) remote else local

        val (bestDay, bestStreak) = when {
            (remote.lastStudyDay ?: "") > (local.lastStudyDay ?: "") -> remote.lastStudyDay to remote.streakDays
            (local.lastStudyDay ?: "") > (remote.lastStudyDay ?: "") -> local.lastStudyDay to local.streakDays
            else -> (local.lastStudyDay ?: remote.lastStudyDay) to maxOf(local.streakDays, remote.streakDays)
        }
        val (bestTodayKey, bestSessionsToday) = when {
            (remote.sessionsTodayKey ?: "") > (local.sessionsTodayKey ?: "") ->
                remote.sessionsTodayKey to remote.sessionsToday
            (local.sessionsTodayKey ?: "") > (remote.sessionsTodayKey ?: "") ->
                local.sessionsTodayKey to local.sessionsToday
            else -> (local.sessionsTodayKey ?: remote.sessionsTodayKey) to maxOf(local.sessionsToday, remote.sessionsToday)
        }
        val mergedDaruma = linkedMapOf<String, Int>().apply {
            putAll(local.darumaEyesByTrack)
            remote.darumaEyesByTrack.forEach { (track, eyes) -> put(track, maxOf(get(track) ?: 0, eyes)) }
        }
        return base.copy(
            onboardingDone = local.onboardingDone || remote.onboardingDone,
            authPromptSeen = true,
            katakanaUnlocked = local.katakanaUnlocked || remote.katakanaUnlocked,
            crossScriptUnlocked = local.crossScriptUnlocked || remote.crossScriptUnlocked,
            streakDays = bestStreak,
            lastStudyDay = bestDay,
            sessionsToday = bestSessionsToday,
            sessionsTodayKey = bestTodayKey,
            totalXp = maxOf(local.totalXp, remote.totalXp),
            darumaEyesByTrack = mergedDaruma,
            settingsUpdatedAt = maxOf(localTs, remoteTs),
        )
    }

    private fun maxNullable(a: Long?, b: Long?): Long? = when {
        a == null -> b
        b == null -> a
        else -> maxOf(a, b)
    }
}
