package com.looseleaf.ui.screen.ai_chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.looseleaf.LooseleafApp
import com.looseleaf.R
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.data.repository.SettingRepository
import com.looseleaf.data.vector.LocalVectorStore
import com.looseleaf.domain.model.AiConfig
import com.looseleaf.domain.service.AiService
import com.looseleaf.domain.service.ChatMessage
import com.looseleaf.domain.service.DeepSeekAiService
import com.looseleaf.ui.screen.settings.AiSettingsDefaults
import com.looseleaf.ui.screen.settings.SettingsViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * AI chat ViewModel — RAG over the current notebook via [LocalVectorStore] + [AiService.chat].
 * Not true streaming; [isStreaming] is a busy flag for the fire-and-wait request.
 */
class AiChatViewModel(
    private val pageRepository: PageRepository,
    private val settingRepository: SettingRepository,
    private val vectorStore: LocalVectorStore,
    private val aiService: AiService,
    private val application: LooseleafApp
) : ViewModel() {

    data class UiMessage(
        val id: Long,
        val text: String,
        val role: Role
    )

    enum class Role { USER, ASSISTANT }

    private val _messages = MutableStateFlow<List<UiMessage>>(emptyList())
    val messages: StateFlow<List<UiMessage>> = _messages.asStateFlow()

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _notebookId = MutableStateFlow<Long?>(null)
    val notebookId: StateFlow<Long?> = _notebookId.asStateFlow()

    private var chatJob: Job? = null

    fun setNotebookId(id: Long) {
        _notebookId.value = id
        // Clear previous index and re-index all pages
        vectorStore.clear()
        // Index all pages in this notebook for RAG
        viewModelScope.launch {
            val pages = pageRepository.getPagesByNotebookSync(id)
            for (page in pages) {
                val content = pageRepository.readContent(page.id) ?: ""
                vectorStore.addPage(page, content)
            }
        }
    }

    /**
     * Refresh the vector index for the current notebook
     */
    fun refreshIndex() {
        _notebookId.value?.let { setNotebookId(it) }
    }

    fun sendMessage(query: String) {
        val userId = System.currentTimeMillis()
        _messages.value = _messages.value + UiMessage(userId, query, Role.USER)

        val assistantId = System.currentTimeMillis() + 1
        _messages.value = _messages.value + UiMessage(assistantId, "", Role.ASSISTANT)

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            _isStreaming.value = true
            try {
                // Step 1: RAG search using vector store
                val results = vectorStore.search(query, topK = 5)

                // Step 2: Build context from search results
                val context = results.joinToString("\n\n---\n\n") { entry ->
                    "【来自「${entry.title}」】\n${entry.content}"
                }

                // Step 3: Get AI config from settings
                val apiKey = settingRepository.getString(SettingsViewModel.KEY_AI_API_KEY, "")
                val baseUrl = settingRepository
                    .getString(SettingsViewModel.KEY_AI_BASE_URL, SettingsViewModel.DEFAULT_AI_BASE_URL)
                    .ifBlank { SettingsViewModel.DEFAULT_AI_BASE_URL }
                val model = settingRepository
                    .getString(SettingsViewModel.KEY_AI_MODEL, SettingsViewModel.DEFAULT_AI_MODEL)
                    .ifBlank { SettingsViewModel.DEFAULT_AI_MODEL }

                if (apiKey.isBlank()) {
                    _messages.value = updateLastAssistant(
                        application.getString(R.string.editor_ai_config_required)
                    )
                    return@launch
                }

                val aiConfig = AiConfig(
                    apiKey = apiKey,
                    baseUrl = baseUrl,
                    model = model
                )

                // Step 4: Generate response with RAG context
                val systemPrompt = if (context.isNotBlank()) {
                    "请基于以下参考内容回答问题。如果参考内容中没有相关信息，请诚实说明：\n\n$context"
                } else {
                    "你是一个知识助手，请基于用户的活页本内容进行回答。"
                }

                aiService.chatStream(
                    config = aiConfig,
                    messages = listOf(
                        ChatMessage("system", systemPrompt),
                        ChatMessage("user", query)
                    ),
                    onChunk = { chunk ->
                        _messages.value = _messages.value.mapIndexed { i, msg ->
                            if (i == _messages.value.lastIndex && msg.role == Role.ASSISTANT) {
                                msg.copy(text = msg.text + chunk)
                            } else msg
                        }
                    },
                    model = model
                )

                // If the response ended empty, replace with fallback text
                val current = _messages.value
                if (current.lastOrNull()?.text.orEmpty().isBlank()) {
                    _messages.value = updateLastAssistant(
                        application.getString(R.string.ai_chat_no_content)
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.value = updateLastAssistant(
                    application.getString(R.string.ai_chat_service_unavailable) + "：${e.message}"
                )
            } finally {
                _isStreaming.value = false
            }
        }
    }

    private fun updateLastAssistant(text: String): List<UiMessage> {
        return _messages.value.mapIndexed { i, msg ->
            if (i == _messages.value.lastIndex && msg.role == Role.ASSISTANT) {
                msg.copy(text = text)
            } else msg
        }
    }

    companion object {
        fun createFactory(database: AppDatabase, application: LooseleafApp): Factory {
            return Factory(database, application)
        }
    }

    class Factory(
        private val database: AppDatabase,
        private val application: LooseleafApp
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val pageRepo = PageRepository(
                database.pageDao(),
                database.tagDao(),
                LooseleafApp.getFileStorage()
            )
            val settingRepo = SettingRepository(database.settingDao())
            return AiChatViewModel(
                pageRepo,
                settingRepo,
                LocalVectorStore(),
                DeepSeekAiService(),
                application
            ) as T
        }
    }
}
