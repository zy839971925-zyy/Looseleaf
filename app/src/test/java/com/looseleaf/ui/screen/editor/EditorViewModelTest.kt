package com.looseleaf.ui.screen.editor

import android.content.ContextWrapper
import com.looseleaf.data.repository.InMemoryNotebookDao
import com.looseleaf.data.repository.InMemoryPageDao
import com.looseleaf.data.repository.InMemoryTagDao
import com.looseleaf.data.repository.NotebookRepository
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.data.storage.FileStorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var pageDao: InMemoryPageDao
    private lateinit var contentDir: File
    private lateinit var fileStorage: FailNextWriteFileStorage
    private lateinit var pageRepository: PageRepository
    private lateinit var viewModel: EditorViewModel
    private var pageId: Long = -1L

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        pageDao = InMemoryPageDao()
        contentDir = createTempDir(prefix = "looseleaf-editor-")
        fileStorage = FailNextWriteFileStorage(contentDir)
        val notebookDao = InMemoryNotebookDao()
        val notebookRepository = NotebookRepository(notebookDao)
        pageRepository = PageRepository(
            pageDao = pageDao,
            tagDao = InMemoryTagDao(),
            fileStorage = fileStorage,
            notebookRepository = notebookRepository
        )
        val notebookId = runBlocking { notebookRepository.insertNotebook("Projects") }
        val page = runBlocking {
            pageRepository.createPage(notebookId = notebookId, title = "Note", content = "Note body")
        }
        pageId = page.id
        viewModel = EditorViewModel(pageRepository = pageRepository)
        viewModel.initialize(pageId)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        contentDir.deleteRecursively()
    }

    @Test
    fun `content change becomes saved after debounce`() = runTest(dispatcher) {
        advanceUntilIdle()
        viewModel.onContentChanged("Updated note")
        assertEquals(SaveState.Editing, viewModel.uiState.value.saveState)
        advanceTimeBy(600)
        advanceUntilIdle()
        assertEquals(SaveState.Saved, viewModel.uiState.value.saveState)
        assertEquals("Updated note", pageRepository.readContent(pageId))
    }

    @Test
    fun `failed save retains text and exposes retry state`() = runTest(dispatcher) {
        advanceUntilIdle()
        fileStorage.failNextWrite = true
        viewModel.onContentChanged("Do not lose me")
        advanceTimeBy(600)
        advanceUntilIdle()
        val failed = viewModel.uiState.value.saveState
        assertTrue(failed is SaveState.Failed)
        assertEquals(
            com.looseleaf.R.string.editor_save_failed,
            (failed as SaveState.Failed).messageResId
        )
        assertEquals("Do not lose me", viewModel.uiState.value.content)
    }

    @Test
    fun `retrySave succeeds after a prior failure`() = runTest(dispatcher) {
        advanceUntilIdle()
        fileStorage.failNextWrite = true
        viewModel.onContentChanged("Retry me")
        advanceTimeBy(600)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.saveState is SaveState.Failed)

        fileStorage.failNextWrite = false
        viewModel.retrySave()
        advanceUntilIdle()

        assertEquals(SaveState.Saved, viewModel.uiState.value.saveState)
        assertEquals("Retry me", pageRepository.readContent(pageId))
    }

    @Test
    fun `flushSave writes pending content immediately`() = runTest(dispatcher) {
        advanceUntilIdle()
        viewModel.onContentChanged("Flushed note")
        assertEquals(SaveState.Editing, viewModel.uiState.value.saveState)

        viewModel.flushSave()
        advanceUntilIdle()

        assertEquals(SaveState.Saved, viewModel.uiState.value.saveState)
        assertEquals("Flushed note", pageRepository.readContent(pageId))
    }

    /**
     * FileStorageManager double that can fail the next writeContent call on demand.
     */
    private class FailNextWriteFileStorage(
        directory: File
    ) : FileStorageManager(object : ContextWrapper(null) {
        override fun getFilesDir(): File = directory
    }) {
        var failNextWrite: Boolean = false

        override fun writeContent(fileName: String, content: String) {
            if (failNextWrite) {
                failNextWrite = false
                throw IllegalStateException("Simulated write failure")
            }
            super.writeContent(fileName, content)
        }
    }
}
