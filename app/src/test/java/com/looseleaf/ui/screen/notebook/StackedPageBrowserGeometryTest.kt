package com.looseleaf.ui.screen.notebook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StackedPageBrowserGeometryTest {

    @Test
    fun `centered card is full size opaque and foremost`() {
        val transform = stackedCardTransform(distanceFromCenter = 0f)

        assertEquals(1f, transform.scale, 0.0001f)
        assertEquals(1f, transform.alpha, 0.0001f)
        assertEquals(0f, transform.translationFactor, 0.0001f)
        assertEquals(0f, transform.rotationZ, 0.0001f)
        assertEquals(2f, transform.zIndex, 0.0001f)
    }

    @Test
    fun `half card distance interpolates continuously`() {
        val center = stackedCardTransform(0f)
        val adjacent = stackedCardTransform(1f)
        val halfway = stackedCardTransform(0.5f)

        assertEquals((center.scale + adjacent.scale) / 2f, halfway.scale, 0.0001f)
        assertEquals((center.alpha + adjacent.alpha) / 2f, halfway.alpha, 0.0001f)
        assertEquals(
            (center.translationFactor + adjacent.translationFactor) / 2f,
            halfway.translationFactor,
            0.0001f
        )
    }

    @Test
    fun `opposite distances mirror translation and rotation`() {
        val left = stackedCardTransform(-0.75f)
        val right = stackedCardTransform(0.75f)

        assertEquals(left.scale, right.scale, 0.0001f)
        assertEquals(left.alpha, right.alpha, 0.0001f)
        assertEquals(-left.translationFactor, right.translationFactor, 0.0001f)
        assertEquals(-left.rotationZ, right.rotationZ, 0.0001f)
    }

    @Test
    fun `cards farther from center recede behind nearer cards`() {
        val adjacent = stackedCardTransform(1f)
        val farther = stackedCardTransform(2f)

        assertTrue(farther.scale < adjacent.scale)
        assertTrue(farther.alpha < adjacent.alpha)
        assertTrue(farther.zIndex < adjacent.zIndex)
    }

    @Test
    fun `transform clamps beyond two card strides`() {
        assertEquals(stackedCardTransform(2f), stackedCardTransform(8f))
        assertEquals(stackedCardTransform(-2f), stackedCardTransform(-8f))
    }

    @Test
    fun `selection follows the same page id after reorder`() {
        val selection = resolveStackedPageSelection(
            previousPageIds = listOf(10L, 20L, 30L),
            newPageIds = listOf(30L, 10L, 20L),
            selectedPageId = 20L,
            previousIndex = 1
        )

        assertEquals(StackedPageSelection(pageId = 20L, index = 2), selection)
    }

    @Test
    fun `deleting selected middle page chooses successor at old index`() {
        val selection = resolveStackedPageSelection(
            previousPageIds = listOf(10L, 20L, 30L),
            newPageIds = listOf(10L, 30L),
            selectedPageId = 20L,
            previousIndex = 1
        )

        assertEquals(StackedPageSelection(pageId = 30L, index = 1), selection)
    }

    @Test
    fun `deleting selected last page chooses predecessor`() {
        val selection = resolveStackedPageSelection(
            previousPageIds = listOf(10L, 20L, 30L),
            newPageIds = listOf(10L, 20L),
            selectedPageId = 30L,
            previousIndex = 2
        )

        assertEquals(StackedPageSelection(pageId = 20L, index = 1), selection)
    }

    @Test
    fun `appending pages preserves selected page`() {
        val selection = resolveStackedPageSelection(
            previousPageIds = listOf(10L, 20L),
            newPageIds = listOf(10L, 20L, 30L, 40L),
            selectedPageId = 20L,
            previousIndex = 1
        )

        assertEquals(StackedPageSelection(pageId = 20L, index = 1), selection)
    }
}
