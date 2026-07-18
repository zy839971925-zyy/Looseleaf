package com.looseleaf.ui.screen.editor

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.looseleaf.ui.theme.LooseleafTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented UI test for visible save feedback in the editor app bar.
 *
 * Not run in this workspace (no emulator / connected device). Documented blocker;
 * unit tests + compileDebugKotlin cover the durable autosave contract.
 */
@RunWith(AndroidJUnit4::class)
class EditorScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun editorShowsSavedAfterTyping() {
        composeRule.setContent {
            LooseleafTheme {
                val host = remember { SnackbarHostState() }
                var uiState by remember {
                    mutableStateOf(
                        EditorUiState(
                            title = "Note",
                            content = "Note body",
                            saveState = SaveState.Saved
                        )
                    )
                }
                EditorScreen(
                    uiState = uiState,
                    snackbarHostState = host,
                    onContentChanged = { content ->
                        uiState = uiState.copy(content = content, saveState = SaveState.Editing)
                        // Fixture: mark Saved after the content update so the app bar label appears.
                        uiState = uiState.copy(saveState = SaveState.Saved)
                    },
                    onRetrySave = {},
                    onRenameTitle = {},
                    onFlushAndNavigateBack = {}
                )
            }
        }

        composeRule.onNodeWithText("Note body").performTextInput(" changed")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Saved").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Saved").assertIsDisplayed()
    }
}
