# Looseleaf -- Project Summary

## 1. Project Overview

**Looseleaf** is an Android note-taking app inspired by physical loose-leaf notebooks. Users organise notes into **notebooks** (活页本), each containing multiple **pages** (活页纸). Pages are stored as individual text files on disk, and the app supports importing from PDF, Word, Markdown, TXT, and ZIP archives. A built-in AI knowledge base lets users query their notes via a chat interface backed by an LLM API.

- **Package**: `com.looseleaf`
- **Current Version**: 1.0.2-beta (`versionCode 4`)
- **Primary language**: Kotlin
- **UI paradigm**: Jetpack Compose (Material 3)
- **Design language**: Claude Design inspired (warm orange + off-white)

---

## 2. Architecture

Looseleaf follows a **single-activity, MVVM** architecture with Compose Navigation.

### Layer breakdown

| Layer | Location | Responsibility |
|---|---|---|
| **UI** | `ui.screen.*`, `ui.component.*`, `ui.navigation.*` | Compose screens, shared components, routing |
| **ViewModel** | `ui.screen.*.ViewModel.kt` | State holders, coroutine scopes, StateFlow emission |
| **Domain** | `domain.service.*`, `domain.model.*` | Business logic (import engine, export service, AI service, content split) |
| **Data** | `data.entity.*`, `data.dao.*`, `data.repository.*`, `data.storage.*`, `data.vector.*` | Room entities, DAOs, repositories, file storage, local vector store |
| **Application** | `LooseleafApp.kt`, `AppInitialization.kt` | Singleton holder, async init state machine |

### Navigation

- Single `HomeActivity` hosts one `NavHost`.
- Routes defined in `NavGraph.kt`.
- Deep-link `ACTION_SEND` (text/plain) auto-directs to the Import screen.
- Routes: Home, Notebook, Editor, Search, Settings, AiChat, Import, BackupRestore, BatchExport, Export.

### Persistence

- **Room** database (`AppDatabase`, version 1) with 4 entities: `NotebookEntity`, `PageEntity`, `TagEntity`, `SettingEntity`.
- **File storage**: Each page's body as independent `.txt` file under internal files dir via `FileStorageManager`.
- **Local vector store**: `LocalVectorStore` for AI RAG retrieval.

---

## 3. Feature List

| Feature | Description |
|---|---|
| **Notebook management** | Create, rename, delete, colour-coded cards, custom cover images, long-press context menu |
| **iOS card stack** | HorizontalPager pages with spring animations, peeked cards, bottom progress slider |
| **Page editing** | Full-screen text editor, auto-save, word count, share-as-text, rename |
| **AI actions** | Continue, rewrite, summarise, polish — streaming SSE with typewriter + stop/apply/discard |
| **AI auto-naming** | After import, AI generates page titles automatically |
| **AI Knowledge Base** | Chat interface querying notebook content via LLM (RAG-style) |
| **AI model selection** | deepseek-v4-flash or deepseek-v4-pro in Settings |
| **File import** | `.txt`, `.md`, `.pdf`, `.docx`, `.doc`, `.zip` with advanced split options |
| **Clipboard import** | Read clipboard with SecurityException handling (Android 14+) |
| **Direct input** | Manual paste / type content with optional title |
| **Search** | Global / per-notebook search across titles, content, tags |
| **Page operations** | Sort (up/down), move to other notebook, rename, delete |
| **Export (single)** | `.txt`, `.md`, `.zip` via SAF |
| **Batch export** | Multi-select notebooks, export as ZIP |
| **Backup & restore** | Full database + file backup to `.zip`; restore from archive |
| **Widgets** | Home-screen widget via WorkManager periodic refresh, async DB query |
| **Internationalization** | 5 locales: en-US, zh-CN, zh-TW, ja-JP, ko-KR. 177 strings each. |
| **Dark mode** | System / forced dark / forced light; Claude Design warm dark theme |
| **Shortcuts** | Long-press app icon (new notebook, AI chat, import) |
| **Sharing** | Receives text from other apps via ACTION_SEND |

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
| DocumentFile | 1.0.0 | SAF helper |
| WorkManager | 2.9.0 | Background widget updates |

### Build Configuration

| Setting | Value |
|---|---|
| AGP | 8.7.0 |
| Minify (release) | Enabled (ProGuard/R8) |
| ABI filters (release) | `armeabi-v7a`, `arm64-v8a`, `x86_64` |
| APK naming | `Looseleaf-v{versionName}-{variant}.apk` |

---

## 5. Module Structure

```
com.looseleaf/
  LooseleafApp.kt             -- Application singleton, DB + file storage init (async)
  AppInitialization.kt        -- Init state machine (Initializing / Ready / Failed)

  data/
    database/
      AppDatabase.kt          -- @Database, 4 entities, 4 DAOs
    entity/
      NotebookEntity.kt       -- id, name, coverColor, coverImageUri, pageCount
      PageEntity.kt           -- id, notebookId, title, fileName, sortOrder, wordCount, tagIds, vectorId
      TagEntity.kt            -- id, name, pageIds
      SettingEntity.kt        -- key, value
    dao/
      NotebookDao.kt          -- CRUD + page count aggregation
      PageDao.kt              -- CRUD, search, sort, swapSortOrder, moveToNotebook
      TagDao.kt               -- CRUD
      SettingDao.kt           -- key-value get/set
    repository/
      NotebookRepository.kt   -- Notebook CRUD
      PageRepository.kt       -- Page CRUD + file I/O + sort/move
      SettingRepository.kt    -- Settings key-value
    storage/
      FileStorageManager.kt   -- Read/write page content files
    vector/
      LocalVectorStore.kt     -- Embedding ID persistence for RAG

  domain/
    model/
      DomainModels.kt         -- Domain-level Notebook/Page/Tag
      BackupModels.kt         -- Backup/restore data classes
      SettingsModels.kt       -- Settings data classes (DarkMode enum, etc.)
    service/
      AiService.kt            -- LLM API client (Retrofit + OkHttp, streaming SSE)
      ContentImportEngine.kt  -- Parse PDF/Word/TXT/MD/ZIP into pages
      ContentSplitEngine.kt   -- Split raw text by empty lines/chapters
      ExportBackupService.kt  -- Export single notebook or full backup

  ui/
    theme/
      Theme.kt                -- LooseleafTheme, DarkModePreference, ReducedMotionPreference, FontSizePreference, Claude Design color schemes
      Type.kt                 -- LooseleafTypography (refined scale)
      LooseleafTokens.kt      -- Spacing/shapes tokens
    navigation/
      NavGraph.kt             -- Route sealed class, MainNavGraph composable
    component/
      NotebookCoverCard.kt    -- Physical binder-style notebook cover (spine + ring holes + paper body)
      OperationState.kt       -- Snackbar/loading state helper
      LooseleafScaffold.kt    -- Shared Scaffold wrapper
    screen/
      home/
        HomeActivity.kt       -- Single activity entry, WindowCompat edge-to-edge, ACTION_SEND handler, async init
        HomeScreen.kt         -- 2-col grid, bottom nav (search + settings), long-press context menu
        HomeViewModel.kt      -- Notebook list state
      notebook/
        NotebookScreen.kt     -- HorizontalPager card stack, spring animation, progress slider, page operations
        NotebookViewModel.kt  -- Page state for a notebook, sort/move
      editor/
        EditorScreen.kt       -- Full-screen text editor, AI streaming dialog, SAF export, rename
        EditorViewModel.kt    -- Save/load content, AI streaming (performAiActionStreaming)
        EditorUiState.kt      -- Editor state
      import/
        ImportMainScreen.kt   -- File picker, clipboard, direct input, split options (main composable)
        ImportSplitOptions.kt -- Split option selection UI
        ImportFilePickerDialog.kt
        ImportTextInputDialog.kt
        ImportViewModel.kt    -- Import orchestration, AI auto-naming
        ImportUiState.kt      -- Import state
      search/
        SearchScreen.kt       -- Search bar + results
        SearchViewModel.kt    -- Search query state
        SearchUiState.kt      -- Search state
      settings/
        SettingsScreen.kt     -- AI config, appearance, import defaults, data management, about
        SettingsViewModel.kt  -- Settings state (model list: v4-flash/v4-pro)
        BackupRestoreScreen.kt
        BackupRestoreViewModel.kt
        BatchExportScreen.kt
        BatchExportViewModel.kt
        ExportUiState.kt, ExportViewModel.kt
      ai_chat/
        AiChatScreen.kt       -- Chat bubbles, input bar
        AiChatViewModel.kt    -- Conversation state, RAG query

  ui/widget/
    NoteWidgetProvider.kt     -- Home-screen widget, goAsync() + IO coroutine
    WidgetUpdateWorker.kt     -- WorkManager periodic update

  util/
    AnimationConstants.kt     -- iOS-standard spring constants, card stack params, durations
    DateUtils.kt              -- Timestamp formatting helpers
```

---

## 6. Design Tokens

### Colors (Claude Design inspired)

| Token | Light | Dark |
|---|---|---|
| `primary` | `#D97757` (warm orange) | `#E8A088` |
| `background` | `#FAF8F5` (warm white) | `#1A1814` (deep charcoal) |
| `surface` | `#FFFDF8` (paper white) | `#24211C` |
| `onBackground` | `#2C2C2C` | `#F0EBE3` |
| `onSurface` | `#2C2C2C` | `#F0EBE3` |
| `primaryContainer` | `#FFE8DD` | `#4D2A1C` |
| `surfaceVariant` | `#F5F0E8` | `#2E2A24` |

### Animation Constants (iOS standard)

| Token | Value |
|---|---|
| `SPRING_STIFFNESS` | 300f |
| `SPRING_DAMPING` | 7f |
| NAVIGATION_ENTER_DURATION | 400ms |
| NAVIGATION_EXIT_DURATION | 350ms |
| `CARD_STACK_SCALE_FACTOR` | 0.06 (6% per layer) |
| `CARD_STACK_OFFSET_DP` | 32dp |
| `CARD_STACK_ROTATION` | 3° |
| `CARD_STACK_ALPHA_STEP` | 0.15 |
| `FADE_DURATION` | 250ms |
| `MICRO_DURATION` | 150ms |

---

## 7. Android Compatibility

| Fix | Detail |
|---|---|
| **SplashScreen contract** | `installSplashScreen()` before `super.onCreate()`; independent light/night splash resources |
| **Non-blocking initialization** | Async state machine: Room + storage init on IO coroutine with `Initializing / Ready / Failed` |
| **Init failure UI** | Stable error screen instead of infinite splash hang |
| **Widget update** | `goAsync()` + IO coroutine + finite timeout; no `runBlocking` |
| **Adaptive launcher icon** | Independent foreground/monochrome vector drawables |
| **Release signing** | External Gradle properties/env vars; unsigned build fails explicitly |
| **16 KiB ZIP alignment** | All packaged native libraries at 16 KiB aligned offsets |

### Runtime verification status

| Runtime | Status |
|---|---|
| Android 13 / API 33 | Static checks pass; no device test |
| Android 14 / API 34 | Current compile/target SDK; no device test |
| Android 15 / API 35+ | Forward-runtime candidate only |

---

## 8. Known Limitations / TODO Items

| Area | Issue / TODO |
|---|---|
| **Device / visual validation** | No emulator or physical device available; install, cold start, screenshots blocked |
| **Database migration** | Schema version 1; only `fallbackToDestructiveMigration()` (data loss on upgrade) |
| **AI API key storage** | Plaintext in Room; consider Android Keystore |
| **Vector embeddings** | Local store saves IDs only; actual vectors server-side |
| **Unit test failures** | `ContentSplitEngineTest`: 7 known failures in split semantics |
| **Font resources** | Custom fonts referenced but not in repo |
| **Multi-window / foldables** | Not explicitly handled |
| **Accessibility** | Partial `contentDescription` coverage |
| **Release R8 build** | Memory-constrained host; R8 minify may timeout |
