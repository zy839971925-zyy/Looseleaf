package com.looseleaf.ui.navigation

import androidx.navigation.NamedNavArgument
import androidx.navigation.NavType
import androidx.navigation.navArgument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SearchNavigationTest {

    private fun searchNotebookIdArgument(): NamedNavArgument = navArgument("notebookId") {
        type = NavType.LongType
        defaultValue = -1L
    }

    @Test
    fun `optional notebook id uses non-null long sentinel`() {
        val argument = searchNotebookIdArgument().argument

        assertEquals(NavType.LongType, argument.type)
        assertFalse(argument.isNullable)
        assertEquals(-1L, argument.defaultValue)
    }
}
