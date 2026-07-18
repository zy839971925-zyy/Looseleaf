package com.looseleaf.ui.screen.export

import android.net.Uri
import com.looseleaf.domain.model.ExportFormat
import com.looseleaf.ui.component.OperationState

/**
 * Immutable single-notebook export screen state owned by [ExportViewModel].
 *
 * - [selectedFormat] is set before SAF CreateDocument is launched.
 * - [operation] follows the shared [OperationState] lifecycle used by Home/Import.
 */
data class ExportUiState(
    val selectedFormat: ExportFormat? = null,
    val operation: OperationState<Uri> = OperationState.Idle
)
