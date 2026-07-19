package com.looseleaf.ui.screen.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.looseleaf.R
import com.looseleaf.domain.model.Notebook
import com.looseleaf.domain.model.Page
import com.looseleaf.ui.component.NotebookCoverCard
import com.looseleaf.ui.component.OperationState
import com.looseleaf.ui.theme.LooseleafTokens

/** Preset ARGB cover colors matching colors.xml notebook_color_* entries. */
private val CoverColorPresets = listOf(
    0xFFE57373.toInt(),
    0xFFF06292.toInt(),
    0xFFBA68C8.toInt(),
    0xFF9575CD.toInt(),
    0xFF7986CB.toInt(),
    0xFF64B5F6.toInt(),
    0xFF4DD0E1.toInt(),
    0xFF4DB6AC.toInt(),
    0xFF81C784.toInt(),
    0xFFAED581.toInt(),
    0xFFFFB74D.toInt(),
    0xFFFF8A65.toInt(),
    0xFFA1887F.toInt(),
    0xFF9E9E9E.toInt(),
    0xFFD97757.toInt()
)

/**
 * Home surface: recent pages + adaptive notebook grid with visible overflow actions.
 * Feedback is shown via the shared [snackbarHostState] owned by the root scaffold.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onCreateNotebook: (String) -> Unit,
    onRenameNotebook: (Notebook, String) -> Unit,
    onRequestDelete: (Notebook) -> Unit,
    onDeleteConfirmed: () -> Unit,
    onClearContextNotebook: () -> Unit,
    onClearOperation: () -> Unit,
    onOpenNotebook: (Notebook) -> Unit,
    onExportNotebook: (Notebook) -> Unit,
    onImportContent: () -> Unit,
    onOpenPage: (Page) -> Unit,
    onChangeCoverColor: (Notebook, Int) -> Unit,
    onPinToTop: (Notebook) -> Unit = {},
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCreateSheet by remember { mutableStateOf(false) }
    var notebookName by remember { mutableStateOf("") }
    var overflowNotebook by remember { mutableStateOf<Notebook?>(null) }
    var renameTarget by remember { mutableStateOf<Notebook?>(null) }
    var renameText by remember { mutableStateOf("") }
    var coverColorTarget by remember { mutableStateOf<Notebook?>(null) }

    // Surface operation feedback through the shared snackbar host.
    LaunchedEffect(uiState.operation) {
        when (val op = uiState.operation) {
            is OperationState.Succeeded<*> -> {
                snackbarHostState.showSnackbar(context.getString(R.string.home_operation_success))
                onClearOperation()
            }
            is OperationState.Failed -> {
                snackbarHostState.showSnackbar(context.getString(op.messageResId))
                onClearOperation()
            }
            else -> Unit
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_launcher_foreground_bitmap),
                            contentDescription = null,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(LooseleafTokens.smallCorner),
                            tint = Color.Unspecified
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateSheet = true },
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null
                    )
                },
                text = { Text(stringResource(R.string.home_fab_new)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = onNavigateToSearch) {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.nav_search)
                        )
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.nav_settings)
                        )
                    }
                }
            }
        }
    ) { padding ->
        val isRunning = uiState.operation is OperationState.Running
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (uiState.notebooks.isEmpty() && !isRunning) {
                EmptyState(onCreateClick = { showCreateSheet = true })
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    horizontalArrangement = Arrangement.spacedBy(LooseleafTokens.compactSpacing + 4.dp),
                    verticalArrangement = Arrangement.spacedBy(LooseleafTokens.compactSpacing + 4.dp),
                    contentPadding = PaddingValues(
                        start = LooseleafTokens.contentSpacing,
                        end = LooseleafTokens.contentSpacing,
                        top = LooseleafTokens.compactSpacing,
                        bottom = 88.dp
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (uiState.recentPages.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            RecentPagesSection(
                                pages = uiState.recentPages,
                                onOpenPage = onOpenPage
                            )
                        }
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.home_notebooks_section),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(vertical = LooseleafTokens.compactSpacing)
                        )
                    }

                    items(uiState.notebooks, key = { it.id }) { notebook ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onOpenNotebook(notebook) },
                                    onLongClick = { overflowNotebook = notebook }
                                )
                        ) {
                            NotebookCoverCard(
                                name = notebook.name,
                                coverColor = notebook.coverColor,
                                pageCount = notebook.pageCount,
                                onOpen = { onOpenNotebook(notebook) },
                                onMore = { overflowNotebook = notebook },
                                modifier = Modifier.fillMaxWidth()
                            )
                            DropdownMenu(
                                expanded = overflowNotebook?.id == notebook.id,
                                onDismissRequest = { overflowNotebook = null }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.common_rename)) },
                                    onClick = {
                                        overflowNotebook = null
                                        renameTarget = notebook
                                        renameText = notebook.name
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.home_change_cover_color)) },
                                    onClick = {
                                        overflowNotebook = null
                                        coverColorTarget = notebook
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.home_pin_to_top)) },
                                    onClick = {
                                        overflowNotebook = null
                                        onPinToTop(notebook)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.home_export_notebook)) },
                                    onClick = {
                                        overflowNotebook = null
                                        onExportNotebook(notebook)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.home_delete)) },
                                    onClick = {
                                        overflowNotebook = null
                                        onRequestDelete(notebook)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (isRunning) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showCreateSheet = false
                notebookName = ""
            },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LooseleafTokens.screenPadding)
                    .padding(bottom = LooseleafTokens.screenPadding)
            ) {
                Text(
                    text = stringResource(R.string.home_create_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(LooseleafTokens.contentSpacing))
                OutlinedTextField(
                    value = notebookName,
                    onValueChange = { notebookName = it },
                    label = { Text(stringResource(R.string.new_notebook_label)) },
                    placeholder = { Text(stringResource(R.string.new_notebook_placeholder)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(LooseleafTokens.contentSpacing))
                Button(
                    onClick = {
                        if (notebookName.isNotBlank()) {
                            onCreateNotebook(notebookName)
                            showCreateSheet = false
                            notebookName = ""
                        }
                    },
                    enabled = notebookName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.new_notebook_create))
                }
                TextButton(
                    onClick = {
                        showCreateSheet = false
                        notebookName = ""
                        onImportContent()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.home_import_content))
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = {
                Text(
                    text = stringResource(R.string.home_rename_title),
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text(stringResource(R.string.new_notebook_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameText.isNotBlank()) {
                            onRenameNotebook(target, renameText)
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
                    Text(stringResource(R.string.home_cancel))
                }
            }
        )
    }

    coverColorTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { coverColorTarget = null },
            title = {
                Text(
                    text = stringResource(R.string.home_cover_color_title),
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = LooseleafTokens.compactSpacing)
                ) {
                    CoverColorPresets.forEach { colorInt ->
                        val selected = target.coverColor == colorInt
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(colorInt))
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                            shape = CircleShape
                                        )
                                    }
                                )
                                .clickable {
                                    onChangeCoverColor(target, colorInt)
                                    coverColorTarget = null
                                }
                                .semantics {
                                    contentDescription = String.format("#%08X", colorInt)
                                }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { coverColorTarget = null }) {
                    Text(stringResource(R.string.home_cancel))
                }
            }
        )
    }

    uiState.contextNotebook?.let { target ->
        AlertDialog(
            onDismissRequest = onClearContextNotebook,
            title = {
                Text(
                    text = stringResource(R.string.home_delete),
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(stringResource(R.string.home_delete_confirm, target.name))
            },
            confirmButton = {
                Button(onClick = onDeleteConfirmed) {
                    Text(stringResource(R.string.common_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = onClearContextNotebook) {
                    Text(stringResource(R.string.home_cancel))
                }
            }
        )
    }
}

@Composable
private fun RecentPagesSection(
    pages: List<Page>,
    onOpenPage: (Page) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.home_recent_section),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(vertical = LooseleafTokens.compactSpacing)
        )
        pages.forEach { page ->
            ListItem(
                headlineContent = {
                    Text(
                        text = page.title.ifBlank { stringResource(R.string.page_untitled) },
                        maxLines = 1
                    )
                },
                supportingContent = {
                    Text(
                        text = stringResource(R.string.page_words, page.wordCount),
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenPage(page) }
            )
        }
        Spacer(modifier = Modifier.height(LooseleafTokens.compactSpacing))
    }
}

@Composable
private fun EmptyState(onCreateClick: () -> Unit) {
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
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(LooseleafTokens.contentSpacing - 4.dp))
            Text(
                text = stringResource(R.string.home_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(LooseleafTokens.compactSpacing))
            Text(
                text = stringResource(R.string.home_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                textAlign = TextAlign.Center
            )
        }
    }
}
