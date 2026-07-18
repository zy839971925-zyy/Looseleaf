package com.looseleaf.domain.service

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.looseleaf.data.dao.NotebookDao
import com.looseleaf.data.dao.PageDao
import com.looseleaf.data.dao.SettingDao
import com.looseleaf.data.dao.TagDao
import com.looseleaf.data.entity.NotebookEntity
import com.looseleaf.data.entity.PageEntity
import com.looseleaf.data.entity.SettingEntity
import com.looseleaf.data.entity.TagEntity
import com.looseleaf.data.repository.NotebookRepository
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.data.repository.SettingRepository
import com.looseleaf.data.storage.FileStorageManager
import com.looseleaf.domain.model.*
import kotlinx.coroutines.flow.first
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 导出和备份服务
 * 支持单页/笔记本导出和完整备份恢复
 */
class ExportBackupService(
    private val fileStorage: FileStorageManager,
    private val notebookRepo: NotebookRepository,
    private val pageRepo: PageRepository,
    private val settingRepo: SettingRepository,
    private val notebookDao: NotebookDao,
    private val pageDao: PageDao,
    private val tagDao: TagDao,
    private val settingDao: SettingDao
) {

    private val gson = Gson()

    // ZIP 内目录名常量
    companion object {
        private const val DIR_FILES = "files"
        private const val FILE_MANIFEST = "manifest.json"
        private const val FILE_NOTEBOOKS = "notebooks.json"
        private const val FILE_PAGES = "pages.json"
        private const val FILE_TAGS = "tags.json"
        private const val FILE_SETTINGS = "settings.json"
        private const val SETTING_AI_API_KEY = "ai_api_key"
    }

    /**
     * 导出单页
     */
    suspend fun exportPage(pageId: Long, format: ExportFormat): File? {
        val page = pageRepo.getPageById(pageId) ?: return null
        val content = pageRepo.readContent(pageId) ?: return null

        return when (format) {
            ExportFormat.TEXT -> {
                val file = File.createTempFile("page_${page.id}", ".txt")
                file.writeText(content, Charsets.UTF_8)
                file
            }
            ExportFormat.MARKDOWN -> {
                val file = File.createTempFile("page_${page.id}", ".md")
                file.writeText("# ${page.title}\n\n$content", Charsets.UTF_8)
                file
            }
            ExportFormat.ZIP -> {
                val file = File.createTempFile("page_${page.id}", ".zip")
                val zipFile = ZipFile(file)
                val tempFile = File.createTempFile("temp_content", ".txt")
                tempFile.writeText(content, Charsets.UTF_8)
                val params = ZipParameters().apply {
                    fileNameInZip = "${page.title}.txt"
                }
                zipFile.addFile(tempFile, params)
                tempFile.delete()
                file
            }
        }
    }

    /**
     * 导出笔记本
     */
    suspend fun exportNotebook(notebookId: Long, format: ExportFormat): File? {
        val notebook = notebookRepo.getNotebookById(notebookId) ?: return null
        val pages = pageRepo.getPagesByNotebookSync(notebookId)
        if (pages.isEmpty()) return null

        return when (format) {
            ExportFormat.TEXT -> {
                val file = File.createTempFile("notebook_${notebook.id}", ".txt")
                val contents = pages.map { page -> pageRepo.readContent(page.id) ?: "" }
                val content = contents.joinToString("\n\n${"-".repeat(50)}\n\n")
                file.writeText(content, Charsets.UTF_8)
                file
            }
            ExportFormat.MARKDOWN -> {
                val file = File.createTempFile("notebook_${notebook.id}", ".md")
                val contents = pages.map { page -> "# ${page.title}\n\n${pageRepo.readContent(page.id) ?: ""}" }
                val content = contents.joinToString("\n\n---\n\n")
                file.writeText(content, Charsets.UTF_8)
                file
            }
            ExportFormat.ZIP -> {
                val file = File.createTempFile("notebook_${notebook.id}", ".zip")
                val zipFile = ZipFile(file)
                pages.forEach { page ->
                    val content = pageRepo.readContent(page.id) ?: ""
                    val tempFile = File.createTempFile("page_${page.id}", ".txt")
                    tempFile.writeText(content, Charsets.UTF_8)
                    val params = ZipParameters().apply {
                        fileNameInZip = "${page.title}.txt"
                    }
                    zipFile.addFile(tempFile, params)
                    tempFile.delete()
                }
                file
            }
        }
    }

    /**
     * 完整备份 - 将所有数据打包为 ZIP 文件
     * 包含：所有笔记本、活页纸、标签、设置、正文文件
     */
    suspend fun fullBackup(): File {
        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
        val tempDir = File(fileStorage.backupDir.parentFile, "backup_tmp_$timestamp").apply {
            mkdirs()
        }

        try {
            // 1. 收集所有数据（取当前快照）
            val notebookEntities = notebookRepo.getAllNotebooks().first()
            val pageEntities = pageRepo.getAllPages()
            val tagEntities = tagDao.getAllTags()
            val settingEntities = settingDao.getAllSettings()
                .filterNot { it.key == SETTING_AI_API_KEY }

            // 2. 构建备份数据
            val backupData = FullBackupData(
                manifest = BackupManifest(timestamp = System.currentTimeMillis()),
                notebooks = notebookEntities.map { it.toBackupNotebook() },
                pages = pageEntities.map { it.toBackupPage() },
                tags = tagEntities.map { it.toBackupTag() },
                settings = settingEntities.map { it.toBackupSetting() },
                files = emptyList()
            )

            // 3. 写入 JSON 文件到临时目录
            File(tempDir, FILE_MANIFEST).writeText(
                gson.toJson(backupData.manifest), Charsets.UTF_8
            )
            File(tempDir, FILE_NOTEBOOKS).writeText(
                gson.toJson(backupData.notebooks), Charsets.UTF_8
            )
            File(tempDir, FILE_PAGES).writeText(
                gson.toJson(backupData.pages), Charsets.UTF_8
            )
            File(tempDir, FILE_TAGS).writeText(
                gson.toJson(backupData.tags), Charsets.UTF_8
            )
            File(tempDir, FILE_SETTINGS).writeText(
                gson.toJson(backupData.settings), Charsets.UTF_8
            )

            // 4. 创建 ZIP 文件
            val zipFile = File(fileStorage.backupDir, "backup_$timestamp.zip")
            val zipOut = ZipFile(zipFile)

            // 添加 JSON 文件
            listOf(
                FILE_MANIFEST, FILE_NOTEBOOKS, FILE_PAGES,
                FILE_TAGS, FILE_SETTINGS
            ).forEach { jsonFile ->
                zipOut.addFile(File(tempDir, jsonFile), ZipParameters().apply {
                    isEncryptFiles = false
                })
            }

            // 添加正文文件
            fileStorage.getAllContentFiles().forEach { contentFile ->
                zipOut.addFile(contentFile, ZipParameters().apply {
                    fileNameInZip = "$DIR_FILES/${contentFile.name}"
                    isEncryptFiles = false
                })
            }

            // 5. 清理临时文件和目录
            listOf(FILE_MANIFEST, FILE_NOTEBOOKS, FILE_PAGES, FILE_TAGS, FILE_SETTINGS)
                .forEach { File(tempDir, it).delete() }
            tempDir.deleteRecursively()

            return zipFile
        } catch (e: Exception) {
            tempDir.deleteRecursively()
            throw e
        }
    }

    /**
     * 从 ZIP 文件恢复全部数据
     */
    suspend fun restoreFromZip(zipFile: File): Boolean {
        return try {
            // 1. 解压到临时目录
            val timestamp = System.currentTimeMillis()
            val tempDir = File(fileStorage.backupDir.parentFile, "restore_tmp_$timestamp").apply {
                mkdirs()
            }

            val zipIn = ZipFile(zipFile)
            zipIn.extractAll(tempDir.absolutePath)

            // 2. 检查完整性 - manifest.json 必须存在
            val manifestFile = File(tempDir, FILE_MANIFEST)
            if (!manifestFile.exists()) {
                tempDir.deleteRecursively()
                return false
            }

            // 3. 解析 JSON 数据
            val manifest = gson.fromJson(
                manifestFile.readText(Charsets.UTF_8),
                BackupManifest::class.java
            )
            val notebooks = gson.fromJson(
                File(tempDir, FILE_NOTEBOOKS).readText(Charsets.UTF_8),
                object : TypeToken<List<BackupNotebook>>() {}.type
            ) as List<BackupNotebook>
            val pages = gson.fromJson(
                File(tempDir, FILE_PAGES).readText(Charsets.UTF_8),
                object : TypeToken<List<BackupPage>>() {}.type
            ) as List<BackupPage>
            val tags = gson.fromJson(
                File(tempDir, FILE_TAGS).readText(Charsets.UTF_8),
                object : TypeToken<List<BackupTag>>() {}.type
            ) as List<BackupTag>
            val settings = gson.fromJson(
                File(tempDir, FILE_SETTINGS).readText(Charsets.UTF_8),
                object : TypeToken<List<BackupSetting>>() {}.type
            ) as List<BackupSetting>

            // 4. 清空现有数据库（先清子表再清父表）
            tagDao.deleteAllTags()
            pageDao.deleteAllPages()
            notebookDao.deleteAllNotebooks()
            settingDao.clearAllSettings()

            // 5. 插入笔记本
            notebooks.forEach { backupNotebook ->
                notebookDao.insertNotebook(backupNotebook.toEntity())
            }

            // 6. 插入活页纸
            pages.forEach { backupPage ->
                pageDao.insertPage(backupPage.toEntity())
            }

            // 7. 插入标签
            tags.forEach { backupTag ->
                tagDao.insertTag(backupTag.toEntity())
            }

            // 8. 插入设置
            settings.forEach { backupSetting ->
                settingDao.upsertSetting(backupSetting.toEntity())
            }

            // 9. 恢复正文文件
            val filesDir = File(tempDir, DIR_FILES)
            if (filesDir.exists() && filesDir.isDirectory) {
                filesDir.listFiles()?.forEach { contentFile ->
                    val content = contentFile.readText(Charsets.UTF_8)
                    fileStorage.writeContent(contentFile.name, content)
                }
            }

            // 10. 清理临时目录
            tempDir.deleteRecursively()

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // ==================== 转换辅助方法 ====================

    /**
     * 将 NotebookEntity 转为备份模型
     */
    private fun NotebookEntity.toBackupNotebook(): BackupNotebook {
        return BackupNotebook(
            id = id,
            name = name,
            coverColor = coverColor,
            coverImageUri = coverImageUri,
            sortOrder = sortOrder,
            pageCount = pageCount,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    /**
     * 将 PageEntity 转为备份模型
     */
    private fun PageEntity.toBackupPage(): BackupPage {
        return BackupPage(
            id = id,
            notebookId = notebookId,
            title = title,
            fileName = fileName,
            sortOrder = sortOrder,
            wordCount = wordCount,
            tagIds = tagIds,
            vectorId = vectorId,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    /**
     * 将 TagEntity 转为备份模型
     */
    private fun TagEntity.toBackupTag(): BackupTag {
        return BackupTag(
            id = id,
            pageId = pageId,
            name = name,
            createdAt = createdAt
        )
    }

    /**
     * 将 SettingEntity 转为备份模型
     */
    private fun SettingEntity.toBackupSetting(): BackupSetting {
        return BackupSetting(
            key = key,
            value = value,
            updatedAt = updatedAt
        )
    }

    /**
     * 将备份模型转为 NotebookEntity
     */
    private fun BackupNotebook.toEntity(): NotebookEntity {
        return NotebookEntity(
            id = id,
            name = name,
            coverColor = coverColor,
            coverImageUri = coverImageUri,
            sortOrder = sortOrder,
            pageCount = pageCount,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    /**
     * 将备份模型转为 PageEntity
     */
    private fun BackupPage.toEntity(): PageEntity {
        return PageEntity(
            id = id,
            notebookId = notebookId,
            title = title,
            fileName = fileName,
            sortOrder = sortOrder,
            wordCount = wordCount,
            tagIds = tagIds,
            vectorId = vectorId,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    /**
     * 将备份模型转为 TagEntity
     */
    private fun BackupTag.toEntity(): TagEntity {
        return TagEntity(
            id = id,
            pageId = pageId,
            name = name,
            createdAt = createdAt
        )
    }

    /**
     * 将备份模型转为 SettingEntity
     */
    private fun BackupSetting.toEntity(): SettingEntity {
        return SettingEntity(
            key = key,
            value = value,
            updatedAt = updatedAt
        )
    }
}
