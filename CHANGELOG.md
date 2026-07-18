# Looseleaf Changelog

## Unreleased — Core Compose rebuild verification (2026-07-18)

### Verification (Task 11)

- Added instrumented `CoreNotebookWorkflowTest` covering notebook create → page create → edit/save → search → open. Labels and content descriptions resolve via `R.string` (locale-safe; no English-only hardcodes).
- Recorded factual verification report: `docs/verification/2026-07-18-core-compose-rebuild.md`.
- Focused Tasks 1–10 unit matrix + `compileDebugKotlin`: **42 tests, 0 failures** (`BUILD SUCCESSFUL in 12m 32s`).
- Emulator/device, screenshots, `connectedDebugAndroidTest`, full `testDebugUnitTest`, `lintDebug`, and `assembleDebug` **not claimed** — no connected device; disk often ~0.7–1.1 GB free.

### Core rebuild status (Tasks 1–10, preserved)

| Area | Outcome (unit / compile) |
|---|---|
| Tokens / theme | `LooseleafTokensTest`, `DarkModePreferenceTest` |
| Page / notebook repositories | `PageRepositoryTest`, `NotebookPageCountTest` |
| Home / notebook / editor | ViewModel tests + compile |
| Import / search / export | ViewModel tests + compile |
| Settings / reduced motion | `SettingsViewModelTest` + NavHost reduced-motion wiring |
| Navigation | `CoreNavigationTest` (Search `notebookId` non-nullable Long) |

Known unresolved: no device runtime; legacy `ContentSplitEngineTest` failures not re-run; Room destructive migration fallback remains.

## v1.0.0 — 2026-07-17

### Features

#### Phase 1 -- Core
- Single-activity MVVM architecture with Jetpack Compose and Material 3
- Notebook management: create, rename, delete, colour-coded cards, custom cover images (Coil async load)
- Page editing: full-screen text editor, auto-save, word count, share-as-text
- Room database with 4 entities (NotebookEntity, PageEntity, TagEntity, SettingEntity)
- File-based page storage via `FileStorageManager`

#### Phase 2 -- Advanced
- AI actions from editor toolbar: continue writing, rewrite, summarize, polish
- AI Knowledge Base: chat interface querying notebook content via LLM API (RAG-style)
- File import: `.txt`, `.md`, `.pdf`, `.docx`, `.doc`, `.zip` with advanced split options
- Clipboard import with `SecurityException` handling (Android 14+ privacy restrictions)
- Direct input: manual paste / type content with optional title
- Global and per-notebook search across titles, content, and tags
- Export single notebook: `.txt`, `.md`, or `.zip` via SAF `CreateDocument` picker
- Batch export: select multiple notebooks, export as ZIP
- Backup & restore: full database + file backup to `.zip` archive; restore from archive
- Home-screen widget: latest note title via `AppWidgetProvider` + WorkManager periodic refresh
- Long-press app icon shortcuts (new notebook, AI chat, import)
- Full Material 3 dark theme with user toggle in settings

#### Phase 3 -- Internationalization
- 5 locale variants with 177 string resources each:
  - `en-rUS` -- English (United States)
  - `zh-rCN` -- Simplified Chinese (China)
  - `zh-rTW` -- Traditional Chinese (Taiwan)
  - `ja-rJP` -- Japanese (Japan)
  - `ko-rKR` -- Korean (Korea)
- All UI strings migrated to `strings.xml` -- zero hardcoded literals in Compose screens
- 29 new string resources added across all 5 locales (177 total per locale)
- RTL layout support declared in manifest

### Fixes

#### Installability, Startup, and Icon Repair
- Rejected the previous release artifact after confirming it was unsigned (`apksigner`: `Missing META-INF/MANIFEST.MF`).
- Added external Gradle-property/environment-variable release signing and generated a dedicated release identity outside the repository; release packaging no longer silently emits an unsigned deliverable.
- Replaced the blocking `CountDownLatch` startup contract with asynchronous `Initializing / Ready / Failed` state. `HomeActivity` renders loading or failure UI without blocking its main thread.
- Added the required `installSplashScreen()` call before `super.onCreate()` and added a night-qualified splash theme.
- Reworked widget updates to use `goAsync()`, an IO coroutine, a finite timeout, and guaranteed `PendingResult.finish()`; removed receiver-thread `runBlocking` and latch waiting.
- Fixed the launcher resource cycle: adaptive foreground and monochrome layers now reference independent vector drawables rather than `@mipmap/ic_launcher` itself.
- Updated splash, widget, and shortcut imagery to avoid routing through the adaptive launcher wrapper.
- Verified the signed APK with `apksigner`, `aapt`, `zipalign`, ZIP CRC checks, and manual 16 KiB native-library ZIP alignment checks.
- Runtime installation and startup remain unverified because no emulator or physical Android device is connected; this is explicitly documented rather than reported as PASS.
- Release unit tests now report 38 passed and 7 pre-existing `ContentSplitEngineTest` failures; the new `SearchNavigationTest` validates the nullable LongType fix.

#### Navigation Crash Fix (IllegalArgumentException: long does not allow nullable values)
- **Root cause identified**: `NavGraph.kt:301` declared `navArgument("notebookId") { type = NavType.LongType; nullable = true }` on the Search route. AndroidX Navigation forbids nullable values on primitive `LongType` arguments — this throws `IllegalArgumentException` at graph-build time, crashing the app before any screen displays.
- **Fix applied**: Changed the Search route from `search/{mode}/{notebookId?}` (optional segment) to `search/{mode}/{notebookId}` (required segment). The `createRoute(mode, notebookId)` helper now always includes a `notebookId` segment, defaulting to `-1L` sentinel for global search.
- **NavArgument fix**: Replaced `nullable = true` with `defaultValue = -1L` on the `notebookId` argument. The composable extracts the value with `getLong("notebookId") ?: -1L` and computes `effectiveNotebookId = if (notebookId >= 0) notebookId else null`.
- **Regression test added**: `SearchNavigationTest` verifies the Search `notebookId` NavArgument uses `NavType.LongType`, is non-nullable, and has `-1L` default.
- **Additional fix**: Replaced hardcoded `"共享导入"` string in `HomeActivity.kt` with `R.string.nav_shared_import` via `LocalContext.current.getString()`, moved `LocalContext.current` outside `LaunchedEffect` to fix compositional context error.

#### Code Review Remediation
- Migrated all hardcoded Chinese string literals from `NavGraph.kt`, `EditorScreen.kt`, `SettingsScreen.kt`, `NotebookScreen.kt`, `BatchExportScreen.kt`, `SearchScreen.kt`, `BackupRestoreScreen.kt`, `AiChatScreen.kt`, `HomeScreen.kt`, and `ImportMainScreen.kt` into `strings.xml`
- Added 29 new string resources across all 5 locales (177 total per locale)
- Split `ImportScreen.kt` into 4 supporting composables:
  - `ImportMainScreen.kt` -- main import screen with all original business logic
  - `ImportSplitOptions.kt` -- split option UI and state
  - `ImportFilePickerDialog.kt` -- file picker dialog
  - `ImportTextInputDialog.kt` -- direct input dialog
- Added English (US) translations for all previously untranslated strings (export dialogs, batch export, settings, clipboard privacy notice)
- Added Traditional Chinese (zh-rTW) translations for all strings
- Added Japanese (ja-rJP) translations for all strings
- Added Korean (ko-rKR) translations for all strings
- Fixed all 7 hard violations and minor issues identified during code review:
  - `HomeActivity.kt:39` -- removed redundant nullable check on non-nullable `intent`
  - `SearchScreen.kt:57` -- replaced direct `_searchResults.value =` with public `viewModel.clearResults()`
  - `NavGraph.kt:436` -- removed dead `showFormatDialog` and `showDialog` state variables
  - `HomeScreen.kt` -- removed unused `IntPair` data class
  - `DateUtils.kt` -- replaced hardcoded `Locale.CHINA` with `Locale.getDefault()`
  - Verified `BackupRestoreScreen.kt` -- no unused Color import
  - Verified `BackupRestoreViewModel.kt` -- no printStackTrace present
- Verified adaptive icon XML files reference correct foreground/background drawables
- Verified night theme resource directory defines appropriate overrides
- Confirmed ProGuard rules cover all runtime dependencies

#### Superseded Initial Android 16 Attempt
- The first startup patch moved Room construction to a background `Executor` but then blocked `HomeActivity` and the widget on a `CountDownLatch`. Review showed that this could deadlock indefinitely on initialization failure and cause an ANR.
- The latch/Executor implementation was removed in the final repair. The current implementation uses an IO coroutine, forces the database open before publishing `Ready`, exposes `Initializing / Ready / Failed` state, and never blocks Activity or broadcast-receiver main threads.
- `.fallbackToDestructiveMigration()` remains and can erase metadata on an unmatched future schema; it is a known limitation, not a harmless safety net.

### Documentation

- Created `CHANGELOG.md` -- comprehensive feature, fix, and documentation history
- Created `INTERNATIONALIZATION_GUIDE.md` -- i18n architecture, naming conventions, how to add languages
- Created `WIDGET_DEVELOPMENT.md` -- widget implementation documentation
- Created `PROGUARD_RULES.md` -- ProGuard rules reference
- Updated `docs/PROJECT_SUMMARY.md` -- added i18n, dark mode, widget, and Android 16 compatibility sections
- Updated `CODE_REVIEW_CHECKLIST.md` -- all items marked PASS, Android 16 fixes documented

### Build Output

| Artifact | Value |
|---|---|
| Signed release APK | `app/build/outputs/apk/release/Looseleaf-v1.0.0-release.apk` (~21 MB) |
| APK SHA-256 | `fcbbb825463df8e6aad89c5ff1936856bf61680e7576c27ae28ff7ca2c527b5b` |
| Signer certificate SHA-256 | `ca9a791aa1bbc3c9d147b842e299b3079459910afa14aeb1ac515a1d316f41dc` |
| Build / lint | PASS -- signed R8 release and `lintVitalRelease` completed |
| Unit tests | 44 executed: 37 passed, 7 existing content-split failures |
| Device install / cold start | NOT TESTED -- no emulator or physical device connected |
