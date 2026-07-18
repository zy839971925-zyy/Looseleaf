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

    private val entries = mutableMapOf<Long, VectorEntry>()
    private val idfScores = mutableMapOf<String, Double>()
    private val vocabulary = mutableSetOf<String>()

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
     * 计算词频向量
     */
    private fun termFrequency(tokens: List<String>, vocabSize: Int): FloatArray {
        val tf = FloatArray(vocabSize) { 0f }
        tokens.forEach { token ->
            val idx = vocabulary.indexOf(token)
            if (idx >= 0) tf[idx] += 1f
        }
        // 归一化
        val magnitude = tf.map { it * it }.fold(0f) { acc, v -> acc + v }
        val norm = sqrt(magnitude.toDouble()).toFloat()
        if (norm > 0) tf.forEachIndexed { i, _ -> tf[i] /= norm }
        return tf
    }

    /**
     * 添加页面到向量索引
     */
    fun addPage(page: PageEntity, content: String) {
        val tokens = tokenize("${page.title} $content")

        // 扩展词汇表
        val initialSize = vocabulary.size
        tokens.forEach { vocabulary.add(it) }
        val vocabSize = vocabulary.size

        // 更新 IDF
        tokens.distinct().forEach { term ->
            val count = tokens.count { it == term }
            idfScores[term] = idfScores.getOrElse(term) { 0.0 } +
                (1.0 + Math.log(entries.size.toDouble() / (1.0 + count)))
        }

        // 构建 TF-IDF 向量
        val tf = termFrequency(tokens, maxOf(vocabSize, initialSize + vocabulary.size))
        val vector = FloatArray(maxOf(vocabSize, initialSize + vocabulary.size)) { idx ->
            val term = vocabulary.elementAtOrNull(idx) ?: return@FloatArray 0f
            tf[idx] * idfScores.getOrElse(term) { 0.0f }.toFloat()
        }

        entries[page.id] = VectorEntry(
            pageId = page.id,
            vector = vector,
            title = page.title,
            content = content
        )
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
        val vocabSize = vocabulary.size
        val queryTf = termFrequency(queryTokens, vocabSize)
        val queryVector = FloatArray(vocabSize) { idx ->
            val term = vocabulary.elementAtOrNull(idx) ?: return@FloatArray 0f
            queryTf[idx] * idfScores.getOrElse(term) { 0.0f }.toFloat()
        }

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

    /**
     * 移除页面
     */
    fun removePage(pageId: Long) {
        entries.remove(pageId)
    }

    /**
     * 清空索引
     */
    fun clear() {
        entries.clear()
        idfScores.clear()
        vocabulary.clear()
    }

    /**
     * 索引大小
     */
    fun size(): Int = entries.size
}
