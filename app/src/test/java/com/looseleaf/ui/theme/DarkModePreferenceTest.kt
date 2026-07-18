package com.looseleaf.ui.theme

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DarkModePreferenceTest {

    private val preference = DarkModePreference

    @Before
    fun setUp() {
        preference.setForcedDarkMode(null)
    }

    @After
    fun tearDown() {
        preference.setForcedDarkMode(null)
    }

    @Test
    fun `dark preference emits forced dark mode`() = runTest {
        preference.setForcedDarkMode(true)
        assertEquals(true, preference.forcedDarkMode.first())
    }

    @Test
    fun `light preference emits forced light mode`() = runTest {
        preference.setForcedDarkMode(false)
        assertEquals(false, preference.forcedDarkMode.first())
    }

    @Test
    fun `null preference follows system`() = runTest {
        preference.setForcedDarkMode(true)
        preference.setForcedDarkMode(null)
        assertNull(preference.forcedDarkMode.first())
    }
}
