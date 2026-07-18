package com.looseleaf.ui.screen.import

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.looseleaf.R

/**
 * File type selection dialog (all/text/pdf/word/zip) with 4 launcher callbacks.
 */
@Composable
internal fun FilePickerDialog(
    onDismiss: () -> Unit,
    onAllSelected: () -> Unit,
    onTextSelected: () -> Unit,
    onPdfSelected: () -> Unit,
    onWordSelected: () -> Unit,
    onZipSelected: () -> Unit
) {
    var selectedType by remember { mutableStateOf("all") }

    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = { Text(stringResource(R.string.import_select_file_type), fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.import_file_type_all), style = MaterialTheme.typography.bodyMedium)
                FilterChip(
                    selected = selectedType == "all",
                    onClick = { selectedType = "all" },
                    label = { Text(stringResource(R.string.import_file_type_all)) }
                )
                FilterChip(
                    selected = selectedType == "text",
                    onClick = { selectedType = "text" },
                    label = { Text(stringResource(R.string.import_file_type_text)) }
                )
                FilterChip(
                    selected = selectedType == "pdf",
                    onClick = { selectedType = "pdf" },
                    label = { Text(stringResource(R.string.import_file_type_pdf)) }
                )
                FilterChip(
                    selected = selectedType == "word",
                    onClick = { selectedType = "word" },
                    label = { Text(stringResource(R.string.import_file_type_word)) }
                )
                FilterChip(
                    selected = selectedType == "zip",
                    onClick = { selectedType = "zip" },
                    label = { Text(stringResource(R.string.import_file_type_zip)) }
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                when (selectedType) {
                    "all" -> onAllSelected()
                    "text" -> onTextSelected()
                    "pdf" -> onPdfSelected()
                    "word" -> onWordSelected()
                    "zip" -> onZipSelected()
                    else -> onAllSelected()
                }
            }) {
                Text(stringResource(R.string.common_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = { onDismiss() }) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}
