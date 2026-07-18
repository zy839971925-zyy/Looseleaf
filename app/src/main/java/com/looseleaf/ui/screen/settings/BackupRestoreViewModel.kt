package com.looseleaf.ui.screen.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.looseleaf.LooseleafApp
import com.looseleaf.data.dao.NotebookDao
import com.looseleaf.data.dao.PageDao
import com.looseleaf.data.dao.SettingDao
import com.looseleaf.data.dao.TagDao
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.repository.NotebookRepository
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.data.repository.SettingRepository
import com.looseleaf.data.storage.FileStorageManager
import com.looseleaf.domain.service.ExportBackupService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * 备份/恢复 ViewModel
 * 管理完整备份和从备份文件恢复的流程
 */
class BackupRestoreViewModel(
    private val exportBackupService: ExportBackupService,
    private val fileStorage: FileStorageManager,
    private val context: Context
) : ViewModel() {

    sealed interface BackupState {
        object Idle : BackupState
        object PerformingBackup : BackupState
        object PerformingRestore : BackupState
        data class Success(val message: String) : BackupState
        data class Error(val message: String) : BackupState
    }

    private val _backupState = MutableStateFlow<BackupState>(BackupState.Idle)
    val backupState: StateFlow<BackupState> = _backupState.asStateFlow()

    private val _lastBackupTime = MutableStateFlow<String?>(null)
    val lastBackupTime: StateFlow<String?> = _lastBackupTime.asStateFlow()

    init {
        checkLastBackup()
    }

    /**
     * 检查上次备份时间
     */
    private fun checkLastBackup() {
        viewModelScope.launch {
            val backups = fileStorage.getAllBackups()
            _lastBackupTime.value = if (backups.isNotEmpty()) {
                val latest = backups.maxByOrNull { it.lastModified() }
                latest?.let {
                    com.looseleaf.util.DateUtils.formatDateTime(it.lastModified())
                }
            } else {
                null
            }
        }
    }

    /**
     * 执行完整备份
     */
    fun performBackup() {
        viewModelScope.launch {
            _backupState.value = BackupState.PerformingBackup
            try {
                val backupFile = exportBackupService.fullBackup()
                fileStorage.saveBackup(backupFile)
                _lastBackupTime.value = com.looseleaf.util.DateUtils.formatDateTime(System.currentTimeMillis())
                _backupState.value = BackupState.Success("备份成功: ${backupFile.name}")
                // 清理备份目录中的临时备份文件
                backupFile.delete()
            } catch (e: Exception) {
                _backupState.value = BackupState.Error("备份失败: ${e.message}")
            }
        }
    }

    /**
     * 从文件选择器选择的 ZIP 文件恢复
     */
    fun restoreFromZip(uri: Uri) {
        viewModelScope.launch {
            _backupState.value = BackupState.PerformingRestore
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                if (inputStream == null) {
                    _backupState.value = BackupState.Error("无法读取备份文件")
                    return@launch
                }

                // 将备份内容保存到临时文件
                val tempFile = File(context.cacheDir, "restore_backup_${System.currentTimeMillis()}.zip")
                inputStream.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }

                val success = exportBackupService.restoreFromZip(tempFile)
                tempFile.delete()

                if (success) {
                    _backupState.value = BackupState.Success("恢复成功，请重启应用以生效")
                } else {
                    _backupState.value = BackupState.Error("恢复失败: 备份文件格式无效")
                }
            } catch (e: Exception) {
                _backupState.value = BackupState.Error("恢复失败: ${e.message}")
            }
        }
    }

    /**
     * 清除当前状态
     */
    fun clearState() {
        _backupState.value = BackupState.Idle
    }

    companion object {
        fun createFactory(
            database: AppDatabase,
            application: LooseleafApp
        ): Factory {
            return Factory(database, application)
        }
    }

    class Factory(
        private val database: AppDatabase,
        private val application: LooseleafApp
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val fileStorage = com.looseleaf.LooseleafApp.getFileStorage()
            val notebookRepo = NotebookRepository(database.notebookDao())
            val pageRepo = PageRepository(
                database.pageDao(),
                database.tagDao(),
                fileStorage
            )
            val settingRepo = SettingRepository(database.settingDao())
            val exportBackupService = ExportBackupService(
                fileStorage,
                notebookRepo,
                pageRepo,
                settingRepo,
                database.notebookDao(),
                database.pageDao(),
                database.tagDao(),
                database.settingDao()
            )
            return BackupRestoreViewModel(
                exportBackupService,
                fileStorage,
                application.applicationContext
            ) as T
        }
    }
}
