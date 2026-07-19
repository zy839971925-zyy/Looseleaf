package com.looseleaf.ui.screen.search

import com.looseleaf.data.repository.InMemoryContentStorage
import com.looseleaf.data.repository.InMemoryNotebookDao
import com.looseleaf.data.repository.InMemoryPageDao
import com.looseleaf.data.repository.InMemoryTagDao
import com.looseleaf.data.repository.NotebookRepository
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.data.repository.PageSearchResult
import com.looseleaf.data.storage.FileStorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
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

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var content: InMemoryContentStorage
    private lateinit var repository: RecordingPageRepository
    private lateinit var historyStore: FakeSearchHistoryStore
    private lateinit var viewModel: SearchViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        content = InMemoryContentStorage()
        val notebookRepository = NotebookRepository(InMemoryNotebookDao())
        repository = RecordingPageRepository(
            pageDao = InMemoryPageDao(),
            tagDao = InMemoryTagDao(),
            fileStorage = content.fileStorage,
            notebookRepository = notebookRepository
        )
        historyStore = FakeSearchHistoryStore(listOf("previous query"))
        viewModel = SearchViewModel(
            pageRepository = repository,
            notebookRepository = notebookRepository,
            notebookId = null,
            searchHistoryStore = historyStore
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        content.close()
    }

    @Test
    fun `one character query shows guidance without repository request`() = runTest(dispatcher) {
        viewModel.onQueryChanged("a")
        advanceUntilIdle()

        assertEquals(SearchStatus.MinimumQueryLength, viewModel.uiState.value.status)
        assertEquals(0, repository.searchCalls)
    }

    @Test
    fun `new query cancels old query result`() = runTest(dispatcher) {
        runBlocking {
            repository.createPage(1L, "Older Title", "body about older topic")
            repository.createPage(1L, "Latest Title", "body about latest topic")
        }
        repository.delayForQuery["older"] = 5_000L
        repository.delayForQuery["latest"] = 0L

        // Start the slow query, then replace it mid-flight so flatMapLatest wins.
        viewModel.onQueryChanged("older")
        advanceTimeBy(250)
        viewModel.onQueryChanged("latest")
        advanceTimeBy(250)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.results.isNotEmpty())
        assertTrue(viewModel.uiState.value.results.all { it.snippet.contains("latest") })
        assertTrue(viewModel.uiState.value.results.none { it.snippet.contains("older") })
    }

    @Test
    fun `two character query searches body content after debounce`() = runTest(dispatcher) {
        runBlocking {
            repository.createPage(1L, "Untitled", "a unique body phrase")
        }

        viewModel.onQueryChanged("un")
        advanceTimeBy(249)
        assertEquals(0, repository.searchCalls)

        advanceTimeBy(1)
        advanceUntilIdle()

        assertEquals(1, repository.searchCalls)
        assertEquals(SearchStatus.Success, viewModel.uiState.value.status)
        assertTrue(
            viewModel.uiState.value.results.any {
                it.snippet.contains("unique body", ignoreCase = true)
            }
        )
    }

    @Test
    fun `clear resets to idle without repository request`() = runTest(dispatcher) {
        runBlocking {
            repository.createPage(1L, "Note", "searchable body")
        }
        viewModel.onQueryChanged("searchable")
        advanceTimeBy(250)
        advanceUntilIdle()
        assertTrue(repository.searchCalls > 0)
        val callsAfterSearch = repository.searchCalls

        viewModel.clear()
        advanceUntilIdle()

        assertEquals("", viewModel.uiState.value.query)
        assertEquals(SearchStatus.Idle, viewModel.uiState.value.status)
        assertTrue(viewModel.uiState.value.results.isEmpty())
        assertEquals(callsAfterSearch, repository.searchCalls)
    }

    @Test
    fun `loads and records recent search queries`() = runTest(dispatcher) {
        advanceUntilIdle()
        assertEquals(listOf("previous query"), viewModel.uiState.value.recentQueries)

        viewModel.onQueryChanged("latest query")
        advanceTimeBy(SearchViewModel.SEARCH_DEBOUNCE_MS)
        advanceUntilIdle()

        assertEquals("latest query", historyStore.queries.first())
        assertEquals("latest query", viewModel.uiState.value.recentQueries.first())
    }

    private class FakeSearchHistoryStore(initialQueries: List<String>) : SearchHistoryStore {
        var queries = initialQueries
            private set

        override fun read(): List<String> = queries

        override fun record(query: String): List<String> {
            queries = (listOf(query) + queries.filterNot { it.equals(query, ignoreCase = true) })
                .take(10)
            return queries
        }
    }

    /**
     * PageRepository double that counts [search] invocations and can delay specific queries
     * so cancellation / latest-wins can be proven under the test dispatcher.
     */
    private class RecordingPageRepository(
        pageDao: InMemoryPageDao,
        tagDao: InMemoryTagDao,
        fileStorage: FileStorageManager,
        notebookRepository: NotebookRepository
    ) : PageRepository(pageDao, tagDao, fileStorage, notebookRepository) {
        var searchCalls: Int = 0
            private set
        val delayForQuery: MutableMap<String, Long> = mutableMapOf()

        override fun search(query: String, notebookId: Long?): Flow<List<PageSearchResult>> = flow {
            searchCalls++
            val waitMs = delayForQuery[query.trim().lowercase()] ?: 0L
            if (waitMs > 0L) {
                delay(waitMs)
            }
            // Re-run base matching without double-counting: call through a one-shot collect of super.
            val results = mutableListOf<PageSearchResult>()
            super.search(query, notebookId).collect { results.addAll(it) }
            emit(results)
        }
    }
}
