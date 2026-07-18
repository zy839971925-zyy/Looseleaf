package com.looseleaf.data.dao

import androidx.room.*
import com.looseleaf.data.entity.NotebookEntity
import kotlinx.coroutines.flow.Flow

/**
 * 活页本 DAO
 * 提供 CRUD 操作和 Flow 响应式查询
 */
@Dao
interface NotebookDao {

    @Query("SELECT * FROM notebooks ORDER BY sortOrder ASC, id DESC")
    fun getAllNotebooks(): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebooks WHERE id = :id")
    suspend fun getNotebookById(id: Long): NotebookEntity?

    @Query("SELECT COUNT(*) FROM notebooks")
    suspend fun getNotebookCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotebook(notebook: NotebookEntity): Long

    @Update
    suspend fun updateNotebook(notebook: NotebookEntity)

    @Delete
    suspend fun deleteNotebook(notebook: NotebookEntity)

    @Query("UPDATE notebooks SET name = :name WHERE id = :id")
    suspend fun updateName(id: Long, name: String)

    @Query("UPDATE notebooks SET coverColor = :color WHERE id = :id")
    suspend fun updateCoverColor(id: Long, color: Int)

    @Query("UPDATE notebooks SET coverImageUri = :uri WHERE id = :id")
    suspend fun updateCoverImage(id: Long, uri: String?)

    @Query("UPDATE notebooks SET sortOrder = :sortOrder, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notebooks SET pageCount = :count, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePageCount(id: Long, count: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM notebooks")
    suspend fun deleteAllNotebooks()
}
