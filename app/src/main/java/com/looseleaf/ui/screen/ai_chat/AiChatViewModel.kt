package com.looseleaf.ui.screen.ai_chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.looseleaf.LooseleafApp
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.data.repository.SettingRepository
import com.looseleaf.data.storage.FileStorageManager
import com.looseleaf.data.vector.LocalVectorStore
import com.looseleaf.domain.service.AiService
import com.looseleaf.domain.service.ChatMessage
import com.looseleaf.domain.service.DeepSeekAiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * AI 聊天 ViewModel
 * 管理 RAG 对话和向量检索
 */
class AiChatViewModel(
    private val pageRepository: PageRepository,
    private val settingRepository: SettingRepository,
    private val vectorStore: LocalVectorStore,
    private val aiService: AiService,
    private val application: LooseleafApp
) : ViewModel() {

    data class ChatMessage(
        val id: Long,
        val text: String,
        val role: Role
    )

    enum class Role { USER, ASSISTANT }

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _notebookId = MutableStateFlow<Long?>(null)
    val notebookId: StateFlow<Long?> = _notebookId.asStateFlow()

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
        _messages.value = _messages.value + ChatMessage(userId, query, Role.USER)

        viewModelScope.launch {
            _isStreaming.value = true
            try {
                // Step 1: RAG search using vector store
                val results = vectorStore.search(query, topK = 5)

                // Step 2: Build context from search results
                val context = results.joinToString("\n\n---\n\n") { entry ->
                    "【来自「${entry.title}」】\n${entry.content}"
                }

                // Step 3: Get AI config from settings
                val apiKey = settingRepository.getString("ai_api_key", "")
                val baseUrl = settingRepository.getString("ai_base_url", "https://api.deepseek.com/v1")
                val model = settingRepository.getString("ai_model", "deepseek-chat")

                val aiConfig = com.looseleaf.domain.model.AiConfig(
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

                val response = aiService.chat(
                    config = aiConfig,
                    messages = listOf(
                        ChatMessage("system", systemPrompt),
                        ChatMessage("user", query)
                    )
                )

                // Step 5: Add assistant response
                val assistantId = System.currentTimeMillis() + 1
                _messages.value = _messages.value + ChatMessage(assistantId, response.ifBlank {
                    "暂未找到相关内容。请先在活页本中添加内容，然后我可以帮你检索和总结。"
                }, Role.ASSISTANT)
            } catch (e: Exception) {
                val errorId = System.currentTimeMillis() + 1
                _messages.value = _messages.value + ChatMessage(errorId, "抱歉，AI 服务暂时不可用：${e.message}", Role.ASSISTANT)
            } finally {
                _isStreaming.value = false
            }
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
                com.looseleaf.LooseleafApp.getFileStorage()
            )
            val settingRepo = SettingRepository(database.settingDao())
            return AiChatViewModel(pageRepo, settingRepo, LocalVectorStore(), DeepSeekAiService(), application) as T
        }
    }
}
