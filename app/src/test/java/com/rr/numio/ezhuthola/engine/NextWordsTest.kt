package com.rr.numio.ezhuthola.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NextWordsTest {

    @Test fun mostTypedComesFirst() {
        val n = NextWords()
        repeat(3) { n.learn("I", "need") }
        repeat(2) { n.learn("i", "want") }
        n.learn("I", "am")
        assertEquals(listOf("need", "want", "am"), n.predict("I"))
        assertEquals(listOf("need", "want", "am"), n.predict("i"))
        assertEquals(emptyList(), n.predict("you"))
    }

    @Test fun malayalamPairsWork() {
        val n = NextWords()
        n.learn("ഞാൻ", "വരാം")
        n.learn("ഞാൻ", "വരാം")
        n.learn("ഞാൻ", "പോയി")
        assertEquals(listOf("വരാം", "പോയി"), n.predict("ഞാൻ"))
    }

    @Test fun onlyTheWantedScript() {
        val n = NextWords()
        n.learn("ok", "bro")
        n.learn("ok", "ശരി")
        assertEquals(listOf("bro"), n.predict("ok") { it.all { c -> c.code < 128 } })
    }

    @Test fun caseOfTheNextWordIsKept() {
        val n = NextWords()
        n.learn("with", "david")
        n.learn("with", "David")
        assertEquals(listOf("David"), n.predict("with"))
        assertEquals(2, n.count("With", "david"))
    }

    @Test fun savesAndLoads() {
        val n = NextWords()
        repeat(2) { n.learn("I", "need") }
        n.learn("need", "to")
        val back = NextWords.fromTsv(n.toTsv())
        assertEquals(2, back.count("i", "need"))
        assertEquals(listOf("to"), back.predict("need"))
        assertEquals(2, back.pairCount)
    }

    @Test fun staysSmall() {
        val n = NextWords(maxPairs = 100)
        repeat(50) { n.learn("I", "need") } // typed a lot: must survive
        for (i in 0 until 500) n.learn("w${'a' + i % 26}${'a' + i / 26}", "x")
        assertTrue(n.pairCount <= 100)
        assertEquals("need", n.predict("I").first())
    }

    @Test fun clearForgetsEverything() {
        val n = NextWords()
        n.learn("I", "need")
        n.clear()
        assertEquals(emptyList(), n.predict("I"))
    }

    @Test fun pairsFromTheText() {
        assertEquals("I" to "need", NextWords.lastPair("so I need "))
        assertEquals("don't" to "know", NextWords.lastPair("I don't know "))
        assertEquals("ഞാൻ" to "വരാം", NextWords.lastPair("ഞാൻ വരാം "))
        assertNull(NextWords.lastPair("Hi. I "))      // punctuation in between
        assertNull(NextWords.lastPair("I need"))       // word not finished
        assertNull(NextWords.lastPair("at 5 pm "))     // a number
        assertNull(NextWords.lastPair("hi\nthere "))   // a new line
        assertNull(NextWords.lastPair("need "))        // only one word
    }

    @Test fun wordBeforeTheCursor() {
        assertEquals("I", NextWords.lastWord("I "))
        assertEquals("need", NextWords.lastWord("so I need "))
        assertEquals("ഞാൻ", NextWords.lastWord("ഞാൻ "))
        assertNull(NextWords.lastWord("Hi. "))
        assertNull(NextWords.lastWord("I"))
        assertNull(NextWords.lastWord("I  "))
    }

    @Test fun junkIsNotLearned() {
        val n = NextWords()
        n.learn("I", "")
        n.learn("call", "5pm")
        n.learn("", "x")
        assertEquals(0, n.pairCount)
    }

    @Test fun starterListFillsIn() {
        val starter = NextWords.fromTsv(javaClass.getResource("/en_pairs.tsv")!!.readText(), Int.MAX_VALUE)
        assertEquals("to", NextWords.predict(null, starter, "need", 3).first())
        assertEquals("you", NextWords.predict(null, starter, "thank", 3).first())
        // Your own pairs come first.
        val mine = NextWords().apply { repeat(2) { learn("need", "bro") } }
        assertEquals(listOf("bro", "to"), NextWords.predict(mine, starter, "need", 2))
        // Nothing harmful or explicit is offered.
        for (w in listOf("kill", "killed", "hang")) {
            assertTrue(NextWords.predict(null, starter, w, 10).none { it.endsWith("self") || it.endsWith("selves") })
        }
        assertTrue(NextWords.predict(null, starter, "oral", 10).none { it == "sex" })
    }
}
