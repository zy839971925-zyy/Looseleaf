package com.looseleaf.ui.screen.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.looseleaf.R
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.repository.NotebookRepository
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.domain.model.Notebook
import com.looseleaf.domain.model.toDomain
import com.looseleaf.ui.component.OperationState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Home ViewModel — owns notebook list, recent pages, context actions, and operation feedback.
 */
class HomeViewModel(
    private val notebookRepository: NotebookRepository,
    private val pageRepository: PageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            notebookRepository.getAllNotebooks().collect { entities ->
                _uiState.update { current ->
                    current.copy(notebooks = entities.map { it.toDomain() })
                }
            }
        }
        viewModelScope.launch {
            pageRepository.observeRecentPages(limit = RECENT_PAGE_LIMIT).collect { pages ->
                _uiState.update { current ->
                    current.copy(recentPages = pages.map { it.toDomain() })
                }
            }
        }
    }

    fun createNotebook(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            setOperation(OperationState.Running(R.string.home_creating_notebook))
            try {
                notebookRepository.insertNotebook(trimmed)
                markSucceeded()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setOperation(
                    OperationState.Failed(
                        messageResId = R.string.new_notebook_failed,
                        cause = e
                    )
                )
            }
        }
    }

    fun requestDelete(notebook: Notebook) {
        _uiState.update { it.copy(contextNotebook = notebook) }
    }

    fun deleteConfirmed() {
        val target = _uiState.value.contextNotebook ?: return
        viewModelScope.launch {
            setOperation(OperationState.Running(R.string.home_deleting_notebook))
            try {
                notebookRepository.deleteNotebook(target.id)
                _uiState.update { it.copy(contextNotebook = null) }
                markSucceeded()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setOperation(
                    OperationState.Failed(
                        messageResId = R.string.home_delete_failed,
                        cause = e
                    )
                )
            }
        }
    }

    fun clearOperation() {
        setOperation(OperationState.Idle)
    }

    fun clearContextNotebook() {
        _uiState.update { it.copy(contextNotebook = null) }
    }

    fun rename(notebook: Notebook, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            setOperation(OperationState.Running(R.string.home_renaming_notebook))
            try {
                notebookRepository.rename(notebook.id, trimmed)
                markSucceeded()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setOperation(
                    OperationState.Failed(
                        messageResId = R.string.home_rename_failed,
                        cause = e
                    )
                )
            }
        }
    }

    fun changeCoverColor(id: Long, color: Int) {
        viewModelScope.launch {
            notebookRepository.changeCoverColor(id, color)
        }
    }

    fun setCoverImage(id: Long, uri: String?) {
        viewModelScope.launch {
            notebookRepository.setCoverImage(id, uri)
        }
    }

    /**
     * Pin [notebook] to the top of the home grid by assigning the smallest sortOrder - 1.
     */
    fun pinToTop(notebook: Notebook) {
        viewModelScope.launch {
            val minOrder = _uiState.value.notebooks.minOfOrNull { it.sortOrder } ?: 0
            notebookRepository.updateSortOrder(notebook.id, minOrder - 1)
        }
    }

    private fun setOperation(operation: OperationState<Nothing>) {
        _uiState.update { it.copy(operation = operation) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun markSucceeded() {
        // OperationState.Succeeded needs a payload; Unit is unused by callers.
        setOperation(OperationState.Succeeded(Unit) as OperationState<Nothing>)
    }

    companion object {
        private const val RECENT_PAGE_LIMIT = 3

        fun createFactory(database: AppDatabase): Factory = Factory(database)
    }

    class Factory(private val database: AppDatabase) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val notebookRepository = NotebookRepository(database.notebookDao())
            val pageRepository = PageRepository(
                pageDao = database.pageDao(),
                tagDao = database.tagDao(),
                fileStorage = com.looseleaf.LooseleafApp.getFileStorage(),
                notebookRepository = notebookRepository
            )
            return HomeViewModel(notebookRepository, pageRepository) as T
        }
    }
}
