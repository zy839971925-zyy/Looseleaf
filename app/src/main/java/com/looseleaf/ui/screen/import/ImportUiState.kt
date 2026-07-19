package com.looseleaf.ui.screen.import

import com.looseleaf.domain.model.ImportSource
import com.looseleaf.domain.model.SplitMode
import com.looseleaf.ui.component.OperationState

/**
 * Immutable Import screen state owned by [ImportViewModel].
 */
data class ImportUiState(
    val source: ImportSource? = null,
    val splitMode: SplitMode = SplitMode.NONE,
    val emptyLineThreshold: Int = 2,
    val useMarkdownHeaders: Boolean = true,
    val useChineseChapterPattern: Boolean = true,
    val deduplicateEnabled: Boolean = false,
    val notebookId: Long = -1L,
    val notebookName: String = "",
    val operation: OperationState<ImportSummary> = OperationState.Idle,
    /**
     * Determinate import progress in `0f..1f` when the engine reports it.
     * Null keeps the indeterminate LinearProgressIndicator fallback.
     */
    val progress: Float? = null
)

/**
 * Successful import result: how many pages landed in which notebook.
 */
data class ImportSummary(
    val importedCount: Int,
    val notebookId: Long
)
