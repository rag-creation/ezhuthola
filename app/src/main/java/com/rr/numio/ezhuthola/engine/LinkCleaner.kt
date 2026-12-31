package com.rr.numio.ezhuthola.engine

/**
 * Takes the tracking parts out of copied links, so the link you paste is the link:
 * youtu.be/abc?si=XyZ → youtu.be/abc, ...?utm_source=wa&fbclid=… → the page alone.
 *
 * The rules are ClearURLs' (https://github.com/ClearURLs/Rules, LGPL-3.0, by Kevin Roebert and
 * the ClearURLs contributors), converted to clearurls_rules.txt by tools/make_clearurls.py.
 * Applied the way the ClearURLs add-on does, all offline:
 * - a site's rules apply when its pattern matches the link and no exception does;
 * - a redirect wrapper (google.com/url?q=…) is swapped for the real link inside it;
 * - raw rules are cut out of the link; query and #fragment fields whose whole name matches
 *   a rule are removed. Everything else stays exactly as it was.
 */
class LinkCleaner private constructor(private val sites: List<Site>) {

    private class Site(
        val pattern: Regex,
        val rules: List<Regex>,
        val raw: List<Regex>,
        val exceptions: List<Regex>,
        val redirects: List<Regex>,
    ) {
        fun appliesTo(url: String) = pattern.containsMatchIn(url) && exceptions.none { it.containsMatchIn(url) }
    }

    /** [text] with every link in it cleaned. Text without links comes back as it was. */
    fun cleanText(text: String): String =
        if (!text.contains("://")) text else LINK.replace(text) { cleanLink(it.value) }

    /** One link, cleaned. */
    fun cleanLink(link: String): String {
        var url = link
        // A redirect can wrap another redirect: follow a few, never loop.
        repeat(MAX_REDIRECTS) {
            val inner = unwrap(url) ?: return@repeat
            if (inner == url) return@repeat
            url = inner
        }
        for (site in sites) {
            if (!site.appliesTo(url)) continue
            for (r in site.raw) url = r.replace(url, "")
            url = dropFields(url, site.rules)
        }
        return url
    }

    /** The real link inside a redirect wrapper, or null. */
    private fun unwrap(url: String): String? {
        for (site in sites) {
            if (!site.appliesTo(url)) continue
            for (r in site.redirects) {
                val inner = r.find(url)?.groupValues?.getOrNull(1)?.takeIf { it.isNotEmpty() } ?: continue
                val decoded = percentDecode(inner)
                if (decoded.startsWith("http://") || decoded.startsWith("https://")) return decoded
            }
        }
        return null
    }

    private fun dropFields(url: String, rules: List<Regex>): String {
        if (rules.isEmpty()) return url
        val hashAt = url.indexOf('#')
        val beforeHash = if (hashAt >= 0) url.substring(0, hashAt) else url
        val fragment = if (hashAt >= 0) url.substring(hashAt + 1) else null
        val queryAt = beforeHash.indexOf('?')
        val base = if (queryAt >= 0) beforeHash.substring(0, queryAt) else beforeHash
        val query = if (queryAt >= 0) beforeHash.substring(queryAt + 1) else null

        fun keep(field: String): Boolean {
            val key = field.substringBefore('=')
            return key.isEmpty() || rules.none { it.matches(key) }
        }
        val keptQuery = query?.split('&')?.filter { it.isNotEmpty() && keep(it) }
        // A fragment is only fields when it looks like them (#a=1&b=2); "#section" stays.
        val keptFragment = when {
            fragment == null -> null
            '=' in fragment -> fragment.split('&').filter { it.isNotEmpty() && keep(it) }.joinToString("&")
            else -> fragment
        }

        val out = StringBuilder(base)
        if (!keptQuery.isNullOrEmpty()) out.append('?').append(keptQuery.joinToString("&"))
        if (!keptFragment.isNullOrEmpty()) out.append('#').append(keptFragment)
        return out.toString()
    }

    companion object {
        /** A link: http(s):// up to the next space. Trailing ).,!? are punctuation, not link. */
        private val LINK = Regex("""https?://[^\s<>"]+[^\s<>"().,!?:;'\]]""")
        private const val MAX_REDIRECTS = 3

        /** Reads clearurls_rules.txt. A rule Java can't read (JavaScript-only syntax) is skipped. */
        fun fromRules(lines: Sequence<String>): LinkCleaner {
            val sites = ArrayList<Site>()
            var pattern: Regex? = null
            var rules = ArrayList<Regex>()
            var raw = ArrayList<Regex>()
            var exceptions = ArrayList<Regex>()
            var redirects = ArrayList<Regex>()
            fun finish() {
                pattern?.let { sites += Site(it, rules, raw, exceptions, redirects) }
                pattern = null
                rules = ArrayList(); raw = ArrayList(); exceptions = ArrayList(); redirects = ArrayList()
            }
            fun rx(s: String) = runCatching { Regex(s, RegexOption.IGNORE_CASE) }.getOrNull()

            for (line in lines) {
                if (line.isEmpty() || line.startsWith("#")) continue
                val parts = line.split('\t')
                when (parts[0]) {
                    "P" -> {
                        finish()
                        pattern = parts.getOrNull(2)?.let(::rx)
                    }
                    // A field rule must match the whole field name, as in ClearURLs (^rule$).
                    "R" -> parts.getOrNull(1)?.let { rx("^(?:$it)$") }?.let(rules::add)
                    "W" -> parts.getOrNull(1)?.let(::rx)?.let(raw::add)
                    "E" -> parts.getOrNull(1)?.let(::rx)?.let(exceptions::add)
                    "D" -> parts.getOrNull(1)?.let(::rx)?.let(redirects::add)
                }
            }
            finish()
            return LinkCleaner(sites)
        }

        /** %xx → the character (UTF-8). Anything that isn't valid is left as it was. */
        private fun percentDecode(s: String): String {
            if ('%' !in s) return s
            val bytes = java.io.ByteArrayOutputStream()
            var i = 0
            while (i < s.length) {
                val c = s[i]
                if (c == '%' && i + 3 <= s.length) {
                    val hex = s.substring(i + 1, i + 3).toIntOrNull(16)
                    if (hex != null) { bytes.write(hex); i += 3; continue }
                }
                bytes.write(c.toString().toByteArray(Charsets.UTF_8))
                i++
            }
            return bytes.toString(Charsets.UTF_8.name())
        }
    }
}
