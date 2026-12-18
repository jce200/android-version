package com.example.androidversion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesTest {

    private val markdown = """
        # Android 18 release notes

        ### Beta 2

        | **Release date** | December 17, 2026 |
        |---|---|
        | **Builds** | DP21.261204.009 |
        | **Security patch level** | 2026-12-05 |
        | **Google Play services** | 26.41.31 |

        ### Beta 1

        | **Release date** | December 3, 2026 |
        |---|---|
        | **Builds** | DP21.261120.006 |

        ## Android 18 Beta 2 (December 2026)

        ### What's new in Beta 1

        Fixed an issue on DP21.261120.004 devices.
    """.trimIndent()

    private val html = """
        <html><head><script>var x = "Beta 9 DP21.999999.999";</script></head><body>
        <h2 id="known-issues">Known issues</h2>
        <p>Affects DP21.261120.006</p>
        <h3 id="beta-2" data-text="Beta 2">Beta&nbsp;2</h3>
        <table>
          <tr><td><strong>Release date</strong></td><td>December 17, 2026</td></tr>
          <tr><td><strong>Builds</strong></td><td><code>DP21.261204.009</code></td></tr>
        </table>
        <h3 id="beta-1">Beta 1</h3>
        <table>
          <tr><td><strong>Builds</strong></td><td>DP21.261120.006<br>DP21.261120.004</td></tr>
        </table>
        </body></html>
    """.trimIndent()

    @Test
    fun `markdown release notes`() {
        val m = ReleaseNotes.parse(markdown)
        assertEquals("Beta 2", m["DP21.261204.009"])
        assertEquals("Beta 1", m["DP21.261120.006"])
        // Later "What's new in Beta 1" mention is a section about Beta 1 too
        assertEquals("Beta 1", m["DP21.261120.004"])
    }

    @Test
    fun `html release notes`() {
        val m = ReleaseNotes.parse(html)
        assertEquals("Beta 2", m["DP21.261204.009"])
        assertEquals("Beta 1", m["DP21.261120.006"])
        assertEquals("Beta 1", m["DP21.261120.004"])
        assertTrue("script content must be ignored", "DP21.999999.999" !in m)
    }

    @Test
    fun `qpr page gets QPR prefix`() {
        val m = ReleaseNotes.parse("<h3>Beta 4</h3><p>Builds: DP11.261030.003</p>", qprContext = 3)
        assertEquals("QPR 3 Beta 4", m["DP11.261030.003"])
        val m2 = ReleaseNotes.parse("<h3>QPR3 Beta 1</h3><p>Builds: DP11.260918.005</p>", qprContext = 3)
        assertEquals("QPR 3 Beta 1", m2["DP11.260918.005"])
    }

    @Test
    fun `plain text fallback without headings`() {
        val m = ReleaseNotes.parse("Android 18 Beta 2 — Builds: DP21.261204.009. Beta 1.1: DP21.261127.002")
        assertEquals("Beta 2", m["DP21.261204.009"])
        assertEquals("Beta 1.1", m["DP21.261127.002"])
    }

    @Test
    fun `parsed notes resolve the installed build`() {
        val online = ReleaseNotes.parse(html)
        assertEquals(
            "Android 18 Beta 2",
            VersionCatalog.fullName(37, "17", "DAIFUKU", "DP21.261204.009", "17 dev", 0, 0, online),
        )
    }

    @Test
    fun `release notes urls`() {
        assertEquals(
            listOf("https://developer.android.com/about/versions/18/release-notes"),
            ReleaseNotes.urlsFor("18", "Beta 2"),
        )
        assertEquals(
            listOf(
                "https://developer.android.com/about/versions/17/qpr3/release-notes",
                "https://developer.android.com/about/versions/17/release-notes",
            ),
            ReleaseNotes.urlsFor("17", "QPR 3 Beta 4"),
        )
    }
}
