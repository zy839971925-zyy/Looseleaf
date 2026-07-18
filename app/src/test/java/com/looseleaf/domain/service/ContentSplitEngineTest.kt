package com.looseleaf.domain.service

import com.looseleaf.domain.model.SplitMode
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class ContentSplitEngineTest {

    private lateinit var engine: ContentSplitEngine

    @Before
    fun setUp() {
        engine = ContentSplitEngine()
    }

    // ==================== SplitMode.NONE ====================

    @Test
    fun `split NONE mode returns single chunk with full content`() {
        val content = "Hello world\n\nThis is a test."
        val result = engine.split(content, SplitMode.NONE)

        assertEquals(1, result.size)
        assertEquals("", result[0].title)
        assertEquals(content, result[0].content)
        assertEquals(0, result[0].order)
    }

    @Test
    fun `split NONE mode with empty content returns single chunk`() {
        val content = ""
        val result = engine.split(content, SplitMode.NONE)

        assertEquals(1, result.size)
        assertEquals(0, result[0].order)
    }

    // ==================== SplitMode.EMPTY_LINES ====================

    @Test
    fun `split EMPTY_LINES with multiple paragraphs`() {
        val content = "Paragraph one.\n\n\n\nParagraph two.\n\n\n\nParagraph three."
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(3, result.size)
        assertTrue(result[0].content.contains("Paragraph one"))
        assertTrue(result[1].content.contains("Paragraph two"))
        assertTrue(result[2].content.contains("Paragraph three"))
    }

    @Test
    fun `split EMPTY_LINES with threshold of 3 requires three blank lines`() {
        val content = "Para one.\n\n\nPara two."
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 3)

        assertEquals(2, result.size)
        assertTrue(result[0].content.contains("Para one"))
        assertTrue(result[1].content.contains("Para two"))
    }

    @Test
    fun `split EMPTY_LINES with insufficient blank lines returns single chunk`() {
        val content = "Para one.\n\nPara two."
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 3)

        assertEquals(1, result.size)
    }

    @Test
    fun `split EMPTY_LINES with single paragraph returns single chunk`() {
        val content = "Just one paragraph with no blank lines."
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(1, result.size)
        assertTrue(result[0].content.contains("Just one paragraph"))
    }

    @Test
    fun `split EMPTY_LINES with empty content returns single chunk`() {
        val content = ""
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(1, result.size)
    }

    @Test
    fun `split EMPTY_LINES trims whitespace from chunks`() {
        val content = "  Paragraph one  \n\n\n\n  Paragraph two  "
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(2, result.size)
        assertEquals("Paragraph one", result[0].content.trim())
        assertEquals("Paragraph two", result[1].content.trim())
    }

    @Test
    fun `split EMPTY_LINES generates correct titles from content`() {
        val content = "Introduction to Machine Learning\n\n\n\nDeep Neural Networks\n\n\n\nNatural Language Processing"
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(3, result.size)
        assertTrue(result[0].title.startsWith("Introduction"))
        assertTrue(result[1].title.startsWith("Deep Neural"))
        assertTrue(result[2].title.startsWith("Natural Language"))
    }

    @Test
    fun `split EMPTY_LINES with threshold of 1 splits on every blank line`() {
        val content = "Para one.\n\nPara two."
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 1)

        assertEquals(2, result.size)
    }

    @Test
    fun `split EMPTY_LINES with many consecutive blank lines`() {
        val content = "Start\n\n\n\n\n\n\nEnd"
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(2, result.size)
    }

    @Test
    fun `split EMPTY_LINES with trailing newlines`() {
        val content = "Content.\n\n\n\n"
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(1, result.size)
    }

    @Test
    fun `split EMPTY_LINES with leading newlines`() {
        val content = "\n\n\n\nContent."
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(1, result.size)
    }

    @Test
    fun `split EMPTY_LINES with whitespace-only lines`() {
        val content = "Para one.\n   \n\t\n\nPara two."
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(2, result.size)
    }

    // ==================== SplitMode.CHAPTERS ====================

    @Test
    fun `split CHAPTERS with markdown headers`() {
        val content = "# Chapter One\n\nSome content.\n\n## Section A\n\nMore content.\n\n# Chapter Two\n\nFinal content."
        val result = engine.split(content, SplitMode.CHAPTERS)

        assertTrue(result.size >= 2)
        val titles = result.map { it.title }.joinToString(" ")
        assertTrue(titles.contains("Chapter One"))
        assertTrue(titles.contains("Chapter Two"))
    }

    @Test
    fun `split CHAPTERS with h2 headers`() {
        val content = "Intro text.\n\n## First Section\n\nSection content.\n\n## Second Section\n\nMore content."
        val result = engine.split(content, SplitMode.CHAPTERS)

        assertTrue(result.size >= 2)
    }

    @Test
    fun `split CHAPTERS with no headers returns single chunk`() {
        val content = "No headers here.\n\nJust regular text.\n\nAnother paragraph."
        val result = engine.split(content, SplitMode.CHAPTERS)

        assertEquals(1, result.size)
    }

    @Test
    fun `split CHAPTERS with Chinese chapter pattern`() {
        val content = "第一章 开始\n\nChapter content.\n\n第二章 发展\n\nMore content.\n\n第三章 结局\n\nEnd."
        val result = engine.split(content, SplitMode.CHAPTERS)

        assertTrue(result.size >= 2)
    }

    @Test
    fun `split CHAPTERS with mixed markdown and Chinese headers prefers markdown`() {
        val content = "# Part One\n\nContent.\n\n第二章 中文\n\nMore content."
        val result = engine.split(content, SplitMode.CHAPTERS)

        assertTrue(result.size >= 2)
    }

    @Test
    fun `split CHAPTERS with empty content returns single chunk`() {
        val content = ""
        val result = engine.split(content, SplitMode.CHAPTERS)

        assertEquals(1, result.size)
    }

    @Test
    fun `split CHAPTERS with only one header returns single chunk`() {
        val content = "# Only Header\n\nSome content here."
        val result = engine.split(content, SplitMode.CHAPTERS)

        assertEquals(1, result.size)
    }

    @Test
    fun `split CHAPTERS disables markdown and uses Chinese only`() {
        val content = "# Markdown header\n\nContent.\n\n## Another section\n\nMore."
        val result = engine.split(content, SplitMode.CHAPTERS, useMarkdownHeaders = false, useChineseChapterPattern = false)

        assertEquals(1, result.size)
    }

    @Test
    fun `split CHAPTERS with h3 headers does not split`() {
        val content = "Text\n\n### Not a split point\n\nMore text"
        val result = engine.split(content, SplitMode.CHAPTERS, useMarkdownHeaders = true)

        assertEquals(1, result.size)
    }

    // ==================== SplitMode.BOTH ====================

    @Test
    fun `split BOTH with markdown headers uses markdown`() {
        val content = "# Chapter One\n\nContent.\n\n# Chapter Two\n\nMore."
        val result = engine.split(content, SplitMode.BOTH)

        assertTrue(result.size >= 2)
        val titles = result.map { it.title }.joinToString(" ")
        assertTrue(titles.contains("Chapter One"))
    }

    @Test
    fun `split BOTH without headers falls back to empty lines`() {
        val content = "Paragraph one.\n\n\n\nParagraph two.\n\n\n\nParagraph three."
        val result = engine.split(content, SplitMode.BOTH, emptyLineThreshold = 2)

        assertTrue(result.size >= 2)
    }

    @Test
    fun `split BOTH with empty content returns single chunk`() {
        val content = ""
        val result = engine.split(content, SplitMode.BOTH)

        assertEquals(1, result.size)
    }

    // ==================== Deduplication ====================

    @Test
    fun `deduplicate removes repeated lines`() {
        val content = "Line one.\nLine one.\nLine one.\nLine two.\nLine two."
        val result = engine.split(content, SplitMode.NONE, deduplicate = true)

        assertEquals(1, result.size)
        val lines = result[0].content.lines()
        assertEquals(2, lines.filter { it.trim() == "Line one." }.size)
    }

    @Test
    fun `deduplicate preserves short lines below threshold`() {
        val content = "Hi\nHi\nHello\nHello"
        val result = engine.split(content, SplitMode.NONE, deduplicate = true)

        assertEquals(1, result.size)
        assertTrue(result[0].content.contains("Hi"))
    }

    @Test
    fun `deduplicate with empty content`() {
        val content = ""
        val result = engine.split(content, SplitMode.NONE, deduplicate = true)

        assertEquals(1, result.size)
    }

    @Test
    fun `deduplicate with all unique lines`() {
        val content = "Unique one.\nUnique two.\nUnique three."
        val result = engine.split(content, SplitMode.NONE, deduplicate = true)

        assertEquals(1, result.size)
        assertTrue(result[0].content.contains("Unique one"))
        assertTrue(result[0].content.contains("Unique two"))
        assertTrue(result[0].content.contains("Unique three"))
    }

    // ==================== Title Generation ====================

    @Test
    fun `split generates titles shorter than 30 chars when content is short`() {
        val content = "Short"
        val result = engine.split(content, SplitMode.NONE)

        assertEquals(1, result.size)
        assertTrue(result[0].title.length <= 30 || result[0].title.startsWith("第"))
    }

    @Test
    fun `split truncates long titles with ellipsis`() {
        val content = "A".repeat(50)
        val result = engine.split(content, SplitMode.NONE)

        assertEquals(1, result.size)
        assertTrue(result[0].title.endsWith("..."))
    }

    @Test
    fun `split generates ordinal title for empty content`() {
        val content = ""
        val result = engine.split(content, SplitMode.NONE)

        assertEquals(1, result.size)
        assertTrue(result[0].title.contains("第"))
    }

    // ==================== Edge Cases ====================

    @Test
    fun `split with very long content`() {
        val content = ("Long paragraph. ".repeat(1000)) + "\n\n\n\n" + ("Another long paragraph. ".repeat(1000))
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(2, result.size)
    }

    @Test
    fun `split with whitespace-only content`() {
        val content = "   \n\n   \n  \n   "
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(1, result.size)
    }

    @Test
    fun `split preserves content integrity`() {
        val original = "This is important content that should not be modified.\n\nSecond paragraph is also important."
        val result = engine.split(original, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        val combined = result.joinToString("\n\n") { it.content }
        assertTrue(combined.contains("important content"))
        assertTrue(combined.contains("Second paragraph"))
    }

    @Test
    fun `split with special characters and unicode`() {
        val content = "Chapter title with @#$%\n\nContent with unicode: 中文测试\n\nNext chapter\n\nMore."
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(2, result.size)
    }

    @Test
    fun `split with many paragraphs`() {
        val sb = StringBuilder()
        for (i in 1..50) {
            if (i > 1) sb.append("\n\n\n\n")
            sb.append("Paragraph $i")
        }
        val result = engine.split(sb.toString(), SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(50, result.size)
    }

    @Test
    fun `split with single blank line between paragraphs`() {
        val content = "Para one.\n\nPara two."
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(1, result.size)
    }

    @Test
    fun `split with tab characters as whitespace`() {
        val content = "Para one.\n\n\t\n\nPara two."
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(2, result.size)
    }

    @Test
    fun `split order values are sequential`() {
        val content = "A\n\n\n\nB\n\n\n\nC"
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(3, result.size)
        assertEquals(0, result[0].order)
        assertEquals(1, result[1].order)
        assertEquals(2, result[2].order)
    }

    @Test
    fun `split with Chinese text in EMPTY_LINES mode`() {
        val content = "第一段落\n\n\n\n第二段落"
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(2, result.size)
    }

    @Test
    fun `split with mixed languages`() {
        val content = "Chinese 第一章\n\n\n\nEnglish Chapter\n\n\n\nMixed 混合"
        val result = engine.split(content, SplitMode.EMPTY_LINES, emptyLineThreshold = 2)

        assertEquals(3, result.size)
    }

    @Test
    fun `split NONE mode with deduplicate enabled still returns single chunk`() {
        val content = "Repeated line.\nRepeated line.\nDifferent line."
        val result = engine.split(content, SplitMode.NONE, deduplicate = true)

        assertEquals(1, result.size)
    }
}
