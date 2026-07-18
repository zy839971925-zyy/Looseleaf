package com.looseleaf.ui.theme

import com.looseleaf.data.dao.SettingDao
import com.looseleaf.data.entity.SettingEntity
import com.looseleaf.data.repository.SettingRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Cold-start publish path: persisted settings must reach global preferences
 * without requiring SettingsViewModel to be opened.
 */
class AppearancePreferencesPublishTest {

    private lateinit var dao: InMemorySettingDao
    private lateinit var repository: SettingRepository

    @Before
    fun setUp() {
        dao = InMemorySettingDao()
        repository = SettingRepository(dao)
        DarkModePreference.setForcedDarkMode(null)
        ReducedMotionPreference.setReducedMotion(false)
        FontSizePreference.setFontSizeSp(16f)
    }

    @After
    fun tearDown() {
        DarkModePreference.setForcedDarkMode(null)
        ReducedMotionPreference.setReducedMotion(false)
        FontSizePreference.setFontSizeSp(16f)
    }

    @Test
    fun `publishPersistedAppearancePreferences applies dark reduced motion and font size`() = runTest {
        dao.upsertSetting(SettingEntity("theme_mode", "DARK"))
        dao.upsertSetting(SettingEntity("reduced_motion", "true"))
        dao.upsertSetting(SettingEntity("font_size", "22"))

        publishPersistedAppearancePreferences(repository)

        assertEquals(true, DarkModePreference.forcedDarkMode.first())
        assertTrue(ReducedMotionPreference.reducedMotion.first())
        assertEquals(22f, FontSizePreference.fontSizeSp.first())
    }

    @Test
    fun `publishPersistedAppearancePreferences migrates legacy dark_mode boolean`() = runTest {
        dao.upsertSetting(SettingEntity("dark_mode", "true"))

        publishPersistedAppearancePreferences(repository)

        assertEquals(true, DarkModePreference.forcedDarkMode.first())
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
