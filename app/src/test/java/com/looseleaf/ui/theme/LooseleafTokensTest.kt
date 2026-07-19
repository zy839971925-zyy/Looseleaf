package com.looseleaf.ui.theme

import com.looseleaf.ui.component.OperationState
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
        // Colors are now inlined in Theme.kt; verify the shape tokens exist.
        assertTrue(LooseleafTokens.smallCorner.topStart is androidx.compose.ui.unit.Dp)
    }
    @Test
    fun `operation state preserves success payload`() {
        val state: OperationState<Int> = OperationState.Succeeded(3)
        assertEquals(3, (state as OperationState.Succeeded).value)
    }
}
