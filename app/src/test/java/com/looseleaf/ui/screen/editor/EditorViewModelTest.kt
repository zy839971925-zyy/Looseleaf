package com.looseleaf.ui.screen.editor

import android.content.ContextWrapper
import com.looseleaf.data.dao.SettingDao
import com.looseleaf.data.entity.SettingEntity
import com.looseleaf.data.repository.InMemoryNotebookDao
import com.looseleaf.data.repository.InMemoryPageDao
import com.looseleaf.data.repository.InMemoryTagDao
import com.looseleaf.data.repository.NotebookRepository
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.data.repository.SettingRepository
import com.looseleaf.data.storage.FileStorageManager
import com.looseleaf.domain.model.AiAction
import com.looseleaf.domain.model.AiConfig
import com.looseleaf.domain.service.AiService
import com.looseleaf.domain.service.ChatMessage
import com.looseleaf.ui.screen.settings.SettingsViewModel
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
import org.junit.Assert.assertFalse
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
    private lateinit var settingRepository: SettingRepository
    private lateinit var settingDao: InMemorySettingDao
    private lateinit var fakeAi: FakeAiService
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
        settingDao = InMemorySettingDao()
        settingRepository = SettingRepository(settingDao)
        fakeAi = FakeAiService()
        val notebookId = runBlocking { notebookRepository.insertNotebook("Projects") }
        val page = runBlocking {
            pageRepository.createPage(notebookId = notebookId, title = "Note", content = "Note body")
        }
        pageId = page.id
        viewModel = EditorViewModel(
            pageRepository = pageRepository,
            settingRepository = settingRepository,
            aiService = fakeAi
        )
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

    @Test
    fun `ai action without api key surfaces config required`() = runTest(dispatcher) {
        advanceUntilIdle()
        viewModel.performAiAction(AiAction.POLISH)
        advanceUntilIdle()
        assertEquals(
            com.looseleaf.R.string.editor_ai_config_required,
            viewModel.uiState.value.userMessageResId
        )
        assertFalse(viewModel.uiState.value.isAiLoading)
        assertEquals("Note body", viewModel.uiState.value.content)
    }

    @Test
    fun `ai polish replaces content and persists`() = runTest(dispatcher) {
        advanceUntilIdle()
        settingDao.upsertSetting(SettingEntity(SettingsViewModel.KEY_AI_API_KEY, "sk-test"))
        fakeAi.actionResult = "Polished body"
        viewModel.performAiAction(AiAction.POLISH)
        advanceUntilIdle()
        assertEquals("Polished body", viewModel.uiState.value.content)
        assertEquals(SaveState.Saved, viewModel.uiState.value.saveState)
        assertEquals("Polished body", pageRepository.readContent(pageId))
        assertEquals(
            com.looseleaf.R.string.editor_ai_complete,
            viewModel.uiState.value.userMessageResId
        )
    }

    @Test
    fun `ai continue appends to content`() = runTest(dispatcher) {
        advanceUntilIdle()
        settingDao.upsertSetting(SettingEntity(SettingsViewModel.KEY_AI_API_KEY, "sk-test"))
        fakeAi.actionResult = "continued"
        viewModel.performAiAction(AiAction.CONTINUE)
        advanceUntilIdle()
        assertEquals("Note body\ncontinued", viewModel.uiState.value.content)
        assertEquals("Note body\ncontinued", pageRepository.readContent(pageId))
    }

    @Test
    fun `streaming ai action publishes chunks through editor ui state`() = runTest(dispatcher) {
        advanceUntilIdle()
        settingDao.upsertSetting(SettingEntity(SettingsViewModel.KEY_AI_API_KEY, "sk-test"))
        fakeAi.streamChunks = listOf("Polished ", "body")

        viewModel.performAiActionStreaming(AiAction.POLISH)
        advanceUntilIdle()

        assertEquals("Polished body", viewModel.uiState.value.aiStreamContent)
        assertFalse(viewModel.uiState.value.isAiLoading)
    }

    /** FileStorageManager double that can fail the next writeContent call on demand. */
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

    private class FakeAiService : AiService {
        var actionResult: String = "ai-result"
        var streamChunks: List<String> = emptyList()

        override suspend fun chat(
            config: AiConfig,
            messages: List<ChatMessage>,
            model: String
        ): String = actionResult

        override suspend fun chatStream(
            config: AiConfig,
            messages: List<ChatMessage>,
            onChunk: (String) -> Unit,
            model: String
        ): String {
            streamChunks.forEach(onChunk)
            return streamChunks.joinToString("")
        }

        override suspend fun listModels(config: AiConfig): List<String> = emptyList()

        override suspend fun embed(
            config: AiConfig,
            text: String,
            model: String
        ): FloatArray = FloatArray(0)

        override suspend fun embedBatch(
            config: AiConfig,
            texts: List<String>
        ): List<FloatArray> = emptyList()

        override suspend fun generateTitle(
            config: AiConfig,
            content: String,
            model: String
        ): String = "title"

        override suspend fun generateTags(
            config: AiConfig,
            content: String,
            count: Int,
            model: String
        ): List<String> = emptyList()

        override suspend fun aiAction(
            config: AiConfig,
            content: String,
            action: AiAction,
            model: String
        ): String = actionResult
    }

    private class InMemorySettingDao : SettingDao {
        private val settings = mutableMapOf<String, SettingEntity>()

        override suspend fun getSetting(key: String): SettingEntity? = settings[key]

        override suspend fun getAllSettings(): List<SettingEntity> = settings.values.toList()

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
