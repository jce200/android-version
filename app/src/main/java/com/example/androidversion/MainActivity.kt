@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.example.androidversion

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.ColorRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { VersionScreen(DeviceInfoReader.read()) }
    }
}

@Composable
fun VersionScreen(deviceInfo: DeviceInfo) {
    val appContext = LocalContext.current
    val repo = remember { ReleaseNotesRepository(appContext) }
    // Beta labels from Google's release notes: cached copy first, refreshed online below
    var onlineBuilds by remember { mutableStateOf(repo.cached()) }
    var lookup by remember { mutableStateOf(LookupState.IDLE) }
    val info = deviceInfo.copy(onlineBuilds = onlineBuilds)

    LaunchedEffect(Unit) {
        val r = info.resolved
        // Only betas/previews need it; stable builds are labeled by the OS itself
        if (!r.isPreview) return@LaunchedEffect
        lookup = LookupState.CHECKING
        val fresh = repo.refresh(r.version, r.label)
        if (fresh != null) onlineBuilds = fresh
        lookup = when {
            fresh == null -> LookupState.OFFLINE
            info.buildId in fresh -> LookupState.CONFIRMED
            else -> LookupState.NOT_LISTED
        }
    }

    val dark = isSystemInDarkTheme()
    val dynamic = rememberDynamicColorScheme(dark)
    MaterialExpressiveTheme(colorScheme = dynamic ?: if (dark) darkColorScheme() else null) {
        val context = LocalContext.current
        val clipboard = LocalClipboardManager.current
        val scope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }
        var showDetails by remember { mutableStateOf(false) }
        var showHistory by remember { mutableStateOf(false) }
        val detailsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val historySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        fun copy(text: String, what: String) {
            clipboard.setText(AnnotatedString(text))
            scope.launch { snackbarHostState.showSnackbar("Copied $what") }
        }

        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Version") },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(innerPadding)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(32.dp))

                // Official Android horizontal lockup (wordmark + robot);
                // the inverted (white) variant is used on dark backgrounds
                Image(
                    painter = painterResource(
                        if (dark) R.drawable.logo_android_wordmark_inverted
                        else R.drawable.logo_android_wordmark
                    ),
                    contentDescription = "Android",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                )

                Spacer(Modifier.height(24.dp))

                // The wordmark logo above already says "Android", so the headline
                // shows just the version + label (e.g. "17 QPR 3 Beta 4")
                Text(
                    text = info.fullName.removePrefix("Android "),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(20.dp))

                // Build number card — tap to copy
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable { copy(info.buildId, "build number") },
                ) {
                    Text(
                        text = info.buildId,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                    )
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    "Tap the build number to copy it",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Resolved API major (38 on an Android 18 beta), not the lagging raw SDK_INT
                    AssistChip(onClick = {}, label = { Text("API ${info.resolvedApiMajor}") })
                    // QPR chip only makes sense on stable QPR builds, not on betas/previews
                    if (!info.isPreview && info.sdkMinor > 0) {
                        AssistChip(onClick = {}, label = { Text("QPR ${info.sdkMinor}") })
                    }
                    if (info.securityPatch.isNotEmpty()) {
                        AssistChip(onClick = {}, label = { Text(info.securityPatch) })
                    }
                }

                // Where the beta label comes from (only relevant on betas/previews)
                if (info.isPreview) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when {
                            info.buildId in info.onlineBuilds && lookup != LookupState.CHECKING ->
                                "Confirmed by Android release notes"
                            lookup == LookupState.CHECKING -> "Checking Android release notes…"
                            info.resolved.estimated && lookup == LookupState.OFFLINE ->
                                "Beta number estimated — release notes unreachable"
                            info.resolved.estimated ->
                                "Beta number estimated — build not in release notes yet"
                            lookup == LookupState.OFFLINE -> "Release notes unreachable (offline?)"
                            else -> ""
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(Modifier.height(28.dp))

                Button(
                    onClick = { openSystemUpdate(context) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Check for system update")
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = { showDetails = true },
                        modifier = Modifier.weight(1f),
                    ) { Text("Details") }
                    FilledTonalButton(
                        onClick = { showHistory = true },
                        modifier = Modifier.weight(1f),
                    ) { Text("History") }
                    FilledTonalButton(
                        onClick = { share(context, info) },
                        modifier = Modifier.weight(1f),
                    ) { Text("Share") }
                }

                Spacer(Modifier.height(24.dp))
            }
        }

        if (showDetails) {
            ModalBottomSheet(
                onDismissRequest = { showDetails = false },
                sheetState = detailsSheetState,
            ) {
                Text(
                    "Device details",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Text(
                    "Tap a row to copy it",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn {
                    items(info.detailRows) { (label, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { copy(value, label.lowercase()) }
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(130.dp),
                            )
                            Text(
                                value,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        HorizontalDivider()
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }

        if (showHistory) {
            val current = VersionCatalog.currentRelease(info.resolvedApiMajor)
            ModalBottomSheet(
                onDismissRequest = { showHistory = false },
                sheetState = historySheetState,
            ) {
                Text(
                    "Every Android version",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn {
                    items(VersionCatalog.ALL_RELEASES.reversed()) { rel ->
                        val isCurrent = current != null && rel.minApi == current.minApi
                        ListItem(
                            leadingContent = {
                                // Official Android robot logo on the version's
                                // brand color badge
                                Surface(
                                    shape = CircleShape,
                                    color = Color(rel.brandColor),
                                    contentColor = Color.White,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.logo_android_bot),
                                        contentDescription = rel.name,
                                        colorFilter = ColorFilter.tint(Color.White, BlendMode.SrcIn),
                                        modifier = Modifier.padding(9.dp),
                                    )
                                }
                            },
                            headlineContent = { Text(rel.name) },
                            supportingContent = {
                                Text("API ${rel.minApi}${if (rel.maxApi > rel.minApi) "–${rel.maxApi}" else ""} · ${rel.year}")
                            },
                            trailingContent = if (isCurrent) {
                                {
                                    AssistChip(onClick = {}, label = { Text("Installed") })
                                }
                            } else null,
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

/** Progress of the online release-notes lookup. */
private enum class LookupState { IDLE, CHECKING, CONFIRMED, NOT_LISTED, OFFLINE }

/**
 * Wallpaper ("dynamic") color scheme from the system accent colors, Android 12+.
 * material3 1.5 no longer ships dynamicLightColorScheme/dynamicDarkColorScheme,
 * so the standard system-color mapping is applied on top of light/darkColorScheme.
 */
@Composable
private fun rememberDynamicColorScheme(dark: Boolean): ColorScheme? {
    val context = LocalContext.current
    return remember(dark) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@remember null
        fun c(@ColorRes id: Int): Color = Color(ContextCompat.getColor(context, id))
        if (dark) {
            darkColorScheme(
                primary = c(android.R.color.system_accent1_300),
                onPrimary = c(android.R.color.system_accent1_900),
                primaryContainer = c(android.R.color.system_accent1_700),
                onPrimaryContainer = c(android.R.color.system_accent1_100),
                secondary = c(android.R.color.system_accent2_300),
                onSecondary = c(android.R.color.system_accent2_900),
                secondaryContainer = c(android.R.color.system_accent2_700),
                onSecondaryContainer = c(android.R.color.system_accent2_100),
                tertiary = c(android.R.color.system_accent3_300),
                onTertiary = c(android.R.color.system_accent3_900),
                tertiaryContainer = c(android.R.color.system_accent3_700),
                onTertiaryContainer = c(android.R.color.system_accent3_100),
                background = c(android.R.color.system_neutral1_900),
                onBackground = c(android.R.color.system_neutral1_100),
                surface = c(android.R.color.system_neutral1_900),
                onSurface = c(android.R.color.system_neutral1_100),
                surfaceVariant = c(android.R.color.system_neutral2_800),
                onSurfaceVariant = c(android.R.color.system_neutral2_300),
                outline = c(android.R.color.system_neutral2_600),
            )
        } else {
            lightColorScheme(
                primary = c(android.R.color.system_accent1_600),
                onPrimary = c(android.R.color.system_accent1_0),
                primaryContainer = c(android.R.color.system_accent1_100),
                onPrimaryContainer = c(android.R.color.system_accent1_900),
                secondary = c(android.R.color.system_accent2_600),
                onSecondary = c(android.R.color.system_accent2_0),
                secondaryContainer = c(android.R.color.system_accent2_100),
                onSecondaryContainer = c(android.R.color.system_accent2_900),
                tertiary = c(android.R.color.system_accent3_600),
                onTertiary = c(android.R.color.system_accent3_0),
                tertiaryContainer = c(android.R.color.system_accent3_100),
                onTertiaryContainer = c(android.R.color.system_accent3_900),
                background = c(android.R.color.system_neutral1_10),
                onBackground = c(android.R.color.system_neutral1_900),
                surface = c(android.R.color.system_neutral1_10),
                onSurface = c(android.R.color.system_neutral1_900),
                surfaceVariant = c(android.R.color.system_neutral2_100),
                onSurfaceVariant = c(android.R.color.system_neutral2_800),
                outline = c(android.R.color.system_neutral2_400),
            )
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

/** Shares a plain-text summary of the installed Android version. */
private fun share(context: Context, info: DeviceInfo) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, info.shareText)
    }
    runCatching { context.startActivity(Intent.createChooser(send, "Share Android version")) }
}
