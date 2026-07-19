package com.looseleaf.ui.screen.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.looseleaf.LooseleafApp
import com.looseleaf.R
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.data.repository.SettingRepository
import com.looseleaf.domain.model.AiAction
import com.looseleaf.domain.model.AiConfig
import com.looseleaf.domain.service.AiService
import com.looseleaf.domain.service.ChatMessage
import com.looseleaf.domain.service.DeepSeekAiService
import com.looseleaf.ui.screen.settings.AiSettingsDefaults
import com.looseleaf.ui.screen.settings.SettingsViewModel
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
 * Editor ViewModel — page content, durable autosave, and fire-and-wait AI actions.
 *
 * Edits share one debounce job so only the latest content is written. [flushSave]
 * cancels any pending debounce and persists immediately (used before back navigation).
 * AI actions call [AiService.aiAction] non-streaming and apply the full result.
 */
class EditorViewModel(
    private val pageRepository: PageRepository,
    private val settingRepository: SettingRepository,
    private val aiService: AiService = DeepSeekAiService()
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val _aiStreamContent = MutableStateFlow("")
    val aiStreamContent: StateFlow<String> = _aiStreamContent.asStateFlow()

    private var pageId: Long = -1L
    private var debounceJob: Job? = null
    private var loadJob: Job? = null
    private var aiJob: Job? = null
    private val saveMutex = Mutex()

    fun initialize(pageId: Long) {
        if (this.pageId == pageId && _uiState.value.saveState !is SaveState.Loading) return
        this.pageId = pageId
        debounceJob?.cancel()
        loadJob?.cancel()
        aiJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    saveState = SaveState.Loading,
                    isAiLoading = false,
                    userMessageResId = null
                )
            }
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
        if (pageId < 0L || _uiState.value.isAiLoading) return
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

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessageResId = null) }
    }

    /**
     * Fire-and-wait AI action: loads config from settings, runs [AiService.aiAction],
     * then applies result to content (append for CONTINUE, replace otherwise) and autosaves.
     */
    fun performAiAction(action: AiAction) {
        if (pageId < 0L || _uiState.value.isAiLoading) return
        if (_uiState.value.saveState is SaveState.Loading) return

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _uiState.update { it.copy(isAiLoading = true, userMessageResId = null) }
            try {
                val apiKey = settingRepository.getString(SettingsViewModel.KEY_AI_API_KEY, "")
                if (apiKey.isBlank()) {
                    _uiState.update {
                        it.copy(
                            isAiLoading = false,
                            userMessageResId = R.string.editor_ai_config_required
                        )
                    }
                    return@launch
                }
                val baseUrl = settingRepository
                    .getString(SettingsViewModel.KEY_AI_BASE_URL, SettingsViewModel.DEFAULT_AI_BASE_URL)
                    .ifBlank { SettingsViewModel.DEFAULT_AI_BASE_URL }
                val model = settingRepository
                    .getString(SettingsViewModel.KEY_AI_MODEL, SettingsViewModel.DEFAULT_AI_MODEL)
                    .ifBlank { SettingsViewModel.DEFAULT_AI_MODEL }

                val config = AiConfig(
                    apiKey = apiKey,
                    baseUrl = baseUrl,
                    model = model
                )
                val sourceContent = _uiState.value.content
                val result = aiService.aiAction(
                    config = config,
                    content = sourceContent,
                    action = action,
                    model = model
                )
                if (result.isBlank()) {
                    _uiState.update {
                        it.copy(
                            isAiLoading = false,
                            userMessageResId = R.string.editor_ai_failed
                        )
                    }
                    return@launch
                }

                val applied = when (action) {
                    AiAction.CONTINUE -> {
                        if (sourceContent.isBlank()) result else sourceContent + "\n" + result
                    }
                    AiAction.REWRITE, AiAction.SUMMARIZE, AiAction.POLISH -> result
                }

                // Cancel pending debounce; write through the same content path as typing.
                debounceJob?.cancel()
                debounceJob = null
                _uiState.update {
                    it.copy(
                        content = applied,
                        saveState = SaveState.Editing,
                        isAiLoading = false,
                        userMessageResId = R.string.editor_ai_complete
                    )
                }
                persistContent(applied)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isAiLoading = false,
                        userMessageResId = R.string.editor_ai_failed
                    )
                }
            }
        }
    }

    /**
     * Stream-based AI action: exposes incremental chunks via [aiStreamContent].
     * The UI layer shows a dialog with live text; call [cancelAiAction] to stop,
     * or [applyStreamResult] to persist the result.
     */
    fun performAiActionStreaming(action: AiAction) {
        if (pageId < 0L || _uiState.value.isAiLoading) return

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _uiState.update { it.copy(isAiLoading = true, userMessageResId = null) }
            _aiStreamContent.value = ""

            try {
                val apiKey = settingRepository.getString(SettingsViewModel.KEY_AI_API_KEY, "")
                if (apiKey.isBlank()) {
                    _uiState.update {
                        it.copy(
                            isAiLoading = false,
                            userMessageResId = R.string.editor_ai_config_required
                        )
                    }
                    return@launch
                }

                val baseUrl = settingRepository
                    .getString(SettingsViewModel.KEY_AI_BASE_URL, SettingsViewModel.DEFAULT_AI_BASE_URL)
                    .ifBlank { SettingsViewModel.DEFAULT_AI_BASE_URL }
                val model = settingRepository
                    .getString(SettingsViewModel.KEY_AI_MODEL, SettingsViewModel.DEFAULT_AI_MODEL)
                    .ifBlank { SettingsViewModel.DEFAULT_AI_MODEL }

                val config = AiConfig(
                    apiKey = apiKey,
                    baseUrl = baseUrl,
                    model = model
                )
                val sourceContent = _uiState.value.content

                val prompt = when (action) {
                    AiAction.CONTINUE -> "请续写以下内容：\n\n$sourceContent"
                    AiAction.REWRITE -> "请改写以下内容，保持原意但改变表达方式：\n\n$sourceContent"
                    AiAction.SUMMARIZE -> "请总结以下内容：\n\n$sourceContent"
                    AiAction.POLISH -> "请润色以下内容，使其更加通顺优美：\n\n$sourceContent"
                }
                val messages = listOf(
                    ChatMessage("system", "你是一个专业的写作助手。"),
                    ChatMessage("user", prompt)
                )

                val fullResult = aiService.chatStream(
                    config = config,
                    messages = messages,
                    onChunk = { chunk ->
                        _aiStreamContent.value += chunk
                        _uiState.update { it.copy(aiStreamContent = _aiStreamContent.value) }
                    },
                    model = model
                )

                _uiState.update {
                    it.copy(
                        isAiLoading = false,
                        aiStreamContent = fullResult
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isAiLoading = false,
                        userMessageResId = R.string.editor_ai_failed
                    )
                }
            }
        }
    }

    fun cancelAiAction() {
        aiJob?.cancel()
        _aiStreamContent.value = ""
        _uiState.update { it.copy(isAiLoading = false, aiStreamContent = "") }
    }

    /**
     * Apply the streamed AI result to the editor content.
     * [action] determines how the result is merged: CONTINUE appends, others replace.
     */
    fun applyStreamResult(action: AiAction) {
        val result = _aiStreamContent.value
        if (result.isBlank()) return

        val sourceContent = _uiState.value.content
        val applied = when (action) {
            AiAction.CONTINUE -> {
                if (sourceContent.isBlank()) result else sourceContent + "\n" + result
            }
            AiAction.REWRITE, AiAction.SUMMARIZE, AiAction.POLISH -> result
        }

        viewModelScope.launch {
            debounceJob?.cancel()
            debounceJob = null
            _uiState.update {
                it.copy(
                    content = applied,
                    saveState = SaveState.Editing,
                    aiStreamContent = ""
                )
            }
            persistContent(applied)
            _aiStreamContent.value = ""
        }
    }

    /** Discard the stream result without applying it. */
    fun discardStreamResult() {
        _aiStreamContent.value = ""
        _uiState.update { it.copy(aiStreamContent = "") }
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
            val settingRepo = SettingRepository(database.settingDao())
            return EditorViewModel(
                pageRepository = pageRepo,
                settingRepository = settingRepo,
                aiService = DeepSeekAiService()
            ) as T
        }
    }
}
