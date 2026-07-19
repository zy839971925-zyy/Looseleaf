package com.looseleaf.ui.screen.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class EditorScrollbarMathTest {

    @Test
    fun `thumb fills track when content does not scroll`() {
        assertEquals(
            800f,
            scrollbarThumbHeight(
                trackHeight = 800f,
                maxScroll = 0,
                minimumThumbHeight = 48f
            ),
            0.001f
        )
    }

    @Test
    fun `thumb size represents visible content proportion`() {
        assertEquals(
            250f,
            scrollbarThumbHeight(
                trackHeight = 1_000f,
                maxScroll = 3_000,
                minimumThumbHeight = 48f
            ),
            0.001f
        )
    }

    @Test
    fun `thumb offset represents current scroll progress`() {
        assertEquals(
            375f,
            scrollbarThumbOffset(
                scrollValue = 1_500,
                maxScroll = 3_000,
                trackHeight = 1_000f,
                thumbHeight = 250f
            ),
            0.001f
        )
    }

    @Test
    fun `thumb drag maps to content scroll delta`() {
        assertEquals(
            300f,
            scrollbarScrollDelta(
                dragDelta = 75f,
                maxScroll = 3_000,
                trackHeight = 1_000f,
                thumbHeight = 250f
            ),
            0.001f
        )
    }
}
