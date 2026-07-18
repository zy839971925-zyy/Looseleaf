package com.looseleaf.domain.model

/**
 * 内容拆分结果
 */
data class SplitResult(
    val pages: List<PageChunk>,
    val totalChunks: Int,
    val splitMethod: String
)

/**
 * 内容块（拆分后的单段内容）
 */
data class PageChunk(
    val title: String,
    val content: String,
    val order: Int
)

/**
 * 导入来源类型
 */
enum class ImportSource {
    FILE, CLIPBOARD, DIRECT_INPUT
}

/**
 * 导出格式
 */
enum class ExportFormat {
    ZIP, MARKDOWN, TEXT
}

/**
 * AI 操作类型
 */
enum class AiAction {
    CONTINUE, REWRITE, SUMMARIZE, POLISH
}
