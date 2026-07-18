package com.looseleaf.data.repository

import com.looseleaf.data.storage.FileStorageManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageRepositoryTest {
    private val content = InMemoryContentStorage()
    private val pageRepository = PageRepository(
        pageDao = InMemoryPageDao(),
        tagDao = InMemoryTagDao(),
        fileStorage = content.fileStorage
    )

    @After
    fun cleanUp() = content.close()

    @Test
    fun `searching a body-only term returns a normalized content snippet`() = runTest {
        val page = pageRepository.createPage(1L, "Untitled", "A unique\n\nbody phrase")

        val result = pageRepository.search("unique body", null).first()

        assertEquals(page.id, result.single().page.id)
        assertTrue(result.single().snippet.contains("unique body", ignoreCase = true))
        assertEquals("a unique body phrase", result.single().snippet)
    }

    @Test
    fun `search matches title tag and body within notebook scope`() = runTest {
        val scopedTitlePage = pageRepository.createPage(1L, "Quarterly Plan", "unrelated")
        val scopedTagPage = pageRepository.createPage(1L, "Untitled", "unrelated")
        val scopedBodyPage = pageRepository.createPage(1L, "Untitled", "contains body marker")
        val otherNotebookPage = pageRepository.createPage(2L, "Quarterly Plan", "contains body marker")
        pageRepository.addTag(scopedTagPage.id, "project marker")

        assertEquals(scopedTitlePage.id, pageRepository.search("quarterly", 1L).first().single().page.id)
        assertEquals(scopedTagPage.id, pageRepository.search("project marker", 1L).first().single().page.id)
        assertEquals(scopedBodyPage.id, pageRepository.search("body marker", 1L).first().single().page.id)
        assertTrue(pageRepository.search("quarterly", 1L).first().none { it.page.id == otherNotebookPage.id })
    }

    @Test
    fun `stored content snippet is normalized and limited to 160 characters`() = runTest {
        val content = ("prefix\n\n" + "x".repeat(200) + " NEEDLE " + "y".repeat(200)).repeat(2)
        pageRepository.createPage(1L, "Untitled", content)

        val snippet = pageRepository.search("needle", null).first().single().snippet

        assertEquals(160, snippet.length)
        assertTrue(snippet.contains("needle"))
        assertTrue(snippet.none { it.isWhitespace() && it != ' ' })
    }
}
