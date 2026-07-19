package com.looseleaf.data.vector

import com.looseleaf.data.entity.PageEntity
import kotlin.math.sqrt

/**
 * 本地向量存储
 * 存储活页纸内容的嵌入向量，支持相似度检索
 * 简化版实现：使用 TF-IDF 风格的关键词向量
 * 生产环境可替换为真实的本地嵌入模型
 */
class LocalVectorStore {

    data class VectorEntry(
        val pageId: Long,
        val vector: FloatArray,
        val title: String,
        val content: String
    )

    private val entries = linkedMapOf<Long, VectorEntry>()
    private val documentTokens = mutableMapOf<Long, List<String>>()
    private val documentFrequency = mutableMapOf<String, Int>()
    private val vocabulary = linkedSetOf<String>()

    /**
     * 简单的中文分词器（基于字符二元组 + 标点分割）
     */
    private fun tokenize(text: String): List<String> {
        // 去除标点符号，按字符二元组和单词分割
        val cleaned = text.lowercase()
            .replace("[^\\w\\u4e00-\\u9fff]".toRegex(), " ")
            .split("\\s+".toRegex())
            .filter { it.length >= 1 }

        // 生成二元组特征
        val bigrams = cleaned.flatMap { word ->
            if (word.length >= 2) {
                word.mapIndexed { i, c ->
                    if (i + 1 < word.length) word.substring(i, i + 2) else null
                }.filterNotNull()
            } else emptyList()
        }

        return (cleaned + bigrams).distinct()
    }

    /**
     * Adds or replaces a page and rebuilds the compact in-memory index.
     * Rebuilding keeps every vector at the same vocabulary dimension after a new
     * page introduces terms; otherwise cosine search silently ignores new terms.
     */
    fun addPage(page: PageEntity, content: String) {
        val tokens = tokenize("${page.title} $content")
        documentTokens[page.id] = tokens
        entries[page.id] = VectorEntry(
            pageId = page.id,
            vector = FloatArray(0),
            title = page.title,
            content = content
        )
        rebuildVectors()
    }

    private fun rebuildVectors() {
        vocabulary.clear()
        documentFrequency.clear()
        documentTokens.values.forEach { tokens ->
            vocabulary.addAll(tokens)
            tokens.distinct().forEach { term ->
                documentFrequency[term] = (documentFrequency[term] ?: 0) + 1
            }
        }

        val vocabularyList = vocabulary.toList()
        val documentCount = documentTokens.size.coerceAtLeast(1)
        entries.replaceAll { pageId, entry ->
            val tokens = documentTokens[pageId].orEmpty()
            VectorEntry(
                pageId = entry.pageId,
                vector = tfIdfVector(tokens, vocabularyList, documentCount),
                title = entry.title,
                content = entry.content
            )
        }
    }

    private fun tfIdfVector(
        tokens: List<String>,
        vocabularyList: List<String>,
        documentCount: Int
    ): FloatArray {
        val counts = tokens.groupingBy { it }.eachCount()
        val magnitude = counts.values.sum().coerceAtLeast(1).toFloat()
        return FloatArray(vocabularyList.size) { index ->
            val term = vocabularyList[index]
            val tf = (counts[term] ?: 0).toFloat() / magnitude
            val df = documentFrequency[term] ?: 0
            val idf = kotlin.math.ln((documentCount + 1.0) / (df + 1.0)) + 1.0
            (tf * idf).toFloat()
        }
    }

    /**
     * 余弦相似度
     */
    private fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        var dotProduct = 0f
        var normA = 0f
        var normB = 0f
        val len = minOf(a.size, b.size)
        for (i in 0 until len) {
            dotProduct += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        val denom = sqrt(normA * normB)
        return if (denom == 0.0f) 0f else dotProduct / denom.toFloat()
    }

    /**
     * 搜索最相似的页面
     */
    fun search(query: String, topK: Int = 5): List<VectorEntry> {
        if (entries.isEmpty()) return emptyList()

        val queryTokens = tokenize(query)
        val vocabularyList = vocabulary.toList()
        val queryVector = tfIdfVector(
            tokens = queryTokens,
            vocabularyList = vocabularyList,
            documentCount = documentTokens.size.coerceAtLeast(1)
        )

        return entries.values
            .map { entry ->
                val similarity = cosineSimilarity(entry.vector, queryVector)
                entry to similarity
            }
            .filter { (_, sim) -> sim > 0.01f }
            .sortedByDescending { (_, sim) -> sim }
            .take(topK)
            .map { (entry, _) -> entry }
    }

    fun removePage(pageId: Long) {
        entries.remove(pageId)
        documentTokens.remove(pageId)
        rebuildVectors()
    }

    /**
     * 清空索引
     */
    fun clear() {
        entries.clear()
        documentTokens.clear()
        documentFrequency.clear()
        vocabulary.clear()
    }

    /**
     * 索引大小
     */
    fun size(): Int = entries.size
}
