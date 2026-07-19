package com.looseleaf.ui.screen.import

import com.looseleaf.data.dao.SettingDao
import com.looseleaf.data.entity.SettingEntity
import com.looseleaf.data.repository.InMemoryContentStorage
import com.looseleaf.data.repository.InMemoryNotebookDao
import com.looseleaf.data.repository.InMemoryPageDao
import com.looseleaf.data.repository.InMemoryTagDao
import com.looseleaf.data.repository.NotebookRepository
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.data.repository.SettingRepository
import com.looseleaf.domain.model.SplitMode
import com.looseleaf.domain.service.ContentImportEngine
import com.looseleaf.domain.service.ImportChunk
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ImportViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var notebookDao: InMemoryNotebookDao
    private lateinit var pageDao: InMemoryPageDao
    private lateinit var content: InMemoryContentStorage
    private lateinit var notebookRepository: NotebookRepository
    private lateinit var pageRepository: PageRepository
    private lateinit var importer: FailCapableImportEngine
    private lateinit var viewModel: ImportViewModel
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
        importer = FailCapableImportEngine()
        viewModel = ImportViewModel(
            pageRepository = pageRepository,
            notebookRepository = notebookRepository,
            importEngine = importer,
            settingRepository = SettingRepository(InMemorySettingDao()),
            aiService = com.looseleaf.domain.service.DeepSeekAiService()
        )
        viewModel.initialize(notebookId = notebookId, notebookName = "Projects")
        // Brief success case expects two pages from blank-line-separated paragraphs.
        viewModel.setSplitMode(SplitMode.EMPTY_LINES)
        viewModel.setEmptyLineThreshold(1)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        content.close()
    }

    @Test
    fun `text import reports the actual imported count after work completes`() = runTest(dispatcher) {
        viewModel.importText("Ideas", "One\n\nTwo")
        assertTrue(viewModel.uiState.value.operation is OperationState.Running)
        advanceUntilIdle()
        assertEquals(
            2,
            (viewModel.uiState.value.operation as OperationState.Succeeded).value.importedCount
        )
    }

    @Test
    fun `parse failure reports recoverable failure instead of success`() = runTest(dispatcher) {
        importer.throwOnImport = IllegalArgumentException()
        viewModel.importText("Bad", "content")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.operation is OperationState.Failed)
    }

    @Test
    fun `failed file import keeps staged temp file for retry`() = runTest(dispatcher) {
        val staged = createTempFile(prefix = "import_", suffix = "_retry")
        staged.writeText("retryable body")
        importer.throwOnImport = IllegalArgumentException("parse boom")

        viewModel.importFile(staged)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.operation is OperationState.Failed)
        assertTrue("staged temp must remain readable for retry", staged.exists())

        importer.throwOnImport = null
        viewModel.importFile(staged)
        advanceUntilIdle()

        assertEquals(
            1,
            (viewModel.uiState.value.operation as OperationState.Succeeded).value.importedCount
        )
        assertTrue("successful import may delete staged temp", !staged.exists())
    }

    /**
     * ContentImportEngine double that can throw on demand for recoverable failure tests.
     */
    private class FailCapableImportEngine : ContentImportEngine() {
        var throwOnImport: Exception? = null

        override fun importFromClipboard(
            content: String,
            source: com.looseleaf.domain.model.ImportSource
        ): List<ImportChunk> {
            throwOnImport?.let { throw it }
            return super.importFromClipboard(content, source)
        }

        override fun importDirectInput(content: String, title: String): List<ImportChunk> {
            throwOnImport?.let { throw it }
            return super.importDirectInput(content, title)
        }

        override suspend fun importFromFile(
            file: java.io.File,
            notebookId: Long,
            onProgress: (Float) -> Unit
        ): List<ImportChunk> {
            throwOnImport?.let { throw it }
            return super.importFromFile(file, notebookId, onProgress)
        }

        override fun importAndSplit(
            content: String,
            mode: SplitMode,
            emptyLineThreshold: Int,
            useMarkdownHeaders: Boolean,
            useChineseChapterPattern: Boolean,
            deduplicate: Boolean
        ): List<ImportChunk> {
            throwOnImport?.let { throw it }
            return super.importAndSplit(
                content = content,
                mode = mode,
                emptyLineThreshold = emptyLineThreshold,
                useMarkdownHeaders = useMarkdownHeaders,
                useChineseChapterPattern = useChineseChapterPattern,
                deduplicate = deduplicate
            )
        }
    }

    private class InMemorySettingDao : SettingDao {
        private val settings = mutableMapOf<String, SettingEntity>()

        override suspend fun getSetting(key: String): SettingEntity? = settings[key]

        override suspend fun getAllSettings(): List<SettingEntity> =
            settings.values.toList()

        override suspend fun upsertSetting(setting: SettingEntity) {
            settings[setting.key] = setting
        }

        override suspend fun deleteSetting(key: String) {
            settings.remove(key)
        }

        override suspend fun clearAllSettings() {
            settings.clear()
        }
    }
}
