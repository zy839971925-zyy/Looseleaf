package com.looseleaf.ui.screen.search

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.looseleaf.R
import com.looseleaf.data.entity.PageEntity
import com.looseleaf.data.repository.PageSearchResult
import com.looseleaf.ui.theme.LooseleafTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI checks for SearchScreen back affordance and result navigation.
 *
 * Blocker: no emulator/device available in this workspace — this file is written for CI
 * / local instrumentation runs and is not executed as part of the Task 8 verification.
 *
 * Content descriptions are resolved from string resources so tests pass under the
 * default (Chinese) locale as well as en-US.
 */
@RunWith(AndroidJUnit4::class)
class SearchScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val backLabel: String
        get() = InstrumentationRegistry.getInstrumentation()
            .targetContext
            .getString(R.string.common_back)

    @Test
    fun notebookScopedSearchShowsBackAndOpensEditor() {
        var backClicks = 0
        var opened: Pair<Long, Long>? = null
        val fixture = SearchUiState(
            query = "body",
            status = SearchStatus.Success,
            results = listOf(
                PageSearchResult(
                    page = PageEntity(
                        id = 7L,
                        notebookId = 3L,
                        title = "Chapter 1",
                        fileName = "page-7.txt"
                    ),
                    snippet = "body marker snippet"
                )
            )
        )

        composeRule.setContent {
            LooseleafTheme {
                SearchScreen(
                    uiState = fixture,
                    showBack = true,
                    onQueryChanged = {},
                    onClear = {},
                    onNavigateBack = { backClicks++ },
                    onNavigateToEditor = { notebookId, pageId ->
                        opened = notebookId to pageId
                    }
                )
            }
        }

        composeRule.onNodeWithContentDescription(backLabel).assertIsDisplayed()
        composeRule.onNodeWithText("Chapter 1").performClick()
        composeRule.waitForIdle()
        assertEquals(3L to 7L, opened)

        composeRule.onNodeWithContentDescription(backLabel).performClick()
        assertEquals(1, backClicks)
    }

    @Test
    fun rootSearchOmitsBackIcon() {
        composeRule.setContent {
            LooseleafTheme {
                SearchScreen(
                    uiState = SearchUiState(),
                    showBack = false,
                    onQueryChanged = {},
                    onClear = {},
                    onNavigateBack = {},
                    onNavigateToEditor = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithContentDescription(backLabel).assertDoesNotExist()
    }
}
