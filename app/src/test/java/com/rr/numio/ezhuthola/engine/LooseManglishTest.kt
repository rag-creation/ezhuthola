package com.rr.numio.ezhuthola.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * How Malayalis really type: "h" added or dropped (dh, kh, gh), letters doubled by feel,
 * rare conjuncts skipped, and the odd finger slip. These are real inputs from testing.
 */
class LooseManglishTest {

    private val rules = MalayalamRules.fromJson(javaClass.getResource("/ezhuthola_rules.json")!!.readText())
    private val engine = MalayalamEngine(rules)

    // Like the keyboard: the main list plus Ezhuthola's own extra words.
    private val suggester = MalayalamSuggester(
        engine,
        WordFrequencies.fromTsv(
            javaClass.getResource("/ml_words.tsv")!!.readText().lineSequence() +
                javaClass.getResource("/ml_extra_words.tsv")!!.readText().lineSequence()
        ),
    )

    private fun primary(typed: String) = engine.transliterate(typed).primary
    private fun best(typed: String) = suggester.suggest(typed).best
    private fun strip(typed: String) = suggester.suggest(typed).words

    // ---- dh is usually ദ ---------------------------------------------------------

    @Test fun dhIsDaByDefault() {
        assertEquals("ദൈവം", primary("dhaivam"))
        assertEquals("ദൂരം", primary("dhooram"))
        assertEquals("ദൈവം", best("dhaivam"))
        assertEquals("ദൂരം", best("dhooram"))
    }

    @Test fun realDhaWordsStillWin() {
        assertEquals("ധൈര്യം", best("dhairyam"))
        assertEquals("ധ്യാനം", best("dhyanam"))
        assertEquals("മധുരം", best("madhuram"))
        assertEquals("അധ്യാപകൻ", best("adhyapakan"))
        assertTrue("ധനം" in strip("dhanam"))
    }

    @Test fun dhCanBeDoubledOrTha() {
        assertEquals("ബുദ്ധി", best("budhi"))
        assertEquals("ബുദ്ധി", best("buddhi"))
        assertEquals("യുദ്ധം", best("yudham"))
        assertEquals("കഥ", best("kadha"))
    }

    @Test fun ndhIsOneConjunct() {
        assertEquals("ന്ധ", primary("ndha"))
        assertEquals("ബന്ധം", best("bandham"))
        assertEquals("സന്ധ്യ", best("sandhya"))
        assertEquals("അന്ധൻ", best("andhan"))
    }

    @Test fun ndCanBeNda() {
        assertEquals("സുന്ദരി", best("sundari"))
        assertEquals("ചന്ദ്രൻ", best("chandran"))
        assertEquals("നന്ദി", best("nandi"))
        assertEquals("സന്ദേശം", best("sandesham"))
    }

    // ---- ർ inside a word -------------------------------------------------------------

    @Test fun deadRBeforeAConsonantIsChillu() {
        assertEquals("അർജുൻ", primary("arjun"))
        assertEquals("സർവം", primary("sarvam"))
        assertEquals("വിദ്യാർഥി", best("vidhyarthi"))
        assertEquals("ചേർത്ത്", best("cherth"))
    }

    @Test fun rBeforeYStaysJoined() {
        assertEquals("ധൈര്യം", best("dhairyam"))
        assertTrue(primary("dhairyam").contains("ര്യ"))
    }

    // ---- Skipped conjuncts, doubled letters, typos ---------------------------------

    @Test fun skippedVaStillFindsTheWord() {
        // Typed without the second ്വ, the way people do.
        assertTrue("ദ്വന്ദ്വയുദ്ധം" in strip("dhvandayudham"), strip("dhvandayudham").toString())
        assertEquals("ദ്വന്ദ്വയുദ്ധം", best("dvandvayudham"))
    }

    @Test fun doubledLetterStillFindsTheWord() {
        assertEquals("അപ്രത്യക്ഷം", best("apprathyaksham"))
        assertEquals("അപ്രത്യക്ഷം", best("aprathyaksham"))
    }

    @Test fun oneTypoIsOfferedNotForced() {
        // "s" where "a" belongs (they're neighbours on the keyboard), plus a doubled p.
        val words = strip("apprathysksham")
        assertEquals("അപ്രത്യക്ഷം", words[1], words.toString())   // one tap away…
        assertTrue(words[0] != "അപ്രത്യക്ഷം")                      // …but space keeps what was typed
    }

    @Test fun shortWordsAreNotFixed() {
        // Too short to guess a typo safely: no surprise words.
        assertEquals(listOf("ക്സ്യ്ഖ്"), strip("xyq").take(1))
    }

    @Test fun realWordsAreNotDisturbed() {
        assertEquals("ശാന്തം", best("santham"))
        assertEquals("സ്വന്തം", best("swantham"))
        assertEquals("കുട്ടികൾ", best("kuttikal"))
        assertEquals("വിശേഷങ്ങൾ", best("visheshangal"))
        assertEquals("ഞാൻ", best("njan"))
        assertEquals("പറഞ്ഞു", best("paranju"))
    }

    // ---- The six words from real-world testing ----------------------------------------

    @Test fun ghatolkachan() {
        // ൽ/ത് before k are two spellings of the same sound: ഘടോൽക്കചൻ / ഘടോത്കചൻ.
        assertEquals("ഘടോത്കചൻ", best("ghatolkachan"))
        assertEquals("ഘടോത്കചൻ", best("ghatothkachan"))
    }

    @Test fun markandeyan() {
        // nd can be ണ്ഡ, and "rk" can stand for ർക്ക.
        assertEquals("മാർക്കണ്ഡേയൻ", best("markandeyan"))
        assertEquals("മാർക്കണ്ഡേയൻ", best("markkandeyan"))
    }

    @Test fun dvandvam() {
        assertEquals("ദ്വന്ദ്വം", best("dvandvam"))
        // Skipping ്വ must not turn it into an unrelated shorter word (ദന്ത).
        assertTrue("ദന്ത" !in strip("dvandva"), strip("dvandva").toString())
    }

    @Test fun kadankatha() {
        assertEquals("കടങ്കഥ", best("kadankatha"))
        assertEquals("കടംകഥ", best("kadamkatha"))
    }

    @Test fun enteAchante() {
        assertEquals("എന്റെ", best("ente"))
        assertEquals("അച്ഛന്റെ", best("achante"))
    }

    // ---- Old and new spellings are both fine ------------------------------------------

    @Test fun bothSpellingStylesAreOffered() {
        assertTrue(strip("vargam").containsAll(listOf("വർഗം", "വർഗ്ഗം")))
        assertTrue(strip("artham").containsAll(listOf("അർഥം", "അർത്ഥം")))
    }

    @Test fun oneTypoAwayCoversTheUsualSlips() {
        val v = MalayalamSuggester.oneTypoAway("abc")
        assertTrue("bc" in v)     // extra letter
        assertTrue("bac" in v)    // swapped
        assertTrue("sbc" in v)    // neighbour key (a → s)
        assertTrue("ahbc" in v)   // skipped h
        assertTrue("abc" !in v)
    }

    @Test fun njCanBeNchMidWord() {
        // "inji" is how people type ഇഞ്ചി (ginger); nj can stand for ഞ്ച too, not only ഞ്ഞ / ഞ്ജ.
        assertEquals("ഇഞ്ചി", best("inji"))
        // ...without breaking the usual ഞ്ഞ words.
        assertEquals("മഞ്ഞ", best("manja"))
        assertEquals("പറഞ്ഞു", best("paranju"))
    }

    @Test fun kollavarshamAndItsMonths() {
        // sh is ശ by default; words people write with ഷ come from the word list.
        assertEquals("കൊല്ലവർഷം", best("kollavarsham"))
        assertEquals("ചിങ്ങം", best("chingam"))
        assertEquals("വൃശ്ചികം", best("vrischikam"))
        // dhanu: a look-alike starting with another letter (തന്, via the common തൻ) mustn't win.
        assertEquals("ധനു", best("dhanu"))
    }

    // ---- Found by the word check (Nov 16, 2026) -----------------------------------

    @Test fun doubledDIsOftenDdha() {
        assertEquals("അദ്ദേഹം", best("addeham"))
        assertEquals("ഉദ്ദേശം", best("uddesham"))
    }

    @Test fun mbhIsAnuswaramPlusBha() {
        assertEquals("സംഭവം", best("sambhavam"))
        assertEquals("ഗംഭീരം", best("gambheeram"))
        assertTrue("സംബന്ധം" in strip("sambandham"))
        assertEquals("അമ്പലം", best("ambalam"))   // mb is still മ്പ when that's the word
    }

    @Test fun mAtTheStartBeforeR() {
        assertTrue("മൃഗം" in strip("mrugam"))
        assertTrue(strip("mrugam").none { it.startsWith("ം") })
    }

    @Test fun ruAtTheStartCanBeRu() {
        assertTrue("ഋഷി" in strip("rushi"))
        assertTrue("ഋണം" in strip("runam"))
        assertTrue("ഋതു" in strip("ruthu"))
    }

    @Test fun riAtTheStartCanBeRu() {
        assertTrue("ഋഷി" in strip("rishi"))
        assertTrue("ഋതു" in strip("rithu"))
        assertTrue(strip("richi").none { it.startsWith("രു") })   // only ഋ words, not രുചി
    }

    @Test fun commonNames() {
        assertEquals("റഷീദ്", best("rasheed"))
        assertTrue("രസീത്" in strip("rasheed"))   // the receipt word is still there
        assertTrue("നൗഷാദ്" in strip("noushad"))
        assertTrue("ഷമീർ" in strip("shameer"))
    }

    @Test fun zhStaysZh() {
        assertEquals("അപ്പോഴും", best("appozhum"))
        assertEquals("വീഴും", best("veezhum"))
    }

    @Test fun exactBaseBeatsLookAlikeBase() {
        assertEquals("കുട്ടികളും", best("kuttikalum"))
    }

    @Test fun nkCanBeChilluPlusK() {
        assertTrue("പെൺകുട്ടികൾ" in strip("penkuttikal"))
    }

    @Test fun addehamHowEverItsTyped() {
        // അദ്ധേഹം is a misspelling in the main list, switched off in ml_extra_words.tsv.
        for (typed in listOf("addeham", "adheham", "addheham", "adeham")) {
            assertEquals("അദ്ദേഹം", best(typed), typed)
        }
    }

    @Test fun sambandhamFirst() {
        assertEquals("സംബന്ധം", best("sambandham"))
    }

    @Test fun filmsStatesRivers() {
        assertEquals("നരസിംഹം", best("narasimham"))
        assertEquals("പുലിമുരുകൻ", best("pulimurukan"))
        assertEquals("ഗോദാവരി", best("godavari"))
        assertEquals("കാവേരി", best("kaveri"))
    }

    @Test fun festivalsAndActors() {
        assertEquals("പൂരം", best("pooram"))
        assertEquals("മകരവിളക്ക്", best("makaravilakku"))
        assertEquals("മോഹൻലാൽ", best("mohanlal"))
        assertEquals("മമ്മൂട്ടി", best("mammootti"))
    }

    @Test fun finalYIsI() {
        assertEquals("മമ്മൂട്ടി", best("mammootty"))
        assertEquals("മമ്മൂട്ടി", primary("mammootty"))
        assertEquals("പൊയ്", primary("poy"))
    }

    @Test fun joinedNamesUseChillu() {
        assertEquals("മോഹൻലാൽ", best("mohanlal"))
        assertTrue("മൊഹൻലാൽ" in engine.transliterate("mohanlal").candidates)
    }

    @Test fun singleChCanBeDoubled() {
        assertEquals("നിനച്ചു", best("ninachu"))
    }

    @Test fun noMadeUpWordsOnceARealOneIsFound() {
        val words = strip("ninachu")
        assertTrue("ണിനചു" !in words, words.toString())
        assertTrue("ണിനച്" !in words, words.toString())
        assertEquals("നിനച്ചു", words.first())
    }
}
