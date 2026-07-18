package com.looseleaf.ui.screen.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.looseleaf.LooseleafApp
import com.looseleaf.R
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.repository.PageRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Search ViewModel — single debounced query pipeline over [PageRepository.search].
 *
 * Input is trimmed, threshold-gated (&lt; 2 chars), debounced 250ms, and cancelled via
 * [flatMapLatest] so only the latest query populates [uiState].
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val pageRepository: PageRepository,
    private val notebookId: Long?
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            queryFlow
                .debounce(SEARCH_DEBOUNCE_MS)
                .flatMapLatest { rawQuery ->
                    val query = rawQuery.trim()
                    when {
                        query.isEmpty() -> flowOf(
                            SearchUiState(
                                query = rawQuery,
                                status = SearchStatus.Idle,
                                results = emptyList()
                            )
                        )
                        query.length < MIN_QUERY_LENGTH -> flowOf(
                            SearchUiState(
                                query = rawQuery,
                                status = SearchStatus.MinimumQueryLength,
                                results = emptyList()
                            )
                        )
                        else -> flow {
                            emit(
                                SearchUiState(
                                    query = rawQuery,
                                    status = SearchStatus.Searching,
                                    results = emptyList()
                                )
                            )
                            pageRepository.search(query, notebookId)
                                .map { matches ->
                                    SearchUiState(
                                        query = rawQuery,
                                        status = if (matches.isEmpty()) {
                                            SearchStatus.Empty
                                        } else {
                                            SearchStatus.Success
                                        },
                                        results = matches
                                    )
                                }
                                .catch {
                                    emit(
                                        SearchUiState(
                                            query = rawQuery,
                                            status = SearchStatus.Failed(R.string.search_failed),
                                            results = emptyList()
                                        )
                                    )
                                }
                                .collect { emit(it) }
                        }
                    }
                }
                .collect { pipelineState ->
                    _uiState.update { current ->
                        // Drop emissions that no longer match what the user has typed.
                        if (pipelineState.query.trim() != current.query.trim()) {
                            current
                        } else {
                            pipelineState.copy(query = current.query)
                        }
                    }
                }
        }
    }

    fun onQueryChanged(value: String) {
        val trimmed = value.trim()
        _uiState.update { current ->
            when {
                trimmed.isEmpty() -> current.copy(
                    query = value,
                    status = SearchStatus.Idle,
                    results = emptyList()
                )
                trimmed.length < MIN_QUERY_LENGTH -> current.copy(
                    query = value,
                    status = SearchStatus.MinimumQueryLength,
                    results = emptyList()
                )
                else -> current.copy(query = value)
            }
        }
        queryFlow.value = value
    }

    fun clear() {
        queryFlow.value = ""
        _uiState.value = SearchUiState()
    }

    companion object {
        const val SEARCH_DEBOUNCE_MS = 250L
        const val MIN_QUERY_LENGTH = 2
    }

    class Factory(
        private val database: AppDatabase,
        private val application: LooseleafApp,
        private val notebookId: Long?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val pageRepo = PageRepository(
                database.pageDao(),
                database.tagDao(),
                LooseleafApp.getFileStorage()
            )
            return SearchViewModel(pageRepo, notebookId) as T
        }
    }
}
