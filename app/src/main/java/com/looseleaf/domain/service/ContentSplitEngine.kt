package com.looseleaf.domain.service

import com.looseleaf.domain.model.SplitMode
import com.looseleaf.domain.model.PageChunk
import org.commonmark.parser.Parser
import org.commonmark.node.Node
import org.commonmark.node.Heading

/**
 * 内容拆分引擎
 * 核心功能：支持空行拆分、章节拆分、去重
 */
class ContentSplitEngine {

    /**
     * 执行拆分
     */
    fun split(content: String, mode: SplitMode, emptyLineThreshold: Int = 2,
              useMarkdownHeaders: Boolean = true,
              useChineseChapterPattern: Boolean = true,
              deduplicate: Boolean = false): List<PageChunk> {

        val cleaned = if (deduplicate) deduplicateContent(content) else content

        return when (mode) {
            SplitMode.NONE -> listOf(PageChunk("", cleaned, 0))
            SplitMode.EMPTY_LINES -> splitByEmptyLines(cleaned, emptyLineThreshold)
            SplitMode.CHAPTERS -> splitByChapters(cleaned, useMarkdownHeaders, useChineseChapterPattern)
            SplitMode.BOTH -> {
                val markdownResult = splitByChapters(cleaned, useMarkdownHeaders, useChineseChapterPattern)
                if (markdownResult.size <= 1) {
                    splitByEmptyLines(cleaned, emptyLineThreshold)
                } else {
                    markdownResult
                }
            }
        }
    }

    /**
     * 空行拆分
     * 连续 N 个空白行作为分隔符
     */
    private fun splitByEmptyLines(content: String, threshold: Int): List<PageChunk> {
        val lines = content.lines()
        val chunks = mutableListOf<PageChunk>()
        val currentChunk = StringBuilder()
        var emptyCount = 0

        for ((index, line) in lines.withIndex()) {
            val trimmed = line.trim()
            val isEmpty = trimmed.isEmpty() || trimmed.matches(Regex("^\\s*$"))

            if (isEmpty) {
                emptyCount++
            } else {
                if (emptyCount >= threshold && currentChunk.isNotEmpty()) {
                    chunks.add(generateChunk(chunks.size, currentChunk.toString().trim()))
                    currentChunk.clear()
                }
                emptyCount = 0
                currentChunk.append(line).append("\n")
            }
        }

        if (currentChunk.isNotEmpty()) {
            chunks.add(generateChunk(chunks.size, currentChunk.toString().trim()))
        }

        return if (chunks.isEmpty()) listOf(generateChunk(0, content.trim())) else chunks
    }

    /**
     * 章节拆分
     * 支持 Markdown 标题和中文章节格式
     */
    private fun splitByChapters(content: String, useMarkdown: Boolean, useChinese: Boolean): List<PageChunk> {
        if (useMarkdown) {
            val markdownChunks = splitByMarkdownHeaders(content)
            if (markdownChunks.isNotEmpty()) return markdownChunks
        }

        if (useChinese) {
            val chineseChunks = splitByChineseChapterPattern(content)
            if (chineseChunks.isNotEmpty()) return chineseChunks
        }

        return listOf(generateChunk(0, content.trim()))
    }

    /**
     * Markdown 标题拆分 (#, ##)
     */
    private fun splitByMarkdownHeaders(content: String): List<PageChunk> {
        val parser = Parser.builder().build()
        val document = parser.parse(content)
        val chunks = mutableListOf<PageChunk>()
        var currentChunk = StringBuilder()
        var chunkIndex = 0

        traverseMarkdown(document, currentChunk, chunks) { node, text ->
            if (node is Heading && node.level <= 2) {
                if (currentChunk.isNotEmpty()) {
                    chunks.add(generateChunk(chunkIndex++, currentChunk.toString().trim()))
                    currentChunk.clear()
                }
                currentChunk.append(text).append("\n\n")
            } else {
                currentChunk.append(text).append("\n")
            }
            false
        }

        if (currentChunk.isNotEmpty()) {
            chunks.add(generateChunk(chunkIndex, currentChunk.toString().trim()))
        }

        return if (chunks.size > 1) chunks else emptyList()
    }

    private fun traverseMarkdown(
        node: Node,
        currentChunk: StringBuilder,
        chunks: MutableList<PageChunk>,
        onNode: (Node, String) -> Boolean
    ) {
        var child = node.firstChild
        while (child != null) {
            val text = child.toString()
            val consumed = onNode(child, text)
            if (!consumed) {
                traverseMarkdown(child, currentChunk, chunks, onNode)
            }
            child = child.next
        }
    }

    /**
     * 中文章节正则：识别「第X章/X节」、「第一章/第二节」等格式
     */
    private fun splitByChineseChapterPattern(content: String): List<PageChunk> {
        val chapterPattern = Regex("(?:第[零一二三四五六七八九十百千万亿\\d]+[章节回集卷篇]|^[A-Z][.、])\\s*[^\\n]*")
        val lines = content.lines()
        val chunks = mutableListOf<PageChunk>()
        val currentChunk = StringBuilder()
        var chunkIndex = 0

        for (line in lines) {
            if (chapterPattern.containsMatchIn(line.trim())) {
                if (currentChunk.isNotEmpty()) {
                    chunks.add(generateChunk(chunkIndex++, currentChunk.toString().trim()))
                    currentChunk.clear()
                }
            }
            currentChunk.append(line).append("\n")
        }

        if (currentChunk.isNotEmpty()) {
            chunks.add(generateChunk(chunkIndex, currentChunk.toString().trim()))
        }

        return if (chunks.size > 1) chunks else emptyList()
    }

    /**
     * 内容去重
     */
    private fun deduplicateContent(content: String): String {
        val lines = content.lines()
        val seen = mutableSetOf<String>()
        val deduplicated = lines.filter { line ->
            val trimmed = line.trim()
            if (trimmed.length < 10) return@filter true // 短行不过滤
            if (!seen.add(trimmed)) return@filter false
            true
        }
        return deduplicated.joinToString("\n")
    }

    /**
     * 生成段落标题（取前 N 个非空字符）
     */
    private fun generateChunk(index: Int, content: String): PageChunk {
        val title = when {
            content.isBlank() -> "第 ${index + 1} 页"
            content.length <= 30 -> content.trim()
            else -> content.take(30).trim() + "..."
        }
        return PageChunk(title = title, content = content, order = index)
    }
}
