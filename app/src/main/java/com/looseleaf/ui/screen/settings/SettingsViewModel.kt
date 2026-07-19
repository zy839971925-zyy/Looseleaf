package com.looseleaf.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.repository.SettingRepository
import com.looseleaf.domain.model.AiConfig
import com.looseleaf.domain.model.DarkMode
import com.looseleaf.domain.service.AiService
import com.looseleaf.domain.service.DeepSeekAiService
import com.looseleaf.ui.theme.DarkModePreference
import com.looseleaf.ui.theme.FontSizePreference
import com.looseleaf.ui.theme.ReducedMotionPreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Visibility of the API connectivity result shown in the settings screen.
 */
enum class AiConnectivityStatus { IDLE, TESTING, SUCCESS, ERROR }

/** Shared AI defaults used by settings, editor, and chat. */
object AiSettingsDefaults {
    const val BASE_URL = "https://api.deepseek.com/v1"
    const val MODEL = "deepseek-v4-flash"
    val MODELS = listOf("deepseek-v4-flash", "deepseek-v4-pro")
}

/**
 * Appearance + AI settings for the rebuilt UI.
 * AI keys match [com.looseleaf.ui.screen.ai_chat.AiChatViewModel] and editor actions.
 */
data class SettingsUiState(
    val themeMode: DarkMode = DarkMode.AUTO,
    val fontSize: Float = 16f,
    val reducedMotion: Boolean = false,
    val aiApiKey: String = "",
    val aiBaseUrl: String = AiSettingsDefaults.BASE_URL,
    val aiModel: String = AiSettingsDefaults.MODEL,
    val availableAiModels: List<String> = emptyList(),
    val aiConnectivityStatus: AiConnectivityStatus = AiConnectivityStatus.IDLE,
    val aiConnectivityError: String? = null
) {
    val isAiConfigured: Boolean
        get() = aiApiKey.isNotBlank()
}

class SettingsViewModel(
    private val settingRepository: SettingRepository,
    private val aiService: AiService? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            val themeMode = loadThemeMode()
            val fontSize = settingRepository.getInt(KEY_FONT_SIZE, 16).toFloat()
            val reducedMotion = settingRepository.getBoolean(KEY_REDUCED_MOTION, false)
            val aiApiKey = settingRepository.getString(KEY_AI_API_KEY, "")
            val aiBaseUrl = settingRepository.getString(KEY_AI_BASE_URL, DEFAULT_AI_BASE_URL)
                .ifBlank { DEFAULT_AI_BASE_URL }
            val aiModel = settingRepository.getString(KEY_AI_MODEL, DEFAULT_AI_MODEL)
                .ifBlank { DEFAULT_AI_MODEL }

            _uiState.value = SettingsUiState(
                themeMode = themeMode,
                fontSize = fontSize,
                reducedMotion = reducedMotion,
                aiApiKey = aiApiKey,
                aiBaseUrl = aiBaseUrl,
                aiModel = aiModel
            )
            publishTheme(themeMode)
            ReducedMotionPreference.setReducedMotion(reducedMotion)
            FontSizePreference.setFontSizeSp(fontSize)
        }
    }

    private suspend fun loadThemeMode(): DarkMode {
        val stored = settingRepository.getString(KEY_THEME_MODE, "")
        if (stored.isNotBlank()) {
            return runCatching { DarkMode.valueOf(stored) }.getOrDefault(DarkMode.AUTO)
        }
        // Migrate legacy dark_mode boolean: true → DARK, false → AUTO (previous follow-system).
        return if (settingRepository.getBoolean(KEY_LEGACY_DARK_MODE, false)) {
            DarkMode.DARK
        } else {
            DarkMode.AUTO
        }
    }

    fun setThemeMode(mode: DarkMode) {
        viewModelScope.launch {
            settingRepository.setString(KEY_THEME_MODE, mode.name)
            _uiState.update { it.copy(themeMode = mode) }
            publishTheme(mode)
        }
    }

    fun setFontSize(size: Float) {
        viewModelScope.launch {
            val clamped = size.coerceIn(12f, 28f)
            settingRepository.setInt(KEY_FONT_SIZE, clamped.toInt())
            _uiState.update { it.copy(fontSize = clamped) }
            FontSizePreference.setFontSizeSp(clamped)
        }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch {
            settingRepository.setBoolean(KEY_REDUCED_MOTION, enabled)
            _uiState.update { it.copy(reducedMotion = enabled) }
            ReducedMotionPreference.setReducedMotion(enabled)
        }
    }

    fun setAiApiKey(value: String) {
        viewModelScope.launch {
            settingRepository.setString(KEY_AI_API_KEY, value)
            _uiState.update { it.copy(aiApiKey = value) }
        }
    }

    fun setAiBaseUrl(value: String) {
        viewModelScope.launch {
            val normalized = value.ifBlank { DEFAULT_AI_BASE_URL }
            settingRepository.setString(KEY_AI_BASE_URL, normalized)
            _uiState.update { it.copy(aiBaseUrl = normalized) }
        }
    }

    fun setAiModel(value: String) {
        viewModelScope.launch {
            val normalized = value.ifBlank { DEFAULT_AI_MODEL }
            settingRepository.setString(KEY_AI_MODEL, normalized)
            _uiState.update { it.copy(aiModel = normalized) }
        }
    }

    /**
     * Tests AI API connectivity by calling GET [AiService.listModels].
     * On success, populates [SettingsUiState.availableAiModels] and auto-selects the
     * first model in the list when the current model was the hardcoded default.
     */
    fun testAiConnectivity() {
        val svc = aiService ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(aiConnectivityStatus = AiConnectivityStatus.TESTING, aiConnectivityError = null)
            }
            try {
                val config = buildAiConfig()
                val models = svc.listModels(config)
                val current = _uiState.value.aiModel
                val updatedModel = if (current == AiSettingsDefaults.MODEL && models.isNotEmpty()) {
                    models.first()
                } else {
                    current
                }
                settingRepository.setString(KEY_AI_MODEL, updatedModel)
                _uiState.update {
                    it.copy(
                        aiConnectivityStatus = AiConnectivityStatus.SUCCESS,
                        availableAiModels = models,
                        aiModel = updatedModel
                    )
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _uiState.update {
                    it.copy(
                        aiConnectivityStatus = AiConnectivityStatus.ERROR,
                        aiConnectivityError = e.message ?: "unknown error"
                    )
                }
            }
        }
    }

    fun clearAiConnectivity() {
        _uiState.update {
            it.copy(aiConnectivityStatus = AiConnectivityStatus.IDLE, aiConnectivityError = null)
        }
    }

    private fun buildAiConfig(): AiConfig {
        val state = _uiState.value
        val baseUrl = state.aiBaseUrl.ifBlank { DEFAULT_AI_BASE_URL }
        return AiConfig(apiKey = state.aiApiKey, baseUrl = baseUrl)
    }

    private fun publishTheme(mode: DarkMode) {
        DarkModePreference.setForcedDarkMode(
            when (mode) {
                DarkMode.DARK -> true
                DarkMode.LIGHT -> false
                DarkMode.AUTO -> null
            }
        )
    }

    companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_LEGACY_DARK_MODE = "dark_mode"
        const val KEY_FONT_SIZE = "font_size"
        const val KEY_REDUCED_MOTION = "reduced_motion"
        const val KEY_AI_API_KEY = "ai_api_key"
        const val KEY_AI_BASE_URL = "ai_base_url"
        const val KEY_AI_MODEL = "ai_model"
        const val DEFAULT_AI_BASE_URL = AiSettingsDefaults.BASE_URL
        const val DEFAULT_AI_MODEL = AiSettingsDefaults.MODEL

        fun createFactory(database: AppDatabase): Factory = Factory(database)
    }

    class Factory(
        private val database: AppDatabase
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val settingRepo = SettingRepository(database.settingDao())
            return SettingsViewModel(settingRepo, DeepSeekAiService()) as T
        }
    }
}
