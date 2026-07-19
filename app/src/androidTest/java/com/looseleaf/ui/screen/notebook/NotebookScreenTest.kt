package com.looseleaf.ui.screen.notebook

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.looseleaf.domain.model.Notebook
import com.looseleaf.domain.model.Page
import com.looseleaf.ui.component.OperationState
import com.looseleaf.ui.theme.LooseleafTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotebookScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun addPageOpensTheCreatedPage() {
        val createdPageId = 42L
        var openedPageId: Long? = null
        val fixture = NotebookUiState(
            notebook = Notebook(
                id = 1L,
                name = "Projects",
                coverColor = 0xFF4A7C59.toInt(),
                pageCount = 0
            ),
            pages = emptyList(),
            operation = OperationState.Idle
        )

        composeRule.setContent {
            LooseleafTheme {
                val host = remember { SnackbarHostState() }
                NotebookScreen(
                    uiState = fixture,
                    snackbarHostState = host,
                    onCreatePage = { createdPageId },
                    onOpenPage = { openedPageId = it },
                    onDeletePage = {},
                    onRenamePage = { _, _ -> },
                    onImport = {},
                    onExportNotebook = {},
                    onNavigateToSearch = {},
                    onNavigateBack = {},
                    onClearOperation = {},
                    onConsumeImportRequest = {},
                    onMovePageUp = {},
                    onMovePageDown = {}
                )
            }
        }

        // English default content description from values-en / values
        composeRule.onNodeWithContentDescription("New Page").performClick()
        composeRule.waitForIdle()
        assertEquals(createdPageId, openedPageId)
    }

    @Test
    fun pageOverflowShowsDelete() {
        val fixture = NotebookUiState(
            notebook = Notebook(
                id = 1L,
                name = "Projects",
                coverColor = 0xFF4A7C59.toInt(),
                pageCount = 1
            ),
            pages = listOf(
                Page(
                    id = 7L,
                    notebookId = 1L,
                    title = "Chapter 1",
                    wordCount = 12,
                    updatedAt = 1_700_000_000_000L
                )
            ),
            pagePreviews = mapOf(7L to "Once upon a time…"),
            operation = OperationState.Idle
        )

        composeRule.setContent {
            LooseleafTheme {
                val host = remember { SnackbarHostState() }
                NotebookScreen(
                    uiState = fixture,
                    snackbarHostState = host,
                    onCreatePage = { -1L },
                    onOpenPage = {},
                    onDeletePage = {},
                    onRenamePage = { _, _ -> },
                    onImport = {},
                    onExportNotebook = {},
                    onNavigateToSearch = {},
                    onNavigateBack = {},
                    onClearOperation = {},
                    onConsumeImportRequest = {},
                    onMovePageUp = {},
                    onMovePageDown = {}
                )
            }
        }

        composeRule.onNodeWithContentDescription("Page options").performClick()
        composeRule.onNodeWithText("Delete").assertIsDisplayed()
    }
}
