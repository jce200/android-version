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
        else -> ""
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
    )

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
    fun fullName(
        apiLevel: Int,
        release: String,
        codename: String,
        buildId: String,
        previewDisplay: String? = null,
        sdkMinor: Int = 0,
    ): String {
        val version = release.ifEmpty { apiLevel.toString() }

        // 1. The OS's own user-visible preview string wins when present (beta/preview builds).
        previewDisplay?.takeIf { it.isNotBlank() && it != release }?.let { pd ->
            val text = normalize(pd.trim())
            return when {
                text.startsWith("Android", ignoreCase = true) -> text
                text.startsWith(version) -> "Android $text"
                else -> "Android $version $text"
            }
        }

        // 2. Derive QPR / beta label from the build ID.
        val label = normalize(buildLabel(buildId, apiLevel))
        if (label.isNotEmpty()) return "Android $version $label"

        // 3. QPR number straight from the OS (SDK_INT_FULL encodes major.minor; minor = QPR n).
        if (sdkMinor in 1..9) return "Android $version QPR $sdkMinor"

        // 3. Plain stable release: dessert name or preview codename.
        val name = if (codename != "REL") codenameDisplay(codename) else nameForApi(apiLevel)
        return if (name.isNotEmpty()) "Android $version $name" else "Android $version"
    }

    /**
     * QPR / beta / preview label derived from the build ID, e.g. "QPR 3 Beta 4",
     * "QPR 2", "Beta 2", "Developer Preview 1". Empty for unrecognized stable builds.
     *
     * The CP/DP QPR-series schemes are specific to Android 17 (API 37), so they are
     * only applied when [apiLevel] is 37; other majors fall through to the OS-provided
     * sdkMinor / dessert paths.
     */
    fun buildLabel(buildId: String, apiLevel: Int = 37): String {
        if (buildId.isBlank()) return ""
        KNOWN_BUILDS[buildId]?.let { return it }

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
            return if (n >= 9 && apiLevel == 37) "QPR ${n - 8} Beta" else "Developer Preview $n"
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
