package com.looseleaf.data.repository

import com.looseleaf.data.dao.PageDao
import com.looseleaf.data.dao.TagDao
import com.looseleaf.data.entity.PageEntity
import com.looseleaf.data.entity.TagEntity
import com.looseleaf.data.storage.FileStorageManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/** A page matching a repository search, with a normalized content excerpt. */
data class PageSearchResult(
    val page: PageEntity,
    val snippet: String
)

/**
 * 活页纸仓库
 * 管理活页纸的 CRUD 和文本文件存储
 */
open class PageRepository(
    private val pageDao: PageDao,
    private val tagDao: TagDao,
    private val fileStorage: FileStorageManager,
    private val notebookRepository: NotebookRepository? = null
) {

    fun getPagesByNotebook(notebookId: Long): Flow<List<PageEntity>> =
        pageDao.getPagesByNotebook(notebookId)

    fun observeRecentPages(limit: Int): Flow<List<PageEntity>> =
        pageDao.observeRecentPages(limit)

    suspend fun getPageById(id: Long): PageEntity? = pageDao.getPageById(id)

    suspend fun getPagesByNotebookSync(notebookId: Long): List<PageEntity> =
        pageDao.getPagesByNotebookSync(notebookId)

    fun searchInNotebook(notebookId: Long, query: String): Flow<List<PageEntity>> =
        search(query, notebookId).map { results -> results.map { it.page } }

    fun searchGlobal(query: String): Flow<List<PageEntity>> =
        search(query, null).map { results -> results.map { it.page } }

    open fun search(query: String, notebookId: Long?): Flow<List<PageSearchResult>> = flow {
        val normalizedQuery = query.normalizeForSearch()
        if (normalizedQuery.isEmpty()) {
            emit(emptyList())
            return@flow
        }

        val candidates = if (notebookId == null) {
            pageDao.getAllPages()
        } else {
            pageDao.getPagesByNotebookSync(notebookId)
        }
        val results = candidates.mapNotNull { page ->
            val content = fileStorage.readContent(page.fileName).orEmpty()
            val tags = tagDao.getTagsByPage(page.id).joinToString(" ") { it.name }
            val searchableText = listOf(page.title, tags, content)
                .joinToString(" ")
                .normalizeForSearch()
            if (searchableText.contains(normalizedQuery)) {
                PageSearchResult(page, contentSnippet(content, normalizedQuery))
            } else {
                null
            }
        }
        emit(results)
    }

    private suspend fun refreshNotebookPageCount(notebookId: Long) {
        notebookRepository?.updatePageCount(
            id = notebookId,
            count = pageDao.getPagesByNotebookSync(notebookId).size
        )
    }

    private fun contentSnippet(content: String, normalizedQuery: String): String {
        val normalizedContent = content.normalizeForSearch()
        val matchIndex = normalizedContent.indexOf(normalizedQuery)
        if (matchIndex < 0) return normalizedContent.take(SNIPPET_LENGTH)

        val start = maxOf(0, matchIndex - (SNIPPET_LENGTH - normalizedQuery.length) / 2)
        return normalizedContent.substring(start, minOf(normalizedContent.length, start + SNIPPET_LENGTH))
    }

    private fun String.normalizeForSearch(): String =
        trim().replace(Regex("\\s+"), " ").lowercase()

    /**
     * 创建新活页纸并写入文件
     */
    suspend fun createPage(notebookId: Long, title: String, content: String): PageEntity {
        val fileName = fileStorage.saveContent(content)
        val sortOrder = pageDao.getNextSortOrder(notebookId) ?: 0
        val wordCount = content.length

        val page = PageEntity(
            notebookId = notebookId,
            title = title,
            fileName = fileName,
            sortOrder = sortOrder,
            wordCount = wordCount,
            tagIds = "[]"
        )
        val id = pageDao.insertPage(page)
        fileStorage.writeContent(fileName, content)
        refreshNotebookPageCount(notebookId)
        return page.copy(id = id)
    }

    /**
     * 更新活页纸内容
     */
    suspend fun updateContent(pageId: Long, content: String) {
        val page = pageDao.getPageById(pageId) ?: return
        fileStorage.writeContent(page.fileName, content)
        pageDao.updateContent(pageId, page.fileName, content.length)
    }

    /**
     * 读取活页纸内容
     */
    suspend fun readContent(pageId: Long): String? {
        val page = pageDao.getPageById(pageId) ?: return null
        return fileStorage.readContent(page.fileName)
    }

    suspend fun deletePage(pageId: Long) {
        val page = pageDao.getPageById(pageId) ?: return
        pageDao.deletePage(page)
        refreshNotebookPageCount(page.notebookId)
        fileStorage.deleteFile(page.fileName)
        tagDao.deleteTagsByPage(pageId)
    }

    suspend fun updateTitle(pageId: Long, title: String) {
        pageDao.updateTitle(pageId, title.trim())
    }

    suspend fun movePage(pageId: Long, newSortOrder: Int) {
        val page = pageDao.getPageById(pageId) ?: return
        pageDao.updateTitleAndSort(pageId, page.title, newSortOrder)
    }

    suspend fun getTags(pageId: Long): List<TagEntity> = tagDao.getTagsByPage(pageId)

    suspend fun addTag(pageId: Long, name: String): Long =
        tagDao.insertTag(TagEntity(pageId = pageId, name = name))

    suspend fun deleteTag(tagId: Long) {
        // Find tag by iterating through known pages (simplified)
        // In production, add a getTagById to TagDao
    }

    suspend fun updateTags(pageId: Long, tagIds: String) {
        pageDao.updateTags(pageId, tagIds)
    }

    suspend fun updateVectorId(pageId: Long, vectorId: String?) {
        pageDao.updateVectorId(pageId, vectorId)
    }

    /**
     * 批量插入活页纸（用于导入/拆分后）
     */
    suspend fun batchInsertPages(notebookId: Long, pages: List<Pair<String, String>>): List<Long> {
        // pages: List of (title, content)
        val ids = mutableListOf<Long>()
        for ((title, content) in pages) {
            val fileName = fileStorage.saveContent(content)
            val sortOrder = pageDao.getNextSortOrder(notebookId) ?: ids.size
            val wordCount = content.length

            val page = PageEntity(
                notebookId = notebookId,
                title = title,
                fileName = fileName,
                sortOrder = sortOrder,
                wordCount = wordCount,
                tagIds = "[]"
            )
            val id = pageDao.insertPage(page)
            ids.add(id)
        }
        refreshNotebookPageCount(notebookId)
        return ids
    }

    companion object {
        private const val SNIPPET_LENGTH = 160
    }

    /**
     * 获取所有活页纸（不分笔记本）
     */
    suspend fun getAllPages(): List<PageEntity> = pageDao.getAllPages()

    suspend fun swapSortOrder(id1: Long, id2: Long) = pageDao.swapSortOrder(id1, id2)

    suspend fun moveToNotebook(pageId: Long, targetNotebookId: Long) = pageDao.moveToNotebook(pageId, targetNotebookId)
}
