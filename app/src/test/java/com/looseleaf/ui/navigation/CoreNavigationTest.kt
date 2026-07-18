package com.looseleaf.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class CoreNavigationTest {

    @Test
    fun `core destinations use home search and settings routes`() {
        assertEquals("home", Route.Home.route)
        assertEquals("search/global/-1", Route.Search.createRoute("global"))
        assertEquals("settings", Route.Settings.route)
    }
}
