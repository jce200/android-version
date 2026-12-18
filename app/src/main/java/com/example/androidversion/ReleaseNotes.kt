package com.example.androidversion

/**
 * Parses Google's official Android release-notes pages
 * (https://developer.android.com/about/versions/<N>/release-notes) into a
 * build ID -> label map, e.g. "DP21.261204.009" -> "Beta 2".
 *
 * Each release on those pages is a heading ("Beta 2", "Android 18 Beta 2 (December 2026)",
 * "QPR3 Beta 1", ...) followed by a table with a "Builds" row holding the build ID(s).
 * The parser is deliberately format-agnostic: it works on the HTML page as well as on
 * the markdown rendering, and only relies on "a build ID belongs to the nearest preceding
 * beta heading".
 *
 * Pure Kotlin (no Android imports) so it can be unit-tested on the JVM.
 */
object ReleaseNotes {

    /** Release-notes page URLs worth trying for an installed version, most specific first. */
    fun urlsFor(version: String, label: String): List<String> {
        val base = "https://developer.android.com/about/versions/$version"
        val qpr = Regex("QPR\\s*(\\d+)").find(label)?.groupValues?.get(1)
        return buildList {
            if (qpr != null) add("$base/qpr$qpr/release-notes")
            add("$base/release-notes")
        }
    }

    // e.g. DP21.261204.009, CP4A.261105.040.A1, BP31.250502.008
    private val BUILD_ID = Regex("\\b([A-Z]{2}\\d{1,2}[A-Z]?\\.\\d{6}\\.\\d{3}(?:\\.[A-Z]\\d+)?)\\b")

    // "Beta 2", "QPR3 Beta 1", "QPR 3 Beta 1.1", "Developer Preview 2"
    private val RELEASE_LABEL = Regex(
        "\\b((?:QPR\\s*\\d+\\s+)?(?:Beta|Developer Preview|DP)\\s+\\d+(?:\\.\\d+)?)\\b",
        RegexOption.IGNORE_CASE,
    )

    private val HTML_HEADING = Regex("<h[1-6][^>]*>(.*?)</h[1-6]>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val MD_HEADING = Regex("^\\s{0,3}#{1,6}\\s+(.+)$", RegexOption.MULTILINE)

    /**
     * @param page raw page content (HTML or markdown)
     * @param qprContext QPR number of the page (e.g. 3 for .../17/qpr3/release-notes); a bare
     *                   "Beta 2" heading on such a page becomes "QPR 3 Beta 2"
     */
    fun parse(page: String, qprContext: Int? = null): Map<String, String> {
        val cleaned = page
            .replace(Regex("<script\\b.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<style\\b.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")

        // 1. Headings (HTML <hN> or markdown #) and build IDs, in page order.
        data class Event(val pos: Int, val heading: String?, val build: String?)
        val events = mutableListOf<Event>()
        HTML_HEADING.findAll(cleaned).forEach { events += Event(it.range.first, text(it.groupValues[1]), null) }
        MD_HEADING.findAll(cleaned).forEach { events += Event(it.range.first, text(it.groupValues[1]), null) }
        val hasHeadings = events.isNotEmpty()
        BUILD_ID.findAll(cleaned).forEach { events += Event(it.range.first, null, it.groupValues[1]) }
        events.sortBy { it.pos }

        val result = linkedMapOf<String, String>()
        if (hasHeadings) {
            var current: String? = null
            for (e in events) {
                if (e.heading != null) {
                    // A heading that names no release ("Known issues", "Fixed issues") ends
                    // the previous release's section.
                    current = RELEASE_LABEL.find(e.heading)?.let { label(it.groupValues[1], qprContext) }
                } else if (e.build != null && current != null) {
                    result.putIfAbsent(e.build, current)
                }
            }
        }

        // 2. Fallback for unexpected markup: nearest preceding release name in plain text.
        if (result.isEmpty()) {
            val plain = text(cleaned)
            var current: String? = null
            val tokens = (RELEASE_LABEL.findAll(plain).map { it.range.first to ("L" + it.groupValues[1]) } +
                BUILD_ID.findAll(plain).map { it.range.first to ("B" + it.groupValues[1]) })
                .sortedBy { it.first }
            for ((_, t) in tokens) {
                if (t[0] == 'L') current = label(t.substring(1), qprContext)
                else if (current != null) result.putIfAbsent(t.substring(1), current)
            }
        }
        return result
    }

    /** Normalizes "QPR3  beta 2" -> "QPR 3 Beta 2", "DP 2" -> "Developer Preview 2". */
    private fun label(raw: String, qprContext: Int?): String {
        var s = raw.replace(Regex("\\s+"), " ").trim()
        s = s.replace(Regex("(?i)QPR ?(\\d+)"), "QPR $1")
            .replace(Regex("(?i)\\bbeta\\b"), "Beta")
            .replace(Regex("(?i)\\bdeveloper preview\\b"), "Developer Preview")
            .replace(Regex("(?i)^DP (\\d)"), "Developer Preview $1")
        if (qprContext != null && !s.startsWith("QPR")) s = "QPR $qprContext $s"
        return s
    }

    /** Strips tags and decodes the few entities that matter. */
    private fun text(html: String): String = html
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ")
        .replace("&#39;", "'")
        .replace("&quot;", "\"")
        .replace("&amp;", "&")
        .replace(Regex("[ \\t]+"), " ")
        .trim()
}
