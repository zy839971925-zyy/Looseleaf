package com.looseleaf.domain.service

import com.looseleaf.domain.model.AiAction
import com.looseleaf.domain.model.AiConfig
import com.google.gson.Gson
import com.google.gson.JsonParser
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

/**
 * AI 服务接口
 * 封装 DeepSeek API 调用
 */
interface AiService {

    suspend fun chat(
        config: AiConfig,
        messages: List<ChatMessage>,
        model: String = "deepseek-v4-flash"
    ): String

    suspend fun chatStream(
        config: AiConfig,
        messages: List<ChatMessage>,
        onChunk: (String) -> Unit,
        model: String = "deepseek-v4-flash"
    ): String

    suspend fun listModels(config: AiConfig): List<String>

    suspend fun embed(
        config: AiConfig,
        text: String,
        model: String = "text-embedding-v3"
    ): FloatArray

    suspend fun embedBatch(
        config: AiConfig,
        texts: List<String>
    ): List<FloatArray>

    suspend fun generateTitle(
        config: AiConfig,
        content: String,
        model: String = "deepseek-v4-flash"
    ): String

    suspend fun generateTags(
        config: AiConfig,
        content: String,
        count: Int = 5,
        model: String = "deepseek-v4-flash"
    ): List<String>

    suspend fun aiAction(
        config: AiConfig,
        content: String,
        action: AiAction,
        model: String = "deepseek-v4-flash"
    ): String
}

/**
 * 聊天消息
 */
data class ChatMessage(
    val role: String,
    val content: String
)

internal object AiEndpointResolver {
    private const val CHAT_COMPLETIONS_SUFFIX = "/chat/completions"

    fun chatCompletionsUrl(configuredUrl: String): String {
        val url = configuredUrl.trim().trimEnd('/')
        require(url.isNotBlank()) { "AI API URL cannot be blank" }
        return if (url.endsWith(CHAT_COMPLETIONS_SUFFIX)) url else "$url$CHAT_COMPLETIONS_SUFFIX"
    }

    fun modelsUrl(configuredUrl: String): String {
        val chatUrl = chatCompletionsUrl(configuredUrl)
        return chatUrl.removeSuffix(CHAT_COMPLETIONS_SUFFIX) + "/models"
    }
}

/**
 * DeepSeek API 实现 - 使用 OkHttp
 */
class DeepSeekAiService : AiService {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    override suspend fun listModels(config: AiConfig): List<String> {
        val request = Request.Builder()
            .url(AiEndpointResolver.modelsUrl(config.baseUrl))
            .header("Authorization", "Bearer ${config.apiKey}")
            .header("Content-Type", "application/json")
            .get()
            .build()

        return withContext(kotlinx.coroutines.Dispatchers.IO) {
            val response = httpClient.newCall(request).execute()
            throwIfNotSuccessful(response)
            val body = response.body?.string() ?: ""
            val json = JsonParser.parseString(body).asJsonObject
            val data = json.getAsJsonArray("data")
            if (data == null || data.isEmpty) {
                throw IOException("GET models returned no data")
            }
            (0 until data.size()).map { i ->
                data[i].asJsonObject.get("id").asString
            }
        }
    }

    override suspend fun chat(config: AiConfig, messages: List<ChatMessage>, model: String): String {
        val body = gson.toJson(mapOf(
            "model" to model,
            "messages" to messages.map { mapOf("role" to it.role, "content" to it.content) },
            "temperature" to 0.7
        ))

        val request = Request.Builder()
            .url(AiEndpointResolver.chatCompletionsUrl(config.baseUrl))
            .header("Authorization", "Bearer ${config.apiKey}")
            .header("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        return withContext(kotlinx.coroutines.Dispatchers.IO) {
            val response = httpClient.newCall(request).execute()
            throwIfNotSuccessful(response)
            parseChatResponse(response.body?.string() ?: "")
        }
    }

    override suspend fun chatStream(
        config: AiConfig,
        messages: List<ChatMessage>,
        onChunk: (String) -> Unit,
        model: String
    ): String {
        val body = gson.toJson(mapOf(
            "model" to model,
            "messages" to messages.map { mapOf("role" to it.role, "content" to it.content) },
            "temperature" to 0.7,
            "stream" to true
        ))

        val request = Request.Builder()
            .url(AiEndpointResolver.chatCompletionsUrl(config.baseUrl))
            .header("Authorization", "Bearer ${config.apiKey}")
            .header("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        return withContext(Dispatchers.IO) {
            val response = httpClient.newCall(request).execute()
            throwIfNotSuccessful(response)
            val rBody = response.body ?: return@withContext ""
            val source = rBody.charStream()
            val reader = java.io.BufferedReader(source)
            val fullText = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val l = line ?: continue
                if (!l.startsWith("data: ")) continue
                val jsonStr = l.removePrefix("data: ")
                if (jsonStr == "[DONE]") break
                try {
                    val json = JsonParser.parseString(jsonStr).asJsonObject
                    val choices = json.getAsJsonArray("choices")
                    if (choices.isEmpty()) continue
                    val delta = choices[0].asJsonObject.getAsJsonObject("delta")
                    val content = delta.get("content")?.asString ?: continue
                    fullText.append(content)
                    onChunk(content)
                } catch (_: Exception) { }
            }
            reader.close()
            fullText.toString()
        }
    }

    override suspend fun embed(config: AiConfig, text: String, model: String): FloatArray {
        val body = gson.toJson(mapOf(
            "model" to model,
            "input" to text
        ))

        val request = Request.Builder()
            .url("${config.baseUrl}/embeddings")
            .header("Authorization", "Bearer ${config.apiKey}")
            .header("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        return withContext(kotlinx.coroutines.Dispatchers.IO) {
            val response = httpClient.newCall(request).execute()
            parseEmbedResponse(response.body?.string() ?: "")
        }
    }

    override suspend fun embedBatch(config: AiConfig, texts: List<String>): List<FloatArray> {
        return texts.map { text ->
            embed(config, text, config.embeddingModel)
        }
    }

    override suspend fun generateTitle(config: AiConfig, content: String, model: String): String {
        val messages = listOf(
            ChatMessage("system", "你是一个专业的标题生成助手。"),
            ChatMessage("user", "请为以下内容生成一个简洁的标题（不超过 20 个字）：\n\n$content")
        )
        return chat(config, messages, model)
    }

    override suspend fun generateTags(config: AiConfig, content: String, count: Int, model: String): List<String> {
        val messages = listOf(
            ChatMessage("system", "你是一个标签生成助手。"),
            ChatMessage("user", "请为以下内容生成 $count 个关键词标签，用逗号分隔：\n\n$content")
        )
        val response = chat(config, messages, model)
        return response.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(count)
    }

    override suspend fun aiAction(
        config: AiConfig,
        content: String,
        action: AiAction,
        model: String
    ): String {
        val prompt = when (action) {
            AiAction.CONTINUE -> "请续写以下内容：\n\n$content"
            AiAction.REWRITE -> "请改写以下内容，保持原意但改变表达方式：\n\n$content"
            AiAction.SUMMARIZE -> "请总结以下内容：\n\n$content"
            AiAction.POLISH -> "请润色以下内容，使其更加通顺优美：\n\n$content"
        }
        val messages = listOf(
            ChatMessage("system", "你是一个专业的写作助手。"),
            ChatMessage("user", prompt)
        )
        return chat(config, messages, model)
    }

    private fun parseChatResponse(body: String): String {
        try {
            val json = JsonParser.parseString(body).asJsonObject
            val choices = json.getAsJsonArray("choices")
            if (choices.isEmpty()) return ""
            val firstChoice = choices[0].asJsonObject
            val message = firstChoice.getAsJsonObject("message")
            return message.get("content").asString
        } catch (e: Exception) {
            return ""
        }
    }

    private fun parseEmbedResponse(body: String): FloatArray {
        try {
            val json = JsonParser.parseString(body).asJsonObject
            val data = json.getAsJsonArray("data")
            if (data.isEmpty()) return FloatArray(0)
            val embedding = data[0].asJsonObject.getAsJsonArray("embedding")
            return FloatArray(embedding.size()) { i ->
                embedding[i].asFloat
            }
        } catch (e: Exception) {
            return FloatArray(0)
        }
    }

    private fun throwIfNotSuccessful(response: okhttp3.Response) {
        if (!response.isSuccessful) {
            val body = response.body?.string() ?: ""
            throw IOException("HTTP ${response.code}: $body")
        }
    }
}
