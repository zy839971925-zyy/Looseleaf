package com.looseleaf.ui.screen.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.looseleaf.domain.model.Notebook
import com.looseleaf.ui.component.OperationState
import com.looseleaf.ui.theme.LooseleafTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun notebookOverflowShowsRenameExportAndDelete() {
        val fixture = HomeUiState(
            notebooks = listOf(
                Notebook(
                    id = 1L,
                    name = "Projects",
                    coverColor = 0xFF4A7C59.toInt(),
                    pageCount = 2
                )
            ),
            operation = OperationState.Idle
        )

        composeRule.setContent {
            LooseleafTheme {
                val host = remember { SnackbarHostState() }
                HomeScreen(
                    uiState = fixture,
                    snackbarHostState = host,
                    onCreateNotebook = {},
                    onRenameNotebook = { _, _ -> },
                    onRequestDelete = {},
                    onDeleteConfirmed = {},
                    onClearContextNotebook = {},
                    onClearOperation = {},
                    onOpenNotebook = {},
                    onExportNotebook = {},
                    onImportContent = {},
                    onOpenPage = {},
                    onChangeCoverColor = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithContentDescription("Notebook options").performClick()
        composeRule.onNodeWithText("Delete").assertIsDisplayed()
        composeRule.onNodeWithText("Export").assertExists()
        composeRule.onNodeWithText("Rename").assertExists()
    }
}
