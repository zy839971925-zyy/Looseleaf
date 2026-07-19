package com.looseleaf.data.dao

import androidx.room.*
import com.looseleaf.data.entity.PageEntity
import kotlinx.coroutines.flow.Flow

/**
 * 活页纸 DAO
 * 支持按名称和标签搜索
 */
@Dao
interface PageDao {

    @Query("SELECT * FROM pages WHERE notebookId = :notebookId ORDER BY sortOrder ASC, id ASC")
    fun getPagesByNotebook(notebookId: Long): Flow<List<PageEntity>>

    @Query("SELECT * FROM pages WHERE id = :id")
    suspend fun getPageById(id: Long): PageEntity?

    @Query("SELECT * FROM pages WHERE notebookId = :notebookId ORDER BY sortOrder ASC")
    suspend fun getPagesByNotebookSync(notebookId: Long): List<PageEntity>

    @Query("""
        SELECT p.* FROM pages p
        INNER JOIN tags t ON p.id = t.pageId
        WHERE p.notebookId = :notebookId
        AND (t.name LIKE '%' || :query || '%' OR p.title LIKE '%' || :query || '%')
        ORDER BY p.sortOrder ASC
    """)
    fun searchPagesInNotebook(notebookId: Long, query: String): Flow<List<PageEntity>>

    @Query("""
        SELECT p.* FROM pages p
        LEFT JOIN tags t ON p.id = t.pageId
        WHERE (t.name LIKE '%' || :query || '%' OR p.title LIKE '%' || :query || '%')
        ORDER BY p.sortOrder ASC
    """)
    fun searchPagesGlobal(query: String): Flow<List<PageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPage(page: PageEntity): Long

    @Update
    suspend fun updatePage(page: PageEntity)

    @Delete
    suspend fun deletePage(page: PageEntity)

    @Query("UPDATE pages SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTitle(id: Long, title: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE pages SET title = :title, sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateTitleAndSort(id: Long, title: String, sortOrder: Int)

    @Query("UPDATE pages SET fileName = :fileName, wordCount = :wordCount, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateContent(id: Long, fileName: String, wordCount: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE pages SET tagIds = :tagIds WHERE id = :id")
    suspend fun updateTags(id: Long, tagIds: String)

    @Query("UPDATE pages SET vectorId = :vectorId WHERE id = :id")
    suspend fun updateVectorId(id: Long, vectorId: String?)

    @Query("""
        UPDATE pages SET sortOrder = CASE
            WHEN id = :id1 THEN (SELECT sortOrder FROM pages WHERE id = :id2)
            WHEN id = :id2 THEN (SELECT sortOrder FROM pages WHERE id = :id1)
            ELSE sortOrder
        END WHERE id IN (:id1, :id2)
    """)
    suspend fun swapSortOrder(id1: Long, id2: Long)

    @Query("UPDATE pages SET notebookId = :targetNotebookId WHERE id = :pageId")
    suspend fun moveToNotebook(pageId: Long, targetNotebookId: Long)

    @Query("SELECT MAX(sortOrder) + 1 FROM pages WHERE notebookId = :notebookId")
    suspend fun getNextSortOrder(notebookId: Long): Int?

    @Query("SELECT * FROM pages ORDER BY sortOrder ASC")
    suspend fun getAllPages(): List<PageEntity>

    @Query("SELECT * FROM pages ORDER BY updatedAt DESC, id DESC LIMIT :limit")
    fun observeRecentPages(limit: Int): Flow<List<PageEntity>>

    @Query("DELETE FROM pages WHERE notebookId = :notebookId")
    suspend fun deleteAllInNotebook(notebookId: Long)

    @Query("DELETE FROM pages")
    suspend fun deleteAllPages()
}
