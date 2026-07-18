package com.looseleaf.data.repository

import com.looseleaf.data.dao.NotebookDao
import com.looseleaf.data.entity.NotebookEntity
import kotlinx.coroutines.flow.Flow

/**
 * 活页本仓库
 * 封装数据访问逻辑，为 ViewModel 提供统一接口
 */
class NotebookRepository(private val dao: NotebookDao) {

    fun getAllNotebooks(): Flow<List<NotebookEntity>> = dao.getAllNotebooks()

    suspend fun getNotebookById(id: Long): NotebookEntity? = dao.getNotebookById(id)

    suspend fun getNotebookCount(): Int = dao.getNotebookCount()

    suspend fun insertNotebook(name: String): Long {
        val notebook = NotebookEntity(
            name = name,
            sortOrder = 0,
            pageCount = 0
        )
        return dao.insertNotebook(notebook)
    }

    suspend fun updateNotebook(notebook: NotebookEntity) {
        dao.updateNotebook(notebook.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteNotebook(id: Long) {
        val notebook = dao.getNotebookById(id) ?: return
        dao.deleteNotebook(notebook)
    }

    suspend fun rename(id: Long, name: String) {
        dao.updateName(id, name)
    }

    suspend fun changeCoverColor(id: Long, color: Int) {
        dao.updateCoverColor(id, color)
    }

    suspend fun setCoverImage(id: Long, uri: String?) {
        dao.updateCoverImage(id, uri)
    }

    suspend fun updateSortOrder(id: Long, sortOrder: Int) {
        dao.updateSortOrder(id, sortOrder)
    }

    suspend fun updatePageCount(id: Long, count: Int) {
        dao.updatePageCount(id, count)
    }
}
