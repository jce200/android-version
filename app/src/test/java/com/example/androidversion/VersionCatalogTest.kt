package com.example.androidversion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionCatalogTest {

    // --- 1. OS-provided preview display string wins (exact, future-proof) ---

    @Test
    fun `preview display 17 QPR3 Beta 4`() {
        assertEquals(
            "Android 17 QPR 3 Beta 4",
            VersionCatalog.fullName(37, "17", "REL", "DP11.261030.003", "17 QPR3 Beta 4"),
        )
    }

    @Test
    fun `preview display already has Android prefix`() {
        assertEquals(
            "Android 17 QPR 2 Beta 3",
            VersionCatalog.fullName(37, "17", "REL", "CP41.x", "Android 17 QPR2 Beta 3"),
        )
    }

    @Test
    fun `preview display without version number`() {
        assertEquals(
            "Android 17 QPR 2 Beta 3",
            VersionCatalog.fullName(37, "17", "REL", "CP41.x", "QPR2 Beta 3"),
        )
    }

    @Test
    fun `preview display equal to release is ignored`() {
        assertEquals(
            "Android 16 Baklava",
            VersionCatalog.fullName(36, "16", "REL", "UP1A.231005.007", "16"),
        )
    }

    // --- 2. Build-ID derived QPR labels (stable QPR + beta series) ---

    @Test
    fun `exact known QPR3 Beta 4 build`() {
        assertEquals(
            "Android 17 QPR 3 Beta 4",
            VersionCatalog.fullName(37, "17", "REL", "DP11.261030.003", null),
        )
    }

    @Test
    fun `newer unknown DP11 build is estimated as the next QPR 3 beta`() {
        val r = VersionCatalog.resolve(37, "17", "REL", "DP11.261115.001", null)
        assertEquals("Android 17 QPR 3 Beta 5", r.fullName)
        assertTrue(r.estimated)
    }

    @Test
    fun `QPR2 stable from CP4A build id`() {
        assertEquals(
            "Android 17 QPR 2",
            VersionCatalog.fullName(37, "17", "REL", "CP4A.261105.040.A1", null),
        )
    }

    @Test
    fun `QPR1 stable from CP3A build id`() {
        assertEquals(
            "Android 17 QPR 1",
            VersionCatalog.fullName(37, "17", "REL", "CP3A.261005.005", null),
        )
    }

    @Test
    fun `Android 17 base CP2A has no QPR label`() {
        assertEquals(
            "Android 17 Cinnamon Bun",
            VersionCatalog.fullName(37, "17", "REL", "CP2A.260605.012", null),
        )
    }

    @Test
    fun `QPR2 beta series CP41 - newer build estimated as next beta`() {
        assertEquals(
            "Android 17 QPR 2 Beta 3",
            VersionCatalog.fullName(37, "17", "REL", "CP41.260801.001", null),
        )
    }

    @Test
    fun `QPR1 beta known build CP31`() {
        assertEquals(
            "Android 17 QPR 1 Beta 8",
            VersionCatalog.fullName(37, "17", "REL", "CP31.260623.010", null),
        )
    }

    // --- 3. Classic stable releases ---

    @Test
    fun `stable Android 16 Baklava`() {
        assertEquals(
            "Android 16 Baklava",
            VersionCatalog.fullName(36, "16", "REL", "UP1A.231005.007", null),
        )
    }

    @Test
    fun `Android 9 Pie`() {
        assertEquals(
            "Android 9 Pie",
            VersionCatalog.fullName(28, "9", "REL", "PQ3A.190801.002", null),
        )
    }

    @Test
    fun `Android 10 has no dessert`() {
        assertEquals(
            "Android 10",
            VersionCatalog.fullName(29, "10", "REL", "QQ3A.200805.001", null),
        )
    }

    @Test
    fun `old dessert versions`() {
        assertEquals("Android 4.4 KitKat", VersionCatalog.fullName(19, "4.4", "REL", "KTU84P", null))
        assertEquals("Android 7.1 Nougat", VersionCatalog.fullName(25, "7.1", "REL", "N2G48B", null))
        assertEquals("Android 2.2 Froyo", VersionCatalog.fullName(8, "2.2", "REL", "FRF91", null))
        assertEquals("Android 4.3 Jelly Bean", VersionCatalog.fullName(18, "4.3", "REL", "JWR66Y", null))
    }

    @Test
    fun `codename Cinnamon Bun on preview without build pattern`() {
        assertEquals(
            "Android 17 Cinnamon Bun",
            VersionCatalog.fullName(37, "17", "CINNAMONBUN", "SOMEWEIRDID", null),
        )
    }

    // --- 4. QPR number straight from SDK_INT_FULL (future-proof, no table) ---

    @Test
    fun `sdk minor gives exact QPR on unrecognized build id`() {
        assertEquals(
            "Android 17 QPR 2",
            VersionCatalog.fullName(37, "17", "REL", "UNKNOWN.261105.001", null, sdkMinor = 2),
        )
        assertEquals(
            "Android 17 QPR 3",
            VersionCatalog.fullName(37, "17", "REL", "UNKNOWN.261201.001", null, sdkMinor = 3),
        )
    }

    @Test
    fun `sdk minor 0 falls back to dessert`() {
        assertEquals(
            "Android 17 Cinnamon Bun",
            VersionCatalog.fullName(37, "17", "REL", "UNKNOWN.260605.001", null, sdkMinor = 0),
        )
    }

    @Test
    fun `future major version needs no table entry`() {
        assertEquals(
            "Android 20",
            VersionCatalog.fullName(40, "20", "REL", "CP9A.280601.001", null, sdkMinor = 0),
        )
        assertEquals(
            "Android 20 QPR 1",
            VersionCatalog.fullName(40, "20", "REL", "CP9B.280901.001", null, sdkMinor = 1),
        )
    }

    @Test
    fun `generic beta and developer preview prefixes`() {
        assertEquals("Beta 2", VersionCatalog.buildLabel("BP2.250103.004"))
        assertEquals("Beta 12", VersionCatalog.buildLabel("BP12.250103.004"))
        assertEquals("Developer Preview 1", VersionCatalog.buildLabel("DP1.260101.001"))
        assertEquals("", VersionCatalog.buildLabel("UP1A.231005.007"))
    }

    // --- 4. Version history table ---

    @Test
    fun `history covers every api level 1 through 38`() {
        for (api in 1..38) {
            assertNotNull("no history entry for API $api", VersionCatalog.currentRelease(api))
        }
    }

    @Test
    fun `history entry names`() {
        assertEquals("Android 1.0", VersionCatalog.currentRelease(1)?.name)
        assertEquals("Android 9 Pie", VersionCatalog.currentRelease(28)?.name)
        assertEquals("Android 10", VersionCatalog.currentRelease(29)?.name)
        assertEquals("Android 16 Baklava", VersionCatalog.currentRelease(36)?.name)
        assertEquals("Android 17 Cinnamon Bun", VersionCatalog.currentRelease(37)?.name)
        assertEquals("Android 18 Daifuku", VersionCatalog.currentRelease(38)?.name)
        assertEquals("Android 18 Daifuku", VersionCatalog.currentRelease(40)?.name)
    }

    @Test
    fun `history api ranges`() {
        assertEquals(16..18, VersionCatalog.currentRelease(17)?.let { it.minApi..it.maxApi })
        assertEquals(38..99, VersionCatalog.currentRelease(40)?.let { it.minApi..it.maxApi })
    }

    // --- 5. Per-version logo badges ---

    @Test
    fun `every release has a brand color and badge content`() {
        for (r in VersionCatalog.ALL_RELEASES) {
            assertTrue("${r.name}: missing brand color", r.brandColor != 0L)
            if (r.minApi >= 29) {
                assertTrue("${r.name}: numbered badge expected", r.number.all { it.isDigit() })
            }
        }
    }

    @Test
    fun `badge numbers and brand colors`() {
        assertEquals("10", VersionCatalog.currentRelease(29)?.number)
        assertEquals("17", VersionCatalog.currentRelease(37)?.number)
        assertEquals("18", VersionCatalog.currentRelease(38)?.number)
        assertEquals(0xFFA4C639, VersionCatalog.currentRelease(1)?.brandColor)
        assertEquals(0xFFD32F2F, VersionCatalog.currentRelease(19)?.brandColor)
        assertEquals(0xFF00897B, VersionCatalog.currentRelease(28)?.brandColor)
    }

    // --- 6. Android 18 (API 38, Daifuku) and future-proofing ---

    @Test
    fun `Android 18 Beta 1 - API level wins over stale RELEASE and preview string`() {
        // On the daifuku beta: SDK_INT=38 (SDK_INT_FULL=3800000), but RELEASE and
        // RELEASE_OR_PREVIEW_DISPLAY still say "17" / "17 dev".
        assertEquals(
            "Android 18 Beta 1",
            VersionCatalog.fullName(38, "17", "DAIFUKU", "DP21.261120.006", "17 dev", 0, 3800000),
        )
    }

    @Test
    fun `Android 18 beta with lagging SDK_INT 37 but DAIFUKU codename and DP21 build`() {
        // Real-world daifuku beta: SDK_INT=37, RELEASE="17", preview string "17 dev",
        // but CODENAME=DAIFUKU and build DP21.x — must still show Android 18.
        assertEquals(
            "Android 18 Beta 1",
            VersionCatalog.fullName(37, "17", "DAIFUKU", "DP21.261120.006", "17 dev", 0, 0),
        )
    }

    @Test
    fun `Android 18 unknown DP build falls back to Developer Preview n`() {
        assertEquals(
            "Android 18 Developer Preview 2",
            VersionCatalog.fullName(38, "17", "DAIFUKU", "DP2.270101.001", "17 dev", 0, 3800000),
        )
    }

    @Test
    fun `stable Android 18 shows Daifuku`() {
        assertEquals(
            "Android 18 Daifuku",
            VersionCatalog.fullName(38, "18", "REL", "AP4A.270601.001", null, 0, 3800000),
        )
    }

    @Test
    fun `future API 39 maps to Android 19`() {
        assertEquals(
            "Android 19",
            VersionCatalog.fullName(39, "18", "REL", "XX1.270101.001", null, 0, 3900000),
        )
    }

    @Test
    fun `Android 17 QPR3 Beta 4 still resolves correctly`() {
        assertEquals(
            "Android 17 QPR 3 Beta 4",
            VersionCatalog.fullName(37, "17", "REL", "DP11.261030.003", "17 QPR3 Beta 4", 3, 3700003),
        )
    }

    // --- 7. Resolved metadata (chips) ---

    @Test
    fun `resolve on Android 18 beta - API 38, preview, no QPR`() {
        val r = VersionCatalog.resolve(37, "17", "DAIFUKU", "DP21.261120.006", "17 dev", 2, 3700002)
        assertEquals(38, r.apiMajor)
        assertEquals("18", r.version)
        assertEquals("Beta 1", r.label)
        assertEquals("Android 18 Beta 1", r.fullName)
        assertTrue(r.isPreview)
    }

    @Test
    fun `resolve on stable QPR2 - API 37, not preview, QPR label`() {
        val r = VersionCatalog.resolve(37, "17", "REL", "CP4A.261105.040.A1", null, 2, 3700002)
        assertEquals(37, r.apiMajor)
        assertEquals("17", r.version)
        assertEquals("QPR 2", r.label)
        assertEquals("Android 17 QPR 2", r.fullName)
        assertTrue(!r.isPreview)
    }

    @Test
    fun `resolve on stable Android 16`() {
        val r = VersionCatalog.resolve(36, "16", "REL", "UP1A.231005.007", null, 0, 0)
        assertEquals(36, r.apiMajor)
        assertEquals("16", r.version)
        assertEquals("Baklava", r.label)
        assertEquals("Android 16 Baklava", r.fullName)
        assertTrue(!r.isPreview)
    }

    // --- 8. Beta number within a series (regression: Beta 2 was shown as Beta 1) ---

    @Test
    fun `Android 18 Beta 2 is recognized`() {
        // DP21.261204.009 = Android 18 Beta 2 (17 Dec 2026). The series prefix DP21 is the
        // same as Beta 1's, so the number must not be derived from "DP21".
        val r = VersionCatalog.resolve(37, "17", "DAIFUKU", "DP21.261204.009", "17 dev", 0, 0)
        assertEquals("Android 18 Beta 2", r.fullName)
        assertTrue(!r.estimated)
    }

    @Test
    fun `unknown newer DP21 build is estimated as Beta 3, not Beta 1`() {
        val r = VersionCatalog.resolve(38, "17", "DAIFUKU", "DP21.270108.005", "17 dev", 0, 3800000)
        assertEquals("Android 18 Beta 3", r.fullName)
        assertTrue(r.estimated)
    }

    @Test
    fun `respin between two betas keeps the earlier beta number`() {
        val r = VersionCatalog.resolve(38, "17", "DAIFUKU", "DP21.261127.002", "17 dev", 0, 3800000)
        assertEquals("Android 18 Beta 1", r.fullName)
        assertTrue(r.estimated)
    }

    @Test
    fun `online release notes override the estimate`() {
        val online = mapOf("DP21.270108.005" to "Beta 2.1")
        val r = VersionCatalog.resolve(
            38, "17", "DAIFUKU", "DP21.270108.005", "17 dev", 0, 3800000, onlineBuilds = online,
        )
        assertEquals("Android 18 Beta 2.1", r.fullName)
        assertTrue(!r.estimated)
    }

    @Test
    fun `online builds also feed the estimate for even newer builds`() {
        val online = mapOf("DP21.270115.003" to "Beta 3")
        assertEquals(
            "Android 18 Beta 4",
            VersionCatalog.fullName(38, "17", "DAIFUKU", "DP21.270205.001", "17 dev", 0, 3800000, online),
        )
    }

    @Test
    fun `unknown beta series of a future major shows Beta without a wrong number`() {
        assertEquals(
            "Android 19 Beta",
            VersionCatalog.fullName(39, "18", "REL", "DP31.271120.004", null, 0, 3900000),
        )
    }
}
