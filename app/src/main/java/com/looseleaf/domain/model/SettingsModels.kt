package com.looseleaf.domain.model

/**
 * AI 配置模型
 */
data class AiConfig(
    val apiKey: String = "",
    val baseUrl: String = "https://api.deepseek.com/v1",
    val model: String = "deepseek-v4-flash",
    val embeddingModel: String = "text-embedding-v3",
    val autoNamingEnabled: Boolean = false,
    val autoTaggingEnabled: Boolean = false
)

/**
 * 导入设置模型
 */
data class ImportSettings(
    val defaultSplitMode: SplitMode = SplitMode.NONE,
    val emptyLineThreshold: Int = 2,
    val useMarkdownHeaders: Boolean = true,
    val useChineseChapterPattern: Boolean = true,
    val deduplicateEnabled: Boolean = false
)

/**
 * 外观设置模型
 */
data class AppearanceSettings(
    val darkMode: DarkMode = DarkMode.AUTO,
    val fontSize: Float = 16f,
    val fontFamily: FontFamily = FontFamily.DEFAULT,
    val themeColor: Int = 0xFF4A7C59.toInt()
)

enum class DarkMode { AUTO, LIGHT, DARK }
enum class FontFamily { DEFAULT, SERIF, MONOSPACE }

/**
 * 性能设置模型
 */
data class PerformanceSettings(
    val previewWordCount: Int = 200,
    val animationsEnabled: Boolean = true,
    val cacheLimitBytes: Long = 100L * 1024 * 1024 // 100MB
)

enum class SplitMode { NONE, EMPTY_LINES, CHAPTERS, BOTH }
