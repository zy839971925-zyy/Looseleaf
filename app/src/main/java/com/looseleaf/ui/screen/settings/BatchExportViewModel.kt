package com.looseleaf.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.looseleaf.LooseleafApp
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.entity.NotebookEntity
import com.looseleaf.data.repository.NotebookRepository
import com.looseleaf.data.repository.PageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import java.io.File

/**
 * 批量导出 ViewModel
 * 管理批量导出流程和状态
 */
sealed class BatchExportState {
    data class Ready(val notebooks: List<NotebookEntity>) : BatchExportState()
    data object Exporting : BatchExportState()
    data object Completed : BatchExportState()
    data class Error(val message: String) : BatchExportState()
}

class BatchExportViewModel(
    private val notebookRepository: NotebookRepository,
    private val pageRepository: PageRepository,
    private val application: LooseleafApp
) : ViewModel() {

    private val _selectedNotebooks = MutableStateFlow<Set<Long>>(emptySet())
    val selectedNotebooks: StateFlow<Set<Long>> = _selectedNotebooks.asStateFlow()

    private val _state = MutableStateFlow<BatchExportState?>(null)
    val state: StateFlow<BatchExportState?> = _state.asStateFlow()

    private val _currentNotebook = MutableStateFlow<String>("")
    val currentNotebook: StateFlow<String> = _currentNotebook.asStateFlow()

    private val _progressPercent = MutableStateFlow(0)
    val progressPercent: StateFlow<Int> = _progressPercent.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _allNotebooks = MutableStateFlow<List<NotebookEntity>>(emptyList())
    val allNotebooks: StateFlow<List<NotebookEntity>> = _allNotebooks.asStateFlow()

    init {
        loadNotebooks()
    }

    private fun loadNotebooks() {
        viewModelScope.launch {
            notebookRepository.getAllNotebooks().collect { notebooks ->
                _allNotebooks.value = notebooks
                _state.value = BatchExportState.Ready(notebooks)
            }
        }
    }

    fun toggleSelection(notebookId: Long) {
        _selectedNotebooks.value = _selectedNotebooks.value.toMutableSet().apply {
            if (contains(notebookId)) remove(notebookId) else add(notebookId)
        }
    }

    fun selectAll() {
        _selectedNotebooks.value = _allNotebooks.value.map { it.id }.toSet()
    }

    fun deselectAll() {
        _selectedNotebooks.value = emptySet()
    }

    fun exportSelected(safeUri: android.net.Uri) {
        val selectedIds = _selectedNotebooks.value
        if (selectedIds.isEmpty()) {
            _errorMessage.value = "请先选择至少一个活页本"
            return
        }

        val notebooksToExport = _allNotebooks.value.filter { it.id in selectedIds }
        val total = notebooksToExport.size

        viewModelScope.launch {
            _state.value = BatchExportState.Completed
            _progressPercent.value = 0

            val zipFile = File.createTempFile("batch_export_", ".zip")
            val zip = ZipFile(zipFile)

            var completed = 0
            var hadError = false

            for (notebook in notebooksToExport) {
                _currentNotebook.value = notebook.name
                try {
                    val pages = pageRepository.getPagesByNotebookSync(notebook.id)
                    for (page in pages) {
                        val content = pageRepository.readContent(page.id) ?: ""
                        val tempFile = File.createTempFile("page_${page.id}", ".txt")
                        tempFile.writeText(content, Charsets.UTF_8)
                        val params = ZipParameters().apply {
                            fileNameInZip = "${notebook.name}/${page.title}.txt"
                        }
                        zip.addFile(tempFile, params)
                        tempFile.delete()
                    }
                } catch (e: Exception) {
                    hadError = true
                }

                completed++
                _progressPercent.value = (completed * 100 / total)
            }

            // Write to SAF
            try {
                zipFile.inputStream().use { `in` ->
                    application.contentResolver.openOutputStream(safeUri)?.use { out ->
                        `in`.copyTo(out)
                    }
                }
                zipFile.delete()
            } catch (e: Exception) {
                zipFile.delete()
                hadError = true
                _errorMessage.value = "保存失败：${e.message}"
                _state.value = BatchExportState.Error(e.message ?: "保存失败")
                return@launch
            }

            if (hadError) {
                _state.value = BatchExportState.Error("部分导出失败")
            } else {
                _state.value = BatchExportState.Completed
            }
        }
    }

    companion object {
        fun createFactory(database: AppDatabase, application: LooseleafApp): Factory {
            return Factory(database, application)
        }
    }

    class Factory(
        private val database: AppDatabase,
        private val application: LooseleafApp
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val notebookRepo = NotebookRepository(database.notebookDao())
            val pageRepo = PageRepository(
                database.pageDao(),
                database.tagDao(),
                com.looseleaf.LooseleafApp.getFileStorage()
            )
            return BatchExportViewModel(notebookRepo, pageRepo, application) as T
        }
    }
}
