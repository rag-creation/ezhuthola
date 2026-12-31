package com.rr.numio.ezhuthola.engine

import kotlin.test.Test
import kotlin.test.assertEquals

class LinkCleanerTest {

    private val cleaner = LinkCleaner.fromRules(
        javaClass.getResource("/clearurls_rules.txt")!!.readText().lineSequence() +
            javaClass.getResource("/ezhuthola_link_rules.txt")!!.readText().lineSequence()
    )

    private fun clean(s: String) = cleaner.cleanText(s)

    @Test fun commonShareLinks() {
        assertEquals("https://youtu.be/dQw4w9WgXcQ", clean("https://youtu.be/dQw4w9WgXcQ?si=AbCdEf123"))
        assertEquals(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            clean("https://www.youtube.com/watch?v=dQw4w9WgXcQ&pp=ygU&feature=share"),
        )
        assertEquals("https://www.instagram.com/reel/C1abc/", clean("https://www.instagram.com/reel/C1abc/?igsh=MWx4eW"))
        assertEquals(
            "https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC",
            clean("https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC?si=a1b2c3"),
        )
        assertEquals("https://www.facebook.com/share/p/abc/", clean("https://www.facebook.com/share/p/abc/?mibextid=WC7FNe"))
        assertEquals("https://x.com/user/status/123", clean("https://x.com/user/status/123?s=46"))
    }

    @Test fun instagramNewTrackingFieldsGoToo() {
        assertEquals(
            "https://www.instagram.com/reel/Dhnp_7RqU8B/",
            clean("https://www.instagram.com/reel/Dhnp_7RqU8B/?cnvx=abc123NXQx"),
        )
        assertEquals(
            "https://www.instagram.com/p/Cxyz/?img_index=2",
            clean("https://www.instagram.com/p/Cxyz/?img_index=2&igsh=MWx4&someNewThing=1"),
        )
    }

    @Test fun trackingFieldsGoRealOnesStay() {
        assertEquals(
            "https://example.com/page?id=5",
            clean("https://example.com/page?id=5&utm_source=whatsapp&utm_medium=social&fbclid=IwAR0x"),
        )
        assertEquals("https://github.com/rag-creation/ezhuthola#readme", clean("https://github.com/rag-creation/ezhuthola#readme"))
    }

    @Test fun redirectsAreUnwrapped() {
        assertEquals(
            "https://example.com/a",
            clean("https://www.google.com/url?q=https%3A%2F%2Fexample.com%2Fa%3Futm_source%3Dx&sa=D"),
        )
    }

    @Test fun shopping() {
        assertEquals(
            "https://www.amazon.in/dp/B0ABC12345",
            clean("https://www.amazon.in/dp/B0ABC12345/ref=sr_1_3?crid=2X&keywords=phone&qid=17&sr=8-3"),
        )
    }

    @Test fun linksInsideText() {
        assertEquals(
            "Watch this https://youtu.be/abc123, so good!",
            clean("Watch this https://youtu.be/abc123?si=XyZ, so good!"),
        )
        assertEquals("no links here", clean("no links here"))
        assertEquals("ഞാൻ വരാം", clean("ഞാൻ വരാം"))
    }
}
