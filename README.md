# APK Extractor — Jetpack Compose

A fully-wired APK extraction app: real `PackageManager` data, SAF-based folder
picker (scoped-storage safe), share/install intents, favorites, extraction
history, and all screens from the reference design.

## Setup

1. Open this folder in **Android Studio** (Koala+ recommended).
2. Let Gradle sync — if the Gradle wrapper jar is missing, run:
   `gradle wrapper --gradle-version 8.10.2` once with a local Gradle install,
   or just open the project and let Android Studio regenerate it.
3. Run on a device/emulator with **API 24+** (Android 7.0 through the latest,
   API 36 / Android 16 — there is no "Android 17" yet).

## Architecture

- `data/ApkRepository.kt` — all `PackageManager`, SAF (`DocumentFile`),
  share/install `Intent` logic. Single source of truth.
- `data/Models.kt` — UI-facing data classes + `SampleData` (used only by
  unused/legacy composables — safe to delete once you're on real data).
- `viewmodel/ApkExtractorViewModel.kt` — orchestrates repository calls,
  exposes `StateFlow`s to Compose.
- `di/AppModule.kt` + `ApkExtractorApp.kt` — Koin DI setup.
- `ui/screens/*.kt` — one file per screen group, matching the reference UI.
- `nav/AppNavGraph.kt` — single `NavHost` wiring every screen + the
  drawer together.
- `MainActivity.kt` — hosts the SAF folder-picker `ActivityResultLauncher`
  (must live at Activity level, not deep in the nav graph) and starts Koin's
  `koinViewModel()`.

## Known gaps / next steps (clearly marked with comments in code)

- **Favorites / notifications / history** use simple `SharedPreferences`
  stores (`FavoritesStore`, `ExtractionHistoryStore`) — fine for a single
  device, swap for Room if you need querying/sync.
- **Notifications screen** currently receives `emptyList()` — wire up a real
  notification source (FCM, WorkManager update-checker, etc.) when ready.
- **Share from App Details** (sharing the *installed* app's APK directly,
  before extraction) needs a `FileProvider` wrapping `applicationInfo.sourceDir`
  — currently only extracted files are shareable. Straightforward to add
  using the same `FileProvider` already configured in the manifest.
- **Split APKs / App Bundles**: only the base APK (`sourceDir`) is extracted.
  Multi-APK installs (`splitSourceDirs`) are not bundled. Add if needed.
- **`QUERY_ALL_PACKAGES`** requires a Play Console declared use-case if you
  publish to Play Store. See comment in `AndroidManifest.xml` for the
  `<queries>`-based alternative if you want to avoid that review step.
- Launcher icon uses a system placeholder (`@android:drawable/sym_def_app_icon`)
  — replace via **Android Studio → New → Image Asset** before shipping.

## Permissions

- `QUERY_ALL_PACKAGES` — lists all installed apps (API 30+ visibility rules).
- `REQUEST_INSTALL_PACKAGES` — lets the user tap "Install" on an extracted APK.
- No `WRITE_EXTERNAL_STORAGE` needed — extraction uses Storage Access
  Framework (`OpenDocumentTree`), which is scoped-storage compliant on every
  supported API level (24–36).
