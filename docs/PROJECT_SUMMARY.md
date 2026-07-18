# Looseleaf -- Project Summary

## 1. Project Overview

**Looseleaf** is an Android note-taking app inspired by physical loose-leaf notebooks. Users organise notes into **notebooks** (活页本), each containing multiple **pages** (活页纸). Pages are stored as individual text files on disk, and the app supports importing from PDF, Word, Markdown, TXT, and ZIP archives. A built-in AI knowledge base lets users query their notes via a chat interface backed by an LLM API.

- **Package**: `com.looseleaf`
- **Version**: 1.0.0 (`versionCode 1`)
- **Primary language**: Kotlin
- **UI paradigm**: Jetpack Compose (Material 3)

---

## 2. Architecture

Looseleaf follows a **single-activity, MVVM** architecture with Compose Navigation.

### Layer breakdown

| Layer | Location | Responsibility |
|---|---|---|
| **UI** | `ui.screen.*`, `ui.component.*`, `ui.navigation.*` | Compose screens, shared components, routing |
| **ViewModel** | `ui.screen.*.ViewModel.kt` | State holders, coroutine scopes, live data / StateFlow emission |
| **Domain** | `domain.service.*`, `domain.model.*` | Business logic (import engine, export service, AI service, content split) |
| **Data** | `data.entity.*`, `data.dao.*`, `data.repository.*`, `data.storage.*`, `data.vector.*` | Room entities, DAOs, repositories, file storage, local vector store |
| **Application** | `LooseleafApp.kt` | Singleton holder for `AppDatabase` and `FileStorageManager` |

### Navigation

- Single `HomeActivity` hosts one `NavHost`.
- Routes are defined in `ui.navigation.NavGraph.kt` as a `sealed class Route`.
- Deep-link `ACTION_SEND` (text/plain) auto-directs to the Import screen.

### Persistence

- **Room** database (`AppDatabase`, version 1) with 4 entities: `NotebookEntity`, `PageEntity`, `TagEntity`, `SettingEntity`.
- **File storage**: Each page's body is persisted as an independent `.txt` file under the app's internal files directory via `FileStorageManager`.
- **Local vector store**: `LocalVectorStore` stores embedding IDs in `PageEntity.vectorId` for AI RAG retrieval.

---

## 3. Feature List

| Feature | Description |
|---|---|
| **Notebook management** | Create, rename, delete, colour-coded cards, custom cover images (Coil async load) |
| **Page editing** | Full-screen text editor, auto-save, word count, share-as-text |
| **AI actions** | Continue, rewrite, summarise, polish -- invoked from editor toolbar |
| **AI Knowledge Base** | Chat interface that queries notebook content via an LLM API (RAG-style) |
| **File import** | `.txt`, `.md`, `.pdf`, `.docx`, `.doc`, `.zip` -- with advanced split options (empty lines, chapters, combined) |
| **Clipboard import** | Read system clipboard with `SecurityException` handling (Android 14+) |
| **Direct input** | Manual paste / type content with optional title |
| **Search** | Global and per-notebook search across titles, content, and tags |
| **Export (single notebook)** | Choose format: `.txt`, `.md`, or `.zip` -- uses SAF `CreateDocument` picker |
| **Batch export** | Select multiple notebooks, export as ZIP |
| **Backup & restore** | Full database + file backup to a `.zip` archive; restore from archive |
| **Widgets** | Home-screen widget showing latest note title; periodic refresh via WorkManager |
| **Internationalization (i18n)** | 5 locale variants with 177 string resources each: English (US), Simplified Chinese, Traditional Chinese, Japanese, Korean. All UI strings migrated to `strings.xml` -- zero hardcoded literals in Compose screens. 29 new strings added across all locales. |
| **Dark mode** | `DarkModePreference` singleton in `ui.theme.Theme.kt` exposes `forcedDarkMode: StateFlow<Boolean?>` and `shouldUseDarkMode(default)`. Material 3 `DarkColorScheme` with green primary tones; night-specific theme overrides in `values-night/themes.xml`; status bar icons adapt (`isAppearanceLightStatusBars`). |
| **Shortcuts** | Long-press app icon shortcuts (new notebook, AI chat, import) |
| **Sharing** | Receives text from other apps via `ACTION_SEND` deep link |

---

## 4. Technology Stack

### SDK Versions

| Setting | Value |
|---|---|
| `compileSdk` | 34 |
| `minSdk` | 33 (Android 13) |
| `targetSdk` | 34 (Android 14) |
| `applicationId` | `com.looseleaf` |

### Language & Runtime

| Item | Version |
|---|---|
| Kotlin | 2.0.20 |
| JVM target | 17 |
| Java compatibility | 17 |

### Key Libraries

| Library | Version | Purpose |
|---|---|---|
| Compose BOM | 2024.09.00 | UI toolkit |
| Material 3 | (via BOM) | Design system |
| Navigation Compose | 2.8.4 | Single-activity routing |
| Room | 2.6.1 | Local persistence |
| KSP | 2.0.20-1.0.25 | Room annotation processing |
| Coroutines | 1.8.1 | Asynchronous flows |
| Lifecycle (Compose) | 2.8.5 | ViewModel lifecycle integration |
| Retrofit | 2.11.0 | HTTP client for AI API |
| OkHttp | 4.12.0 | HTTP layer |
| Gson | 2.11.0 | JSON serialisation |
| PDFBox | 3.0.2 | PDF content extraction |
| Apache POI | 5.2.5 | Word document extraction |
| Zip4j | 2.11.5 | ZIP archive handling |
| CommonMark | 0.21.0 | Markdown parsing |
| Accompanist SwipeRefresh | 0.34.0 | Pull-to-refresh |
| Core Splashscreen | 1.0.1 | Animated splash screen |
| Coil | 2.7.0 | Image loading (cover photos) |
| DocumentFile | 1.0.0 | Storage Access Framework helper |
| WorkManager | 2.9.0 | Background widget updates |

### Build Configuration

| Setting | Value |
|---|---|
| AGP | 8.7.0 |
| Minify (release) | Enabled (ProGuard/R8) |
| ABI filters (release) | `armeabi-v7a`, `arm64-v8a`, `x86_64` |
| APK naming | `Looseleaf-v{versionName}-{variant}.apk` |

### Build Output

| Artifact | Value |
|---|---|
| Signed release APK | `app/build/outputs/apk/release/Looseleaf-v1.0.0-release.apk` (~21 MB) |
| APK SHA-256 | `fcbbb825463df8e6aad89c5ff1936856bf61680e7576c27ae28ff7ca2c527b5b` |
| Signer certificate SHA-256 | `ca9a791aa1bbc3c9d147b842e299b3079459910afa14aeb1ac515a1d316f41dc` |
| Static release gates | Build, `lintVitalRelease`, signature, ZIP, AAPT and alignment pass |
| Runtime verification | Pending -- no emulator or physical device is connected |
| Unit tests (historical full/release) | 45 executed: 38 passed, 7 existing `ContentSplitEngineTest` failures; `SearchNavigationTest` validates navigation crash fix |
| Unit tests (2026-07-18 focused rebuild matrix) | 42 Tasks 1–10 suites passed (tokens, page repo, home, notebook, editor, import, search, export, settings, dark mode, core navigation); `compileDebugKotlin` PASS; full suite / lint / assembleDebug not re-run (disk) |
| Instrumentation (Task 11) | `CoreNotebookWorkflowTest` authored (R.string labels); **not executed** — no emulator/device |
| Verification report | `docs/verification/2026-07-18-core-compose-rebuild.md` |

---

## 5. Module Structure

### Package tree (key classes)

```
com.looseleaf/
  LooseleafApp.kt             -- Application singleton, DB + file storage init (bg thread)

  data/
    database/
      AppDatabase.kt          -- @Database, 4 entities, 4 DAOs
    entity/
      NotebookEntity.kt       -- id, name, coverColor, coverImageUri, pageCount
      PageEntity.kt           -- id, notebookId, title, fileName, sortOrder, wordCount, tagIds, vectorId
      TagEntity.kt            -- id, name, pageIds
      SettingEntity.kt        -- key, value (AI config, appearance, import defaults)
    dao/
      NotebookDao.kt          -- CRUD + page count aggregation
      PageDao.kt              -- CRUD, search, sort
      TagDao.kt               -- CRUD
      SettingDao.kt           -- key-value get/set
    repository/
      NotebookRepository.kt   -- Notebook CRUD
      PageRepository.kt       -- Page CRUD + file I/O
      SettingRepository.kt    -- Settings key-value
    storage/
      FileStorageManager.kt   -- Read/write page content files
    vector/
      LocalVectorStore.kt     -- Embedding ID persistence for RAG

  domain/
    model/
      DomainModels.kt         -- Domain-level Notebook/Page/Tag
      BackupModels.kt         -- Backup/restore data classes
      SettingsModels.kt       -- Settings data classes
    service/
      AiService.kt            -- LLM API client (Retrofit + OkHttp)
      ContentImportEngine.kt  -- Parse PDF/Word/TXT/MD/ZIP into pages
      ContentSplitEngine.kt   -- Split raw text by empty lines/chapters
      ExportBackupService.kt  -- Export single notebook or full backup

  ui/
    theme/
      Theme.kt                -- LooseleafTheme, DarkModePreference, color schemes
      Type.kt                 -- LooseleafTypography
    navigation/
      NavGraph.kt             -- Route sealed class, MainNavGraph composable
    component/
      NotebookCoverCard.kt    -- Reusable notebook card with cover image
    screen/
      home/
        HomeActivity.kt       -- Single activity entry, WindowCompat edge-to-edge, ACTION_SEND handler
        HomeScreen.kt         -- 2-col grid of notebook cards
        HomeViewModel.kt      -- Notebook list state
      notebook/
        NotebookScreen.kt     -- Page list, context menu, AI/import/export actions
        NotebookViewModel.kt  -- Page state for a notebook
      editor/
        EditorScreen.kt       -- Full-screen text editor, AI toolbar, share
        EditorViewModel.kt    -- Save/load content
      import/
        ImportMainScreen.kt           -- File picker, clipboard, direct input, split options (main composable)
        ImportSplitOptions.kt         -- Split option selection UI
        ImportFilePickerDialog.kt     -- File picker dialog
        ImportTextInputDialog.kt      -- Direct input dialog
        ImportViewModel.kt            -- Import orchestration
      search/
        SearchScreen.kt       -- Search bar + results list
        SearchViewModel.kt    -- Search query state
      settings/
        SettingsScreen.kt     -- AI config, appearance, import defaults, about
        SettingsViewModel.kt  -- Settings state
        BackupRestoreScreen.kt-- Backup/restore UI
        BackupRestoreViewModel.kt
        BatchExportScreen.kt  -- Multi-select export
        BatchExportViewModel.kt
      ai_chat/
        AiChatScreen.kt       -- Chat bubbles, input bar
        AiChatViewModel.kt    -- Conversation state, RAG query

    widget/
      NoteWidgetProvider.kt   -- Home-screen widget, latest note title (waits for DB init)
      WidgetUpdateWorker.kt   -- WorkManager periodic update

  util/
    AnimationConstants.kt     -- Shared animation durations / radii
    DateUtils.kt              -- Timestamp formatting helpers
```

---

## 6. Build Configuration

### compileSdk / minSdk / targetSdk

- **compileSdk 34** -- targets Android 14 APIs
- **minSdk 33** -- Android 13 (TIRAMISU) minimum
- **targetSdk 34** -- Android 14

### ABI Filters (release)

Only 3 ABIs are packaged to keep APK size reasonable:

- `armeabi-v7a` -- 32-bit ARM devices
- `arm64-v8a` -- 64-bit ARM (majority of modern devices)
- `x86_64` -- Emulators and some tablets

### ProGuard / R8

Minification is **enabled** in release builds. Custom rules live in `proguard-rules.pro`.

Full rule coverage:
- **Compose**: `Recomposer` keep rules
- **Coroutines**: `MainDispatcherFactory`, `CoroutineExceptionHandler` keep names
- **Retrofit/OkHttp/Gson**: `dontwarn` + `keep` for retrofit2, okhttp3, gson
- **PDFBox**: `keep` pdmodel/text + `dontwarn`
- **Apache POI**: `keep` poi + `dontwarn` poi, xmlbeans, ooxml, fontbox, graphbuilder, aQute.bnd, findbugs, java.awt
- **Zip4j**: `keep` + `dontwarn`
- **CommonMark**: `keep` + `dontwarn`
- **Coil**: `keep` coil2 + `dontwarn`
- **Room**: `keep` RoomDatabase subclasses, Dao implementers, Room annotations
- **Serializable**: `keep` serialVersionUID, writeObject, readObject, writeReplace, readResolve
- **BuildConfig**: `keep` all fields

### Packaging exclusions

Conflicting META-INF files (AL2.0, LGPL2.1, DEPENDENCIES, LICENSE, NOTICE, *.properties, INDEX.LIST, io.netty.versions.properties) are excluded to prevent zip-parse failures at runtime.

---

## 7. Android 13–16 Compatibility Work

The install/startup repair removes confirmed version-independent failure paths, but runtime compatibility is not claimed without a device or emulator:

| Fix | Detail |
|---|---|
| **SplashScreen contract** | Calls `installSplashScreen()` before `super.onCreate()` and uses independent light/night splash resources |
| **Non-blocking initialization** | Room and storage initialize on an IO coroutine and publish `Initializing / Ready / Failed` state; the Activity never waits on a latch |
| **Initialization failure UI** | Startup failures render a stable local-storage error rather than hanging indefinitely on the splash window |
| **Widget update** | Uses `goAsync()` + IO coroutine + finite timeout; `PendingResult.finish()` is guaranteed and no `runBlocking` remains |
| **Adaptive launcher icon** | Independent background, foreground and monochrome resources eliminate the API 26+ self-reference cycle |
| **Widget exported** | `NoteWidgetProvider` remains `exported="false"` |
| **16 KiB ZIP alignment** | All packaged native libraries are stored uncompressed at offsets divisible by 16384 |
| **Signed release** | Dedicated external release key; final APK verifies with APK Signature Scheme v3 |

### Runtime verification status

| Runtime | Status |
|---|---|
| Android 13 / API 33 | Static compatibility checks pass; installation/startup not tested |
| Android 14 / API 34 | Current compile/target SDK; installation/startup not tested |
| Android 15 / API 35 | Forward-runtime candidate only; SDK image/device unavailable |
| Android 16 / API 36 | Forward-runtime candidate only; SDK image/device unavailable |

The app still uses `compileSdk 34` and `targetSdk 34`. Running it on Android 15/16 is not equivalent to validating target-35/36 behavior changes.

---

## 8. Core Compose rebuild (Tasks 1–10) — status as of 2026-07-18

The product UI for home, notebook, editor, import, search, export, and settings was rebuilt around Compose state surfaces (`*UiState`, `OperationState`, durable editor save, debounced search, truthful settings theme / reduced motion). Navigation keeps a non-nullable Search `notebookId` (`-1L` sentinel for global).

**Verified on this host (unit + compile only):** focused 42-test matrix + `compileDebugKotlin` PASS.  
**Not verified:** emulator install, cold start, screenshots, `connectedDebugAndroidTest` (`CoreNotebookWorkflowTest` is present but blocked), full unit suite, lint, assembleDebug under tight disk.

See `docs/verification/2026-07-18-core-compose-rebuild.md` and the Task 11 section of `CODE_REVIEW_CHECKLIST.md`.

---

## 9. Known Limitations / TODO Items

| Area | Issue / TODO |
|---|---|
| **Device / visual validation** | No emulator or physical device on the Task 11 host; install, cold start, screenshots, and instrumentation remain blocked |
| **Disk-constrained builds** | Full `testDebugUnitTest` / `lintDebug` / `assembleDebug` often skipped when free space is ~0.7–1 GB |
| **Database migration** | Schema version is 1; migration path only via `fallbackToDestructiveMigration()` (data loss on upgrade) |
| **Widget runtime validation** | Receiver work is asynchronous, but widget rendering/update still needs an emulator or physical-device check |
| **Unit test failures** | `ContentSplitEngineTest`: historically 7 failing; split semantics and expectations need reconciliation (not re-run in Task 11 focused matrix) |
| **AI API key stored in plaintext** | Settings are kept in Room without encryption; consider Android Keystore for sensitive values |
| **Vector embeddings** | `LocalVectorStore` stores IDs only; actual embedding vectors are not persisted locally -- relies on server-side retrieval |
| **No offline-first sync** | Backup is manual; no automatic cloud sync |
| **Font resources** | Custom fonts referenced in `fonts.xml` but actual font files not present in the repo snapshot |
| **Multi-window / foldables** | Layout tested on single-panel phones; no explicit foldable handling |
| **Accessibility** | Some `contentDescription` attributes are null; TalkBack coverage incomplete |
| **Older androidTest English hardcodes** | `HomeScreenTest` / `NotebookScreenTest` / `EditorScreenTest` still use English literals; prefer `R.string` like `CoreNotebookWorkflowTest` / `SearchScreenTest` |
