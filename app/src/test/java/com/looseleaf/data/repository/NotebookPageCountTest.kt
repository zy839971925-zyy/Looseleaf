package com.looseleaf.data.repository

import com.looseleaf.data.dao.NotebookDao
import com.looseleaf.data.dao.PageDao
import com.looseleaf.data.dao.TagDao
import com.looseleaf.data.entity.NotebookEntity
import com.looseleaf.data.entity.PageEntity
import com.looseleaf.data.entity.TagEntity
import com.looseleaf.data.storage.FileStorageManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class NotebookPageCountTest {
    private val notebookDao = InMemoryNotebookDao()
    private val pageDao = InMemoryPageDao()
    private val content = InMemoryContentStorage()
    private val notebookRepository = NotebookRepository(notebookDao)
    private val pageRepository = PageRepository(
        pageDao = pageDao,
        tagDao = InMemoryTagDao(),
        fileStorage = content.fileStorage,
        notebookRepository = notebookRepository
    )

    @After
    fun cleanUp() = content.close()

    @Test
    fun `creating and deleting a page refreshes its notebook page count`() = runTest {
        val notebookId = notebookRepository.insertNotebook("Work")
        val page = pageRepository.createPage(notebookId, "Plan", "first body")

        assertEquals(1, notebookRepository.getNotebookById(notebookId)?.pageCount)

        pageRepository.deletePage(page.id)

        assertEquals(0, notebookRepository.getNotebookById(notebookId)?.pageCount)
    }

    @Test
    fun `batch importing pages refreshes its notebook page count`() = runTest {
        val notebookId = notebookRepository.insertNotebook("Imported")

        pageRepository.batchInsertPages(
            notebookId,
            listOf("First" to "first body", "Second" to "second body")
        )

        assertEquals(2, notebookRepository.getNotebookById(notebookId)?.pageCount)
    }
}
