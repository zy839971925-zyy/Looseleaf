package com.looseleaf.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 活页本实体类
 * 对应 Room 数据库中的 notebooks 表
 */
@Entity(tableName = "notebooks")
data class NotebookEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,                          // 活页本名称
    val coverColor: Int = 0xFFD97757.toInt(),  // 封面颜色（ARGB）— Claude 暖橙默认
    val coverImageUri: String? = null,         // 自定义封面图片 URI
    val sortOrder: Int = 0,                   // 排序权重
    val pageCount: Int = 0,                   // 活页纸数量
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
