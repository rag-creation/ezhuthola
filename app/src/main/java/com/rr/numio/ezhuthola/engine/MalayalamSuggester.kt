package com.rr.numio.ezhuthola.engine

/**
 * How often each Malayalam word is used in real text.
 * Loaded from ml_words.tsv ("word<TAB>count", one per line, most common first).
 *
 * Data: FrequencyWords by Hermit Dave (CC BY-SA 4.0), based on OpenSubtitles.
 */
class WordFrequencies(private val counts: LinkedHashMap<String, Int>) {

    fun of(word: String): Int = counts[word] ?: 0

    val size: Int get() = counts.size

    /** All counts added up: lets a count be compared with another word list's ("per million"). */
    val total: Long by lazy { counts.values.sumOf { it.toLong() } }

    fun perMillion(word: String): Float = if (total == 0L) 0f else of(word) * 1_000_000f / total

    /** Words in file order (most common first). */
    val words: Set<String> get() = counts.keys

    companion object {
        fun fromTsv(lines: Sequence<String>): WordFrequencies {
            val map = LinkedHashMap<String, Int>(100_000)
            for (line in lines) {
                val tab = line.indexOf('\t')
                if (tab <= 0) continue
                val count = line.substring(tab + 1).trim().toIntOrNull() ?: continue
                // A later list can switch a word off with 0: misspellings that slipped into
                // the main list (അദ്ധേഹം for അദ്ദേഹം) are never suggested.
                if (count <= 0) map.remove(line.substring(0, tab)) else map[line.substring(0, tab)] = count
            }
            return WordFrequencies(map)
        }
    }
}

/** What the suggestion strip shows for the word being typed. */
data class Suggestions(
    /** The Manglish letters typed, e.g. "paranju". Shown as a chip so English is one tap away. */
    val typed: String,
    /** Best Malayalam word: what space commits. */
    val best: String,
    /** Malayalam options, best first (includes [best]). */
    val words: List<String>,
    /** Next-word predictions after a space ([typed] is empty): "I " → need, want. */
    val next: Boolean = false,
)

/**
 * Engine + real-world word counts.
 *
 * 1. The engine lists the spellings the Manglish could mean.
 * 2. Loose matching finds real words that differ only in letters Manglish can't tell apart
 *    (ന/ണ, ല/ള, ശ/ഷ/സ, ട/ത, short/long vowels, k/kh…): "visheshangal" → വിശേഷങ്ങൾ.
 * 3. Everything is ranked by how common it is. Spellings nobody uses keep the engine's order.
 * 4. Words the list doesn't have are built from a real base word + ending ([SuffixSplitter]):
 *    "achanodu" → അച്ഛൻ + ോട് → അച്ഛനോട്.
 * 5. Words this person picked before or added to "Your dictionary" ([userWords]) come first,
 *    most-picked first. Their own words are found even when the word list doesn't have them
 *    (names, family words): "kunjattan" → കുഞ്ഞാട്ടൻ once it's in the dictionary.
 * 6. English words typed in Malayalam mode are written the Malayali way ([english]):
 *    "four" → ഫോർ, not പോർ. The English spelling comes first when the English word is clearly
 *    more common than the Malayalam reading; otherwise it's offered second ("mon" stays മോൻ).
 */
class MalayalamSuggester(
    private val engine: MalayalamEngine,
    private val frequencies: WordFrequencies,
    private val maxShown: Int = 5,
    private val userWords: UserWords = UserWords(),
    private val english: EnglishInMalayalam? = null,
) {
    /** Loose key → real words with that key, most common first (max 4 each). */
    private val looseIndex: Map<String, List<String>> = buildMap<String, MutableList<String>> {
        for (word in frequencies.words) {
            val list = getOrPut(looseKey(word)) { mutableListOf() }
            if (list.size < 4) list += word
        }
    }

    /**
     * "How you type it" from Your dictionary: Manglish → words (ammachy → അമ്മച്ചി). Set by the keyboard
     * whenever settings change. An exact match comes first; a word starting with what's typed
     * (3+ letters) is offered second, so it shows up while still typing.
     */
    @Volatile var shortcuts: Map<String, List<String>> = emptyMap()

    /** This person's own words by loose key; rebuilt only when they change. */
    private var personal: Map<String, List<String>> = emptyMap()
    private var personalVersion = -1

    private fun personalIndex(): Map<String, List<String>> {
        if (personalVersion != userWords.version) {
            personal = userWords.words.groupBy(::looseKey)
            personalVersion = userWords.version
        }
        return personal
    }

    /** Looser still ([laxKey]): only used when nothing real turned up. Built on first use. */
    private val laxIndex: Map<String, List<String>> by lazy {
        buildMap<String, MutableList<String>> {
            for (word in frequencies.words) {
                val list = getOrPut(laxKey(word)) { mutableListOf() }
                if (list.size < 4) list += word
            }
        }
    }

    /** Base word + ending, for forms the word list doesn't have ("keralathil" → കേരളത്തിൽ). */
    private val splitter = SuffixSplitter(realWords = { manglish ->
        // The base may be an English word: cinema + kk → സിനിമ + യ്ക്ക്, phone + inte → ഫോൺ + ിന്റെ.
        val bases = pool(manglish).also { set -> english?.of(manglish)?.let { set += it.malayalam } }
        bases += laxMatches(manglish)   // markandeyante: മാർക്കണ്ഡേയൻ is only a lax match for "markandeyan"
        val scored = bases.map { it to frequencies.of(it) }.filter { it.second > 0 }
        // Same rule as for whole words: a base spelled exactly comes before a look-alike unless
        // that's 5× as common. kuttikalum is കുട്ടി + കളും before കൂടി + കളും. Look-alikes stay
        // (അർത്ഥം for artham is a spelling, not a slip), just after.
        // A look-alike with the same vowels is just another spelling (അർത്ഥം / അർഥം) and competes
        // on how common it is; one with other vowels (കൂടി for kutti) is another word.
        val exactBases = engine.transliterate(manglish).candidates.toHashSet()
        val exactReal = scored.filter { it.first in exactBases }
        val bestExact = exactReal.maxOfOrNull { it.second } ?: 0
        val exactShapes = exactReal.mapTo(HashSet()) { vowelShape(it.first) }
        val (first, rest) = scored.partition {
            it.first in exactBases || bestExact == 0 || it.second >= bestExact * LOOSE_PENALTY ||
                vowelShape(it.first) in exactShapes
        }
        first.sortedByDescending { it.second } + rest.sortedByDescending { it.second }
    })

    fun suggest(typed: String): Suggestions = suggest(typed, withEnglish = true)

    /** Builds the typo-match index now, off the main thread, so the first typo doesn't stutter. */
    fun warmUp() {
        laxIndex.size
    }

    private fun suggest(typed: String, withEnglish: Boolean): Suggestions {
        if (typed.isEmpty()) return Suggestions("", "", emptyList())
        val pool = pool(typed)

        // Forms built from a real base word count as a bit less common than the base.
        val built = splitter.split(typed)
        pool += built.keys

        // A typed final "u" never ends in a chillu: aanu is ആണ്, not ആൺ (male). Subtitle text
        // often writes ആണ് with the old chillu form, so the list counts it as ആൺ: lend that count
        // to the ് spelling, and drop the chillu word.
        val endsInU = typed.endsWith("u", ignoreCase = true)
        if (endsInU) {
            // അച്ഛൻ → അച്ഛന് (achanu): the ് form may not be in the list itself.
            val chillus = pool.filter { it.isNotEmpty() && it.last() in CHILLU_OF.values }
            pool.removeAll(chillus.toSet())
            for (word in chillus) pool += word.dropLast(1) + LETTER_OF.getValue(word.last()) + VIRAMA
        }
        // Words the letters spell exactly beat loose look-alikes unless those are 5× as common:
        // kutti is കുട്ടി (586), not കൂടി (1652). Loose matching rescues misspellings; it
        // shouldn't override a word typed right.
        val exact = engine.transliterate(typed).candidates.toHashSet()
        val exactIsReal = exact.any { frequencies.of(it) > 0 }
        // A look-alike that starts with a different letter than any spelling of what was typed
        // is much less likely: people slip inside a word, rarely on its first letter.
        // dhanu is ധനു, not തന് (dh can be ദ ധ ഥ, never ത).
        val exactStarts = exact.mapNotNullTo(HashSet()) { it.firstOrNull() }
        fun penalty(word: String): Int = when {
            !exactIsReal || word in exact -> 1
            word.firstOrNull() !in exactStarts -> LOOSE_PENALTY * OTHER_START_PENALTY
            // Built forms too: appozhum is അപ്പോഴും (a real word, typed right), not
            // അപ്പോൾ + ും built from a look-alike base.
            else -> LOOSE_PENALTY
        }
        fun score(word: String): Int {
            val pen = penalty(word)
            val own = maxOf(frequencies.of(word), built[word] ?: 0) / pen
            if (!endsInU || !word.endsWith(VIRAMA) || word.length < 2) return own
            val chillu = CHILLU_OF[word[word.length - 2]] ?: return own
            // The chillu form's count is lent with the same penalty: a loose look-alike
            // mustn't jump ahead just because it ends in u (dhanu → തന് via തൻ).
            return maxOf(own, frequencies.of(word.dropLast(2) + chillu) / pen)
        }

        // Sorting is stable: equally-common words keep the engine's order.
        var ranked = pool.sortedWith(
            compareByDescending<String> { userWords.count(it) }.thenByDescending(::score)
        ).take(maxShown)

        // Looser spellings (skipped ്വ, doubled letters) go right after the real words found so
        // far, ahead of made-up spellings: dhvandayudham → ദ്വന്ദ്വയുദ്ധം too, not only ദ്വന്ദയുദ്ധം.
        val realCount = ranked.count { score(it) > 0 || userWords.count(it) > 0 }
        val spelled = laxMatches(typed).filter { it !in ranked.take(realCount) }
        if (spelled.isNotEmpty()) {
            ranked = (ranked.take(realCount) + spelled + ranked.drop(realCount)).distinct().take(maxShown)
        } else if (realCount == 0) {
            // Still nothing real: one-typo fixes. Offered after what was typed, never in its place.
            val fixed = typoFixes(typed)
            if (fixed.isNotEmpty()) {
                ranked = (ranked.take(1) + fixed + ranked.drop(1)).distinct().take(maxShown)
            }
        }

        // Once a real word is found, made-up spellings are just noise (ninachu → ണിനചു, നിനച്).
        // Keep only real words, plus the letters as typed so a new name can still be picked.
        fun isReal(word: String) = userWords.count(word) > 0 || frequencies.of(word) > 0 ||
            built.containsKey(word) || score(word) > 0
        if (ranked.any(::isReal)) {
            val typedAsIs = engine.primary(typed)
            ranked = ranked.filter { isReal(it) || it in spelled || it == typedAsIs }
        }

        // Chat shortcuts: "aan" is almost always ആണ് (is), rarely ആൺ (male).
        val shortcut = chatShortcut(typed.lowercase())
        shortcut?.let { word ->
            if (ranked.none { userWords.count(it) > userWords.count(word) }) {
                ranked = (listOf(word) + ranked.filter { it != word }).take(maxShown)
            }
        }

        // An English word ("four", "media"): its Malayali spelling, first or second.
        val en = if (withEnglish) english?.of(typed) else null
        // (Already first, e.g. ee → ഈ: nothing to move.)
        if (en != null && typed.length >= 2 && ranked.firstOrNull() != en.malayalam) {
            val spelled = en.malayalam
            val others = ranked.filter { it != spelled }
            val best = others.firstOrNull()
            val picked = best != null && userWords.count(best) > userWords.count(spelled)
            // A chat shortcut wins over the English reading: peru is പേര്, not the country.
            val englishFirst = !picked && shortcut == null && (userWords.count(spelled) > 0 || best == null ||
                prefersEnglish(en.perMillion, frequencies.perMillion(best)))
            ranked = (if (englishFirst) listOf(spelled) + others else listOf(best!!, spelled) + others.drop(1))
                .take(maxShown)
        }
        ranked = withShortcuts(typed.lowercase(), ranked)
        return Suggestions(typed = typed, best = ranked.first(), words = ranked)
    }

    private fun withShortcuts(typed: String, ranked: List<String>): List<String> {
        val all = shortcuts
        if (all.isEmpty()) return ranked
        val exact = all[typed].orEmpty()
        if (exact.isNotEmpty()) return (exact + ranked).distinct().take(maxShown)
        if (typed.length < 3) return ranked
        val started = all.entries.filter { it.key.startsWith(typed) }.sortedBy { it.key.length }
            .flatMap { it.value }
        if (started.isEmpty()) return ranked
        return (ranked.take(1) + started + ranked.drop(1)).distinct().take(maxShown)
    }

    /** What the engine reads [typed] as, plus real words that differ only in loose letters. */
    private fun pool(typed: String): LinkedHashSet<String> {
        val engineWords = engine.transliterate(typed).candidates
        val pool = LinkedHashSet<String>(engineWords)
        val personal = personalIndex()
        engineWords.asSequence().map(::looseKey).distinct().forEach { key ->
            looseIndex[key]?.let(pool::addAll)
            personal[key]?.let(pool::addAll)
            // ഋ is typed "ri" as often as "ru" (rishi → ഋഷി). ഋ folds to രു, so try that too,
            // but take only the ഋ words: richi must not start offering രുചി.
            if (key.startsWith(RI)) {
                val ruKey = RU + key.substring(RI.length)
                looseIndex[ruKey]?.filter { it.startsWith('ഋ') }?.let(pool::addAll)
                personal[ruKey]?.filter { it.startsWith('ഋ') }?.let(pool::addAll)
            }
        }
        return pool
    }

    /*
     * Malayalis add or drop "h" loosely, double letters by feel, skip rare conjuncts, and
     * fingers slip. These two catch what loose matching misses.
     */

    /** Real words matching [laxKey]: dvandayudham → ദ്വന്ദ്വയുദ്ധം, apprathyaksham → അപ്രത്യക്ഷം. */
    private fun laxMatches(typed: String): List<String> {
        if (!rescuable(typed)) return emptyList()
        val key = laxLength(engine.primary(typed.lowercase()))
        return byCount(laxIndex[laxKey(engine.primary(typed.lowercase()))].orEmpty().filter { closeIn(it, key) })
    }

    /** Real words one typo away: apprathysksham → അപ്രത്യക്ഷം ("s" typed for "a"). */
    private fun typoFixes(typed: String): List<String> {
        if (!rescuable(typed)) return emptyList()
        val found = LinkedHashSet<String>()
        for (variant in oneTypoAway(typed.lowercase())) {
            // A typo fix may still be doubled differently, but must not also skip a ്വ.
            val spelled = engine.primary(variant)
            val key = undoubledKey(spelled)
            laxIndex[laxKey(spelled)]?.forEach { if (undoubledKey(it) == key) found += it }
        }
        return byCount(found)
    }

    /**
     * A rescued word may not be much shorter or longer than what was typed: skipping one ്വ is
     * fine (dhvandayudham), turning dvandva into ദന്ത is not.
     */
    private fun laxLength(word: String) = looseKey(word).length
    private fun closeIn(word: String, typedLength: Int) =
        kotlin.math.abs(looseKey(word).length - typedLength) <= MAX_LENGTH_GAP

    private fun rescuable(typed: String) =
        typed.length >= RESCUE_MIN_LENGTH && typed.all { it in 'a'..'z' || it in 'A'..'Z' }

    private fun byCount(words: Collection<String>) =
        words.distinct().sortedByDescending { frequencies.of(it) }.take(RESCUE_MAX)

    /**
     * The English reading wins when the Malayalam reading isn't a real word, or when the English
     * word is used clearly more (four 240/M vs പോർ 81/M) and isn't rare (ammo 5/M stays അമ്മോ).
     */
    private fun prefersEnglish(englishPerMillion: Float, malayalamPerMillion: Float): Boolean =
        malayalamPerMillion == 0f || (englishPerMillion >= 20f && englishPerMillion > 2 * malayalamPerMillion)

    /**
     * How often the best Malayalam reading of [typed] is used ("poda" → പോടാ: common).
     * English mode uses this to leave Manglish alone instead of "correcting" it.
     */
    fun commonness(typed: String): Int =
        if (typed.isEmpty()) 0 else frequencies.of(suggest(typed, withEnglish = false).best)

    companion object {
        private const val VIRAMA = "\u0D4D"

        /** How much more common a loose look-alike must be to beat the word the letters spell. */
        private const val LOOSE_PENALTY = 5

        /** The vowels of a word, in order (letters and signs): കുട്ടി → ുി, അർത്ഥം → അ. */
        private fun vowelShape(word: String): String =
            word.filter { it in '\u0D05'..'\u0D14' || (it in '\u0D3E'..'\u0D4C') || it == '\u0D57' }
        /** Extra, on top of [LOOSE_PENALTY], for a look-alike that changes the first letter. */
        private const val OTHER_START_PENALTY = 10

        /** Manglish chat spellings that mean a different word than the letters say. */
        private val CHAT_SHORTCUTS = mapOf(
            "aan" to "ആണ്",
            "peru" to "പേര്",      // name; പറൂ stays in the strip
            "ee" to "ഈ",           // "this": the bare letter ഇ is almost never meant
            "mandi" to "മന്തി",   // the dish; മണ്ടി (fool) stays in the strip
        )

        /**
         * Days of the week: people spell the -ആഴ്ച ending many ways (aazhcha, azcha, aycha,
         * azhacha, azhchcha…), and the letters alone often land on nonsense.
         */
        private val DAYS = listOf(
            "nj[aeo]{1,2}y[ai]r" to "ഞായറാഴ്ച",
            "thin[kg]al|thingkal|tinkal" to "തിങ്കളാഴ്ച",
            "cho[wv]v?a|chowa" to "ചൊവ്വാഴ്ച",
            "budh?an" to "ബുധനാഴ്ച",
            "v[iy]{1,2}a{1,2}(zh|z|y|l)" to "വ്യാഴാഴ്ച",
            "vell?iy?" to "വെള്ളിയാഴ്ച",
            "s(h)?[ae]niy?" to "ശനിയാഴ്ച",
        ).map { (stem, word) ->
            Regex("(?:$stem)a{0,2}(?:zh|z|y|sh|s)?a?(?:chch|cch|ch)a") to word
        }

        /** "Day after tomorrow": mattannal, mattennal, matannaal → മറ്റന്നാൾ */
        private val MATTANNAL = Regex("matt?[ae]nn?a{1,2}[l]")

        fun chatShortcut(typed: String): String? {
            CHAT_SHORTCUTS[typed]?.let { return it }
            if (MATTANNAL.matches(typed)) return "മറ്റന്നാൾ"
            if (typed.endsWith("cha")) for ((regex, word) in DAYS) if (regex.matches(typed)) return word
            return null
        }

        /** ന → ൻ, ണ → ൺ, ര → ർ, ല → ൽ, ള → ൾ */
        private val CHILLU_OF = mapOf('ന' to 'ൻ', 'ണ' to 'ൺ', 'ര' to 'ർ', 'ല' to 'ൽ', 'ള' to 'ൾ')
        private val LETTER_OF = CHILLU_OF.entries.associate { (letter, chillu) -> chillu to letter }

        /** Letters Manglish can't tell apart are folded together. */
        private val fold: Map<Char, String> = buildMap {
            // vowel length: ാ ീ ൂ േ ോ → short (ാ disappears like the inherent a)
            put('ാ', ""); put('ീ', "ി"); put('ൂ', "ു"); put('േ', "െ"); put('ോ', "ൊ"); put('ൌ', "ൊ"); put('ൗ', "ൊ")
            put('ആ', "അ"); put('ഈ', "ഇ"); put('ഊ', "ഉ"); put('ഏ', "എ"); put('ഓ', "ഒ")
            // letters Manglish typers really mix up (g/k, b/p stay separate: people type those right)
            put('ഖ', "ക"); put('ഘ', "ഗ"); put('ഛ', "ച"); put('ഝ', "ജ")   // kh/k, gh/g, chh/ch, jh/j
            put('ഠ', "ത"); put('ഢ', "ദ"); put('ഥ', "ത"); put('ധ', "ദ")   // aspirates (ട→ത, ഡ→ദ below)
            put('ഃ', "")                                                  // dukham → ദുഃഖം
            put('ഋ', "രു")                                                // rushi → ഋഷി, runam → ഋണം
            put('ഫ', "പ"); put('ഭ', "ബ")
            put('ട', "ത")                                                 // t: ട or ത
            put('ഡ', "ദ")                                                 // d: ദ or ഡ
            put('ണ', "ന"); put('ള', "ല"); put('റ', "ര"); put('ഴ', "ല")
            put('ശ', "സ"); put('ഷ', "സ")
            // chillus → letter + virama
            put('ൻ', "ന്"); put('ൺ', "ന്"); put('ർ', "ര്"); put('ൽ', "ല്"); put('ൾ', "ല്"); put('ം', "മ്")
        }

        /**
         * Manglish "ch" is usually written double: ചേച്ചി (chechi), അച്ഛൻ (achan).
         * ൃ is typed "ru" or "ri": hrudayam → ഹൃദയം, thrissur → തൃശ്ശൂർ.
         */
        private val foldPairs = listOf(
            "ച്ഛ" to "ച", "ച്ച" to "ച",
            "ങ്ക" to "ങ", "ങ്ങ" to "ങ",     // bhayangara → ഭയങ്കര
            "ഷ്ട്ട" to "ഷ്ട",                 // ishttam → ഇഷ്ടം
            "ന്ദ" to "ണ്ട",                   // nd: chandanam → ചന്ദനം, not only ണ്ട
            "ദ്ധ" to "ദ", "ധ്ധ" to "ദ",       // yudham → യുദ്ധം (dh is often ദ്ധ)
            "ദ്ദ" to "ദ",                     // adeham / adheham → അദ്ദേഹം
            "ണ്ഡ" to "ണ്ട",                   // nd: markandeyan → മാർക്കണ്ഡേയൻ
            "ത്ഥ" to "ത",                     // artham → അർത്ഥം / അർഥം
            "ഞ്ജ" to "ഞ്ഞ",                   // anuranjanam → അനുരഞ്ജനം
            "ത്ക" to "ല്ക", "ൽക" to "ല്ക",   // ghatolkachan → ഘടോത്കചൻ / ഘടോൽക്കചൻ
            "ത്പ" to "ല്പ", "ൽപ" to "ല്പ",   // uthpannam / ulpannam → ഉത്പന്നം / ഉൽപ്പന്നം

            "\u0D4D\u0D30\u0D41" to "\u0D43", "\u0D4D\u0D30\u0D3F" to "\u0D43", // ്രു, ്രി → ൃ
        )

        /**
         * Manglish "th" inside a word is often ത്ത: പത്തനംതിട്ട (pathanamthitta).
         * Not at the very start or end, or "but" would match ബൂത്ത് (booth).
         */
        private val doubleTha = Regex("(?<=.)ത്ത(?!്$)")

        /** Manglish "tt" inside a word is often റ്റ: mattoru → മറ്റൊരു. Not at the end ("but" ≠ ബൂത്ത്). */
        private val rtta = Regex("റ്റ(?!്$)")

        /** Loose spellings of രി and രു (റ folds to ര), for "rishi" → ഋഷി. */
        private const val RI = "രി"
        private const val RU = "രു"

        /** Words shorter than this are too easy to "fix" into something else. */
        private const val RESCUE_MIN_LENGTH = 5
        private const val RESCUE_MAX = 3

        /** How many letters/signs a rescued word may differ in length from what was typed. */
        private const val MAX_LENGTH_GAP = 2

        /** Keys next to each other on QWERTY: the usual slips (s for a, n for m…). */
        private val NEIGHBOURS: Map<Char, String> = mapOf(
            'q' to "wa", 'w' to "qes", 'e' to "wrd", 'r' to "etf", 't' to "ryg", 'y' to "tuh",
            'u' to "yij", 'i' to "uok", 'o' to "ipl", 'p' to "o", 'a' to "qsz", 's' to "awdz",
            'd' to "sfe", 'f' to "dgr", 'g' to "fht", 'h' to "gjy", 'j' to "hku", 'k' to "jli",
            'l' to "ko", 'z' to "asx", 'x' to "zc", 'c' to "xv", 'v' to "cb", 'b' to "vn",
            'n' to "bm", 'm' to "n",
        )

        /** Letters people most often leave out or add: vowels, h (dh/th/kh), v, y, r. */
        private const val OFTEN_SKIPPED = "aeiouhvyr"

        /** Every spelling one slip away: a letter missing, extra, swapped with its neighbour, or mistyped. */
        internal fun oneTypoAway(word: String): Set<String> = buildSet {
            for (i in word.indices) {
                add(word.removeRange(i, i + 1))                                       // extra letter
                if (i + 1 < word.length) add(word.substring(0, i) + word[i + 1] + word[i] + word.substring(i + 2))
                for (c in NEIGHBOURS[word[i]].orEmpty()) add(word.substring(0, i) + c + word.substring(i + 1))
            }
            for (i in 0..word.length) for (c in OFTEN_SKIPPED) add(word.substring(0, i) + c + word.substring(i))
            remove(word)
        }

        /**
         * [looseKey], plus what Manglish typers skip: ്വ (dvandvam typed dvandam) and
         * doubled letters (apprathyaksham for അപ്രത്യക്ഷം).
         */
        internal fun laxKey(word: String): String =
            looseKey(word).replace("\u0D4D\u0D35", "").replace(doubled, "$1")

        /** [looseKey] with doubled letters made single, but ്വ kept. */
        private fun undoubledKey(word: String): String = looseKey(word).replace(doubled, "$1")

        private val doubled = Regex("(\\p{L})\u0D4D\\1")

        fun looseKey(word: String): String {
            var w = word
            for ((from, to) in foldPairs) if (from in w) w = w.replace(from, to)
            if ("റ്റ" in w) w = w.replace(rtta, "ട്ട")
            if ("ത്ത" in w) w = w.replace(doubleTha, "ത")
            return buildString(w.length) {
                for (c in w) append(fold[c] ?: c)
            }
        }
    }
}