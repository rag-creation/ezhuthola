package com.rr.numio.ezhuthola.engine

/**
 * Next-word prediction learned from your own typing, kept only on the phone.
 *
 * Every time two words are typed one after the other ("I need"), the pair is counted. After a
 * word and a space, the strip offers the words that most often came next ("I" → need, want).
 * Works the same for English and Malayalam: a pair is two words exactly as they were typed
 * (ഞാൻ → വരാം), and the keyboard only shows the ones in the mode you're in.
 *
 * The previous word is matched without case ("I" and "i" are the same), the next word keeps
 * the case it was typed in, so names stay capitalised.
 */
class NextWords(private val maxPairs: Int = MAX_PAIRS) {

    /** previous word (lowercase) → next word → times typed. */
    private val pairs = HashMap<String, HashMap<String, Int>>()
    private var size = 0

    /** True when something changed since the last save. */
    var dirty = false
        private set

    val pairCount: Int get() = size

    /** Count "[previous] [next]" once more. */
    fun learn(previous: String, next: String) {
        if (!usable(previous) || !usable(next)) return
        val key = previous.lowercase()
        val after = pairs.getOrPut(key) { HashMap() }
        // "Need" and "need" after the same word are one pair: keep the newest form.
        val old = after.keys.firstOrNull { it.equals(next, ignoreCase = true) }
        val count = if (old != null) after.remove(old)!! else 0.also { size++ }
        after[next] = count + 1
        dirty = true
        if (size > maxPairs) trim()
    }

    /** Up to [limit] words that came after [previous], most often first. */
    fun predict(previous: String, limit: Int = 3, accept: (String) -> Boolean = { true }): List<String> {
        val after = pairs[previous.lowercase()] ?: return emptyList()
        return after.entries
            .filter { accept(it.key) }
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(limit)
            .map { it.key }
    }

    /** How many times "[previous] [next]" was typed. */
    fun count(previous: String, next: String): Int =
        pairs[previous.lowercase()]?.entries?.firstOrNull { it.key.equals(next, ignoreCase = true) }?.value ?: 0

    fun clear() {
        if (size == 0) return
        pairs.clear()
        size = 0
        dirty = true
    }

    /** One pair per line: previous, next, count, separated by tabs. Marks it saved. */
    fun toTsv(): String {
        dirty = false
        val out = StringBuilder()
        for ((previous, after) in pairs) {
            for ((next, count) in after) out.append(previous).append('\t').append(next).append('\t').append(count).append('\n')
        }
        return out.toString()
    }

    /**
     * Too many pairs: drop the ones typed only once, then halve the rest, until it fits.
     * Old one-offs go first, the pairs you type all the time stay.
     */
    private fun trim() {
        while (size > maxPairs * 9 / 10) {
            val it = pairs.values.iterator()
            while (it.hasNext()) {
                val after = it.next()
                val e = after.entries.iterator()
                while (e.hasNext()) {
                    val pair = e.next()
                    val halved = pair.value / 2
                    if (halved <= 0) { e.remove(); size-- } else pair.setValue(halved)
                }
                if (after.isEmpty()) it.remove()
            }
        }
    }

    companion object {
        /** About 300 KB on the phone at most. */
        const val MAX_PAIRS = 20_000
        private const val MAX_WORD = 30

        /** A word worth learning: letters (any script), no digits, not too long. */
        fun usable(word: String): Boolean =
            word.isNotEmpty() && word.length <= MAX_WORD && word.any { it.isLetter() } &&
                word.none { it.isDigit() || it.isWhitespace() || it == '\t' }

        /**
         * Your own pairs first (whatever you type most), then the starter list fills the rest
         * ("I " → need, want, am on day one, from Tatoeba sentences).
         */
        fun predict(
            mine: NextWords?,
            starter: NextWords?,
            previous: String,
            limit: Int,
            accept: (String) -> Boolean = { true },
        ): List<String> {
            val out = ArrayList<String>(limit)
            mine?.predict(previous, limit, accept)?.let(out::addAll)
            if (out.size < limit && starter != null) {
                for (w in starter.predict(previous, limit * 2, accept)) {
                    if (out.size >= limit) break
                    if (out.none { it.equals(w, ignoreCase = true) }) out += w
                }
            }
            return out
        }

        fun fromTsv(text: String, maxPairs: Int = MAX_PAIRS): NextWords {
            val words = NextWords(maxPairs)
            for (line in text.lineSequence()) {
                val parts = line.split('\t')
                if (parts.size != 3) continue
                val count = parts[2].toIntOrNull() ?: continue
                if (count <= 0 || !usable(parts[0]) || !usable(parts[1])) continue
                val after = words.pairs.getOrPut(parts[0].lowercase()) { HashMap() }
                if (after.put(parts[1], count) == null) words.size++
            }
            return words
        }

        /**
         * The last two words before the cursor when the text ends "word word " — the pair just
         * typed. Null after punctuation, a number or a new line: "Hi. I " teaches nothing.
         */
        fun lastPair(before: CharSequence): Pair<String, String>? {
            val text = before.toString()
            if (!text.endsWith(" ") || text.endsWith("  ")) return null
            val words = text.dropLast(1).split(' ')
            if (words.size < 2) return null
            val next = words[words.size - 1]
            val previous = words[words.size - 2]
            if (!isWord(previous) || !isWord(next)) return null
            return previous to next
        }

        /** The last word before the cursor when the text ends "word " (nothing after it yet). */
        fun lastWord(before: CharSequence): String? {
            val text = before.toString()
            if (!text.endsWith(" ") || text.endsWith("  ")) return null
            val word = text.dropLast(1).substringAfterLast(' ').substringAfterLast('\n')
            return word.takeIf(::isWord)
        }

        /** Letters, marks (Malayalam vowel signs), joiners and apostrophes only: "don't", "ഞാൻ". */
        private fun isWord(w: String): Boolean =
            usable(w) && w.all {
                it.isLetter() || it == '\'' || it == '‌' || it == '‍' ||
                    Character.getType(it).let { t ->
                        t == Character.NON_SPACING_MARK.toInt() || t == Character.COMBINING_SPACING_MARK.toInt()
                    }
            }
    }
}
