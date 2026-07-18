package com.looseleaf.domain.model

import com.google.gson.annotations.SerializedName

/**
 * 备份序列化数据类
 * 用于 JSON 序列化/反序列化
 */

/**
 * 备份清单 - 记录备份版本和时间戳
 */
data class BackupManifest(
    @SerializedName("version") val version: String = "1.0.0",
    @SerializedName("timestamp") val timestamp: Long = System.currentTimeMillis(),
    @SerializedName("appName") val appName: String = "Looseleaf",
    @SerializedName("appVersion") val appVersion: String = "1.0.0"
)

/**
 * 备份用活页本记录
 */
data class BackupNotebook(
    @SerializedName("id") val id: Long = 0,
    @SerializedName("name") val name: String = "",
    @SerializedName("coverColor") val coverColor: Int = 0xFF4A7C59.toInt(),
    @SerializedName("coverImageUri") val coverImageUri: String? = null,
    @SerializedName("sortOrder") val sortOrder: Int = 0,
    @SerializedName("pageCount") val pageCount: Int = 0,
    @SerializedName("createdAt") val createdAt: Long = 0,
    @SerializedName("updatedAt") val updatedAt: Long = 0
)

/**
 * 备份用活页纸记录
 */
data class BackupPage(
    @SerializedName("id") val id: Long = 0,
    @SerializedName("notebookId") val notebookId: Long = 0,
    @SerializedName("title") val title: String = "",
    @SerializedName("fileName") val fileName: String = "",
    @SerializedName("sortOrder") val sortOrder: Int = 0,
    @SerializedName("wordCount") val wordCount: Int = 0,
    @SerializedName("tagIds") val tagIds: String = "[]",
    @SerializedName("vectorId") val vectorId: String? = null,
    @SerializedName("createdAt") val createdAt: Long = 0,
    @SerializedName("updatedAt") val updatedAt: Long = 0
)

/**
 * 备份用标签记录
 */
data class BackupTag(
    @SerializedName("id") val id: Long = 0,
    @SerializedName("pageId") val pageId: Long = 0,
    @SerializedName("name") val name: String = "",
    @SerializedName("createdAt") val createdAt: Long = 0
)

/**
 * 备份用设置记录
 */
data class BackupSetting(
    @SerializedName("key") val key: String = "",
    @SerializedName("value") val value: String = "",
    @SerializedName("updatedAt") val updatedAt: Long = 0
)

/**
 * 备份用文件记录（正文文本文件）
 */
data class BackupFileEntry(
    @SerializedName("fileName") val fileName: String = "",
    @SerializedName("content") val content: String = ""
)

/**
 * 完整备份数据
 */
data class FullBackupData(
    @SerializedName("manifest") val manifest: BackupManifest = BackupManifest(),
    @SerializedName("notebooks") val notebooks: List<BackupNotebook> = emptyList(),
    @SerializedName("pages") val pages: List<BackupPage> = emptyList(),
    @SerializedName("tags") val tags: List<BackupTag> = emptyList(),
    @SerializedName("settings") val settings: List<BackupSetting> = emptyList(),
    @SerializedName("files") val files: List<BackupFileEntry> = emptyList()
)
