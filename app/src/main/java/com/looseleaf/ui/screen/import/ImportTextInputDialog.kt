package com.looseleaf.ui.screen.import

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.looseleaf.R

/**
 * Text input dialog with title+content fields and import submit logic.
 *
 * @param initialText Pre-populated text (e.g. from clipboard)
 * @param onDismiss Called when user cancels
 * @param onImport Called with (text, title) when user confirms import
 */
@Composable
internal fun TextInputDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onImport: (text: String, title: String) -> Unit
) {
    var text by remember { mutableStateOf(initialText) }
    var title by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = { Text(stringResource(R.string.import_text_input_title), fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.import_text_input_title_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.import_text_input_content_label)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    minLines = 5
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(text, title) },
                enabled = text.isNotBlank()
            ) {
                Text(stringResource(R.string.import_text_input_submit))
            }
        },
        dismissButton = {
            TextButton(onClick = { onDismiss() }) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}
