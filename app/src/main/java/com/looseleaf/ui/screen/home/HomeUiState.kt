package com.looseleaf.ui.screen.home

import com.looseleaf.domain.model.Notebook
import com.looseleaf.domain.model.Page
import com.looseleaf.ui.component.OperationState

/**
 * Immutable Home screen state owned by [HomeViewModel].
 */
data class HomeUiState(
    val notebooks: List<Notebook> = emptyList(),
    val recentPages: List<Page> = emptyList(),
    val operation: OperationState<Nothing> = OperationState.Idle,
    val contextNotebook: Notebook? = null
)
