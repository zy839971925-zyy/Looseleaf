package com.looseleaf.ui.theme

import com.looseleaf.ui.component.OperationState
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LooseleafTokensTest {
    @Test
    fun `content spacing is larger than compact spacing`() {
        assertTrue(LooseleafTokens.contentSpacing > LooseleafTokens.compactSpacing)
    }

    @Test
    fun `dark scheme primary and secondary tokens use dark values`() {
        assertEquals(Color(0xFF6B9F7A), LooseleafTokens.darkPrimary)
        assertEquals(Color(0xFFE8C49A), LooseleafTokens.darkSecondary)
    }
    @Test
    fun `operation state preserves success payload`() {
        val state: OperationState<Int> = OperationState.Succeeded(3)
        assertEquals(3, (state as OperationState.Succeeded).value)
    }
}
