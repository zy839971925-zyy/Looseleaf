package com.looseleaf.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Global dark-mode preference shared across the Compose tree.
 * null = follow system, true = forced dark, false = forced light.
 */
object DarkModePreference {
    private val _forcedDarkMode = MutableStateFlow<Boolean?>(null)
    val forcedDarkMode: StateFlow<Boolean?> = _forcedDarkMode.asStateFlow()

    fun setForcedDarkMode(value: Boolean?) {
        _forcedDarkMode.value = value
    }

    /**
     * Legacy switch semantics used by older settings rows:
     * true = follow system, false = force dark.
     */
    fun setPreference(followSystem: Boolean) {
        _forcedDarkMode.value = if (followSystem) null else true
    }

    @Composable
    fun shouldUseDarkMode(default: Boolean = isSystemInDarkTheme()): Boolean {
        val forced by forcedDarkMode.collectAsStateWithLifecycle()
        return forced ?: default
    }
}

/**
 * App-level reduced-motion preference. When true, core transitions collapse to 0 ms.
 */
object ReducedMotionPreference {
    private val _reducedMotion = MutableStateFlow(false)
    val reducedMotion: StateFlow<Boolean> = _reducedMotion.asStateFlow()

    fun setReducedMotion(enabled: Boolean) {
        _reducedMotion.value = enabled
    }

    fun motionMillis(default: Int = LooseleafTokens.shortMotionMillis): Int =
        if (_reducedMotion.value) 0 else default
}

/**
 * App-level body/editor font size in sp. Default 16.
 * Published at app init and whenever Settings changes the slider.
 */
object FontSizePreference {
    private val _fontSizeSp = MutableStateFlow(16f)
    val fontSizeSp: StateFlow<Float> = _fontSizeSp.asStateFlow()

    fun setFontSizeSp(size: Float) {
        _fontSizeSp.value = size.coerceIn(12f, 28f)
    }
}

/**
 * Load persisted appearance preferences once services are ready so cold starts
 * apply theme / reduced motion / font size without visiting Settings first.
 */
suspend fun publishPersistedAppearancePreferences(
    settingRepository: com.looseleaf.data.repository.SettingRepository
) {
    val storedTheme = settingRepository.getString("theme_mode", "")
    val themeMode = if (storedTheme.isNotBlank()) {
        runCatching { com.looseleaf.domain.model.DarkMode.valueOf(storedTheme) }
            .getOrDefault(com.looseleaf.domain.model.DarkMode.AUTO)
    } else if (settingRepository.getBoolean("dark_mode", false)) {
        com.looseleaf.domain.model.DarkMode.DARK
    } else {
        com.looseleaf.domain.model.DarkMode.AUTO
    }
    DarkModePreference.setForcedDarkMode(
        when (themeMode) {
            com.looseleaf.domain.model.DarkMode.DARK -> true
            com.looseleaf.domain.model.DarkMode.LIGHT -> false
            com.looseleaf.domain.model.DarkMode.AUTO -> null
        }
    )
    ReducedMotionPreference.setReducedMotion(
        settingRepository.getBoolean("reduced_motion", false)
    )
    FontSizePreference.setFontSizeSp(
        settingRepository.getInt("font_size", 16).toFloat()
    )
}

// Claude-like warm light palette
private val LightColorScheme = lightColorScheme(
    primary = LooseleafTokens.primary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF5D5C8),
    secondary = LooseleafTokens.secondary,
    onSecondary = Color(0xFF2C2A25),
    secondaryContainer = Color(0xFFF0EBE4),
    tertiary = Color(0xFF7986CB),
    background = Color(0xFFFAF8F5),
    onBackground = Color(0xFF2C2A25),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF2C2A25),
    surfaceVariant = Color(0xFFF0EBE4),
    error = Color(0xFFD32F2F),
    onError = Color.White
)

// Claude-like warm dark palette
private val DarkColorScheme = darkColorScheme(
    primary = LooseleafTokens.darkPrimary,
    onPrimary = Color(0xFF2C2A25),
    primaryContainer = Color(0xFF5C3A2E),
    secondary = LooseleafTokens.darkSecondary,
    onSecondary = Color(0xFFF5F0EB),
    secondaryContainer = Color(0xFF4A3F32),
    tertiary = Color(0xFF9FA8DA),
    background = Color(0xFF1A1814),
    onBackground = Color(0xFFF5F0EB),
    surface = Color(0xFF24211C),
    onSurface = Color(0xFFF5F0EB),
    surfaceVariant = Color(0xFF2D2A24),
    error = Color(0xFFEF5350)
)

/**
 * Theme entry that observes [DarkModePreference] as a StateFlow rather than reading once.
 * darkTheme override: null = use preference, true/false = force for previews/tests.
 */
@Composable
fun LooseleafTheme(
    darkTheme: Boolean? = null,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDarkTheme = isSystemInDarkTheme()
    val forcedDarkMode by DarkModePreference.forcedDarkMode.collectAsStateWithLifecycle()
    val preferredDarkTheme = forcedDarkMode ?: systemDarkTheme
    val resolvedDarkTheme = darkTheme ?: preferredDarkTheme
    val colorScheme = if (resolvedDarkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !resolvedDarkTheme
            controller.isAppearanceLightNavigationBars = !resolvedDarkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LooseleafTypography,
        content = content
    )
}
