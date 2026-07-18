package com.looseleaf.ui.screen.notebook

import com.looseleaf.domain.model.Notebook
import com.looseleaf.domain.model.Page
import com.looseleaf.ui.component.OperationState

/**
 * Immutable Notebook detail state owned by [NotebookViewModel].
 */
data class NotebookUiState(
    val notebook: Notebook? = null,
    val pages: List<Page> = emptyList(),
    val operation: OperationState<Nothing> = OperationState.Idle,
    val selection: Set<Long> = emptySet(),
    /** Short body previews keyed by page id for list rows. */
    val pagePreviews: Map<Long, String> = emptyMap(),
    /** One-shot signal for navigating to the import flow. */
    val importPending: Boolean = false
)
