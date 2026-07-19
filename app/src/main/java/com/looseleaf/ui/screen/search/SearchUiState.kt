package com.looseleaf.ui.screen.search

import com.looseleaf.data.repository.PageSearchResult

/**
 * Immutable search screen state owned by [SearchViewModel].
 */
data class SearchUiState(
    val query: String = "",
    val status: SearchStatus = SearchStatus.Idle,
    val results: List<PageSearchResult> = emptyList(),
    /** Most-recent-first queries persisted across app launches. */
    val recentQueries: List<String> = emptyList(),
    /** notebookId → display name cache for result rows. */
    val notebookNames: Map<Long, String> = emptyMap()
)

/**
 * Visible search lifecycle: idle guidance, threshold, in-flight, and terminal outcomes.
 */
sealed class SearchStatus {
    data object Idle : SearchStatus()
    data object MinimumQueryLength : SearchStatus()
    data object Searching : SearchStatus()
    data object Success : SearchStatus()
    data object Empty : SearchStatus()
    data class Failed(val messageResId: Int) : SearchStatus()
}
