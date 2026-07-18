package com.looseleaf.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.repository.SettingRepository
import com.looseleaf.domain.model.DarkMode
import com.looseleaf.ui.theme.DarkModePreference
import com.looseleaf.ui.theme.FontSizePreference
import com.looseleaf.ui.theme.ReducedMotionPreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Core appearance settings that affect the rebuilt UI only:
 * theme mode, font size, and reduced motion.
 */
data class SettingsUiState(
    val themeMode: DarkMode = DarkMode.AUTO,
    val fontSize: Float = 16f,
    val reducedMotion: Boolean = false
)

class SettingsViewModel(
    private val settingRepository: SettingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            val themeMode = loadThemeMode()
            val fontSize = settingRepository.getInt("font_size", 16).toFloat()
            val reducedMotion = settingRepository.getBoolean("reduced_motion", false)

            _uiState.value = SettingsUiState(
                themeMode = themeMode,
                fontSize = fontSize,
                reducedMotion = reducedMotion
            )
            publishTheme(themeMode)
            ReducedMotionPreference.setReducedMotion(reducedMotion)
            FontSizePreference.setFontSizeSp(fontSize)
        }
    }

    private suspend fun loadThemeMode(): DarkMode {
        val stored = settingRepository.getString("theme_mode", "")
        if (stored.isNotBlank()) {
            return runCatching { DarkMode.valueOf(stored) }.getOrDefault(DarkMode.AUTO)
        }
        // Migrate legacy dark_mode boolean: true → DARK, false → AUTO (previous follow-system).
        return if (settingRepository.getBoolean("dark_mode", false)) DarkMode.DARK else DarkMode.AUTO
    }

    fun setThemeMode(mode: DarkMode) {
        viewModelScope.launch {
            settingRepository.setString("theme_mode", mode.name)
            _uiState.update { it.copy(themeMode = mode) }
            publishTheme(mode)
        }
    }

    fun setFontSize(size: Float) {
        viewModelScope.launch {
            val clamped = size.coerceIn(12f, 28f)
            settingRepository.setInt("font_size", clamped.toInt())
            _uiState.update { it.copy(fontSize = clamped) }
            FontSizePreference.setFontSizeSp(clamped)
        }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch {
            settingRepository.setBoolean("reduced_motion", enabled)
            _uiState.update { it.copy(reducedMotion = enabled) }
            ReducedMotionPreference.setReducedMotion(enabled)
        }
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
        fun createFactory(database: AppDatabase): Factory = Factory(database)
    }

    class Factory(
        private val database: AppDatabase
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val settingRepo = SettingRepository(database.settingDao())
            return SettingsViewModel(settingRepo) as T
        }
    }
}
