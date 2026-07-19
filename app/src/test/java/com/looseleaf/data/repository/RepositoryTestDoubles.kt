package com.looseleaf.data.repository

import android.content.ContextWrapper
import com.looseleaf.data.dao.NotebookDao
import com.looseleaf.data.dao.PageDao
import com.looseleaf.data.dao.TagDao
import com.looseleaf.data.entity.NotebookEntity
import com.looseleaf.data.entity.PageEntity
import com.looseleaf.data.entity.TagEntity
import com.looseleaf.data.storage.FileStorageManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.io.File

internal class InMemoryContentStorage {
    private val directory = createTempDir(prefix = "looseleaf-content-")
    val fileStorage = FileStorageManager(object : ContextWrapper(null) {
        override fun getFilesDir(): File = directory
    })

    fun close() {
        directory.deleteRecursively()
    }
}

internal class InMemoryNotebookDao : NotebookDao {
    private val notebooks = mutableMapOf<Long, NotebookEntity>()
    private val notebookFlow = MutableStateFlow<List<NotebookEntity>>(emptyList())
    private var nextId = 1L

    override fun getAllNotebooks(): Flow<List<NotebookEntity>> = notebookFlow

    override suspend fun getNotebookById(id: Long): NotebookEntity? = notebooks[id]

    override suspend fun getNotebookCount(): Int = notebooks.size

    override suspend fun insertNotebook(notebook: NotebookEntity): Long {
        val id = nextId++
        notebooks[id] = notebook.copy(id = id)
        publish()
        return id
    }

    override suspend fun updateNotebook(notebook: NotebookEntity) {
        notebooks[notebook.id] = notebook
        publish()
    }

    override suspend fun deleteNotebook(notebook: NotebookEntity) {
        notebooks.remove(notebook.id)
        publish()
    }

    override suspend fun updateName(id: Long, name: String) = update(id) { it.copy(name = name) }

    override suspend fun updateCoverColor(id: Long, color: Int) = update(id) { it.copy(coverColor = color) }

    override suspend fun updateCoverImage(id: Long, uri: String?) = update(id) { it.copy(coverImageUri = uri) }

    override suspend fun updateSortOrder(id: Long, sortOrder: Int, updatedAt: Long) =
        update(id) { it.copy(sortOrder = sortOrder, updatedAt = updatedAt) }

    override suspend fun updatePageCount(id: Long, count: Int, updatedAt: Long) =
        update(id) { it.copy(pageCount = count, updatedAt = updatedAt) }

    override suspend fun deleteAllNotebooks() {
        notebooks.clear()
        publish()
    }

    private fun update(id: Long, transform: (NotebookEntity) -> NotebookEntity) {
        notebooks[id]?.let { notebooks[id] = transform(it) }
        publish()
    }

    private fun publish() {
        notebookFlow.value = notebooks.values.sortedBy { it.id }
    }
}

internal class InMemoryPageDao : PageDao {
    private val pages = mutableMapOf<Long, PageEntity>()
    private val pageFlow = MutableStateFlow<List<PageEntity>>(emptyList())
    private var nextId = 1L

    override fun getPagesByNotebook(notebookId: Long): Flow<List<PageEntity>> =
        pageFlow.map { list -> list.filter { it.notebookId == notebookId }.sortedWith(compareBy(PageEntity::sortOrder, PageEntity::id)) }

    override suspend fun getPageById(id: Long): PageEntity? = pages[id]

    override suspend fun getPagesByNotebookSync(notebookId: Long): List<PageEntity> =
        pages.values.filter { it.notebookId == notebookId }.sortedWith(compareBy(PageEntity::sortOrder, PageEntity::id))

    override fun searchPagesInNotebook(notebookId: Long, query: String): Flow<List<PageEntity>> =
        getPagesByNotebook(notebookId)

    override fun searchPagesGlobal(query: String): Flow<List<PageEntity>> = pageFlow

    override suspend fun insertPage(page: PageEntity): Long {
        val id = nextId++
        pages[id] = page.copy(id = id)
        publish()
        return id
    }

    override suspend fun updatePage(page: PageEntity) {
        pages[page.id] = page
        publish()
    }

    override suspend fun deletePage(page: PageEntity) {
        pages.remove(page.id)
        publish()
    }

    override suspend fun updateTitle(id: Long, title: String, updatedAt: Long) =
        update(id) { it.copy(title = title, updatedAt = updatedAt) }

    override suspend fun updateTitleAndSort(id: Long, title: String, sortOrder: Int) =
        update(id) { it.copy(title = title, sortOrder = sortOrder) }

    override suspend fun updateContent(id: Long, fileName: String, wordCount: Int, updatedAt: Long) =
        update(id) { it.copy(fileName = fileName, wordCount = wordCount, updatedAt = updatedAt) }

    override suspend fun updateTags(id: Long, tagIds: String) = update(id) { it.copy(tagIds = tagIds) }

    override suspend fun updateVectorId(id: Long, vectorId: String?) = update(id) { it.copy(vectorId = vectorId) }

    override suspend fun getNextSortOrder(notebookId: Long): Int? =
        pages.values.filter { it.notebookId == notebookId }.maxOfOrNull { it.sortOrder + 1 }

    override suspend fun getAllPages(): List<PageEntity> =
        pages.values.sortedWith(compareBy(PageEntity::sortOrder, PageEntity::id))

    override fun observeRecentPages(limit: Int): Flow<List<PageEntity>> =
        pageFlow.map { list ->
            list.sortedWith(compareByDescending(PageEntity::updatedAt).thenByDescending(PageEntity::id))
                .take(limit)
        }

    override suspend fun deleteAllInNotebook(notebookId: Long) {
        pages.values.filter { it.notebookId == notebookId }.forEach { pages.remove(it.id) }
        publish()
    }

    override suspend fun swapSortOrder(id1: Long, id2: Long) {
        val p1 = pages[id1] ?: return
        val p2 = pages[id2] ?: return
        val tmp = p1.sortOrder
        pages[id1] = p1.copy(sortOrder = p2.sortOrder)
        pages[id2] = p2.copy(sortOrder = tmp)
        publish()
    }

    override suspend fun moveToNotebook(pageId: Long, targetNotebookId: Long) {
        pages[pageId]?.let { pages[pageId] = it.copy(notebookId = targetNotebookId) }
        publish()
    }

    override suspend fun deleteAllPages() {
        pages.clear()
        publish()
    }

    private fun update(id: Long, transform: (PageEntity) -> PageEntity) {
        pages[id]?.let { pages[id] = transform(it) }
        publish()
    }

    private fun publish() {
        pageFlow.value = pages.values.sortedWith(compareBy(PageEntity::sortOrder, PageEntity::id))
    }
}

internal class InMemoryTagDao : TagDao {
    private val tags = mutableMapOf<Long, TagEntity>()
    private var nextId = 1L

    override suspend fun getTagsByPage(pageId: Long): List<TagEntity> =
        tags.values.filter { it.pageId == pageId }

    override suspend fun insertTag(tag: TagEntity): Long {
        val id = nextId++
        tags[id] = tag.copy(id = id)
        return id
    }

    override suspend fun deleteTag(tag: TagEntity) {
        tags.remove(tag.id)
    }

    override suspend fun deleteTagsByPage(pageId: Long) {
        tags.values.filter { it.pageId == pageId }.forEach { tags.remove(it.id) }
    }

    override suspend fun getAllTags(): List<TagEntity> = tags.values.toList()

    override suspend fun updateTagName(id: Long, name: String) {
        tags[id]?.let { tags[id] = it.copy(name = name) }
    }

    override suspend fun deleteAllTags() {
        tags.clear()
    }
}
