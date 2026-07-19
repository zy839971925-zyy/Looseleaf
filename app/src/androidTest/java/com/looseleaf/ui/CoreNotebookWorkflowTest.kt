package com.looseleaf.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.looseleaf.R
import com.looseleaf.data.entity.PageEntity
import com.looseleaf.data.repository.PageSearchResult
import com.looseleaf.domain.model.Notebook
import com.looseleaf.domain.model.Page
import com.looseleaf.ui.component.OperationState
import com.looseleaf.ui.screen.editor.EditorScreen
import com.looseleaf.ui.screen.editor.EditorUiState
import com.looseleaf.ui.screen.editor.SaveState
import com.looseleaf.ui.screen.home.HomeScreen
import com.looseleaf.ui.screen.home.HomeUiState
import com.looseleaf.ui.screen.notebook.NotebookScreen
import com.looseleaf.ui.screen.notebook.NotebookUiState
import com.looseleaf.ui.screen.search.SearchScreen
import com.looseleaf.ui.screen.search.SearchStatus
import com.looseleaf.ui.screen.search.SearchUiState
import com.looseleaf.ui.theme.LooseleafTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@Suppress("UNCHECKED_CAST")

/**
 * End-to-end Compose workflow: notebook create → page create → edit/save → search → open.
 *
 * Labels and content descriptions are resolved from [R.string] so the default Chinese locale
 * (and every other shipped locale) works — English hardcodes are intentionally avoided.
 *
 * Blocker: no emulator / connected device in the Task 11 workspace. This file is authored for
 * CI or local instrumentation runs; it is not executed as part of the Task 11 verification gate.
 */
@RunWith(AndroidJUnit4::class)
class CoreNotebookWorkflowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val targetContext
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun str(resId: Int): String = targetContext.getString(resId)

    private enum class Step {
        Home, Notebook, Editor, Search
    }

    @Test
    fun notebookCreatePageEditSaveSearchAndOpen() {
        val notebookName = "Workflow Notebook"
        val pageTitle = "Workflow Page"
        val bodySeed = "Workflow body marker"
        val searchQuery = "Workflow body"
        val createdPageId = 42L
        val notebookId = 7L

        var openedFromSearch: Pair<Long, Long>? = null
        var lastSavedContent: String? = null

        composeRule.setContent {
            LooseleafTheme {
                val host = remember { SnackbarHostState() }
                var step by remember { mutableStateOf(Step.Home) }
                var homeState by remember {
                    mutableStateOf(
                        HomeUiState(operation = OperationState.Idle)
                    )
                }
                var notebookState by remember {
                    mutableStateOf(
                        NotebookUiState(operation = OperationState.Idle)
                    )
                }
                var editorState by remember {
                    mutableStateOf(
                        EditorUiState(
                            title = pageTitle,
                            content = bodySeed,
                            saveState = SaveState.Saved
                        )
                    )
                }
                var searchState by remember {
                    mutableStateOf(SearchUiState())
                }

                when (step) {
                    Step.Home -> HomeScreen(
                        uiState = homeState,
                        snackbarHostState = host,
                        onCreateNotebook = { name ->
                            val notebook = Notebook(
                                id = notebookId,
                                name = name,
                                coverColor = 0xFF4A7C59.toInt(),
                                pageCount = 0
                            )
                            homeState = homeState.copy(
                                notebooks = listOf(notebook),
                                // Mirrors HomeViewModel.markSucceeded cast for OperationState<Nothing>.
                                operation = OperationState.Succeeded(Unit) as OperationState<Nothing>
                            )
                            notebookState = NotebookUiState(
                                notebook = notebook,
                                pages = emptyList(),
                                operation = OperationState.Idle
                            )
                            step = Step.Notebook
                        },
                        onRenameNotebook = { _, _ -> },
                        onRequestDelete = {},
                        onDeleteConfirmed = {},
                        onClearContextNotebook = {},
                        onClearOperation = {
                            homeState = homeState.copy(operation = OperationState.Idle)
                        },
                        onOpenNotebook = { notebook ->
                            notebookState = notebookState.copy(notebook = notebook)
                            step = Step.Notebook
                        },
                        onExportNotebook = {},
                        onImportContent = {},
                        onOpenPage = {},
                        onChangeCoverColor = { _, _ -> }
                    )

                    Step.Notebook -> NotebookScreen(
                        uiState = notebookState,
                        snackbarHostState = host,
                        onCreatePage = {
                            val page = Page(
                                id = createdPageId,
                                notebookId = notebookId,
                                title = pageTitle,
                                wordCount = bodySeed.length,
                                updatedAt = 1_700_000_000_000L
                            )
                            notebookState = notebookState.copy(
                                pages = listOf(page),
                                pagePreviews = mapOf(createdPageId to bodySeed),
                                notebook = notebookState.notebook?.copy(pageCount = 1)
                            )
                            createdPageId
                        },
                        onOpenPage = {
                            step = Step.Editor
                        },
                        onDeletePage = {
                            notebookState = notebookState.copy(
                                pages = emptyList(),
                                pagePreviews = emptyMap(),
                                notebook = notebookState.notebook?.copy(pageCount = 0)
                            )
                        },
                        onRenamePage = { page, name ->
                            notebookState = notebookState.copy(
                                pages = notebookState.pages.map {
                                    if (it.id == page.id) it.copy(title = name) else it
                                }
                            )
                        },
                        onImport = {},
                        onExportNotebook = {},
                        onNavigateToSearch = {
                            searchState = SearchUiState(
                                query = searchQuery,
                                status = SearchStatus.Success,
                                results = listOf(
                                    PageSearchResult(
                                        page = PageEntity(
                                            id = createdPageId,
                                            notebookId = notebookId,
                                            title = pageTitle,
                                            fileName = "page-$createdPageId.txt"
                                        ),
                                        snippet = bodySeed
                                    )
                                )
                            )
                            step = Step.Search
                        },
                        onNavigateBack = { step = Step.Home },
                        onClearOperation = {
                            notebookState = notebookState.copy(operation = OperationState.Idle)
                        },
                        onConsumeImportRequest = {},
                        onMovePageUp = {},
                        onMovePageDown = {}
                    )

                    Step.Editor -> EditorScreen(
                        uiState = editorState,
                        snackbarHostState = host,
                        onContentChanged = { content ->
                            lastSavedContent = content
                            editorState = editorState.copy(
                                content = content,
                                saveState = SaveState.Saved
                            )
                        },
                        onRetrySave = {},
                        onRenameTitle = { title ->
                            editorState = editorState.copy(title = title)
                        },
                        onFlushAndNavigateBack = {
                            step = Step.Notebook
                        }
                    )

                    Step.Search -> SearchScreen(
                        uiState = searchState,
                        showBack = true,
                        onQueryChanged = { q ->
                            searchState = searchState.copy(query = q)
                        },
                        onClear = {
                            searchState = SearchUiState()
                        },
                        onNavigateBack = { step = Step.Notebook },
                        onNavigateToEditor = { nbId, pageId ->
                            openedFromSearch = nbId to pageId
                            step = Step.Editor
                        }
                    )
                }
            }
        }

        // --- Home: create notebook via FAB + sheet (labels from R.string) ---
        composeRule.onNodeWithText(str(R.string.home_fab_new)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(str(R.string.home_create_sheet_title)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.new_notebook_label)).performTextInput(notebookName)
        composeRule.onNodeWithText(str(R.string.new_notebook_create)).performClick()
        composeRule.waitForIdle()

        // --- Notebook: create page, then open editor ---
        composeRule.onNodeWithContentDescription(str(R.string.notebook_new_page)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(pageTitle).assertIsDisplayed()

        // Open the created page into the editor.
        composeRule.onNodeWithText(pageTitle).performClick()
        composeRule.waitForIdle()

        // --- Editor: type additional content; Saved label from R.string ---
        composeRule.onNodeWithText(bodySeed).performTextInput(" alpha")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(str(R.string.editor_saved)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(str(R.string.editor_saved)).assertIsDisplayed()
        assertTrue(lastSavedContent?.contains("alpha") == true)

        // Flush back to notebook (content description from R.string).
        composeRule.onNodeWithContentDescription(str(R.string.common_back)).performClick()
        composeRule.waitForIdle()

        // --- Search: open notebook-scoped search and open the result ---
        composeRule.onNodeWithContentDescription(str(R.string.notebook_search)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(pageTitle).assertIsDisplayed()
        composeRule.onNodeWithText(pageTitle).performClick()
        composeRule.waitForIdle()

        assertEquals(notebookId to createdPageId, openedFromSearch)
        composeRule.onNodeWithText(str(R.string.editor_saved)).assertIsDisplayed()
    }
}
