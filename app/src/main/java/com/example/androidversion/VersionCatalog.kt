package com.example.androidversion

/**
 * Maps raw `android.os.Build` values to the full marketing name of the installed
 * Android version, e.g. "Android 17 QPR 3 Beta 4" for build DP11.261030.003.
 *
 * Resolution order:
 *  1. `Build.VERSION.RELEASE_OR_PREVIEW_DISPLAY` (API 36+) — the exact descriptive
 *     string the OS itself shows in Settings on preview/beta builds
 *     (ro.build.version.release_or_preview_display), e.g. "17 QPR3 Beta 4".
 *  2. Build-ID parsing (stable QPR series `CP<n>A`, beta series `CP<n><d>` / `DP<n>` / `BP<n>`)
 *     plus an exact known-build table.
 *  3. Dessert/codename table for plain stable releases.
 *
 * Pure Kotlin (no Android imports) so it can be unit-tested on the JVM.
 */
object VersionCatalog {

    /** One row in the "every Android version" history list. */
    data class AndroidRelease(
        val minApi: Int,
        val maxApi: Int,
        val name: String,
        val year: Int,
        /** Brand color of the official statue/wordmark, as 0xFFRRGGBB. The official
         *  Android robot logo (logo_android_bot.png) is tinted with this per version. */
        val brandColor: Long = 0xFFA4C639,
    ) {
        /** Big version number for numbered releases ("Android 10" -> "10", "12L" -> "12"). */
        val number: String get() = name.removePrefix("Android ").takeWhile { it.isDigit() }
    }

    /**
     * Every Android release from 1.0 (API 1) through 17 Cinnamon Bun (API 37+).
     * Official branding per release: original green robot (1.0–1.1), dessert statues
     * (1.5 Cupcake – 9 Pie), numbered wordmarks (10+). `brandColor` approximates the
     * official statue/wordmark color and is used to tint the logo badge.
     */
    val ALL_RELEASES: List<AndroidRelease> = listOf(
        AndroidRelease(1, 1, "Android 1.0", 2008, brandColor = 0xFFA4C639),
        AndroidRelease(2, 2, "Android 1.1", 2009, brandColor = 0xFFA4C639),
        AndroidRelease(3, 3, "Android 1.5 Cupcake", 2009, brandColor = 0xFFD87093),
        AndroidRelease(4, 4, "Android 1.6 Donut", 2009, brandColor = 0xFFE8A2B4),
        AndroidRelease(5, 7, "Android 2.0–2.1 Eclair", 2009, brandColor = 0xFF8B5A2B),
        AndroidRelease(8, 8, "Android 2.2 Froyo", 2010, brandColor = 0xFFF48FB1),
        AndroidRelease(9, 10, "Android 2.3 Gingerbread", 2010, brandColor = 0xFF8D6E63),
        AndroidRelease(11, 13, "Android 3.0–3.2 Honeycomb", 2011, brandColor = 0xFFFFC107),
        AndroidRelease(14, 15, "Android 4.0 Ice Cream Sandwich", 2011, brandColor = 0xFF0288D1),
        AndroidRelease(16, 18, "Android 4.1–4.3 Jelly Bean", 2012, brandColor = 0xFF66BB6A),
        AndroidRelease(19, 19, "Android 4.4 KitKat", 2013, brandColor = 0xFFD32F2F),
        AndroidRelease(20, 20, "Android 4.4W KitKat Wear", 2014, brandColor = 0xFFD32F2F),
        AndroidRelease(21, 22, "Android 5.0–5.1 Lollipop", 2014, brandColor = 0xFF9C27B0),
        AndroidRelease(23, 23, "Android 6.0 Marshmallow", 2015, brandColor = 0xFF29B6F6),
        AndroidRelease(24, 25, "Android 7.0–7.1 Nougat", 2016, brandColor = 0xFF795548),
        AndroidRelease(26, 27, "Android 8.0–8.1 Oreo", 2017, brandColor = 0xFF424242),
        AndroidRelease(28, 28, "Android 9 Pie", 2018, brandColor = 0xFF00897B),
        AndroidRelease(29, 29, "Android 10", 2019, brandColor = 0xFF3DDC84),
        AndroidRelease(30, 30, "Android 11", 2020, brandColor = 0xFF4285F4),
        AndroidRelease(31, 31, "Android 12", 2021, brandColor = 0xFF6750A4),
        AndroidRelease(32, 32, "Android 12L", 2022, brandColor = 0xFF6750A4),
        AndroidRelease(33, 33, "Android 13", 2022, brandColor = 0xFF43A047),
        AndroidRelease(34, 34, "Android 14", 2023, brandColor = 0xFF0B57D0),
        AndroidRelease(35, 35, "Android 15 Vanilla Ice Cream", 2024, brandColor = 0xFF188038),
        AndroidRelease(36, 36, "Android 16 Baklava", 2025, brandColor = 0xFF0B57D0),
        AndroidRelease(37, 37, "Android 17 Cinnamon Bun", 2026, brandColor = 0xFF8E24AA),
        AndroidRelease(38, 99, "Android 18 Daifuku", 2027, brandColor = 0xFFE91E63),
    )

    /** The history entry containing [apiLevel], or null if outside the table. */
    fun currentRelease(apiLevel: Int): AndroidRelease? =
        ALL_RELEASES.firstOrNull { apiLevel in it.minApi..it.maxApi }

    /** Marketing dessert / release name per API level (empty string = plain number). */
    private fun nameForApi(apiLevel: Int): String = when (apiLevel) {
        1, 2 -> ""
        3 -> "Cupcake"
        4 -> "Donut"
        5, 6, 7 -> "Eclair"
        8 -> "Froyo"
        9, 10 -> "Gingerbread"
        11, 12, 13 -> "Honeycomb"
        14, 15 -> "Ice Cream Sandwich"
        16, 17, 18 -> "Jelly Bean"
        19, 20 -> "KitKat"
        21, 22 -> "Lollipop"
        23 -> "Marshmallow"
        24, 25 -> "Nougat"
        26, 27 -> "Oreo"
        28 -> "Pie"
        29, 30, 31, 32, 33, 34 -> ""
        35 -> "Vanilla Ice Cream"
        36 -> "Baklava"
        37 -> "Cinnamon Bun"
        38 -> "Daifuku"
        else -> ""
    }

    /**
     * Internal preview codenames -> API level of that major. On previews the codename
     * is set correctly even when RELEASE / SDK_INT still lag (an Android 18 "daifuku"
     * beta can report SDK_INT 37 + RELEASE "17" while CODENAME is already DAIFUKU).
     */
    private val CODENAME_API: Map<String, Int> = mapOf(
        "UPSIDEDOWNCAKE" to 34,
        "VANILLAICECREAM" to 35,
        "BAKLAVA" to 36,
        "CINNAMONBUN" to 37,
        "DAIFUKU" to 38,
    )

    /** DP-series build IDs -> API major (DP20+ = Android 18 daifuku betas, e.g. DP21.261120.006). */
    private fun apiFromBuildId(buildId: String): Int? {
        val n = DP_BUILD.find(buildId)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        return if (n >= 20) 38 else null
    }

    /**
     * Marketing version number derived from the API level. On previews the API level
     * is bumped to the new major *before* Build.VERSION.RELEASE is updated, so the
     * API level is the authoritative source for API 29+ (e.g. API 38 -> "18" even
     * when RELEASE still says "17" on an Android 18 beta). Returns null below API 29,
     * where RELEASE carries the real number ("4.4", "2.2", ...).
     */
    private fun marketingVersion(apiMajor: Int): String? = when {
        apiMajor in 29..31 -> (apiMajor - 19).toString()   // 29->10, 30->11, 31->12
        apiMajor == 32 -> "12L"
        apiMajor >= 33 -> (apiMajor - 20).toString()         // 33->13 ... 38->18, 39->19, ...
        else -> null
    }

    /** Build.VERSION.CODENAME (pre-release builds) -> display name. */
    private fun codenameDisplay(codename: String): String = when (codename.uppercase()) {
        "REL" -> ""
        "BASE" -> "Base"
        "CUPCAKE" -> "Cupcake"
        "DONUT" -> "Donut"
        "ECLAIR", "ECLAIR_0_1", "ECLAIR_MR1" -> "Eclair"
        "FROYO" -> "Froyo"
        "GINGERBREAD", "GINGERBREAD_MR1" -> "Gingerbread"
        "HONEYCOMB", "HONEYCOMB_MR1", "HONEYCOMB_MR2" -> "Honeycomb"
        "ICE_CREAM_SANDWICH", "ICE_CREAM_SANDWICH_MR1" -> "Ice Cream Sandwich"
        "JELLY_BEAN", "JELLY_BEAN_MR1", "JELLY_BEAN_MR2" -> "Jelly Bean"
        "KITKAT", "KITKAT_WATCH" -> "KitKat"
        "LOLLIPOP", "LOLLIPOP_MR1" -> "Lollipop"
        "MARSHMALLOW" -> "Marshmallow"
        "NOUGAT", "NOUGAT_MR1" -> "Nougat"
        "OREO", "OREO_MR1" -> "Oreo"
        "PIE" -> "Pie"
        "Q", "R", "S", "S_V2" -> ""
        "TIRAMISU" -> "Tiramisu"
        "UPSIDEDOWNCAKE" -> "Upside Down Cake"
        "VANILLAICECREAM" -> "Vanilla Ice Cream"
        "BAKLAVA" -> "Baklava"
        "CINNAMONBUN" -> "Cinnamon Bun"
        "DAIFUKU" -> "Daifuku"
        else -> codename.replace('_', ' ')
    }

    /** Exact build IDs with a confirmed official marketing label. */
    private val KNOWN_BUILDS: Map<String, String> = mapOf(
        // Android 17 (API 37) QPR3 beta series (DP11)
        "DP11.260918.005" to "QPR 3 Beta 1",
        "DP11.260918.006" to "QPR 3 Beta 1",
        "DP11.261002.005" to "QPR 3 Beta 2",
        "DP11.261016.003" to "QPR 3 Beta 3",
        "DP11.261016.004" to "QPR 3 Beta 3",
        "DP11.261030.003" to "QPR 3 Beta 4",
        // Android 17 QPR2 beta series (CP41)
        "CP41.260701.005" to "QPR 2 Beta 1",
        "CP41.260717.006" to "QPR 2 Beta 2",
        // Android 17 QPR1 beta series (CP31)
        "CP31.260623.010" to "QPR 1 Beta 8",
        // Android 17 stable releases
        "CP2A.260605.012" to "",          // Android 17 base
        "CP3A.260905.009" to "QPR 1",      // QPR1 stable
        "CP3A.261005.005" to "QPR 1",
        "CP4A.261105.040.A1" to "QPR 2",   // QPR2 stable
        // Android 18 (API 38, codename Daifuku) beta series (DP21). NOTE: Google keeps
        // the same series prefix (DP21) for every beta of a cycle — only the date part
        // changes — so the beta number can NOT be derived from "DP21" itself.
        "DP21.261120.004" to "Beta 1",
        "DP21.261120.006" to "Beta 1",      // Beta 1, 3 Dec 2026
        "DP21.261204.009" to "Beta 2",      // Beta 2, 17 Dec 2026
    )

    /** Builds known offline (for display in Details: is the label confirmed?). */
    fun isKnownBuild(buildId: String): Boolean = buildId in KNOWN_BUILDS

    /** Label + whether it was estimated (not confirmed by a table / the release notes). */
    data class BuildLabel(val label: String, val estimated: Boolean)

    private val BETA_LABEL = Regex("^(.*?Beta) (\\d+)(?:\\.\\d+)?$")

    /**
     * Estimates the label of a build that is not in any table, from the other known
     * builds of the same series (e.g. all "DP21.*"). The middle part of a build ID is
     * its date (YYMMDD), so builds can be ordered:
     *  - newer than every known build of the series -> next beta (estimated)
     *  - otherwise -> same label as the newest known build on or before its date
     *    (a respin/hotfix of that beta)
     * Returns null when the series has no known betas.
     */
    private fun estimateFromSeries(buildId: String, known: Map<String, String>): BuildLabel? {
        val prefix = buildId.substringBefore('.', "")
        val date = buildDate(buildId) ?: return null
        if (prefix.isEmpty()) return null
        val series = known.mapNotNull { (id, label) ->
            if (id.substringBefore('.', "") != prefix) return@mapNotNull null
            val d = buildDate(id) ?: return@mapNotNull null
            val m = BETA_LABEL.find(label) ?: return@mapNotNull null
            Triple(d, m.groupValues[1], m.groupValues[2].toInt())
        }
        if (series.isEmpty()) return null
        val newest = series.maxWith(compareBy({ it.first }, { it.third }))
        if (date > newest.first) {
            val next = series.maxOf { it.third } + 1
            return BuildLabel("${newest.second} $next", estimated = true)
        }
        val before = series.filter { it.first <= date }.maxWithOrNull(compareBy({ it.first }, { it.third }))
            ?: return null
        val label = "${before.second} ${before.third}"
        return BuildLabel(label, estimated = before.first != date)
    }

    /** YYMMDD date part of a build ID ("DP21.261204.009" -> 261204), or null. */
    private fun buildDate(buildId: String): Int? =
        buildId.split('.').getOrNull(1)?.takeIf { it.length == 6 }?.toIntOrNull()

    // CP<n><A> = stable of QPR series (n-2); CP<n><digit> = beta series of QPR (n-2).  e.g. CP4A -> QPR 2 stable, CP41 -> QPR 2 beta
    private val CP_BUILD = Regex("^CP(\\d)([A-Z]|\\d)?\\.")
    // DP<n> with n >= 9 = QPR beta series (DP11 -> QPR 3 beta); small n = initial developer previews
    private val DP_BUILD = Regex("^DP(\\d+)\\.")
    // BP<n> = older beta scheme (e.g. Android 16 QPR betas)
    private val BP_BUILD = Regex("^BP(\\d+)\\.")
    private val QP_BUILD = Regex("^QPR?(\\d+)\\.")
    private val AP_BUILD = Regex("^AP(\\d+)\\.")

    /** Normalizes "QPR3" -> "QPR 3" to match the marketing style used in release notes. */
    private fun normalize(label: String): String =
        label.replace(Regex("QPR(\\d)"), "QPR $1")

    /**
     * Full version name, e.g.:
     *  - "Android 17 QPR 3 Beta 4"  (build DP11.261030.003)
     *  - "Android 17 QPR 2"         (stable CP4A.261105.040.A1)
     *  - "Android 16 Baklava"       (stable API 36)
     *  - "Android 9 Pie"            (API 28)
     *
     * @param previewDisplay value of Build.VERSION.RELEASE_OR_PREVIEW_DISPLAY (API 36+), or null
     * @param sdkMinor minor release number from Build.VERSION.SDK_INT_FULL (API 37+,
     *                 VERSION_CODES_FULL encoding, e.g. 2 for 37.2 = QPR2), or 0
     */
    /** Fully resolved version info for display. */
    data class Resolved(
        val apiMajor: Int,      // real API major of the installed OS (38 on an Android 18 beta)
        val minor: Int,         // QPR index from SDK_INT_FULL (0 when unknown/none)
        val version: String,    // marketing version number, e.g. "18"
        val label: String,      // "Beta 1", "QPR 3 Beta 4", "Baklava", ... ("" if none)
        val fullName: String,   // "Android 18 Beta 1"
        val isPreview: Boolean, // label indicates a beta/preview/dev build
        /** True when the beta number is a guess (build not in the built-in table nor in
         *  the downloaded release notes). */
        val estimated: Boolean = false,
    )

    fun resolve(
        apiLevel: Int,
        release: String,
        codename: String,
        buildId: String,
        previewDisplay: String? = null,
        sdkMinor: Int = 0,
        sdkIntFull: Int = 0,
        onlineBuilds: Map<String, String> = emptyMap(),
    ): Resolved {
        // Which major is really installed? Priority: preview codename (set correctly
        // even when RELEASE/SDK_INT lag on betas) -> build-ID series (DP20+ = API 38)
        // -> SDK_INT_FULL major -> SDK_INT. For API 29+ the marketing version comes
        // from that API level, because RELEASE lags on previews ("17" on an 18 beta).
        // The values only ever lag *behind* on previews, never ahead, so the highest
        // available hint wins (a DP2x build on an API 39 system is not Android 18).
        val apiMajor = listOfNotNull(
            CODENAME_API[codename.uppercase()],
            apiFromBuildId(buildId),
            sdkIntFull.takeIf { it > 0 }?.div(100000),
            apiLevel,
        ).max()
        val minor = if (sdkIntFull > 0) {
            (sdkIntFull - apiMajor * 100000).let { if (it in 0..99) it else 0 }
        } else {
            sdkMinor
        }
        val version = marketingVersion(apiMajor) ?: release.ifEmpty { apiLevel.toString() }

        var label = ""
        var estimated = false

        // 1. The OS's own preview string (RELEASE_OR_PREVIEW_DISPLAY, API 36+) gives the
        //    exact label — but only its label part; the number in it can lag on betas,
        //    and a bare "dev" carries no information, so those fall through to the build ID.
        previewDisplay?.takeIf { it.isNotBlank() }?.let { pd ->
            var s = pd.trim()
            if (s.startsWith("Android", ignoreCase = true)) s = s.removeRange(0, 7).trim()
            val rest = normalize(
                s.replace(Regex("^\\d+[A-Za-z]?\\s*"), "")   // drop leading version number
                    .trim(),
            )
            if (rest.isNotEmpty() && !rest.equals("dev", ignoreCase = true)
                && !rest.equals("developer preview", ignoreCase = true)) {
                label = rest
            }
        }

        // 2. Derive QPR / beta label from the build ID (works for any API level).
        if (label.isEmpty()) {
            val bl = labelFor(buildId, apiMajor, onlineBuilds)
            label = normalize(bl.label)
            estimated = bl.estimated
        }

        // 3. QPR number straight from the OS (SDK_INT_FULL encodes major.minor; minor = QPR n).
        if (label.isEmpty() && minor in 1..9) label = "QPR $minor"

        // 4. Plain stable release: dessert name or preview codename.
        if (label.isEmpty()) {
            label = if (codename != "REL") codenameDisplay(codename) else nameForApi(apiMajor)
        }

        val full = if (label.isNotEmpty()) "Android $version $label" else "Android $version"
        val isPreview = Regex("beta|preview|alpha|dev", RegexOption.IGNORE_CASE).containsMatchIn(label)
        return Resolved(apiMajor, minor, version, label, full, isPreview, estimated && isPreview)
    }

    fun fullName(
        apiLevel: Int,
        release: String,
        codename: String,
        buildId: String,
        previewDisplay: String? = null,
        sdkMinor: Int = 0,
        sdkIntFull: Int = 0,
        onlineBuilds: Map<String, String> = emptyMap(),
    ): String = resolve(
        apiLevel, release, codename, buildId, previewDisplay, sdkMinor, sdkIntFull, onlineBuilds,
    ).fullName

    /**
     * QPR / beta / preview label derived from the build ID, e.g. "QPR 3 Beta 4",
     * "QPR 2", "Beta 2", "Developer Preview 1". Empty for unrecognized stable builds.
     *
     * The CP/DP QPR-series schemes are specific to Android 17 (API 37), so they are
     * only applied when [apiLevel] is 37; other majors fall through to the OS-provided
     * sdkMinor / dessert paths.
     */
    fun buildLabel(
        buildId: String,
        apiLevel: Int = 37,
        onlineBuilds: Map<String, String> = emptyMap(),
    ): String = labelFor(buildId, apiLevel, onlineBuilds).label

    /**
     * Label for a build ID. Priority: release notes downloaded from developer.android.com
     * ([onlineBuilds], always up to date) -> built-in table -> estimate from the other
     * known builds of the same series -> generic series pattern.
     */
    fun labelFor(
        buildId: String,
        apiLevel: Int = 37,
        onlineBuilds: Map<String, String> = emptyMap(),
    ): BuildLabel {
        if (buildId.isBlank()) return BuildLabel("", false)
        onlineBuilds[buildId]?.let { return BuildLabel(it, false) }
        KNOWN_BUILDS[buildId]?.let { return BuildLabel(it, false) }
        estimateFromSeries(buildId, KNOWN_BUILDS + onlineBuilds)?.let { return it }
        return BuildLabel(patternLabel(buildId, apiLevel), false)
    }

    private fun patternLabel(buildId: String, apiLevel: Int): String {
        CP_BUILD.find(buildId)?.let { m ->
            if (apiLevel != 37) return ""
            val series = m.groupValues[1].toInt()
            val sub = m.groupValues[2]
            val qpr = series - 2
            if (qpr <= 0) return ""
            return if (sub.isEmpty() || sub == "A") "QPR $qpr" else "QPR $qpr Beta"
        }
        DP_BUILD.find(buildId)?.let { m ->
            val n = m.groupValues[1].toInt()
            return when {
                apiLevel == 37 && n >= 9 -> "QPR ${n - 8} Beta"      // Android 17 QPR beta series
                // Android 18+ beta series: every beta of a cycle shares the prefix
                // (DP21 = Beta 1, 2, 3, ...), so the number is unknown here
                apiLevel >= 38 && n >= 21 -> "Beta"
                else -> "Developer Preview $n"
            }
        }
        BP_BUILD.find(buildId)?.let { m ->
            val n = m.groupValues[1].toInt()
            return if (n > 0) "Beta $n" else ""
        }
        QP_BUILD.find(buildId)?.let { m ->
            val n = m.groupValues[1].toInt()
            return if (n > 0) "QPR Beta $n" else ""
        }
        AP_BUILD.find(buildId)?.let { m ->
            val n = m.groupValues[1].toInt()
            return if (n > 0) "Alpha $n" else ""
        }
        return ""
    }
}
