package com.looseleaf.ui.screen.editor

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looseleaf.R
import com.looseleaf.ui.theme.FontSizePreference
import kotlinx.coroutines.launch

/**
 * Full-screen editor driven by [EditorUiState].
 *
 * Content is owned by the ViewModel (passed as [uiState]); the screen mirrors it into a
 * local [TextFieldValue] only to preserve cursor position. Save state is shown in the app
 * bar. AI actions are intentionally not in the primary toolbar until they can update
 * [EditorUiState.content] with dedicated tests.
 *
 * Callers must [onFlushAndNavigateBack] so pending edits are flushed before leaving.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    uiState: EditorUiState,
    snackbarHostState: SnackbarHostState,
    onContentChanged: (String) -> Unit,
    onRetrySave: () -> Unit,
    onRenameTitle: (String) -> Unit,
    onFlushAndNavigateBack: suspend () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val editorFontSizeSp by FontSizePreference.fontSizeSp.collectAsStateWithLifecycle()
    var showMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }

    // Local TextFieldValue preserves selection/cursor while content remains VM-owned.
    var textFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = uiState.content,
                selection = TextRange(uiState.content.length)
            )
        )
    }

    // Sync VM → field when content changes from outside typing (load / external update).
    LaunchedEffect(uiState.content) {
        if (textFieldValue.text != uiState.content) {
            val cursor = textFieldValue.selection.start.coerceIn(0, uiState.content.length)
            textFieldValue = TextFieldValue(
                text = uiState.content,
                selection = TextRange(cursor)
            )
        }
    }

    val saveLabel = when (val state = uiState.saveState) {
        SaveState.Loading -> stringResource(R.string.editor_save_loading)
        SaveState.Editing -> stringResource(R.string.editor_save_editing)
        SaveState.Saving -> stringResource(R.string.editor_save_saving)
        SaveState.Saved -> stringResource(R.string.editor_saved)
        is SaveState.Failed -> stringResource(state.messageResId)
    }

    // System / gesture back must flush pending debounced edits, not just the app-bar back.
    BackHandler {
        scope.launch { onFlushAndNavigateBack() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.title.ifEmpty { stringResource(R.string.page_untitled) },
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = saveLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = when (uiState.saveState) {
                                is SaveState.Failed -> MaterialTheme.colorScheme.error
                                SaveState.Saved -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            scope.launch { onFlushAndNavigateBack() }
                        }
                    ) {
                        Icon(
                            Icons.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.common_back)
                        )
                    }
                },
                actions = {
                    if (uiState.saveState is SaveState.Failed) {
                        TextButton(onClick = onRetrySave) {
                            Text(stringResource(R.string.common_retry))
                        }
                    }
                    IconButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TITLE, uiState.title)
                                putExtra(Intent.EXTRA_TEXT, uiState.content)
                            }
                            val share = Intent.createChooser(
                                shareIntent,
                                context.getString(R.string.editor_share_untitled)
                            )
                            context.startActivity(share)
                        }
                    ) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = stringResource(R.string.editor_share_untitled)
                        )
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                Icons.Outlined.MoreVert,
                                contentDescription = stringResource(R.string.notebook_more)
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.editor_rename)) },
                                onClick = {
                                    showMenu = false
                                    renameText = uiState.title
                                    showRenameDialog = true
                                }
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        BasicTextField(
            value = textFieldValue,
            onValueChange = { next ->
                textFieldValue = next
                onContentChanged(next.text)
            },
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            textStyle = TextStyle(
                fontSize = editorFontSizeSp.sp,
                lineHeight = (editorFontSizeSp * 1.75f).sp,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = FontFamily.SansSerif
            ),
            enabled = uiState.saveState !is SaveState.Loading
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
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
                    label = { Text(stringResource(R.string.editor_rename)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameText.isNotBlank()) {
                            onRenameTitle(renameText)
                            showRenameDialog = false
                        }
                    },
                    enabled = renameText.isNotBlank()
                ) {
                    Text(stringResource(R.string.common_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}
