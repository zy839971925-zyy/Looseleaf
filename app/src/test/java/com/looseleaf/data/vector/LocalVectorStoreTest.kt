package com.looseleaf.data.vector

import com.looseleaf.data.entity.PageEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalVectorStoreTest {

    @Test
    fun `search returns the indexed page whose content matches the query`() {
        val store = LocalVectorStore()
        val page = PageEntity(
            id = 1L,
            notebookId = 10L,
            title = "Android notes",
            fileName = "page.txt"
        )

        store.addPage(page, "Jetpack Compose uses composable functions for Android UI")

        val results = store.search("Jetpack Compose")

        assertEquals(listOf(1L), results.map { it.pageId })
        assertTrue(results.single().content.contains("Compose"))
    }

    @Test
    fun `adding later pages keeps earlier page vectors searchable`() {
        val store = LocalVectorStore()
        store.addPage(
            PageEntity(
                id = 1L,
                notebookId = 10L,
                title = "Gardening",
                fileName = "garden.txt"
            ),
            "Tomatoes need sunlight and regular watering"
        )
        store.addPage(
            PageEntity(
                id = 2L,
                notebookId = 10L,
                title = "Kotlin",
                fileName = "kotlin.txt"
            ),
            "Coroutines support asynchronous Android work"
        )

        val results = store.search("tomatoes sunlight")

        assertEquals(1L, results.firstOrNull()?.pageId)
    }
}
