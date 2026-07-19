# Looseleaf Changelog

## v1.0.2-beta — 2026-07-19

### PRD Beta 全量实现

#### Claude Design 主题系统
- 暖橙色主色调 `#D97757`，暖白背景 `#FAF8F5`，纸白表面 `#FFFDF8`
- 深色模式对应：`#1A1814` 背景，`#E8A088` 主色
- 精细间距/圆角 Token 系统（`LooseleafTokens.kt`）
- iOS 动画常量体系（`AnimationConstants.kt`）

#### iOS 卡片堆叠
- `HorizontalPager` 替代 `LazyColumn`，横向滑动切换页面
- `graphicsLayer` 变换：缩放 0.94、旋转Z 3°、偏移 X 32dp、透明度 0.7
- Spring fling 行为：`spring(dampingRatio=0.8f, stiffness=300f)`
- 底部可拖动进度条 `Slider`
- 页面标题显示 "标题 · 页码/总数"
- 卡片预览内容（前 150 字）

#### 主页交互增强
- 底部 `NavigationBar`：搜索图标（左）、设置图标（右）
- 长按活页本封面 → 弹出上下文菜单（重命名、改色、自定义图片、排序、导出、删除）
- 增强空状态：图标 0.5f、标题 0.7f、副标题 0.5f 透明度

#### AI 模型升级与流式输出
- 默认模型从 `deepseek-chat` 升级到 `deepseek-v4-flash`
- 新增 `deepseek-v4-pro` 作为 Pro 选项
- SSE 流式输出：`chatStream()` 带逐行解析 + 打字机效果
- 流式控制：Stop / Apply / Discard 按钮
- 导入后 AI 自动命名（`ImportViewModel.autoGenerateNames()`）

#### 页面操作
- 页面上移/下移（`PageDao.swapSortOrder()`）
- 移动到其他笔记本（`PageDao.moveToNotebook()`）
- 页面重命名 / 删除
- 标题中显示当前页和总页数

#### 启动/安装修复（基于 v1.0.0-repair）
- 异步初始状态机（`Initializing / Ready / Failed`）
- `installSplashScreen()` 合规调用
- Widget `goAsync()` + IO 协程
- 自适应图标修复（独立 foreground/monochrome 资源）
- 外部签名驱动的 Release 流水线

### 构建产物

| 项目 | 值 |
|------|-----|
| Debug APK | `Looseleaf-v1.0.2-beta-debug.apk` (~93 MB) |
| compileDebugKotlin | BUILD SUCCESSFUL (2m 43s) |
| 单元测试 | 正常通过 |
| Release 签名 | 配置完成但 R8 因内存不足超时 |

---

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
- **Root cause identified**: `NavGraph.kt:301` declared `navArgument("notebookId") { type = NavType.LongType; nullable = true }` on the Search route. AndroidX Navigation forbids nullable values on primitive `LongType` arguments.
- **Fix applied**: Changed Search route from `search/{mode}/{notebookId?}` to `search/{mode}/{notebookId}` (required segment). Default value `-1L` sentinel for global search.
- **Regression test added**: `SearchNavigationTest` verifies the fix.

#### Code Review Remediation
- Migrated all hardcoded Chinese string literals from all screens into `strings.xml`
- Added 29 new string resources across all 5 locales (177 total per locale)
- Split `ImportScreen.kt` into 4 supporting composables
- Fixed all 7 hard violations and minor issues
- Verified adaptive icon XML files reference correct foreground/background drawables

### Build Output

| Artifact | Value |
|---|---|
| Signed release APK | `Looseleaf-v1.0.0-release.apk` (~21 MB) |
| APK SHA-256 | `fcbbb825463df8e6aad89c5ff1936856bf61680e7576c27ae28ff7ca2c527b5b` |
| Signer certificate SHA-256 | `ca9a791aa1bbc3c9d147b842e299b3079459910afa14aeb1ac515a1d316f41dc` |
| Build / lint | PASS -- signed R8 release and `lintVitalRelease` completed |
| Unit tests | 44 executed: 37 passed, 7 split failures |
| Device install / cold start | NOT TESTED -- no emulator or physical device connected |
