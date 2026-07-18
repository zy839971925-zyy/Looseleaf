package com.looseleaf.ui.screen.export

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.looseleaf.LooseleafApp
import com.looseleaf.R
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.repository.NotebookRepository
import com.looseleaf.data.repository.PageRepository
import com.looseleaf.domain.model.ExportFormat
import com.looseleaf.domain.service.ExportBackupService
import com.looseleaf.ui.component.OperationState
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Single-notebook export ViewModel — owns format choice and awaitable OperationState.
 *
 * Transitions:
 *  - Idle → Running is set **synchronously** before async work in [exportTo]
 *  - Running → Succeeded(uri) only after exporter produces a file **and** [writeOutput] finishes
 *  - Running → Failed(messageResId) on empty export / service / write errors (recoverable)
 *  - [reset] / dismiss clears choice without starting export
 */
class ExportViewModel(
    private val notebookId: Long,
    private val exportNotebook: suspend (notebookId: Long, format: ExportFormat) -> File?,
    private val writeOutput: (Uri, File) -> Unit
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExportUiState())
    val uiState: StateFlow<ExportUiState> = _uiState.asStateFlow()

    fun selectFormat(format: ExportFormat) {
        _uiState.update { it.copy(selectedFormat = format) }
    }

    /**
     * Export the currently selected format to [uri].
     * No-ops if a format has not been selected or an export is already running.
     */
    fun exportTo(uri: Uri) {
        val format = _uiState.value.selectedFormat ?: return
        if (_uiState.value.operation is OperationState.Running) return

        _uiState.update {
            it.copy(operation = OperationState.Running(R.string.export_progress_text))
        }

        viewModelScope.launch {
            try {
                val file = exportNotebook(notebookId, format)
                    ?: throw NoPagesToExportException()
                try {
                    writeOutput(uri, file)
                } finally {
                    file.delete()
                }
                _uiState.update {
                    it.copy(operation = OperationState.Succeeded(uri))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        operation = OperationState.Failed(
                            messageResId = mapErrorMessage(e),
                            cause = e
                        )
                    )
                }
            }
        }
    }

    /**
     * Clear format choice and operation (dismiss / retry to Idle).
     * Does not start export.
     */
    fun reset() {
        _uiState.value = ExportUiState()
    }

    private fun mapErrorMessage(error: Throwable): Int {
        return when (error) {
            is NoPagesToExportException -> R.string.export_no_pages
            is IOException -> R.string.export_retry
            is SecurityException -> R.string.export_retry
            else -> R.string.export_failed
        }
    }

    private class NoPagesToExportException :
        IllegalStateException("export produced no pages")

    companion object {
        fun createFactory(
            database: AppDatabase,
            application: LooseleafApp,
            notebookId: Long
        ): Factory {
            return Factory(database, application, notebookId)
        }
    }

    class Factory(
        private val database: AppDatabase,
        private val application: LooseleafApp,
        private val notebookId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val fileStorage = LooseleafApp.getFileStorage()
            val notebookRepo = NotebookRepository(database.notebookDao())
            val pageRepo = PageRepository(
                database.pageDao(),
                database.tagDao(),
                fileStorage,
                notebookRepo
            )
            val settingRepo = com.looseleaf.data.repository.SettingRepository(database.settingDao())
            val exportService = ExportBackupService(
                fileStorage,
                notebookRepo,
                pageRepo,
                settingRepo,
                database.notebookDao(),
                database.pageDao(),
                database.tagDao(),
                database.settingDao()
            )
            val writeOutput: (Uri, File) -> Unit = { uri, file ->
                application.contentResolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(file).use { input -> input.copyTo(out) }
                } ?: throw IOException("unable to open export destination")
            }
            return ExportViewModel(
                notebookId = notebookId,
                exportNotebook = exportService::exportNotebook,
                writeOutput = writeOutput
            ) as T
        }
    }
}
