package com.looseleaf.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 应用配置项实体
 * 存储用户偏好设置
 */
@Entity(tableName = "settings")
data class SettingEntity(
    @PrimaryKey val key: String,
    val value: String,                      // 以字符串形式存储所有类型
    val updatedAt: Long = System.currentTimeMillis()
)
