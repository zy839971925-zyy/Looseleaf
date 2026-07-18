# Looseleaf Core Compose Rebuild Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rebuild Looseleaf’s verified Android core notebook workflow with a calm, high-quality Compose experience, functional controls, reliable state feedback, and Apple-like interaction behavior.

**Architecture:** Preserve Room metadata, file-backed page bodies, Android share intents, and Storage Access Framework integration. Replace screen-local flags and fire-and-forget actions with ViewModel-owned `StateFlow` state machines; rebuild the Home, Notebook, Editor, Import, Search, and single-notebook Export flows over a small reusable Compose design system. Advanced screens remain routable only when their existing operation is validated; they are removed from the core surface when incomplete.

**Tech Stack:** Kotlin 2.0.20, Jetpack Compose Material 3, Navigation Compose 2.8.4, Room 2.6.1, Kotlin coroutines/StateFlow, AndroidX Activity Result API, Compose UI tests, JUnit 4.

## Global Constraints

- Keep the app native Android/Jetpack Compose; do not introduce a PWA, web runtime, or a second persistence stack.
- Preserve the existing application ID, minSdk 33, Room database filename, page-file format, SAF output paths, and `ACTION_SEND` behavior.
- Build the first release around the closed workflow: create notebook → create page → edit/save → import → search title/body → export notebook.
- Every visible Phase 1 control must invoke a real operation or present deterministic state feedback; do not ship empty lambdas or inaccessible gesture-only actions.
- UI state must be owned by a `ViewModel` and exposed through `StateFlow`; composables render state and emit user intent only.
- Use strings resources for all user-visible text in each existing locale; do not add hardcoded text to Compose source.
- Establish one visual system: muted neutral paper surfaces, a restrained green accent, semantic error/warning colors, system typography, small consistent radii, and no gradients or decorative background blobs.
- Motion must be short, interruptible, and stable; respect Android reduced-motion settings and the app animation preference.
- Do not expose AI chat/actions, batch export, backup/restore, or destructive “Clear cache” from rebuilt primary navigation until their own behavior is separately verified.
- Use test-driven development: write and run a focused failing test before each production behavior change; run the target test again after implementation.
- Do not claim visual or runtime validation without a fresh emulator/device result and captured evidence.

---

## Planned file structure

| Path | Responsibility |
|---|---|
| `app/src/main/java/com/looseleaf/ui/theme/LooseleafTokens.kt` | Central colors, dimensions, shapes, motion durations, and semantic colors. |
| `app/src/main/java/com/looseleaf/ui/theme/Theme.kt` | Composable theme state that observes dark and reduced-motion settings. |
| `app/src/main/java/com/looseleaf/ui/component/LooseleafScaffold.kt` | Shared adaptive scaffold, SnackbarHost, top-level feedback and navigation container. |
| `app/src/main/java/com/looseleaf/ui/component/OperationState.kt` | Reusable sealed state/value types for idle, progress, success, and recoverable failures. |
| `app/src/main/java/com/looseleaf/data/repository/PageRepository.kt` | Atomic-looking page metadata/body operations and page count reconciliation. |
| `app/src/main/java/com/looseleaf/data/repository/NotebookRepository.kt` | Notebook page-count updates and observation. |
| `app/src/main/java/com/looseleaf/ui/screen/home/*` | Rebuilt Home state, events, notebook context actions, and responsive UI. |
| `app/src/main/java/com/looseleaf/ui/screen/notebook/*` | Rebuilt page list and notebook actions. |
| `app/src/main/java/com/looseleaf/ui/screen/editor/*` | Editor state, autosave, save feedback, and page actions. |
| `app/src/main/java/com/looseleaf/ui/screen/import/*` | Import source/configuration/operation state flow. |
| `app/src/main/java/com/looseleaf/ui/screen/search/*` | Debounced/cancelled title and body search. |
| `app/src/main/java/com/looseleaf/ui/screen/export/*` | Single-notebook export state machine. |
| `app/src/main/java/com/looseleaf/ui/navigation/NavGraph.kt` | Core navigation routes, transition definitions, and route ownership. |
| `app/src/main/res/values*/strings.xml` | Localized new copy. |
| `app/src/test/java/com/looseleaf/**` | Repository, ViewModel, navigation, and Compose UI regression tests. |
| `app/src/androidTest/java/com/looseleaf/**` | End-to-end Compose UI tests for core workflow. |

## Task 1: Add the shared design system and operation primitives

**Files:**
- Create: `app/src/main/java/com/looseleaf/ui/theme/LooseleafTokens.kt`
- Create: `app/src/main/java/com/looseleaf/ui/component/OperationState.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/theme/Theme.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/theme/Type.kt`
- Test: `app/src/test/java/com/looseleaf/ui/theme/LooseleafTokensTest.kt`

**Interfaces:**
- Produces `object LooseleafTokens` with named `Dp`, `Color`, `Shape`, and millisecond duration values.
- Produces `sealed interface OperationState<out T>` with `Idle`, `Running(labelResId: Int)`, `Succeeded(value: T)`, and `Failed(messageResId: Int, cause: Throwable? = null)`.
- Produces `@Composable fun LooseleafTheme(content: @Composable () -> Unit)` that observes, rather than reads once, appearance and motion preferences.

- [ ] **Step 1: Write the failing token and state tests**

```kotlin
class LooseleafTokensTest {
    @Test
    fun `content spacing is larger than compact spacing`() {
        assertTrue(LooseleafTokens.contentSpacing > LooseleafTokens.compactSpacing)
    }

    @Test
    fun `operation state preserves success payload`() {
        val state: OperationState<Int> = OperationState.Succeeded(3)
        assertEquals(3, (state as OperationState.Succeeded).value)
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.theme.LooseleafTokensTest
```

Expected: compilation fails because `LooseleafTokens` and `OperationState` do not exist.

- [ ] **Step 3: Add minimal typed tokens and operation state**

```kotlin
object LooseleafTokens {
    val compactSpacing = 8.dp
    val contentSpacing = 20.dp
    val screenPadding = 24.dp
    val smallCorner = RoundedCornerShape(12.dp)
    val mediumCorner = RoundedCornerShape(18.dp)
    const val shortMotionMillis = 180
    const val mediumMotionMillis = 260
}

sealed interface OperationState<out T> {
    data object Idle : OperationState<Nothing>
    data class Running(val labelResId: Int) : OperationState<Nothing>
    data class Succeeded<T>(val value: T) : OperationState<T>
    data class Failed(val messageResId: Int, val cause: Throwable? = null) : OperationState<Nothing>
}
```

Move only colors, shapes, typography, and transition values shared by two or more screens into the token file. Update `Theme.kt` to collect preference flows with `collectAsStateWithLifecycle()` before selecting the color scheme.

- [ ] **Step 4: Run focused tests and a Compose compile check**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.theme.LooseleafTokensTest compileDebugKotlin
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Commit the independently verified design foundation**

```bash
git add app/src/main/java/com/looseleaf/ui/theme app/src/main/java/com/looseleaf/ui/component/OperationState.kt app/src/test/java/com/looseleaf/ui/theme
git commit -m "feat: add core Compose design tokens"
```

## Task 2: Make page mutations maintain page counts and searchable body data

**Files:**
- Modify: `app/src/main/java/com/looseleaf/data/repository/PageRepository.kt`
- Modify: `app/src/main/java/com/looseleaf/data/repository/NotebookRepository.kt`
- Modify: `app/src/main/java/com/looseleaf/data/dao/PageDao.kt`
- Test: `app/src/test/java/com/looseleaf/data/repository/PageRepositoryTest.kt`
- Test: `app/src/test/java/com/looseleaf/data/repository/NotebookPageCountTest.kt`

**Interfaces:**
- Produces `suspend fun PageRepository.createPage(...): Page` and `suspend fun PageRepository.deletePage(pageId: Long)` that reconcile the affected notebook count after successful persistence.
- Produces `fun PageRepository.search(query: String, notebookId: Long?): Flow<List<PageSearchResult>>` where `PageSearchResult` includes the stored content-derived snippet.
- Consumes `NotebookRepository.updatePageCount(notebookId: Long, count: Int)`.

- [ ] **Step 1: Write failing repository tests for count consistency and body search**

```kotlin
@Test
fun `creating and deleting a page refreshes its notebook page count`() = runTest {
    val notebook = repository.createNotebook("Work")
    val page = pageRepository.createPage(notebook.id, "Plan", "first body")
    assertEquals(1, repository.getNotebook(notebook.id).pageCount)

    pageRepository.deletePage(page.id)
    assertEquals(0, repository.getNotebook(notebook.id).pageCount)
}

@Test
fun `searching a body-only term returns a content snippet`() = runTest {
    val page = pageRepository.createPage(notebookId, "Untitled", "A unique body phrase")
    val result = pageRepository.search("unique body", null).first()
    assertEquals(page.id, result.single().page.id)
    assertTrue(result.single().snippet.contains("unique body", ignoreCase = true))
}
```

- [ ] **Step 2: Run the focused tests to verify they fail**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.data.repository.PageRepositoryTest --tests com.looseleaf.data.repository.NotebookPageCountTest
```

Expected: count assertion and/or body-search assertion fails against the existing implementation.

- [ ] **Step 3: Implement one mutation boundary and one body search pipeline**

After a metadata insert/delete succeeds, calculate `pageDao.getPagesByNotebook(notebookId).size` and call the existing notebook count update method. For search, query the candidate metadata records, read content files only for candidates, filter on title/tags/body, and build a stable 160-character normalized content snippet around the first match. Do not store duplicate full content in Room during this task.

```kotlin
private suspend fun refreshNotebookPageCount(notebookId: Long) {
    notebookRepository.updatePageCount(
        notebookId = notebookId,
        count = pageDao.getPagesByNotebook(notebookId).size
    )
}
```

- [ ] **Step 4: Run focused tests and the existing repository test suite**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.data.repository.PageRepositoryTest --tests com.looseleaf.data.repository.NotebookPageCountTest
```

Expected: all targeted tests pass.

- [ ] **Step 5: Commit the core data invariants**

```bash
git add app/src/main/java/com/looseleaf/data app/src/test/java/com/looseleaf/data
git commit -m "fix: keep notebook counts and body search consistent"
```

## Task 3: Build the common scaffold, feedback host, and root navigation

**Files:**
- Create: `app/src/main/java/com/looseleaf/ui/component/LooseleafScaffold.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/navigation/NavGraph.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/screen/home/HomeActivity.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/res/values-en-rUS/strings.xml`
- Modify: `app/src/main/res/values-zh-rCN/strings.xml`
- Modify: `app/src/main/res/values-zh-rTW/strings.xml`
- Modify: `app/src/main/res/values-ja-rJP/strings.xml`
- Modify: `app/src/main/res/values-ko-rKR/strings.xml`
- Test: `app/src/test/java/com/looseleaf/ui/navigation/CoreNavigationTest.kt`

**Interfaces:**
- Produces `@Composable fun LooseleafScaffold(currentDestination: String, onNavigate: (Route) -> Unit, snackbarHostState: SnackbarHostState, content: @Composable (PaddingValues) -> Unit)`.
- Produces visible root destinations `Route.Home`, `Route.Search`, and `Route.Settings`.
- Consumes a single `SnackbarHostState` per visible destination, passed to child pages instead of hidden local feedback.

- [ ] **Step 1: Write failing navigation contract tests**

```kotlin
@Test
fun `core destinations use home search and settings routes`() {
    assertEquals("home", Route.Home.route)
    assertEquals("search/global/-1", Route.Search.createRoute("global"))
    assertEquals("settings", Route.Settings.route)
}
```

- [ ] **Step 2: Run the test to verify its route expectations fail or are incomplete**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.navigation.CoreNavigationTest
```

Expected: the test fails until the route helper and root graph match the core contract.

- [ ] **Step 3: Implement the root work surface**

Create `LooseleafScaffold` with `Scaffold`, `SnackbarHost`, a compact top bar slot, and a three-item Material NavigationBar. Use tokenized spacing/colors. Define forward and back `AnimatedContentTransitionScope` transitions in `NavGraph`: 180ms horizontal + fade for detail routes; no exaggerated scale animation. Keep existing `Route.Search` sentinel semantics.

- [ ] **Step 4: Verify the navigation test and compile UI**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.navigation.CoreNavigationTest compileDebugKotlin
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Commit root navigation and feedback infrastructure**

```bash
git add app/src/main/java/com/looseleaf/ui/component/LooseleafScaffold.kt app/src/main/java/com/looseleaf/ui/navigation app/src/main/java/com/looseleaf/ui/screen/home/HomeActivity.kt app/src/main/res/values*
git commit -m "feat: add core navigation scaffold and feedback host"
```

## Task 4: Rebuild Home around visible notebook actions

**Files:**
- Modify: `app/src/main/java/com/looseleaf/ui/screen/home/HomeScreen.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/screen/home/HomeViewModel.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/component/NotebookCoverCard.kt`
- Create: `app/src/main/java/com/looseleaf/ui/screen/home/HomeUiState.kt`
- Test: `app/src/test/java/com/looseleaf/ui/screen/home/HomeViewModelTest.kt`
- Test: `app/src/androidTest/java/com/looseleaf/ui/screen/home/HomeScreenTest.kt`

**Interfaces:**
- Produces `data class HomeUiState(val notebooks: List<Notebook>, val recentPages: List<Page>, val operation: OperationState<Nothing>, val contextNotebook: Notebook? = null)`.
- Produces `fun HomeViewModel.createNotebook(name: String)`, `fun requestDelete(notebook: Notebook)`, `fun deleteConfirmed()`, and `fun clearOperation()`.
- `NotebookCoverCard` consumes `onOpen`, `onMore`, and optional `modifier`; it has no unused `onLongClick` callback.

- [ ] **Step 1: Write failing tests for visible actions and user feedback**

```kotlin
@Test
fun `create notebook emits a success operation after repository completion`() = runTest {
    viewModel.createNotebook("Projects")
    advanceUntilIdle()
    assertTrue(viewModel.uiState.value.operation is OperationState.Succeeded)
    assertEquals("Projects", viewModel.uiState.value.notebooks.single().name)
}

@Test
fun `delete request keeps notebook until confirmation`() = runTest {
    viewModel.requestDelete(notebook)
    assertEquals(notebook, viewModel.uiState.value.contextNotebook)
    assertEquals(1, viewModel.uiState.value.notebooks.size)
}
```

- [ ] **Step 2: Run the ViewModel tests to verify the old screen-local flow fails**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.screen.home.HomeViewModelTest
```

Expected: missing `HomeUiState`/event APIs or incorrect operation behavior.

- [ ] **Step 3: Implement one state owner and a responsive Home composition**

Move creation, context selection, confirmation, and feedback into `HomeViewModel`. Rebuild `HomeScreen` using the shared scaffold, a recent list, `LazyVerticalGrid(GridCells.Adaptive(minSize = 156.dp))`, and an extended floating action button. Use `ModalBottomSheet` for New notebook/Import content and an overflow menu on every notebook tile. Render a real delete confirmation dialog. Display feedback through the passed snackbar host.

- [ ] **Step 4: Add and run the Compose test for the visible menu route**

```kotlin
@Test
fun notebookOverflowShowsRenameExportAndDelete() {
    composeRule.setContent { HomeScreen(/* fixture state */) }
    composeRule.onNodeWithContentDescription("Notebook options").performClick()
    composeRule.onNodeWithText("Delete").assertExists()
}
```

Run:
```bash
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.looseleaf.ui.screen.home.HomeScreenTest
```

Expected: test passes on a running API 33+ emulator; if unavailable, record the block and run the unit test suite instead.

- [ ] **Step 5: Commit the functional Home surface**

```bash
git add app/src/main/java/com/looseleaf/ui/screen/home app/src/main/java/com/looseleaf/ui/component/NotebookCoverCard.kt app/src/test/java/com/looseleaf/ui/screen/home app/src/androidTest/java/com/looseleaf/ui/screen/home
git commit -m "feat: rebuild notebook home actions"
```

## Task 5: Rebuild Notebook detail as a stable page list

**Files:**
- Modify: `app/src/main/java/com/looseleaf/ui/screen/notebook/NotebookScreen.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/screen/notebook/NotebookViewModel.kt`
- Create: `app/src/main/java/com/looseleaf/ui/screen/notebook/NotebookUiState.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/navigation/NavGraph.kt`
- Test: `app/src/test/java/com/looseleaf/ui/screen/notebook/NotebookViewModelTest.kt`
- Test: `app/src/androidTest/java/com/looseleaf/ui/screen/notebook/NotebookScreenTest.kt`

**Interfaces:**
- Produces `data class NotebookUiState(val notebook: Notebook?, val pages: List<Page>, val operation: OperationState<Nothing>, val selection: Set<Long> = emptySet())`.
- Produces `fun NotebookViewModel.createBlankPage(): Long`, `fun NotebookViewModel.deletePage(pageId: Long)`, `fun NotebookViewModel.importRequested()`.
- Navigation consumes created page ID via `Route.Editor.createRoute(pageId)`.

- [ ] **Step 1: Write failing tests for page creation and page list refresh**

```kotlin
@Test
fun `creating a blank page publishes it and returns its id`() = runTest {
    val pageId = viewModel.createBlankPage()
    advanceUntilIdle()
    assertEquals(pageId, viewModel.uiState.value.pages.single().id)
    assertEquals(1, viewModel.uiState.value.notebook?.pageCount)
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.screen.notebook.NotebookViewModelTest
```

Expected: failure due to the old card-stack flow or missing state API.

- [ ] **Step 3: Replace the card stack with a semantic list**

Use `LazyColumn` with stable page keys. Each row displays page title, updated date, word count, and content preview sourced from page body. Remove unused swipe callbacks and noninteractive progress controls. Add a visible add-page `IconButton`, a working import menu route, and a contextual page overflow menu. Do not make long press the only delete path.

- [ ] **Step 4: Run unit and instrumented interaction tests**

```kotlin
@Test
fun addPageOpensTheCreatedPage() {
    composeRule.setContent { NotebookScreen(/* fixture */) }
    composeRule.onNodeWithContentDescription("New page").performClick()
    assertEquals(createdPageId, openedPageId)
}
```

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.screen.notebook.NotebookViewModelTest
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.looseleaf.ui.screen.notebook.NotebookScreenTest
```

Expected: both suites pass when an emulator is available.

- [ ] **Step 5: Commit the rebuilt notebook detail**

```bash
git add app/src/main/java/com/looseleaf/ui/screen/notebook app/src/main/java/com/looseleaf/ui/navigation/NavGraph.kt app/src/test/java/com/looseleaf/ui/screen/notebook app/src/androidTest/java/com/looseleaf/ui/screen/notebook
git commit -m "feat: rebuild notebook page list"
```

## Task 6: Rebuild the editor around visible durable autosave

**Files:**
- Modify: `app/src/main/java/com/looseleaf/ui/screen/editor/EditorViewModel.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/screen/editor/EditorScreen.kt`
- Create: `app/src/main/java/com/looseleaf/ui/screen/editor/EditorUiState.kt`
- Test: `app/src/test/java/com/looseleaf/ui/screen/editor/EditorViewModelTest.kt`
- Test: `app/src/androidTest/java/com/looseleaf/ui/screen/editor/EditorScreenTest.kt`

**Interfaces:**
- Produces `data class EditorUiState(val title: String, val content: String, val saveState: SaveState)` where `SaveState` is `Loading`, `Editing`, `Saving`, `Saved`, or `Failed(messageResId: Int)`.
- Produces `fun EditorViewModel.onContentChanged(content: String)`, `suspend fun EditorViewModel.flushSave()`, and `fun EditorViewModel.retrySave()`.
- The screen calls `flushSave()` before navigating back and renders content directly from `uiState.content`.

- [ ] **Step 1: Write failing autosave and failure-recovery tests**

```kotlin
@Test
fun `content change becomes saved after debounce`() = runTest {
    viewModel.onContentChanged("Updated note")
    assertEquals(SaveState.Editing, viewModel.uiState.value.saveState)
    advanceTimeBy(600)
    advanceUntilIdle()
    assertEquals(SaveState.Saved, viewModel.uiState.value.saveState)
    assertEquals("Updated note", repository.readContent(pageId))
}

@Test
fun `failed save retains text and exposes retry state`() = runTest {
    repository.failNextWrite = true
    viewModel.onContentChanged("Do not lose me")
    advanceUntilIdle()
    assertTrue(viewModel.uiState.value.saveState is SaveState.Failed)
    assertEquals("Do not lose me", viewModel.uiState.value.content)
}
```

- [ ] **Step 2: Run the tests to demonstrate missing state synchronization**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.screen.editor.EditorViewModelTest
```

Expected: failure because current editor state is local to the composable and does not expose the required lifecycle.

- [ ] **Step 3: Implement one editor source of truth**

Replace local `TextFieldValue` ownership with a ViewModel-owned string state. Use `collectLatest`/debounce in the ViewModel for writes; prevent stale writes with a single edit stream. Display save state in the app bar and preserve text on failures. Move AI actions out of the primary toolbar; do not invoke them until their result can update `uiState.content` and pass a dedicated test.

- [ ] **Step 4: Add and run a UI test for visible save feedback**

```kotlin
@Test
fun editorShowsSavedAfterTyping() {
    composeRule.setContent { EditorScreen(/* fixture */) }
    composeRule.onNodeWithText("Note body").performTextInput(" changed")
    composeRule.waitUntil { composeRule.onAllNodesWithText("Saved").fetchSemanticsNodes().isNotEmpty() }
}
```

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.screen.editor.EditorViewModelTest
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.looseleaf.ui.screen.editor.EditorScreenTest
```

Expected: autosave state and UI feedback both pass.

- [ ] **Step 5: Commit reliable editor behavior**

```bash
git add app/src/main/java/com/looseleaf/ui/screen/editor app/src/test/java/com/looseleaf/ui/screen/editor app/src/androidTest/java/com/looseleaf/ui/screen/editor
git commit -m "feat: rebuild editor autosave feedback"
```

## Task 7: Rebuild Import as an awaitable operation state machine

**Files:**
- Modify: `app/src/main/java/com/looseleaf/ui/screen/import/ImportViewModel.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/screen/import/ImportMainScreen.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/screen/import/ImportFilePickerDialog.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/screen/import/ImportTextInputDialog.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/screen/import/ImportSplitOptions.kt`
- Create: `app/src/main/java/com/looseleaf/ui/screen/import/ImportUiState.kt`
- Test: `app/src/test/java/com/looseleaf/ui/screen/import/ImportViewModelTest.kt`

**Interfaces:**
- Produces `data class ImportUiState(val source: ImportSource?, val splitMode: SplitMode, val operation: OperationState<ImportSummary>)`.
- Produces `data class ImportSummary(val importedCount: Int, val notebookId: Long)`.
- Produces `fun ImportViewModel.importText(title: String?, content: String)` and `fun ImportViewModel.importUri(uri: Uri)`; each transitions only after completion.

- [ ] **Step 1: Write failing tests for successful count and error state**

```kotlin
@Test
fun `text import reports the actual imported count after work completes`() = runTest {
    viewModel.importText("Ideas", "One\n\nTwo")
    assertTrue(viewModel.uiState.value.operation is OperationState.Running)
    advanceUntilIdle()
    assertEquals(2, (viewModel.uiState.value.operation as OperationState.Succeeded).value.importedCount)
}

@Test
fun `parse failure reports recoverable failure instead of success`() = runTest {
    importer.throwOnImport = IllegalArgumentException()
    viewModel.importText("Bad", "content")
    advanceUntilIdle()
    assertTrue(viewModel.uiState.value.operation is OperationState.Failed)
}
```

- [ ] **Step 2: Run the failing operation-state tests**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.screen.import.ImportViewModelTest
```

Expected: current implementation reports stale/zero count or suppresses the thrown error.

- [ ] **Step 3: Implement explicit source-to-result transitions**

Remove the empty Start import action. Call the selected import operation exactly once and update `OperationState.Running` before work; emit `Succeeded(ImportSummary(...))` only after the importer returns. Convert known input/parse errors into localized `Failed` state and render retry/source-change actions. After success, navigate to the affected notebook only after the user acknowledges or the UI performs a documented auto-route.

- [ ] **Step 4: Run the focused import tests**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.screen.import.ImportViewModelTest
```

Expected: all import state transitions pass.

- [ ] **Step 5: Commit the import reliability rebuild**

```bash
git add app/src/main/java/com/looseleaf/ui/screen/import app/src/test/java/com/looseleaf/ui/screen/import
git commit -m "feat: make import progress and errors reliable"
```

## Task 8: Implement debounced body search and stable search navigation

**Files:**
- Modify: `app/src/main/java/com/looseleaf/ui/screen/search/SearchViewModel.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/screen/search/SearchScreen.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/navigation/NavGraph.kt`
- Test: `app/src/test/java/com/looseleaf/ui/screen/search/SearchViewModelTest.kt`
- Test: `app/src/androidTest/java/com/looseleaf/ui/screen/search/SearchScreenTest.kt`

**Interfaces:**
- Produces `data class SearchUiState(val query: String = "", val status: SearchStatus = SearchStatus.Idle, val results: List<PageSearchResult> = emptyList())`.
- Produces `fun SearchViewModel.onQueryChanged(value: String)` and `fun SearchViewModel.clear()`.
- Consumes `PageRepository.search(query, notebookId)` from Task 2 using `debounce(250)` and `flatMapLatest`.

- [ ] **Step 1: Write failing tests for threshold, cancellation, and body result**

```kotlin
@Test
fun `one character query shows guidance without repository request`() = runTest {
    viewModel.onQueryChanged("a")
    advanceUntilIdle()
    assertEquals(SearchStatus.MinimumQueryLength, viewModel.uiState.value.status)
    assertEquals(0, repository.searchCalls)
}

@Test
fun `new query cancels old query result`() = runTest {
    viewModel.onQueryChanged("older")
    viewModel.onQueryChanged("latest")
    advanceTimeBy(250)
    advanceUntilIdle()
    assertTrue(viewModel.uiState.value.results.all { it.snippet.contains("latest") })
}
```

- [ ] **Step 2: Run focused tests to prove the existing immediate search is unsafe**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.screen.search.SearchViewModelTest
```

Expected: missing explicit threshold state and stale result cancellation behavior.

- [ ] **Step 3: Implement one query Flow pipeline and visible back behavior**

Use `MutableStateFlow<String>`, trim input, emit `MinimumQueryLength` below two characters, and `flatMapLatest` into repository search. Add a top app bar navigation icon when a notebook-scoped Search destination receives `onNavigateBack`; root Search uses bottom navigation and no redundant back icon. Result rows navigate to `Route.Editor`.

- [ ] **Step 4: Run unit and UI tests**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.screen.search.SearchViewModelTest
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.looseleaf.ui.screen.search.SearchScreenTest
```

Expected: current query wins and search result rows open pages.

- [ ] **Step 5: Commit body search and navigation repair**

```bash
git add app/src/main/java/com/looseleaf/ui/screen/search app/src/main/java/com/looseleaf/ui/navigation/NavGraph.kt app/src/test/java/com/looseleaf/ui/screen/search app/src/androidTest/java/com/looseleaf/ui/screen/search
git commit -m "feat: rebuild debounced notebook search"
```

## Task 9: Repair single-notebook export state and cancellation

**Files:**
- Modify: `app/src/main/java/com/looseleaf/ui/screen/export/ExportViewModel.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/navigation/NavGraph.kt`
- Create: `app/src/main/java/com/looseleaf/ui/screen/export/ExportUiState.kt`
- Test: `app/src/test/java/com/looseleaf/ui/screen/export/ExportViewModelTest.kt`

**Interfaces:**
- Produces `data class ExportUiState(val selectedFormat: ExportFormat? = null, val operation: OperationState<Uri> = OperationState.Idle)`.
- Produces `fun ExportViewModel.selectFormat(format: ExportFormat)`, `fun ExportViewModel.exportTo(uri: Uri)`, and `fun ExportViewModel.reset()`.
- Export dialog `onDismissRequest` always invokes the caller’s dismissal callback.

- [ ] **Step 1: Write failing tests for cancellation and actual completion**

```kotlin
@Test
fun `dismissed format choice does not start export`() = runTest {
    viewModel.selectFormat(ExportFormat.MARKDOWN)
    viewModel.reset()
    assertEquals(OperationState.Idle, viewModel.uiState.value.operation)
    assertEquals(0, exporter.calls)
}

@Test
fun `export reaches success only after service writes output`() = runTest {
    viewModel.selectFormat(ExportFormat.TEXT)
    viewModel.exportTo(destination)
    assertTrue(viewModel.uiState.value.operation is OperationState.Running)
    advanceUntilIdle()
    assertTrue(viewModel.uiState.value.operation is OperationState.Succeeded)
}
```

- [ ] **Step 2: Run the export tests to verify current inert cancel behavior fails**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.screen.export.ExportViewModelTest
```

Expected: test fails until the state machine is introduced.

- [ ] **Step 3: Implement a dismissible choice and true operation lifecycle**

Use an `AlertDialog` or `ModalBottomSheet` with an active `onDismissRequest`. Disable format choices while writing. Start `CreateDocument` only after a format is selected. Show a visible local progress state, handle service exceptions as a recoverable error, and return to the notebook only after explicit completion acknowledgement.

- [ ] **Step 4: Run the focused tests**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.screen.export.ExportViewModelTest
```

Expected: cancellation does nothing destructive and success follows the real exporter completion.

- [ ] **Step 5: Commit export behavior repair**

```bash
git add app/src/main/java/com/looseleaf/ui/screen/export app/src/main/java/com/looseleaf/ui/navigation/NavGraph.kt app/src/test/java/com/looseleaf/ui/screen/export
git commit -m "fix: make notebook export dismissible and truthful"
```

## Task 10: Localize rebuilt copy, remove misleading settings actions, and add motion preferences

**Files:**
- Modify: `app/src/main/java/com/looseleaf/ui/screen/settings/SettingsScreen.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/screen/settings/SettingsViewModel.kt`
- Modify: `app/src/main/java/com/looseleaf/ui/theme/Theme.kt`
- Modify: all five `app/src/main/res/values*/strings.xml` variants
- Test: `app/src/test/java/com/looseleaf/ui/theme/DarkModePreferenceTest.kt`
- Test: `app/src/test/java/com/looseleaf/ui/screen/settings/SettingsViewModelTest.kt`

**Interfaces:**
- `DarkModePreference` exposes `StateFlow<Boolean?>`; `LooseleafTheme` collects it.
- `SettingsViewModel` exposes only settings that affect the rebuilt core UI: theme mode, font size, and reduced motion.
- The rebuilt settings screen omits any action whose implementation is destructive or incomplete.

- [ ] **Step 1: Write failing tests for observable theme and motion changes**

```kotlin
@Test
fun `dark preference emits forced dark mode`() = runTest {
    preference.setForcedDarkMode(true)
    assertEquals(true, preference.forcedDarkMode.first())
}

@Test
fun `reduced motion preference is persisted`() = runTest {
    viewModel.setReducedMotion(true)
    advanceUntilIdle()
    assertTrue(viewModel.uiState.value.reducedMotion)
}
```

- [ ] **Step 2: Run the focused tests to expose passive/unconsumed preference behavior**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.theme.DarkModePreferenceTest --tests com.looseleaf.ui.screen.settings.SettingsViewModelTest
```

Expected: tests expose current theme read-once behavior or unavailable reduced-motion state.

- [ ] **Step 3: Implement only truthful settings and complete localization**

Observe theme state in Compose and map explicit dark mode to a dark color scheme, follow-system to `null`, and light mode to false. Persist and consume reduced motion in all core transitions. Remove or hide blank callbacks, the misleading Clear cache action, unfinished font-family selection, inactive import preferences, and unverified AI/backup rows from the rebuilt settings hierarchy. Add every new string key to all locale files in the same commit.

- [ ] **Step 4: Run the tests and resource compilation**

Run:
```bash
./gradlew testDebugUnitTest --tests com.looseleaf.ui.theme.DarkModePreferenceTest --tests com.looseleaf.ui.screen.settings.SettingsViewModelTest assembleDebug
```

Expected: tests and Android resources compile successfully.

- [ ] **Step 5: Commit truthful settings and accessibility copy**

```bash
git add app/src/main/java/com/looseleaf/ui/theme app/src/main/java/com/looseleaf/ui/screen/settings app/src/main/res/values*
git commit -m "feat: align settings with functional appearance controls"
```

## Task 11: Run end-to-end validation, visual regression checks, and release gates

**Files:**
- Create: `app/src/androidTest/java/com/looseleaf/ui/CoreNotebookWorkflowTest.kt`
- Create: `docs/verification/2026-07-18-core-compose-rebuild.md`
- Modify: `CHANGELOG.md`
- Modify: `CODE_REVIEW_CHECKLIST.md`
- Modify: `docs/PROJECT_SUMMARY.md`

**Interfaces:**
- Produces a device-level test that covers notebook creation, page creation, edit/save, search, and deletion using a test database/files directory.
- Produces a factual verification document listing commands, emulator/device identity, screenshots, pass/fail results, and unresolved blockers.

- [ ] **Step 1: Write the failing end-to-end Compose test**

```kotlin
@Test
fun createEditSearchAndDeletePageCompletesWithoutRestart() {
    launchAppWithEmptyStorage()
    onNodeWithContentDescription("Create").performClick()
    onNodeWithText("New notebook").performClick()
    enterTextIntoDialog("Project")
    onNodeWithText("Create").performClick()
    onNodeWithContentDescription("New page").performClick()
    onNodeWithText("Note body").performTextInput("searchable durable content")
    onNodeWithText("Saved").assertExists()
    pressBack()
    openRootSearch()
    onNodeWithText("Search notes").performTextInput("durable")
    onNodeWithText("searchable durable content", substring = true).performClick()
    onNodeWithText("Note body").assertTextContains("searchable durable content")
}
```

- [ ] **Step 2: Run the test to identify broken transitions**

Run:
```bash
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.looseleaf.ui.CoreNotebookWorkflowTest
```

Expected: failure at the first incomplete core route, if any remains.

- [ ] **Step 3: Repair only the failing integration seams**

For every failure, add a focused unit or screen test before changing implementation. Do not add new scope. Rerun `CoreNotebookWorkflowTest` after each repair until it passes or an environmental blocker is proven.

- [ ] **Step 4: Capture visual validation evidence**

On an API 33+ emulator/device, capture light and dark screenshots for:

```text
Home populated
Home empty
Notebook detail
Editor during Saving and Saved
Import progress and failure
Search threshold guidance and body result
Export format dialog
```

Review each image for system-inset correctness, 48dp touch targets, clipped strings, icon alignment, dark contrast, and stable layout at phone and tablet widths. Record the exact device/profile and screenshot file locations in `docs/verification/2026-07-18-core-compose-rebuild.md`.

- [ ] **Step 5: Run final build and test gates**

Run:
```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
./gradlew testReleaseUnitTest lintVitalRelease assembleRelease
```

Expected: builds and lint pass. If legacy `ContentSplitEngineTest` failures persist, list the exact failed test count and names; do not describe the full suite as passing.

- [ ] **Step 6: Update factual documentation and commit verification evidence**

```bash
git add app/src/androidTest/java/com/looseleaf/ui/CoreNotebookWorkflowTest.kt docs/verification CHANGELOG.md CODE_REVIEW_CHECKLIST.md docs/PROJECT_SUMMARY.md
git commit -m "test: verify core notebook workflow"
```

## Plan self-review

### Spec coverage

- Native Compose and Android integration preservation: Tasks 2–11.
- Reliable local workflow: Tasks 2, 4–9, and 11.
- Apple-like navigation/direct manipulation and Claude-inspired quiet visual system: Tasks 1, 3–6, and 10.
- Explicit state and error/retry behavior: Tasks 1 and 4–9.
- Search body content, debouncing, and navigation: Tasks 2 and 8.
- Truthful import/export behavior: Tasks 7 and 9.
- Dark and reduced motion behavior: Tasks 1 and 10.
- Accessibility, copy localization, device screenshots, and truthful release reporting: Tasks 3–11.
- Deferred advanced capabilities: enforced globally and in Tasks 6 and 10.

### Placeholder scan

The plan contains no `TODO`, `TBD`, undefined implementation phase, or “similar to” reference. Deferrals are explicit scope exclusions, not incomplete instructions.

### Interface consistency

`OperationState` is introduced in Task 1 and used by Home, Notebook, Import, and Export. Page body search and page count repairs are introduced in Task 2 before search/UI tasks consume them. The root scaffold is introduced before screen rebuilds. Editor uses a separate `SaveState` because a save state contains user-visible editing semantics that do not map to a one-shot operation result.
