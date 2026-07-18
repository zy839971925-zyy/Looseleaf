package com.looseleaf.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 活页纸实体类
 * 每张活页纸对应一个独立的文本文件
 * 外键关联到活页本
 */
@Entity(
    tableName = "pages",
    foreignKeys = [
        ForeignKey(
            entity = NotebookEntity::class,
            parentColumns = ["id"],
            childColumns = ["notebookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["notebookId"])]
)
data class PageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val notebookId: Long,                    // 所属活页本 ID
    val title: String = "",                  // 活页纸名称
    val fileName: String,                    // 对应的文本文件名
    val sortOrder: Int = 0,                 // 在活页本中的排序
    val wordCount: Int = 0,                 // 字数统计
    val tagIds: String = "[]",              // 关联的标签 ID 列表（JSON 数组）
    val vectorId: String? = null,           // RAG 向量 ID
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
