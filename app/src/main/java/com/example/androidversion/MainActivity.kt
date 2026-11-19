package com.example.androidversion

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val info = DeviceVersion(
            apiLevel = Build.VERSION.SDK_INT,
            release = Build.VERSION.RELEASE ?: "",
            codename = Build.VERSION.CODENAME,
            buildId = Build.DISPLAY.ifEmpty { Build.ID },
            previewDisplay = readPreviewDisplay(),
            sdkMinor = readSdkMinor(),
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Build.VERSION.SECURITY_PATCH
            } else {
                ""
            },
        )
        setContent { VersionScreen(info) }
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
     * Minor release number derived from Build.VERSION.SDK_INT_FULL (API 37+,
     * VERSION_CODES_FULL encoding: 3700002 = API 37.2 = QPR2). SDK_INT stays 37,
     * so minor = SDK_INT_FULL - SDK_INT * 100000. Read via reflection so older
     * devices (field absent) simply report 0.
     */
    private fun readSdkMinor(): Int = runCatching {
        val full = Build.VERSION::class.java.getField("SDK_INT_FULL").getInt(null)
        val minor = full - Build.VERSION.SDK_INT * 100000
        if (minor in 0..99) minor else 0
    }.getOrDefault(0)
}

/** Raw version info read from android.os.Build. */
data class DeviceVersion(
    val apiLevel: Int,
    val release: String,
    val codename: String,
    val buildId: String,
    val previewDisplay: String?,
    val sdkMinor: Int,
    val securityPatch: String,
) {
    val fullName: String
        get() = VersionCatalog.fullName(apiLevel, release, codename, buildId, previewDisplay, sdkMinor)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VersionScreen(info: DeviceVersion) {
    val dark = isSystemInDarkTheme()
    MaterialExpressiveTheme(colorScheme = if (dark) darkColorScheme() else null) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Android Version") },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                    ),
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = info.fullName,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Text(
                        text = info.buildId,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = {}, label = { Text("API ${info.apiLevel}") })
                    if (info.securityPatch.isNotEmpty()) {
                        AssistChip(
                            onClick = {},
                            label = { Text("Security patch ${info.securityPatch}") },
                        )
                    }
                }
                Spacer(Modifier.height(28.dp))
                val context = LocalContext.current
                Button(onClick = { openSystemUpdate(context) }) {
                    Text("Check for system update")
                }
            }
        }
    }
}

/**
 * Opens the system update screen. Apps cannot query whether an OS update is
 * available (that is a privileged system service), so the button deep-links to
 * Settings > System > System update, which performs the actual check.
 * Falls back to device-info / main settings on OEMs without a dedicated screen.
 */
private fun openSystemUpdate(context: Context) {
    val candidates = listOf(
        // "android.settings.SYSTEM_UPDATE_SETTINGS" (Settings > System > System update)
        Intent("android.settings.SYSTEM_UPDATE_SETTINGS"),
        Intent(Settings.ACTION_DEVICE_INFO_SETTINGS),
        Intent(Settings.ACTION_SETTINGS),
    )
    for (intent in candidates) {
        if (runCatching { context.startActivity(intent) }.isSuccess) return
    }
}
