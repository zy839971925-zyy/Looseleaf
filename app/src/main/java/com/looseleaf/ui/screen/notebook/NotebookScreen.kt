package com.looseleaf.ui.screen.notebook

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.looseleaf.R
import com.looseleaf.domain.model.Page
import com.looseleaf.ui.component.OperationState
import com.looseleaf.ui.theme.LooseleafTokens
import com.looseleaf.util.DateUtils
import kotlinx.coroutines.launch

/**
 * Notebook detail: stable LazyColumn page list with visible create / import / overflow rename+delete.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotebookScreen(
    uiState: NotebookUiState,
    snackbarHostState: SnackbarHostState,
    onCreatePage: suspend () -> Long,
    onOpenPage: (Long) -> Unit,
    onDeletePage: (Long) -> Unit,
    onRenamePage: (Page, String) -> Unit,
    onImport: () -> Unit,
    onExportNotebook: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateBack: () -> Unit,
    onClearOperation: () -> Unit,
    onConsumeImportRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showNotebookMenu by remember { mutableStateOf(false) }
    var overflowPage by remember { mutableStateOf<Page?>(null) }
    var pendingDelete by remember { mutableStateOf<Page?>(null) }
    var renameTarget by remember { mutableStateOf<Page?>(null) }
    var renameText by remember { mutableStateOf("") }

    LaunchedEffect(uiState.operation) {
        when (val op = uiState.operation) {
            is OperationState.Succeeded<*> -> {
                snackbarHostState.showSnackbar(context.getString(R.string.notebook_operation_success))
                onClearOperation()
            }
            is OperationState.Failed -> {
                snackbarHostState.showSnackbar(context.getString(op.messageResId))
                onClearOperation()
            }
            else -> Unit
        }
    }

    LaunchedEffect(uiState.importPending) {
        if (uiState.importPending) {
            onImport()
            onConsumeImportRequest()
        }
    }

    val notebookName = uiState.notebook?.name.orEmpty()
        .ifBlank { stringResource(R.string.page_untitled) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = notebookName,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.common_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            scope.launch {
                                val pageId = onCreatePage()
                                if (pageId > 0L) {
                                    onOpenPage(pageId)
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.notebook_new_page)
                        )
                    }
                    IconButton(onClick = onNavigateToSearch) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.notebook_search)
                        )
                    }
                    Box {
                        IconButton(onClick = { showNotebookMenu = true }) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = stringResource(R.string.notebook_more)
                            )
                        }
                        DropdownMenu(
                            expanded = showNotebookMenu,
                            onDismissRequest = { showNotebookMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.notebook_import_content)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.UploadFile, contentDescription = null)
                                },
                                onClick = {
                                    showNotebookMenu = false
                                    onImport()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.notebook_export)) },
                                onClick = {
                                    showNotebookMenu = false
                                    onExportNotebook()
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        val isRunning = uiState.operation is OperationState.Running
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (uiState.pages.isEmpty() && !isRunning) {
                EmptyPagesState(
                    onCreateClick = {
                        scope.launch {
                            val pageId = onCreatePage()
                            if (pageId > 0L) onOpenPage(pageId)
                        }
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = LooseleafTokens.contentSpacing,
                        end = LooseleafTokens.contentSpacing,
                        top = LooseleafTokens.compactSpacing,
                        bottom = LooseleafTokens.screenPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(LooseleafTokens.compactSpacing),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = uiState.pages,
                        key = { it.id }
                    ) { page ->
                        PageListRow(
                            page = page,
                            preview = uiState.pagePreviews[page.id].orEmpty(),
                            menuExpanded = overflowPage?.id == page.id,
                            onOpen = { onOpenPage(page.id) },
                            onMore = { overflowPage = page },
                            onDismissMenu = { overflowPage = null },
                            onRename = {
                                overflowPage = null
                                renameTarget = page
                                renameText = page.title
                            },
                            onDelete = {
                                overflowPage = null
                                pendingDelete = page
                            }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    }
                }
            }

            if (isRunning) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = {
                Text(
                    text = stringResource(R.string.notebook_rename_page_title),
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text(stringResource(R.string.notebook_rename_page)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameText.isNotBlank()) {
                            onRenamePage(target, renameText)
                            renameTarget = null
                        }
                    },
                    enabled = renameText.isNotBlank()
                ) {
                    Text(stringResource(R.string.common_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.notebook_delete_page),
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.notebook_delete_page_confirm,
                        target.title.ifBlank { context.getString(R.string.page_untitled) }
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePage(target.id)
                        pendingDelete = null
                    }
                ) {
                    Text(stringResource(R.string.common_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@Composable
private fun PageListRow(
    page: Page,
    preview: String,
    menuExpanded: Boolean,
    onOpen: () -> Unit,
    onMore: () -> Unit,
    onDismissMenu: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val title = page.title.ifBlank { stringResource(R.string.page_untitled) }
    val updated = DateUtils.formatDateTime(page.updatedAt)
    val meta = stringResource(R.string.page_words, page.wordCount) + " · " + updated
    val body = preview.ifBlank { stringResource(R.string.page_double_tap_edit) }

    ListItem(
        headlineContent = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Column {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        trailingContent = {
            Box {
                IconButton(onClick = onMore) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = stringResource(R.string.notebook_page_options)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = onDismissMenu
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.notebook_rename_page)) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Edit, contentDescription = null)
                        },
                        onClick = onRename
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.common_delete)) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Delete, contentDescription = null)
                        },
                        onClick = onDelete
                    )
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    )
}

@Composable
private fun EmptyPagesState(onCreateClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .clickable(onClick = onCreateClick)
                .padding(LooseleafTokens.screenPadding)
        ) {
            Icon(
                imageVector = Icons.Outlined.NoteAlt,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.notebook_no_pages),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Text(
                text = stringResource(R.string.notebook_create_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
            )
        }
    }
}
