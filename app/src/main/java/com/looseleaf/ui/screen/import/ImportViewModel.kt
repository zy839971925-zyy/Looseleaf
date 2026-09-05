package com.looseleaf.ui.screen.import

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.looseleaf.LooseleafApp
import com.looseleaf.R
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.repository.NotebookRepository
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.data.repository.SettingRepository
import com.looseleaf.domain.model.AiConfig
import com.looseleaf.domain.model.ImportSource
import com.looseleaf.domain.model.SplitMode
import com.looseleaf.domain.service.AiService
import com.looseleaf.domain.service.ChatMessage
import com.looseleaf.domain.service.ContentImportEngine
import com.looseleaf.domain.service.DeepSeekAiService
import com.looseleaf.domain.service.ImportChunk
import com.looseleaf.ui.component.OperationState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/**
 * Import ViewModel — owns source selection, split options, and awaitable OperationState.
 *
 * Transitions:
 *  - Idle → Running is set **synchronously** before async work
 *  - Running → Succeeded(ImportSummary) only after importer + batch insert complete
 *  - Running → Failed(messageResId) on parse / input / IO errors (recoverable)
 */
class ImportViewModel(
    private val pageRepository: PageRepository,
    private val notebookRepository: NotebookRepository,
    private val importEngine: ContentImportEngine,
    private val settingRepository: SettingRepository,
    private val aiService: AiService = DeepSeekAiService()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImportUiState())
    val uiState: StateFlow<ImportUiState> = _uiState.asStateFlow()

    fun initialize(notebookId: Long, notebookName: String) {
        _uiState.update {
            it.copy(
                notebookId = notebookId,
                notebookName = notebookName
            )
        }
    }

    fun setSplitMode(mode: SplitMode) {
        _uiState.update { it.copy(splitMode = mode) }
    }

    fun setEmptyLineThreshold(threshold: Int) {
        _uiState.update { it.copy(emptyLineThreshold = threshold.coerceIn(1, 5)) }
    }

    fun setUseMarkdownHeaders(enabled: Boolean) {
        _uiState.update { it.copy(useMarkdownHeaders = enabled) }
    }

    fun setUseChineseChapterPattern(enabled: Boolean) {
        _uiState.update { it.copy(useChineseChapterPattern = enabled) }
    }

    fun setDeduplicateEnabled(enabled: Boolean) {
        _uiState.update { it.copy(deduplicateEnabled = enabled) }
    }

    fun clearOperation() {
        _uiState.update { it.copy(operation = OperationState.Idle, progress = null) }
    }

    /**
     * Surface a recoverable input failure (e.g. SAF staging could not create a temp file)
     * without starting async work.
     */
    fun reportInputFailure(messageResId: Int = R.string.import_failed_io) {
        _uiState.update {
            it.copy(
                operation = OperationState.Failed(
                    messageResId = messageResId,
                    cause = IllegalStateException("input staging failed")
                )
            )
        }
    }

    /**
     * Import free-form text (clipboard / direct input).
     * Non-blank [title] is treated as DIRECT_INPUT; otherwise CLIPBOARD.
     */
    fun importText(title: String?, content: String) {
        if (content.isBlank()) {
            _uiState.update {
                it.copy(
                    operation = OperationState.Failed(
                        messageResId = R.string.import_failed_empty,
                        cause = IllegalArgumentException("empty content")
                    )
                )
            }
            return
        }
        val source = if (!title.isNullOrBlank()) ImportSource.DIRECT_INPUT else ImportSource.CLIPBOARD
        beginRunning(source)
        viewModelScope.launch {
            completeImport { resolvedNotebookId, state ->
                val chunks = when (state.splitMode) {
                    SplitMode.NONE -> {
                        if (source == ImportSource.DIRECT_INPUT) {
                            importEngine.importDirectInput(content, title.orEmpty())
                        } else {
                            importEngine.importFromClipboard(content)
                        }
                    }
                    else -> importEngine.importAndSplit(
                        content = content,
                        mode = state.splitMode,
                        emptyLineThreshold = state.emptyLineThreshold,
                        useMarkdownHeaders = state.useMarkdownHeaders,
                        useChineseChapterPattern = state.useChineseChapterPattern,
                        deduplicate = state.deduplicateEnabled
                    )
                }
                persistChunks(resolvedNotebookId, chunks)
            }
        }
    }

    /**
     * Import content from a content [uri].
     * Supports `file://` URIs staged by the screen. Other schemes fail recoverably.
     */
    fun importUri(uri: Uri) {
        beginRunning(ImportSource.FILE)
        viewModelScope.launch {
            completeImport { resolvedNotebookId, state ->
                val file = when (uri.scheme) {
                    "file" -> File(requireNotNull(uri.path) { "file uri missing path" })
                    else -> throw IllegalArgumentException("Unsupported uri scheme: ${uri.scheme}")
                }
                importFromLocalFile(file, resolvedNotebookId, state)
            }
        }
    }

    /**
     * Import from an already-resolved local [file] (used after the screen stages a content URI).
     */
    fun importFile(file: File) {
        beginRunning(ImportSource.FILE)
        viewModelScope.launch {
            completeImport { resolvedNotebookId, state ->
                importFromLocalFile(file, resolvedNotebookId, state)
            }
        }
    }

    /**
     * Create a temporary notebook when the caller arrived without a target (e.g. share intent).
     */
    suspend fun createTempNotebook(name: String): Long {
        val id = notebookRepository.insertNotebook(name)
        _uiState.update { it.copy(notebookId = id, notebookName = name) }
        return id
    }

    private fun beginRunning(source: ImportSource) {
        _uiState.update {
            it.copy(
                source = source,
                progress = null,
                operation = OperationState.Running(R.string.import_progress)
            )
        }
    }

    private suspend fun completeImport(
        work: suspend (notebookId: Long, state: ImportUiState) -> ImportSummary
    ) {
        try {
            val snapshot = _uiState.value
            val resolvedNotebookId = ensureNotebookId(snapshot)
            val summary = work(resolvedNotebookId, _uiState.value.copy(notebookId = resolvedNotebookId))
            _uiState.update {
                it.copy(
                    notebookId = summary.notebookId,
                    progress = null,
                    operation = OperationState.Succeeded(summary)
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    progress = null,
                    operation = OperationState.Failed(
                        messageResId = mapErrorMessage(e),
                        cause = e
                    )
                )
            }
        }
    }

    private suspend fun importFromLocalFile(
        file: File,
        notebookId: Long,
        state: ImportUiState
    ): ImportSummary {
        // Always parse via the engine first so PDF / DOCX / ZIP stay binary-safe.
        // Split only runs on the extracted plain-text body — never UTF-8-read binary.
        val parsed = importEngine.importFromFile(file, notebookId) { percent ->
            val fraction = (percent / 100f).coerceIn(0f, 1f)
            _uiState.update { it.copy(progress = fraction) }
        }
        val chunks = when (state.splitMode) {
            SplitMode.NONE -> parsed
            else -> {
                val text = parsed.joinToString("\n\n") { it.content }
                if (text.isBlank()) {
                    parsed
                } else {
                    importEngine.importAndSplit(
                        content = text,
                        mode = state.splitMode,
                        emptyLineThreshold = state.emptyLineThreshold,
                        useMarkdownHeaders = state.useMarkdownHeaders,
                        useChineseChapterPattern = state.useChineseChapterPattern,
                        deduplicate = state.deduplicateEnabled
                    )
                }
            }
        }
        val summary = persistChunks(notebookId, chunks)
        // Keep staged temps on failure so PendingImport.File retry can re-read them.
        if (file.name.startsWith("import_") || file.name.startsWith("looseleaf_import_")) {
            file.delete()
        }
        return summary
    }

    private suspend fun ensureNotebookId(state: ImportUiState): Long {
        if (state.notebookId >= 0L) return state.notebookId
        val name = state.notebookName.ifBlank { "共享导入" }
        val id = notebookRepository.insertNotebook(name)
        _uiState.update { it.copy(notebookId = id) }
        return id
    }

    private suspend fun persistChunks(
        notebookId: Long,
        chunks: List<ImportChunk>
    ): ImportSummary {
        val pairs = chunks.map { chunk -> chunk.title to chunk.content }
        val ids = pageRepository.batchInsertPages(notebookId, pairs)
        return ImportSummary(importedCount = ids.size, notebookId = notebookId)
    }

    private fun mapErrorMessage(error: Throwable): Int {
        return when (error) {
            is IllegalArgumentException -> R.string.import_failed_parse
            is java.io.IOException -> R.string.import_failed_io
            is SecurityException -> R.string.import_failed_io
            else -> R.string.import_failed_generic
        }
    }

    /**
     * Auto-generate titles for all pages in a notebook using AI.
     * Calls [onProgress] with (current, total) after each page.
     */
    fun autoGenerateNames(notebookId: Long, onProgress: (Int, Int) -> Unit) {
        viewModelScope.launch {
            val apiKey = settingRepository.getString("ai_api_key", "")
            if (apiKey.isBlank()) return@launch

            val config = AiConfig(
                apiKey = apiKey,
                baseUrl = settingRepository
                    .getString("ai_base_url", "https://api.deepseek.com/v1")
                    .ifBlank { "https://api.deepseek.com/v1" },
                model = settingRepository
                    .getString("ai_model", "deepseek-v4-flash")
                    .ifBlank { "deepseek-v4-flash" }
)
            val pages = pageRepository.getPagesByNotebook(notebookId).firstOrNull() ?: return@launch

            pages.forEachIndexed { index, page ->
                val content = pageRepository.readContent(page.id).orEmpty()
                if (content.isNotBlank()) {
                    val title = aiService.generateTitle(config, content.take(500))
                    if (title.isNotBlank()) {
                        pageRepository.updateTitle(page.id, title)
                    }
                }
                onProgress(index + 1, pages.size)
            }
        }
    }

    /** Convenience alias for auto-generating names after import completes. */
    fun autoNamePages(notebookId: Long, onProgress: (Int, Int) -> Unit) {
        autoGenerateNames(notebookId, onProgress)
    }

    companion object {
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
                database.pageDao(),
                database.tagDao(),
                LooseleafApp.getFileStorage(),
                notebookRepo
            )
            val settingRepo = SettingRepository(database.settingDao())
            return ImportViewModel(
                pageRepo,
                notebookRepo,
                ContentImportEngine(),
                settingRepo,
                DeepSeekAiService()
            ) as T
        }
    }
}
