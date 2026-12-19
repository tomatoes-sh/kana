package app.kana.learn.engine

import app.kana.learn.model.KanaChar
import kotlin.math.abs
import kotlin.random.Random

object AntiSerialShuffler {

    fun <T> fisherYates(
        items: List<T>,
        rng: Random = Random.Default,
    ): List<T> {
        if (items.size <= 1) return items.toList()
        val arr = items.toMutableList()
        for (i in arr.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = arr[i]
            arr[i] = arr[j]
            arr[j] = tmp
        }
        return arr
    }

    /**
     * True when 3+ characters appear in strictly ascending gojuon chart order.
     */
    fun isAscendingGojuonOrder(chars: List<KanaChar>): Boolean {
        if (chars.size < 3) return false
        for (i in 1 until chars.size) {
            if (chars[i].gojuonIndex <= chars[i - 1].gojuonIndex) return false
        }
        return true
    }

    /**
     * True when `runLength` (default 3) consecutive same-script items walk
     * sequentially up or down the gojuon chart (e.g. a -> i -> u or u -> i -> a).
     */
    fun hasGojuonRun(chars: List<KanaChar>, runLength: Int = 3): Boolean {
        if (chars.size < runLength) return false
        var ascRun = 1
        var descRun = 1
        for (i in 1 until chars.size) {
            val prev = chars[i - 1]
            val curr = chars[i]
            if (prev.script == curr.script && curr.gojuonIndex == prev.gojuonIndex + 1) {
                ascRun += 1
                descRun = 1
            } else if (prev.script == curr.script && curr.gojuonIndex == prev.gojuonIndex - 1) {
                descRun += 1
                ascRun = 1
            } else {
                ascRun = 1
                descRun = 1
            }
            if (ascRun >= runLength || descRun >= runLength) return true
        }
        return false
    }

    fun isGojuonAdjacent(a: KanaChar, b: KanaChar): Boolean =
        a.script == b.script && abs(a.gojuonIndex - b.gojuonIndex) == 1

    fun hasAdjacentGojuonPair(chars: List<KanaChar>): Boolean {
        for (i in 1 until chars.size) {
            if (isGojuonAdjacent(chars[i - 1], chars[i])) return true
        }
        return false
    }

    fun scoreSerialPenalty(chars: List<KanaChar>): Int {
        var penalty = 0
        if (isAscendingGojuonOrder(chars)) penalty += 100
        if (hasGojuonRun(chars, 3)) penalty += 50
        for (i in 1 until chars.size) {
            val a = chars[i - 1]
            val b = chars[i]
            if (isGojuonAdjacent(a, b)) penalty += 8
            if (a.id == b.id) penalty += 6
        }
        return penalty
    }

    /**
     * Strictly forbids gojuon chart order in any sequence, unit, or 4-option list,
     * and repairs adjacent gojuon pairs (|a.gojuonIndex - b.gojuonIndex| == 1)
     * whenever a non-adjacent arrangement exists.
     */
    fun antiSerialShuffle(
        chars: List<KanaChar>,
        rng: Random = Random.Default,
    ): List<KanaChar> {
        if (chars.size <= 1) return chars.toList()
        if (chars.size == 2) {
            return if (rng.nextBoolean()) listOf(chars[0], chars[1]) else listOf(chars[1], chars[0])
        }

        var best = fisherYates(chars, rng)
        var bestScore = scoreSerialPenalty(best)
        if (bestScore == 0) return best

        for (attempt in 0 until 32) {
            val candidate = fisherYates(chars, rng)
            val score = scoreSerialPenalty(candidate)
            if (score == 0) return candidate
            if (score < bestScore) {
                best = candidate
                bestScore = score
            }
        }

        // Exact randomized backtracking for small lists (4-8 items, e.g. 4-option lists & cluster drills)
        if (chars.size in 4..8) {
            findExactZeroPenalty(fisherYates(chars, rng))?.let { return it }
        }

        // Deterministic local swap repair for larger sequences (e.g. 30-prompt diagnostic, 71-char gate)
        val repaired = repairSequence(best, rng)
        return if (scoreSerialPenalty(repaired) <= bestScore) repaired else best
    }

    private fun findExactZeroPenalty(pool: List<KanaChar>): List<KanaChar>? {
        val n = pool.size
        val used = BooleanArray(n)
        val path = ArrayList<KanaChar>(n)

        fun backtrack(): Boolean {
            if (path.size == n) {
                return !isAscendingGojuonOrder(path) && !hasGojuonRun(path, 3)
            }
            val prev = path.lastOrNull()
            for (i in 0 until n) {
                if (used[i]) continue
                val next = pool[i]
                if (prev != null && (isGojuonAdjacent(prev, next) || prev.id == next.id)) continue
                used[i] = true
                path.add(next)
                if (backtrack()) return true
                path.removeAt(path.lastIndex)
                used[i] = false
            }
            return false
        }

        return if (backtrack()) path.toList() else null
    }

    private fun repairSequence(initial: List<KanaChar>, rng: Random): List<KanaChar> {
        val arr = initial.toMutableList()
        val maxPasses = arr.size * 3
        for (pass in 0 until maxPasses) {
            val currentPenalty = scoreSerialPenalty(arr)
            if (currentPenalty == 0) return arr
            var improved = false

            for (i in 1 until arr.size) {
                if (!isGojuonAdjacent(arr[i - 1], arr[i]) && arr[i - 1].id != arr[i].id) continue
                val startOffset = rng.nextInt(arr.size)
                var bestSwap = -1
                var bestSwapPenalty = currentPenalty
                for (step in 0 until arr.size) {
                    val j = (startOffset + step) % arr.size
                    if (j == i) continue
                    val tmp = arr[i]
                    arr[i] = arr[j]
                    arr[j] = tmp
                    val p = scoreSerialPenalty(arr)
                    if (p < bestSwapPenalty) {
                        bestSwapPenalty = p
                        bestSwap = j
                    }
                    arr[j] = arr[i]
                    arr[i] = tmp
                    if (bestSwapPenalty == 0) break
                }
                if (bestSwap >= 0) {
                    val tmp = arr[i]
                    arr[i] = arr[bestSwap]
                    arr[bestSwap] = tmp
                    improved = true
                    break
                }
            }

            if (isAscendingGojuonOrder(arr)) {
                val tmp = arr[0]
                arr[0] = arr[arr.lastIndex]
                arr[arr.lastIndex] = tmp
                improved = true
            }
            if (!improved) break
        }
        return arr
    }
}
