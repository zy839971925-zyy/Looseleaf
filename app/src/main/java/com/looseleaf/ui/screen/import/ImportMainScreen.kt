package com.looseleaf.ui.screen.import

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.looseleaf.R
import com.looseleaf.domain.model.SplitMode
import com.looseleaf.ui.component.OperationState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Content import screen bound to [ImportUiState].
 *
 * - No empty "Start import" action: choosing a source runs the import once.
 * - Running / Succeeded / Failed are driven by [uiState.operation].
 * - On Succeeded, the user acknowledges before navigation (documented auto-route path
 *   also available via [onImportComplete] after acknowledge).
 * - On Failed, retry and change-source actions are shown.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(
    uiState: ImportUiState,
    sharedText: String?,
    onNavigateBack: () -> Unit,
    onImportComplete: (ImportSummary) -> Unit,
    onImportText: (title: String?, content: String) -> Unit,
    onImportFile: (File) -> Unit,
    onSetSplitMode: (SplitMode) -> Unit,
    onSetEmptyLineThreshold: (Int) -> Unit,
    onSetUseMarkdownHeaders: (Boolean) -> Unit,
    onSetUseChineseChapterPattern: (Boolean) -> Unit,
    onSetDeduplicateEnabled: (Boolean) -> Unit,
    onClearOperation: () -> Unit,
    onReportInputFailure: () -> Unit = {},
    onEnsureNotebook: suspend () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showSplitOptions by remember { mutableStateOf(sharedText != null) }
    var clipboardText by remember { mutableStateOf(sharedText.orEmpty()) }
    var showTextInputDialog by remember { mutableStateOf(false) }
    var showFilePickerDialog by remember { mutableStateOf(false) }
    var pendingRetry by remember { mutableStateOf<PendingImport?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val operation = uiState.operation
    val isRunning = operation is OperationState.Running

    LaunchedEffect(sharedText, uiState.notebookId) {
        if (!sharedText.isNullOrBlank() && uiState.notebookId < 0L) {
            onEnsureNotebook()
        }
    }

    LaunchedEffect(sharedText) {
        if (!sharedText.isNullOrBlank()) {
            clipboardText = sharedText
            showTextInputDialog = true
        }
    }

    fun stageAndImport(uri: Uri) {
        scope.launch {
            val file = withContext(Dispatchers.IO) { uriToFile(context, uri) }
            if (file == null) {
                // Recoverable input/staging failure — surface Failed so the user can retry
                // or change source instead of silently reopening the picker only.
                onReportInputFailure()
                return@launch
            }
            pendingRetry = PendingImport.File(file)
            onImportFile(file)
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { stageAndImport(it) }
    }
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { stageAndImport(it) }
    }
    val wordPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { stageAndImport(it) }
    }
    val zipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { stageAndImport(it) }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.import_title),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, enabled = !isRunning) {
                        Icon(
                            Icons.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.common_back)
                        )
                    }
                }
                // Empty "Start import" action intentionally removed — source selection starts work.
            )
        },
        content = { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.import_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                val sourcesEnabled = !isRunning && operation !is OperationState.Succeeded<*>

                ImportOptionCard(
                    icon = Icons.Outlined.UploadFile,
                    title = stringResource(R.string.import_from_file),
                    description = stringResource(R.string.import_from_file_desc),
                    enabled = sourcesEnabled,
                    onClick = { showFilePickerDialog = true }
                )

                ImportOptionCard(
                    icon = Icons.Outlined.ContentPaste,
                    title = stringResource(R.string.import_clipboard),
                    description = stringResource(R.string.import_clipboard_desc),
                    enabled = sourcesEnabled,
                    onClick = {
                        try {
                            val clipboard =
                                context.getSystemService(android.content.ClipboardManager::class.java)
                            val primaryClip = clipboard?.primaryClip
                            clipboardText = if (primaryClip != null && primaryClip.itemCount > 0) {
                                primaryClip.getItemAt(0).text?.toString().orEmpty()
                            } else {
                                ""
                            }
                        } catch (_: SecurityException) {
                            clipboardText = ""
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            clipboardText = ""
                        }
                        showTextInputDialog = true
                    }
                )

                ImportOptionCard(
                    icon = Icons.Outlined.Edit,
                    title = stringResource(R.string.import_direct),
                    description = stringResource(R.string.import_direct_desc),
                    enabled = sourcesEnabled,
                    onClick = {
                        clipboardText = ""
                        showTextInputDialog = true
                    }
                )

                if (showSplitOptions) {
                    SplitOptionsCard(
                        selectedSplitMode = uiState.splitMode,
                        onSplitModeChanged = onSetSplitMode,
                        emptyLineThreshold = uiState.emptyLineThreshold,
                        onEmptyLineThresholdChanged = onSetEmptyLineThreshold,
                        useMarkdownHeaders = uiState.useMarkdownHeaders,
                        onUseMarkdownHeadersChanged = onSetUseMarkdownHeaders,
                        useChineseChapterPattern = uiState.useChineseChapterPattern,
                        onUseChineseChapterPatternChanged = onSetUseChineseChapterPattern,
                        deduplicateEnabled = uiState.deduplicateEnabled,
                        onDeduplicateEnabledChanged = onSetDeduplicateEnabled
                    )
                }

                TextButton(
                    onClick = { showSplitOptions = !showSplitOptions },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    enabled = !isRunning
                ) {
                    Text(
                        if (showSplitOptions) {
                            stringResource(R.string.import_hide_split)
                        } else {
                            stringResource(R.string.import_split_options)
                        }
                    )
                }

                when (val op = operation) {
                    is OperationState.Running -> {
                        val progress = uiState.progress
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        Row(
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(
                                text = if (progress != null) {
                                    stringResource(
                                        R.string.import_progress_percent,
                                        (progress * 100f).toInt().coerceIn(0, 100)
                                    )
                                } else {
                                    stringResource(op.labelResId)
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    is OperationState.Succeeded -> {
                        // Success: user acknowledges before navigation (no silent auto-route).
                        AlertDialog(
                            onDismissRequest = { /* require explicit acknowledge */ },
                            title = {
                                Text(
                                    stringResource(R.string.import_success_title),
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            text = {
                                Text(
                                    stringResource(
                                        R.string.import_success,
                                        op.value.importedCount
                                    )
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        onClearOperation()
                                        onImportComplete(op.value)
                                    }
                                ) {
                                    Text(stringResource(R.string.import_success_open_notebook))
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        onClearOperation()
                                        onNavigateBack()
                                    }
                                ) {
                                    Text(stringResource(R.string.common_done))
                                }
                            }
                        )
                    }
                    is OperationState.Failed -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(op.messageResId),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onClearOperation()
                                            when (val retry = pendingRetry) {
                                                is PendingImport.Text ->
                                                    onImportText(retry.title, retry.content)
                                                is PendingImport.File ->
                                                    onImportFile(retry.file)
                                                null -> {
                                                    // No payload to retry — open source picker.
                                                    showTextInputDialog = true
                                                }
                                            }
                                        }
                                    ) {
                                        Text(stringResource(R.string.import_retry))
                                    }
                                    TextButton(
                                        onClick = {
                                            onClearOperation()
                                            pendingRetry = null
                                            showTextInputDialog = false
                                            showFilePickerDialog = false
                                        }
                                    ) {
                                        Text(stringResource(R.string.import_change_source))
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }
    )

    if (showTextInputDialog && !isRunning) {
        TextInputDialog(
            initialText = clipboardText,
            onDismiss = { showTextInputDialog = false },
            onImport = { text, title ->
                showTextInputDialog = false
                val resolvedTitle = title.ifBlank { null }
                pendingRetry = PendingImport.Text(resolvedTitle, text)
                onImportText(resolvedTitle, text)
            }
        )
    }

    if (showFilePickerDialog && !isRunning) {
        FilePickerDialog(
            onDismiss = { showFilePickerDialog = false },
            onAllSelected = {
                showFilePickerDialog = false
                filePickerLauncher.launch("*/*")
            },
            onTextSelected = {
                showFilePickerDialog = false
                filePickerLauncher.launch("text/plain")
            },
            onPdfSelected = {
                showFilePickerDialog = false
                pdfPickerLauncher.launch("application/pdf")
            },
            onWordSelected = {
                showFilePickerDialog = false
                wordPickerLauncher.launch(
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                )
            },
            onZipSelected = {
                showFilePickerDialog = false
                zipPickerLauncher.launch("application/zip")
            }
        )
    }
}

private sealed class PendingImport {
    data class Text(val title: String?, val content: String) : PendingImport()
    data class File(val file: java.io.File) : PendingImport()
}

@Composable
private fun ImportOptionCard(
    icon: ImageVector,
    title: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                alpha = if (enabled) 0.3f else 0.15f
            )
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(description, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/**
 * Stage a content [uri] into a temp [File] for the import engine.
 *
 * The engine switches on [File.extension], so the staged file must keep a real
 * extension (from DISPLAY_NAME or MIME type). Extension-less temp files break
 * PDF / Word / ZIP / even plain text imports.
 */
private fun uriToFile(context: android.content.Context, uri: Uri): File? {
    return try {
        val resolver = context.contentResolver
        val inputStream = resolver.openInputStream(uri) ?: return null
        val displayName = resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            }
        val extFromName = displayName
            ?.substringAfterLast('.', missingDelimiterValue = "")
            ?.takeIf { it.isNotBlank() && it.length <= 8 && !it.contains(' ') }
            ?.lowercase()
        val extFromMime = when (resolver.getType(uri)?.lowercase()) {
            "text/plain" -> "txt"
            "text/markdown", "text/x-markdown" -> "md"
            "application/pdf" -> "pdf"
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "docx"
            "application/msword" -> "doc"
            "application/zip", "application/x-zip-compressed" -> "zip"
            else -> null
        }
        val ext = extFromName ?: extFromMime ?: "txt"
        val tempFile = File(context.cacheDir, "import_${System.currentTimeMillis()}.$ext")
        tempFile.outputStream().use { outputStream ->
            inputStream.copyTo(outputStream)
        }
        inputStream.close()
        tempFile
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}
