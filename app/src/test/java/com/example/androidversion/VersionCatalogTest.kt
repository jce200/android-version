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
    fun `other DP11 builds fall back to QPR 3 Beta series`() {
        assertEquals(
            "Android 17 QPR 3 Beta",
            VersionCatalog.fullName(37, "17", "REL", "DP11.261115.001", null),
        )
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
    fun `QPR2 beta series CP41`() {
        assertEquals(
            "Android 17 QPR 2 Beta",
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
            "Android 18",
            VersionCatalog.fullName(38, "18", "REL", "CP6A.270601.001", null, sdkMinor = 0),
        )
        assertEquals(
            "Android 18 QPR 1",
            VersionCatalog.fullName(38, "18", "REL", "CP7A.270901.001", null, sdkMinor = 1),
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
    fun `history covers every api level 1 through 37`() {
        for (api in 1..37) {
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
        assertEquals("Android 17 Cinnamon Bun", VersionCatalog.currentRelease(38)?.name)
    }

    @Test
    fun `history api ranges`() {
        assertEquals(16..18, VersionCatalog.currentRelease(17)?.let { it.minApi..it.maxApi })
        assertEquals(37..99, VersionCatalog.currentRelease(40)?.let { it.minApi..it.maxApi })
    }

    // --- 5. Per-version logo badges ---

    @Test
    fun `every release has a brand color and badge content`() {
        for (r in VersionCatalog.ALL_RELEASES) {
            assertTrue("${r.name}: missing brand color", r.brandColor != 0L)
            if (r.minApi >= 29) {
                assertTrue("${r.name}: numbered badge expected", r.number.all { it.isDigit() })
                assertEquals("", r.emoji)
            } else {
                assertTrue("${r.name}: dessert/robot glyph expected", r.emoji.isNotEmpty())
            }
        }
    }

    @Test
    fun `badge numbers`() {
        assertEquals("10", VersionCatalog.currentRelease(29)?.number)
        assertEquals("17", VersionCatalog.currentRelease(37)?.number)
        assertEquals("🍫", VersionCatalog.currentRelease(19)?.emoji)
        assertEquals("🥧", VersionCatalog.currentRelease(28)?.emoji)
    }
}
