package com.looseleaf.data.storage

import android.content.Context
import java.io.File
import java.util.UUID

/**
 * 文件存储管理器
 * 管理活页纸正文的本地文件读写
 * 大文本以独立文件存储在应用私有目录中
 */
open class FileStorageManager(private val context: Context) {

    private val contentDir: File
        get() = File(context.filesDir, "content").apply {
            if (!exists()) mkdirs()
        }

    val backupDir: File
        get() = File(context.filesDir, "backups").apply {
            if (!exists()) mkdirs()
        }

    /**
     * 生成唯一文件名
     */
    fun generateFileName(extension: String = ".txt"): String {
        return "${UUID.randomUUID()}.$extension"
    }

    /**
     * 保存文本内容为独立文件，返回文件名
     */
    fun saveContent(text: String): String {
        val fileName = generateFileName()
        writeContent(fileName, text)
        return fileName
    }

    /**
     * 写入指定文件名的内容
     */
    open fun writeContent(fileName: String, content: String) {
        val file = File(contentDir, fileName)
        file.writeText(content, Charsets.UTF_8)
    }

    /**
     * 读取文件内容
     */
    fun readContent(fileName: String): String? {
        val file = File(contentDir, fileName)
        return if (file.exists()) file.readText(Charsets.UTF_8) else null
    }

    /**
     * 删除文件
     */
    fun deleteFile(fileName: String) {
        val file = File(contentDir, fileName)
        if (file.exists()) file.delete()
    }

    /**
     * 获取文件大小
     */
    fun getFileSize(fileName: String): Long {
        val file = File(contentDir, fileName)
        return if (file.exists()) file.length() else 0L
    }

    /**
     * 获取某个活页本的所有内容文件
     */
    fun getAllContentFiles(): List<File> {
        return contentDir.listFiles()?.toList() ?: emptyList()
    }

    /**
     * 清空所有内容文件
     */
    fun clearAllContents() {
        contentDir.listFiles()?.forEach { it.delete() }
    }

    /**
     * 备份目录操作
     */
    fun saveBackup(file: File) {
        file.copyTo(File(backupDir, file.name), overwrite = true)
    }

    fun getBackupFile(name: String): File? {
        return File(backupDir, name).takeIf { it.exists() }
    }

    fun getAllBackups(): List<File> {
        return backupDir.listFiles()?.toList() ?: emptyList()
    }

    /**
     * 获取缓存大小
     */
    fun getCacheSize(): Long {
        return contentDir.walkTopDown()
            .filter { it.isFile }
            .map { it.length() }
            .sum()
    }

    /**
     * 清除缓存（删除所有正文文件）
     */
    fun clearCache() {
        clearAllContents()
    }
}
