package com.looseleaf.ui.screen.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.looseleaf.LooseleafApp
import com.looseleaf.R
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.repository.PageRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Editor ViewModel — single source of truth for page content and durable autosave.
 *
 * Edits share one debounce job so only the latest content is written. [flushSave]
 * cancels any pending debounce and persists immediately (used before back navigation).
 */
class EditorViewModel(
    private val pageRepository: PageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private var pageId: Long = -1L
    private var debounceJob: Job? = null
    private var loadJob: Job? = null
    private val saveMutex = Mutex()

    fun initialize(pageId: Long) {
        if (this.pageId == pageId && _uiState.value.saveState !is SaveState.Loading) return
        this.pageId = pageId
        debounceJob?.cancel()
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(saveState = SaveState.Loading) }
            val page = pageRepository.getPageById(pageId)
            val content = pageRepository.readContent(pageId).orEmpty()
            _uiState.value = EditorUiState(
                title = page?.title.orEmpty(),
                content = content,
                saveState = SaveState.Saved
            )
        }
    }

    fun onContentChanged(content: String) {
        if (pageId < 0L) return
        _uiState.update {
            it.copy(content = content, saveState = SaveState.Editing)
        }
        // Single edit stream: cancel prior debounce, schedule latest content only.
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(AUTOSAVE_DEBOUNCE_MS)
            persistContent(content)
        }
    }

    /**
     * Immediately persists the current content, cancelling any pending debounced write.
     * Called before navigating back so the last keystrokes are not lost.
     */
    suspend fun flushSave() {
        if (pageId < 0L) return
        debounceJob?.cancel()
        debounceJob = null
        val state = _uiState.value.saveState
        if (state is SaveState.Saved || state is SaveState.Loading) return
        persistContent(_uiState.value.content)
    }

    fun retrySave() {
        if (pageId < 0L) return
        debounceJob?.cancel()
        debounceJob = null
        val content = _uiState.value.content
        viewModelScope.launch {
            persistContent(content)
        }
    }

    fun renameTitle(title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty() || pageId < 0L) return
        viewModelScope.launch {
            pageRepository.updateTitle(pageId, trimmed)
            _uiState.update { it.copy(title = trimmed) }
        }
    }

    private suspend fun persistContent(content: String) {
        if (pageId < 0L) return
        saveMutex.withLock {
            // A newer edit may have already replaced content while we waited on the mutex.
            if (_uiState.value.content != content) return
            _uiState.update { it.copy(saveState = SaveState.Saving) }
            try {
                pageRepository.updateContent(pageId, content)
                _uiState.update { current ->
                    if (current.content == content) {
                        current.copy(saveState = SaveState.Saved)
                    } else {
                        current
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                // Structured cancellation must not become Failed.
                throw e
            } catch (_: Exception) {
                // Preserve text on failure; only stamp Failed when this write is still current.
                _uiState.update { current ->
                    if (current.content == content) {
                        current.copy(saveState = SaveState.Failed(R.string.editor_save_failed))
                    } else {
                        current
                    }
                }
            }
        }
    }

    companion object {
        const val AUTOSAVE_DEBOUNCE_MS = 500L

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
            val pageRepo = PageRepository(
                pageDao = database.pageDao(),
                tagDao = database.tagDao(),
                fileStorage = LooseleafApp.getFileStorage()
            )
            return EditorViewModel(pageRepo) as T
        }
    }
}
