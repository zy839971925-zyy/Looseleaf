package com.looseleaf.ui.screen.settings

import com.looseleaf.data.dao.SettingDao
import com.looseleaf.data.entity.SettingEntity
import com.looseleaf.data.repository.SettingRepository
import com.looseleaf.domain.model.DarkMode
import com.looseleaf.ui.theme.DarkModePreference
import com.looseleaf.ui.theme.FontSizePreference
import com.looseleaf.ui.theme.ReducedMotionPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
class SettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var dao: InMemorySettingDao
    private lateinit var repository: SettingRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        dao = InMemorySettingDao()
        repository = SettingRepository(dao)
        DarkModePreference.setForcedDarkMode(null)
        ReducedMotionPreference.setReducedMotion(false)
        FontSizePreference.setFontSizeSp(16f)
        viewModel = SettingsViewModel(settingRepository = repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        DarkModePreference.setForcedDarkMode(null)
        ReducedMotionPreference.setReducedMotion(false)
        FontSizePreference.setFontSizeSp(16f)
    }

    @Test
    fun `reduced motion preference is persisted`() = runTest(dispatcher) {
        viewModel.setReducedMotion(true)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.reducedMotion)
        assertEquals("true", dao.getSetting("reduced_motion")?.value)
        assertTrue(ReducedMotionPreference.reducedMotion.first())
    }

    @Test
    fun `theme mode dark is persisted and shared`() = runTest(dispatcher) {
        viewModel.setThemeMode(DarkMode.DARK)
        advanceUntilIdle()
        assertEquals(DarkMode.DARK, viewModel.uiState.value.themeMode)
        assertEquals(true, DarkModePreference.forcedDarkMode.first())
        assertEquals("DARK", dao.getSetting("theme_mode")?.value)
    }

    @Test
    fun `theme mode light maps to forced light`() = runTest(dispatcher) {
        viewModel.setThemeMode(DarkMode.LIGHT)
        advanceUntilIdle()
        assertEquals(DarkMode.LIGHT, viewModel.uiState.value.themeMode)
        assertEquals(false, DarkModePreference.forcedDarkMode.first())
    }

    @Test
    fun `theme mode auto follows system`() = runTest(dispatcher) {
        viewModel.setThemeMode(DarkMode.DARK)
        advanceUntilIdle()
        viewModel.setThemeMode(DarkMode.AUTO)
        advanceUntilIdle()
        assertEquals(DarkMode.AUTO, viewModel.uiState.value.themeMode)
        assertEquals(null, DarkModePreference.forcedDarkMode.first())
    }

    @Test
    fun `font size is persisted`() = runTest(dispatcher) {
        viewModel.setFontSize(18f)
        advanceUntilIdle()
        assertEquals(18f, viewModel.uiState.value.fontSize)
        assertEquals("18", dao.getSetting("font_size")?.value)
        assertEquals(18f, FontSizePreference.fontSizeSp.first())
    }

    @Test
    fun `loads reduced motion from repository on init`() = runTest(dispatcher) {
        dao.upsertSetting(SettingEntity("reduced_motion", "true"))
        dao.upsertSetting(SettingEntity("theme_mode", "LIGHT"))
        dao.upsertSetting(SettingEntity("font_size", "20"))
        val reloaded = SettingsViewModel(settingRepository = SettingRepository(dao))
        advanceUntilIdle()
        assertTrue(reloaded.uiState.value.reducedMotion)
        assertEquals(DarkMode.LIGHT, reloaded.uiState.value.themeMode)
        assertEquals(20f, reloaded.uiState.value.fontSize)
        assertTrue(ReducedMotionPreference.reducedMotion.first())
        assertEquals(false, DarkModePreference.forcedDarkMode.first())
        assertEquals(20f, FontSizePreference.fontSizeSp.first())
    }

    @Test
    fun `ai api key is persisted`() = runTest(dispatcher) {
        viewModel.setAiApiKey("sk-test-key")
        advanceUntilIdle()
        assertEquals("sk-test-key", viewModel.uiState.value.aiApiKey)
        assertTrue(viewModel.uiState.value.isAiConfigured)
        assertEquals("sk-test-key", dao.getSetting(SettingsViewModel.KEY_AI_API_KEY)?.value)
    }

    @Test
    fun `ai base url and model are persisted`() = runTest(dispatcher) {
        viewModel.setAiBaseUrl("https://example.com/v1")
        viewModel.setAiModel("custom-model")
        advanceUntilIdle()
        assertEquals("https://example.com/v1", viewModel.uiState.value.aiBaseUrl)
        assertEquals("custom-model", viewModel.uiState.value.aiModel)
        assertEquals(
            "https://example.com/v1",
            dao.getSetting(SettingsViewModel.KEY_AI_BASE_URL)?.value
        )
        assertEquals("custom-model", dao.getSetting(SettingsViewModel.KEY_AI_MODEL)?.value)
    }

    @Test
    fun `loads ai settings from repository on init`() = runTest(dispatcher) {
        dao.upsertSetting(SettingEntity(SettingsViewModel.KEY_AI_API_KEY, "sk-loaded"))
        dao.upsertSetting(SettingEntity(SettingsViewModel.KEY_AI_BASE_URL, "https://loaded/v1"))
        dao.upsertSetting(SettingEntity(SettingsViewModel.KEY_AI_MODEL, "loaded-model"))
        val reloaded = SettingsViewModel(settingRepository = SettingRepository(dao))
        advanceUntilIdle()
        assertEquals("sk-loaded", reloaded.uiState.value.aiApiKey)
        assertEquals("https://loaded/v1", reloaded.uiState.value.aiBaseUrl)
        assertEquals("loaded-model", reloaded.uiState.value.aiModel)
        assertTrue(reloaded.uiState.value.isAiConfigured)
    }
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
