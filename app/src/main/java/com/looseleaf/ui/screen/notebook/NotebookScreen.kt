package com.looseleaf.ui.screen.notebook

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.animation.core.spring
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlin.math.abs

/**
 * Notebook detail: iOS-style horizontal card stack for pages with swipe navigation.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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
    onNavigateToAiChat: () -> Unit = {},
    onNavigateBack: () -> Unit,
    onClearOperation: () -> Unit,
    onConsumeImportRequest: () -> Unit,
    onMovePageUp: (Long) -> Unit,
    onMovePageDown: (Long) -> Unit,
    onMoveToNotebook: (Long) -> Unit = {},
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
                    Column {
                        Text(
                            text = notebookName,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.notebook_pages, uiState.pages.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.notebook_ai)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                                },
                                onClick = {
                                    showNotebookMenu = false
                                    onNavigateToAiChat()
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
            } else if (uiState.pages.isNotEmpty()) {
                // Key the pager state by notebook id so it does not
                // recreate when the pages list identity changes.
                val notebookKey = uiState.notebook?.id ?: 0
                key(notebookKey) {
                    val pagerState = rememberPagerState(
                        initialPage = 0,
                        pageCount = { uiState.pages.size }
                    )

                    Column(modifier = Modifier.fillMaxSize()) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 48.dp),
                        pageSpacing = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        flingBehavior = PagerDefaults.flingBehavior(
                            state = pagerState,
                            snapAnimationSpec = spring(
                                dampingRatio = 0.8f,
                                stiffness = 300f
                            )
                        )
                    ) { page ->
                        val pageData = uiState.pages[page]
                        val preview = uiState.pagePreviews[pageData.id].orEmpty()
                        val title = pageData.title.ifBlank {
                            stringResource(R.string.page_untitled)
                        }
                        val updated = DateUtils.formatDateTime(pageData.updatedAt)
                        val meta = stringResource(R.string.page_words, pageData.wordCount) +
                                " · " + updated
                        val body = preview.ifBlank {
                            stringResource(R.string.page_double_tap_edit)
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Page title above the card
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .fillMaxWidth(),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Card with stack effect
                            val isMenuExpanded = overflowPage?.id == pageData.id

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        val pageOffset =
                                            (pagerState.currentPage - page) +
                                                    pagerState.currentPageOffsetFraction
                                        val absOffset =
                                            abs(pageOffset).coerceIn(0f, 1f)

                                        scaleX = 1f - absOffset * 0.06f
                                        scaleY = 1f - absOffset * 0.06f
                                        alpha = 1f - absOffset * 0.3f
                                        translationX = absOffset * -32.dp.toPx() *
                                                if (pageOffset > 0) 1 else -1
                                        rotationZ = absOffset * 3f *
                                                if (pageOffset > 0) -1 else 1
                                    }
                                    .combinedClickable(
                                        onClick = { onOpenPage(pageData.id) },
                                        onLongClick = { overflowPage = pageData }
                                    ),
                                elevation = CardDefaults.cardElevation(
                                    defaultElevation = 6.dp
                                ),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    // Meta row with overflow menu
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Box {
                                            IconButton(
                                                onClick = {
                                                    overflowPage =
                                                        if (isMenuExpanded) null
                                                        else pageData
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.MoreVert,
                                                    contentDescription = stringResource(
                                                        R.string.notebook_page_options
                                                    ),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = isMenuExpanded,
                                                onDismissRequest = { overflowPage = null }
                                            ) {
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            stringResource(R.string.notebook_rename_page)
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Outlined.Edit,
                                                            contentDescription = null
                                                        )
                                                    },
                                                    onClick = {
                                                        overflowPage = null
                                                        renameTarget = pageData
                                                        renameText = pageData.title
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            stringResource(R.string.notebook_move_to_notebook)
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Outlined.DriveFileMove,
                                                            contentDescription = null
                                                        )
                                                    },
                                                    onClick = {
                                                        val pageId = pageData.id
                                                        overflowPage = null
                                                        onMoveToNotebook(pageId)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            stringResource(R.string.common_delete)
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Outlined.Delete,
                                                            contentDescription = null
                                                        )
                                                    },
                                                    onClick = {
                                                        overflowPage = null
                                                        pendingDelete = pageData
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            stringResource(R.string.notebook_move_page_up)
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Outlined.ArrowUpward,
                                                            contentDescription = null
                                                        )
                                                    },
                                                    onClick = {
                                                        overflowPage = null
                                                        onMovePageUp(pageData.id)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            stringResource(R.string.notebook_move_page_down)
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Outlined.ArrowDownward,
                                                            contentDescription = null
                                                        )
                                                    },
                                                    onClick = {
                                                        overflowPage = null
                                                        onMovePageDown(pageData.id)
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Body preview
                                    Text(
                                        text = body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(
                                            alpha = 0.7f
                                        ),
                                        maxLines = 10,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Progress slider at the bottom
                    Slider(
                        value = pagerState.currentPage.toFloat(),
                        onValueChange = { newValue ->
                            scope.launch {
                                pagerState.animateScrollToPage(newValue.toInt())
                            }
                        },
                        valueRange = 0f..(uiState.pages.size - 1)
                            .coerceAtLeast(0).toFloat(),
                        steps = 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )

                    // Page indicator text
                    Text(
                        text = "${pagerState.currentPage + 1} / ${uiState.pages.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 8.dp)
                    )
                    } // Column
                } // key(notebookKey)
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
