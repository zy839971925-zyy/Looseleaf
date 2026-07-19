package com.looseleaf.ui.screen.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.looseleaf.LooseleafApp
import com.looseleaf.R
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.repository.NotebookRepository
import com.looseleaf.data.repository.PageRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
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
    private val notebookRepository: NotebookRepository,
    private val notebookId: Long?,
    private val searchHistoryStore: SearchHistoryStore? = null
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")

    private val _uiState = MutableStateFlow(
        SearchUiState(recentQueries = searchHistoryStore?.read().orEmpty())
    )
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            // Load notebook names once so result rows can show a stable label.
            runCatching {
                notebookRepository.getAllNotebooks().first()
                    .associate { it.id to it.name }
            }.getOrDefault(emptyMap()).let { names ->
                _uiState.update { it.copy(notebookNames = names) }
            }
        }
        viewModelScope.launch {
            queryFlow
                .debounce(SEARCH_DEBOUNCE_MS)
                .flatMapLatest { rawQuery ->
                    val query = rawQuery.trim()
                    val notebookNames = _uiState.value.notebookNames
                    val recentQueries = _uiState.value.recentQueries
                    when {
                        query.isEmpty() -> flowOf(
                            SearchUiState(
                                query = rawQuery,
                                status = SearchStatus.Idle,
                                results = emptyList(),
                                recentQueries = recentQueries,
                                notebookNames = notebookNames
                            )
                        )
                        query.length < MIN_QUERY_LENGTH -> flowOf(
                            SearchUiState(
                                query = rawQuery,
                                status = SearchStatus.MinimumQueryLength,
                                results = emptyList(),
                                recentQueries = recentQueries,
                                notebookNames = notebookNames
                            )
                        )
                        else -> flow {
                            val updatedHistory = searchHistoryStore?.record(query) ?: recentQueries
                            emit(
                                SearchUiState(
                                    query = rawQuery,
                                    status = SearchStatus.Searching,
                                    results = emptyList(),
                                    recentQueries = updatedHistory,
                                    notebookNames = notebookNames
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
                                        results = matches,
                                        recentQueries = updatedHistory,
                                        notebookNames = notebookNames
                                    )
                                }
                                .catch {
                                    emit(
                                        SearchUiState(
                                            query = rawQuery,
                                            status = SearchStatus.Failed(R.string.search_failed),
                                            results = emptyList(),
                                            recentQueries = updatedHistory,
                                            notebookNames = notebookNames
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
                            pipelineState.copy(
                                query = current.query,
                                recentQueries = pipelineState.recentQueries.ifEmpty {
                                    current.recentQueries
                                },
                                notebookNames = current.notebookNames.ifEmpty {
                                    pipelineState.notebookNames
                                }
                            )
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
        _uiState.update {
            SearchUiState(
                recentQueries = it.recentQueries,
                notebookNames = it.notebookNames
            )
        }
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
            val notebookRepo = NotebookRepository(database.notebookDao())
            val pageRepo = PageRepository(
                database.pageDao(),
                database.tagDao(),
                LooseleafApp.getFileStorage(),
                notebookRepo
            )
            return SearchViewModel(
                pageRepository = pageRepo,
                notebookRepository = notebookRepo,
                notebookId = notebookId,
                searchHistoryStore = SharedPreferencesSearchHistoryStore(application)
            ) as T
        }
    }
}
