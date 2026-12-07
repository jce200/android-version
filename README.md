# Android Version

A tiny Android app (Material 3 Expressive, Jetpack Compose) that does exactly one thing:
shows the exact installed Android version with the build number underneath.

Examples of what it displays:

| Device build | Shows |
|---|---|
| `DP11.261030.003` (API 37, QPR3 beta) | **Android 17 QPR 3 Beta 4** / `DP11.261030.003` |
| `CP41.260717.006` (QPR2 beta) | **Android 17 QPR 2 Beta 2** / build id |
| `CP4A.261105.040.A1` (QPR2 stable) | **Android 17 QPR 2** / build id |
| `CP3A.261005.005` (QPR1 stable) | **Android 17 QPR 1** / build id |
| Stable API 36 | **Android 16 Baklava** / build id |
| API 29 | **Android 10** / build id |
| API 28 | **Android 9 Pie** / build id |

Exact QPR/beta labels come from the OS itself (`Build.VERSION.RELEASE_OR_PREVIEW_DISPLAY`,
i.e. `ro.build.version.release_or_preview_display`, API 36+) whenever the device provides it;
otherwise they are derived from the build ID (`CP<n>A` = QPR n-2 stable, `CP<n><d>` / `DP<n>` /
`BP<n>` = beta series, plus an exact known-build table). Every Android version from 1.0 (API 1)
through 17 Cinnamon Bun (API 37) is covered, including dessert and preview codenames.

## Build

```bash
gradle :app:assembleRelease        # signed release APK
gradle :app:testDebugUnitTest      # version-name unit tests (17 tests)
```

Toolchain: AGP 9.5.1, Gradle 9.9.1, Kotlin 2.5.0-RC, Compose BOM 2026.09.00,
material3 1.5.0-rc01 (`MaterialExpressiveTheme`). compileSdk 37, minSdk 26, targetSdk 37.

Signed release APK: `Android-Version-1.9.apk` (keystore: `app/keystore.jks`).

## v1.9 — Android 18 (Daifuku, API 38) support & future-proof version detection

Why the app said "Android 17 dev" on an Android 18 beta: it trusted
`Build.VERSION.RELEASE` / `RELEASE_OR_PREVIEW_DISPLAY`, which still report "17" on the
daifuku beta (the trunk label lags), and its version table stopped at API 37.

Fix — the version number now comes from the **API level** (`SDK_INT_FULL` major if present,
else `SDK_INT`), which Google bumps *first* on previews: API 38 → "Android 18" even when
RELEASE says "17". Marketing mapping is formula-based past API 38 (API 39 → "19", …), so
future majors need no table entry. Build-ID parsing is generalized to any API level
(DP21 → "Beta 1" on Android 18; known DP21 builds mapped), `Daifuku` added to the
codename/dessert tables, and History now lists Android 18 Daifuku (2027).

## v1.8 — consistent header

"Android" no longer repeats down the screen: the top bar says just **Version**, the official
wordmark lockup is the only "Android" text, and the headline shows just the version + label
(e.g. **17 QPR 3 Beta 4**) above the build number. The full name ("Android 17 QPR 3 Beta 4")
is still in the Details sheet and the Share text.

## v1.7 — the real Android logos

The official Android **horizontal lockup** (wordmark + robot) assets are bundled as PNGs
(`res/drawable/logo_android_wordmark.png` + `_inverted.png` for dark mode, trimmed from the
original transparent artwork) and shown in the app header; the robot head alone
(`logo_android_bot.png`) is used as the launcher icon foreground (classic green robot on
white), splash icon, and as the per-version History badge tinted with each version's brand
color. The original 2007 Android green `#A4C639` is used for `@color/android_green`.

## v1.6 — per-version logos in the History sheet

Every Android release has official branding, and the History sheet now shows a badge for each:

- **1.0 / 1.1** — the original green robot 🤖 on Android green
- **1.5 Cupcake → 9 Pie** — dessert glyph (🧁🍩🥐🍦🍪🍯🥪🫘🍫🍭🍥🍮⚫🥧) on the statue's brand color
- **10 → 17** — the big version number on the numbered-wordmark brand color

(The real statue/wordmark artwork is Google's copyrighted material and too heavy to embed, so the
badges are stylized look-alikes; colors approximate the official ones. See `VersionCatalog.ALL_RELEASES`.)

## v1.5 — original Android logo & color

The layout now shows the **original full-body Android robot** (`res/drawable/ic_bot.xml`,
drawn as a vector with even-odd eye cutouts) on the **original Android green** `#3DDC84`
(`@color/android_green`) badge, inside an expressive cookie shape. The launcher icon and
splash screen use the same mascot + green.

## v1.4 additions

- **Dynamic wallpaper colors** on Android 12+ (system accent mapping applied on top of the
  expressive light/dark schemes — material3 1.5 no longer ships `dynamicLightColorScheme`,
  so it is implemented in `MainActivity.kt`)
- Android bot icon in an expressive `MaterialShapes.Cookie9Sided` shape
- **Tap the build number to copy it** (snackbar confirmation)
- **Details** bottom sheet: fingerprint, kernel (`/proc/version`), baseband, bootloader,
  board/SoC, build date/type/tags, ABI… every row tap-to-copy
- **History** bottom sheet: every Android version 1.0 → 17 Cinnamon Bun with year and API
  range, current one badged "Installed"
- **Share** button (plain-text summary via ACTION_SEND), QPR chip from `SDK_INT_FULL`
- Splash screen (`core-splashscreen`) and predictive back enabled

## Checking for a system update

Android does **not** expose "is an OS update available?" to third-party apps — the
update check is done by the privileged system updater, so an app cannot query it.
What the app does instead: the **"Check for system update"** button deep-links straight
to `Settings > System > System update` (`android.settings.SYSTEM_UPDATE_SETTINGS`,
falling back to device info / main settings on OEMs without that screen), where the
real check happens.

## How it knows about new versions

It mostly doesn't need to be updated — the OS reports the installed version authoritatively:

- `Build.VERSION.RELEASE` / `SDK_INT` → major version number (a future "Android 18" shows correctly with zero app changes)
- `Build.VERSION.RELEASE_OR_PREVIEW_DISPLAY` (API 36+) → exact beta label, e.g. "17 QPR3 Beta 4"
- `Build.VERSION.SDK_INT_FULL` (API 37+, `VERSION_CODES_FULL` encoding, e.g. 3700002 = 37.2) → exact QPR number on stable QPR builds
- `Build.DISPLAY` / `Build.ID` → exact build number; `SECURITY_PATCH` → patch date

The embedded tables only add marketing names (desserts/codenames, known build labels). Optionally
the app could also poll a public feed (endoflife.date API, apilevels.com, Wikipedia) to learn new
codenames without an app update — not included by default (no network permission needed).

## v1.9.2 — chips follow the resolved version

The API chip shows the resolved API major (38 on an Android 18 beta, not the lagging raw
SDK_INT 37), and the QPR chip is only shown on stable QPR builds — not on betas/previews.
Details sheet now also lists raw SDK_INT and the preview/beta label explicitly.
