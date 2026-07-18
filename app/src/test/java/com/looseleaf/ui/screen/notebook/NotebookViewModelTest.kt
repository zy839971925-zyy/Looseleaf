package com.looseleaf.ui.screen.notebook

import com.looseleaf.data.repository.InMemoryContentStorage
import com.looseleaf.data.repository.InMemoryNotebookDao
import com.looseleaf.data.repository.InMemoryPageDao
import com.looseleaf.data.repository.InMemoryTagDao
import com.looseleaf.data.repository.NotebookRepository
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.ui.component.OperationState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotebookViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var notebookDao: InMemoryNotebookDao
    private lateinit var pageDao: InMemoryPageDao
    private lateinit var content: InMemoryContentStorage
    private lateinit var notebookRepository: NotebookRepository
    private lateinit var pageRepository: PageRepository
    private lateinit var viewModel: NotebookViewModel
    private var notebookId: Long = -1L

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        notebookDao = InMemoryNotebookDao()
        pageDao = InMemoryPageDao()
        content = InMemoryContentStorage()
        notebookRepository = NotebookRepository(notebookDao)
        pageRepository = PageRepository(
            pageDao = pageDao,
            tagDao = InMemoryTagDao(),
            fileStorage = content.fileStorage,
            notebookRepository = notebookRepository
        )
        notebookId = runBlocking { notebookRepository.insertNotebook("Projects") }
        viewModel = NotebookViewModel(
            pageRepository = pageRepository,
            notebookRepository = notebookRepository
        )
        viewModel.initialize(notebookId)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        content.close()
    }

    @Test
    fun `creating a blank page publishes it and returns its id`() = runTest(dispatcher) {
        advanceUntilIdle()
        val pageId = viewModel.createBlankPage()
        advanceUntilIdle()
        assertEquals(pageId, viewModel.uiState.value.pages.single().id)
        assertEquals(1, viewModel.uiState.value.notebook?.pageCount)
    }

    @Test
    fun `delete page removes it and refreshes notebook page count`() = runTest(dispatcher) {
        advanceUntilIdle()
        val pageId = viewModel.createBlankPage()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.pages.size)

        viewModel.deletePage(pageId)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.pages.isEmpty())
        assertEquals(0, viewModel.uiState.value.notebook?.pageCount)
        assertTrue(viewModel.uiState.value.operation is OperationState.Succeeded<*>)
    }

    @Test
    fun `clear operation returns idle`() = runTest(dispatcher) {
        advanceUntilIdle()
        val pageId = viewModel.createBlankPage()
        advanceUntilIdle()
        viewModel.deletePage(pageId)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.operation is OperationState.Succeeded<*>)

        viewModel.clearOperation()

        assertTrue(viewModel.uiState.value.operation is OperationState.Idle)
    }

    @Test
    fun `import requested marks import pending`() = runTest(dispatcher) {
        advanceUntilIdle()
        viewModel.importRequested()
        assertTrue(viewModel.uiState.value.importPending)
        viewModel.consumeImportRequest()
        assertFalse(viewModel.uiState.value.importPending)
    }
}
