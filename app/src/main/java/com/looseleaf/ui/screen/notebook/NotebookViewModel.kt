package com.looseleaf.ui.screen.notebook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.looseleaf.LooseleafApp
import com.looseleaf.R
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.repository.NotebookRepository
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.domain.model.toDomain
import com.looseleaf.ui.component.OperationState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Notebook detail ViewModel — owns page list, previews, create/delete, and import signals.
 */
class NotebookViewModel(
    private val pageRepository: PageRepository,
    private val notebookRepository: NotebookRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotebookUiState())
    val uiState: StateFlow<NotebookUiState> = _uiState.asStateFlow()

    private var notebookId: Long = -1L

    fun initialize(notebookId: Long) {
        if (this.notebookId == notebookId && _uiState.value.notebook != null) return
        this.notebookId = notebookId
        viewModelScope.launch {
            // Seed notebook once so the title is available immediately.
            notebookRepository.getNotebookById(notebookId)?.let { entity ->
                _uiState.update { it.copy(notebook = entity.toDomain()) }
            }
        }
        viewModelScope.launch {
            pageRepository.getPagesByNotebook(notebookId).collect { entities ->
                val pages = entities.map { it.toDomain() }
                val previews = loadPreviews(entities.map { it.id })
                // Re-read notebook so pageCount stays in sync after create/delete.
                val notebook = notebookRepository.getNotebookById(notebookId)?.toDomain()
                _uiState.update { current ->
                    current.copy(
                        notebook = notebook ?: current.notebook,
                        pages = pages,
                        pagePreviews = previews
                    )
                }
            }
        }
    }

    /**
     * Creates an empty page in the current notebook and returns its id.
     * Callers navigate to the editor with the returned id.
     */
    suspend fun createBlankPage(): Long {
        val id = notebookId
        if (id < 0L) return -1L
        setOperation(OperationState.Running(R.string.notebook_creating_page))
        return try {
            val page = pageRepository.createPage(
                notebookId = id,
                title = "",
                content = ""
            )
            // Refresh notebook pageCount immediately so tests / UI see it.
            val notebook = notebookRepository.getNotebookById(id)?.toDomain()
            _uiState.update { current ->
                current.copy(notebook = notebook ?: current.notebook)
            }
            markSucceeded()
            page.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            setOperation(
                OperationState.Failed(
                    messageResId = R.string.notebook_create_page_failed,
                    cause = e
                )
            )
            -1L
        }
    }

    fun deletePage(pageId: Long) {
        viewModelScope.launch {
            setOperation(OperationState.Running(R.string.notebook_deleting_page))
            try {
                pageRepository.deletePage(pageId)
                val notebook = notebookRepository.getNotebookById(notebookId)?.toDomain()
                _uiState.update { current ->
                    current.copy(
                        notebook = notebook ?: current.notebook,
                        selection = current.selection - pageId
                    )
                }
                markSucceeded()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setOperation(
                    OperationState.Failed(
                        messageResId = R.string.notebook_delete_page_failed,
                        cause = e
                    )
                )
            }
        }
    }

    fun renamePage(pageId: Long, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            setOperation(OperationState.Running(R.string.notebook_renaming_page))
            try {
                pageRepository.updateTitle(pageId, trimmed)
                // List refreshes via Flow collect; markSucceeded for snackbar.
                markSucceeded()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setOperation(
                    OperationState.Failed(
                        messageResId = R.string.notebook_rename_page_failed,
                        cause = e
                    )
                )
            }
        }
    }

    fun importRequested() {
        _uiState.update { it.copy(importPending = true) }
    }

    fun consumeImportRequest() {
        _uiState.update { it.copy(importPending = false) }
    }

    fun clearOperation() {
        setOperation(OperationState.Idle)
    }

    fun toggleSelection(pageId: Long) {
        _uiState.update { current ->
            val next = if (pageId in current.selection) {
                current.selection - pageId
            } else {
                current.selection + pageId
            }
            current.copy(selection = next)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selection = emptySet()) }
    }

    fun movePageUp(pageId: Long) {
        viewModelScope.launch {
            val pages = _uiState.value.pages
            val index = pages.indexOfFirst { it.id == pageId }
            if (index <= 0) return@launch
            val current = pages[index]
            val previous = pages[index - 1]
            pageRepository.swapSortOrder(current.id, previous.id)
        }
    }

    fun movePageDown(pageId: Long) {
        viewModelScope.launch {
            val pages = _uiState.value.pages
            val index = pages.indexOfFirst { it.id == pageId }
            if (index < 0 || index >= pages.size - 1) return@launch
            val current = pages[index]
            val next = pages[index + 1]
            pageRepository.swapSortOrder(current.id, next.id)
        }
    }

    fun movePageToNotebook(pageId: Long, targetNotebookId: Long) {
        viewModelScope.launch {
            try {
                pageRepository.moveToNotebook(pageId, targetNotebookId)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { }
        }
    }

    /**
     * Moves [pageId] to the first notebook whose id differs from the current one.
     * No-op when there is no other notebook.
     */
    fun movePageToFirstOtherNotebook(pageId: Long) {
        viewModelScope.launch {
            try {
                val targetId = notebookRepository.getAllNotebooks()
                    .first()
                    .map { it.id }
                    .firstOrNull { it != notebookId }
                    ?: return@launch
                pageRepository.moveToNotebook(pageId, targetId)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { }
        }
    }

    private suspend fun loadPreviews(pageIds: List<Long>): Map<Long, String> = coroutineScope {
        pageIds.map { id ->
            async {
                val content = pageRepository.readContent(id).orEmpty()
                id to content.previewSnippet()
            }
        }.associate { it.await() }
    }

    private fun setOperation(operation: OperationState<Nothing>) {
        _uiState.update { it.copy(operation = operation) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun markSucceeded() {
        setOperation(OperationState.Succeeded(Unit) as OperationState<Nothing>)
    }

    companion object {
        private const val PREVIEW_LENGTH = 120

        private fun String.previewSnippet(): String {
            val normalized = trim().replace(Regex("\\s+"), " ")
            if (normalized.isEmpty()) return ""
            return if (normalized.length <= PREVIEW_LENGTH) {
                normalized
            } else {
                normalized.take(PREVIEW_LENGTH).trimEnd() + "…"
            }
        }

        fun createFactory(database: AppDatabase, application: LooseleafApp): Factory {
            return Factory(database, application)
        }
    }

    class Factory(
        private val database: AppDatabase,
        @Suppress("UNUSED_PARAMETER") private val application: LooseleafApp
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val notebookRepo = NotebookRepository(database.notebookDao())
            val pageRepo = PageRepository(
                pageDao = database.pageDao(),
                tagDao = database.tagDao(),
                fileStorage = LooseleafApp.getFileStorage(),
                notebookRepository = notebookRepo
            )
            return NotebookViewModel(pageRepo, notebookRepo) as T
        }
    }
}
