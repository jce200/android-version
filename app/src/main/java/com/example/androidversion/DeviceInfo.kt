package com.example.androidversion

import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** All version-related facts about this device, read from `android.os.Build` and friends. */
data class DeviceInfo(
    val apiLevel: Int,
    val release: String,
    val codename: String,
    val buildId: String,
    val previewDisplay: String?,
    val sdkMinor: Int,
    val sdkIntFull: Int,
    val securityPatch: String,
    val fingerprint: String,
    val incremental: String,
    val buildType: String,
    val buildTags: String,
    val buildDate: String,
    val model: String,
    val manufacturer: String,
    val device: String,
    val board: String,
    val hardware: String,
    val bootloader: String,
    val baseband: String,
    val kernel: String,
    val abi: String,
    /** Build ID -> label from Google's release notes (see ReleaseNotesRepository). */
    val onlineBuilds: Map<String, String> = emptyMap(),
) {
    /** Resolved version info (API level, label, preview flag) — see VersionCatalog.resolve. */
    val resolved: VersionCatalog.Resolved
        get() = VersionCatalog.resolve(
            apiLevel, release, codename, buildId, previewDisplay, sdkMinor, sdkIntFull, onlineBuilds,
        )

    val fullName: String get() = resolved.fullName
    val resolvedApiMajor: Int get() = resolved.apiMajor
    val isPreview: Boolean get() = resolved.isPreview

    /** Label/value rows shown in the "Details" bottom sheet. */
    val detailRows: List<Pair<String, String>>
        get() = listOf(
            "Full version" to fullName,
            "Build number" to buildId,
            "Build fingerprint" to fingerprint,
            "Incremental" to incremental.ifEmpty { "—" },
            "API level" to resolvedApiMajor.toString(),
            "SDK_INT (raw)" to apiLevel.toString(),
            "Android version (RELEASE)" to release,
            "Codename" to codename,
            "Preview display" to (previewDisplay ?: "—"),
            "QPR (SDK_INT_FULL)" to if (!isPreview && sdkMinor > 0) "QPR $sdkMinor" else "—",
            "Preview/beta" to if (isPreview) resolved.label else "—",
            "Label source" to when {
                !isPreview -> "Android system"
                buildId in onlineBuilds -> "Android release notes (online)"
                VersionCatalog.isKnownBuild(buildId) -> "Built-in table"
                resolved.estimated -> "Estimated from build date"
                else -> "Build ID pattern"
            },
            "Security patch" to securityPatch.ifEmpty { "—" },
            "Build type" to buildType,
            "Build tags" to buildTags,
            "Build date (UTC)" to buildDate,
            "Device" to "$manufacturer $model ($device)",
            "Board" to board,
            "Hardware / SoC" to hardware,
            "Bootloader" to bootloader,
            "Baseband" to baseband,
            "Kernel" to kernel,
            "Primary ABI" to abi,
        )

    /** Plain-text summary used by the Share action. */
    val shareText: String
        get() = buildString {
            appendLine("Android version: $fullName")
            appendLine("Build number: $buildId")
            appendLine("API level: $resolvedApiMajor")
            if (securityPatch.isNotEmpty()) appendLine("Security patch: $securityPatch")
            appendLine("Device: $manufacturer $model ($device)")
            appendLine("Fingerprint: $fingerprint")
        }
}

object DeviceInfoReader {
    fun read(): DeviceInfo {
        val sdkIntFull = readSdkIntFull()
        return DeviceInfo(
            apiLevel = Build.VERSION.SDK_INT,
            release = Build.VERSION.RELEASE ?: "",
            codename = Build.VERSION.CODENAME,
            buildId = Build.DISPLAY.ifEmpty { Build.ID },
            previewDisplay = readPreviewDisplay(),
            sdkIntFull = sdkIntFull,
            sdkMinor = readSdkMinor(sdkIntFull),
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Build.VERSION.SECURITY_PATCH else "",
            fingerprint = Build.FINGERPRINT,
            incremental = Build.VERSION.INCREMENTAL,
            buildType = Build.TYPE,
            buildTags = Build.TAGS,
            buildDate = runCatching {
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                    .apply { timeZone = TimeZone.getTimeZone("UTC") }
                    .format(Date(Build.TIME))
            }.getOrElse { "—" },
            model = Build.MODEL,
            manufacturer = Build.MANUFACTURER,
            device = Build.DEVICE,
            board = Build.BOARD,
            hardware = Build.HARDWARE,
            bootloader = Build.BOOTLOADER.ifEmpty { "—" },
            baseband = runCatching {
                @Suppress("DEPRECATION")
                Build.getRadioVersion()
            }.getOrNull()?.ifEmpty { "—" } ?: "—",
            kernel = runCatching { File("/proc/version").readText().trim() }.getOrElse { "—" },
            abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "—",
        )
    }

    /**
     * Build.VERSION.RELEASE_OR_PREVIEW_DISPLAY (ro.build.version.release_or_preview_display,
     * API 36+). On beta/preview builds the OS sets this to the exact descriptive string shown
     * in Settings, e.g. "17 QPR3 Beta 4". Read via reflection so older devices don't crash.
     */
    private fun readPreviewDisplay(): String? = runCatching {
        Build.VERSION::class.java.getField("RELEASE_OR_PREVIEW_DISPLAY").get(null) as? String
    }.getOrNull()

    /**
     * Build.VERSION.SDK_INT_FULL (API 37+, VERSION_CODES_FULL encoding, e.g. 3800001
     * = API 38.1). The major part (full / 100000) is the API level the OS is really
     * running — on previews this is bumped before RELEASE is, so it is the most
     * reliable source for the installed major version. Reflection so older devices
     * (field absent) report 0.
     */
    private fun readSdkIntFull(): Int = runCatching {
        Build.VERSION::class.java.getField("SDK_INT_FULL").getInt(null)
    }.getOrDefault(0)

    /**
     * Minor release number derived from SDK_INT_FULL: minor = full - major * 100000
     * (3700002 = API 37.2 = QPR2). SDK_INT stays at the major level, so this only
     * works via SDK_INT_FULL.
     */
    private fun readSdkMinor(full: Int): Int {
        if (full <= 0) return 0
        val major = full / 100000
        val minor = full - major * 100000
        return if (minor in 0..99) minor else 0
    }
}
