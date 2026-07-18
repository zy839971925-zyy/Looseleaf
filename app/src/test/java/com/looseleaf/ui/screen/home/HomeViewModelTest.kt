package com.looseleaf.ui.screen.home

import com.looseleaf.data.repository.InMemoryContentStorage
import com.looseleaf.data.repository.InMemoryNotebookDao
import com.looseleaf.data.repository.InMemoryPageDao
import com.looseleaf.data.repository.InMemoryTagDao
import com.looseleaf.data.repository.NotebookRepository
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.domain.model.Notebook
import com.looseleaf.ui.component.OperationState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var notebookDao: InMemoryNotebookDao
    private lateinit var pageDao: InMemoryPageDao
    private lateinit var content: InMemoryContentStorage
    private lateinit var notebookRepository: NotebookRepository
    private lateinit var pageRepository: PageRepository
    private lateinit var viewModel: HomeViewModel
    private lateinit var notebook: Notebook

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
        viewModel = HomeViewModel(
            notebookRepository = notebookRepository,
            pageRepository = pageRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        content.close()
    }

    @Test
    fun `create notebook emits a success operation after repository completion`() = runTest(dispatcher) {
        viewModel.createNotebook("Projects")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.operation is OperationState.Succeeded<*>)
        assertEquals("Projects", viewModel.uiState.value.notebooks.single().name)
    }

    @Test
    fun `delete request keeps notebook until confirmation`() = runTest(dispatcher) {
        viewModel.createNotebook("Keep Me")
        advanceUntilIdle()
        notebook = viewModel.uiState.value.notebooks.single()

        viewModel.requestDelete(notebook)

        assertEquals(notebook, viewModel.uiState.value.contextNotebook)
        assertEquals(1, viewModel.uiState.value.notebooks.size)
    }

    @Test
    fun `delete confirmed removes notebook and clears context`() = runTest(dispatcher) {
        viewModel.createNotebook("Disposable")
        advanceUntilIdle()
        notebook = viewModel.uiState.value.notebooks.single()

        viewModel.requestDelete(notebook)
        viewModel.deleteConfirmed()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.notebooks.isEmpty())
        assertNull(viewModel.uiState.value.contextNotebook)
        assertTrue(viewModel.uiState.value.operation is OperationState.Succeeded<*>)
    }

    @Test
    fun `clear operation returns idle`() = runTest(dispatcher) {
        viewModel.createNotebook("Temp")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.operation is OperationState.Succeeded<*>)

        viewModel.clearOperation()

        assertTrue(viewModel.uiState.value.operation is OperationState.Idle)
    }

    @Test
    fun `rename updates notebook name`() = runTest(dispatcher) {
        viewModel.createNotebook("Old Name")
        advanceUntilIdle()
        notebook = viewModel.uiState.value.notebooks.single()

        viewModel.rename(notebook, "New Name")
        advanceUntilIdle()

        assertEquals("New Name", viewModel.uiState.value.notebooks.single().name)
        assertTrue(viewModel.uiState.value.operation is OperationState.Succeeded<*>)
    }
}
