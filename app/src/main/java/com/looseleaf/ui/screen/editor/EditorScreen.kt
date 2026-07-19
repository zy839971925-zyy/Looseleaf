package com.looseleaf.ui.screen.editor

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.looseleaf.R
import com.looseleaf.domain.model.AiAction
import com.looseleaf.ui.theme.FontSizePreference
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Full-screen editor driven by [EditorUiState].
 *
 * Content is owned by the ViewModel (passed as [uiState]); the screen mirrors it into a
 * local [TextFieldValue] only to preserve cursor position. Save state is shown in the app
 * bar. AI actions (续写/改写/总结/润色) live under the overflow menu and apply via fire-and-wait.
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
    onAiAction: (AiAction) -> Unit = {},
    onAiActionStreaming: (AiAction) -> Unit = {},
    onCancelAiAction: () -> Unit = {},
    onApplyStreamResult: (AiAction) -> Unit = {},
    onDiscardStreamResult: () -> Unit = {},
    onClearUserMessage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val editorFontSizeSp by FontSizePreference.fontSizeSp.collectAsStateWithLifecycle()
    var showMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }
    var showStreamDialog by remember { mutableStateOf(false) }
    var currentAiAction by remember { mutableStateOf<AiAction?>(null) }

    // Local TextFieldValue preserves selection/cursor while content remains VM-owned.
    var textFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = uiState.content,
                selection = TextRange(uiState.content.length)
            )
        )
    }

    // Image insertion
    val imageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val markdown = "\n![image]($uri)\n"
        val sel = textFieldValue.selection.start.coerceIn(0, textFieldValue.text.length)
        val updated = TextFieldValue(
            text = StringBuilder(textFieldValue.text).insert(sel, markdown).toString(),
            selection = TextRange(sel + markdown.length)
        )
        textFieldValue = updated
        onContentChanged(updated.text)
    }

    // Parse content:// image URIs from markdown for preview strip.
    val contentRegex = remember { Regex("""!\[.*?]\(content://[^)]+\)""") }
    val imageUris = remember(textFieldValue.text) {
        contentRegex.findAll(textFieldValue.text).map { mr ->
            mr.value.substringAfter("(").substringBefore(")")
        }.toList()
    }

    // Sync VM → field when content changes from outside typing (load / AI / external update).
    LaunchedEffect(uiState.content) {
        if (textFieldValue.text != uiState.content) {
            val cursor = textFieldValue.selection.start.coerceIn(0, uiState.content.length)
            textFieldValue = TextFieldValue(
                text = uiState.content,
                selection = TextRange(cursor)
            )
        }
    }

    LaunchedEffect(uiState.userMessageResId) {
        val resId = uiState.userMessageResId ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(resId))
        onClearUserMessage()
    }

    val saveLabel = when (val state = uiState.saveState) {
        SaveState.Loading -> stringResource(R.string.editor_save_loading)
        SaveState.Editing -> stringResource(R.string.editor_save_editing)
        SaveState.Saving -> stringResource(R.string.editor_save_saving)
        SaveState.Saved -> stringResource(R.string.editor_saved)
        is SaveState.Failed -> stringResource(state.messageResId)
    }

    val defaultExportName = remember(uiState.title) {
        val base = uiState.title.trim().ifBlank {
            context.getString(R.string.page_untitled)
        }.replace(Regex("""[\\/:*?"<>|]"""), "_")
        "$base.txt"
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val title = uiState.title
        val content = uiState.content
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val body = buildString {
                        if (title.isNotBlank()) {
                            append(title)
                            append("\n\n")
                        }
                        append(content)
                    }
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(body.toByteArray(Charsets.UTF_8))
                    } ?: throw IOException("unable to open export destination")
                }
            }
            result.fold(
                onSuccess = {
                    snackbarHostState.showSnackbar(context.getString(R.string.editor_export_success))
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    snackbarHostState.showSnackbar(context.getString(R.string.editor_export_failed))
                }
            )
        }
    }

    // System / gesture back must flush pending debounced edits, not just the app-bar back.
    BackHandler(enabled = !uiState.isAiLoading) {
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
                            text = if (uiState.isAiLoading) {
                                stringResource(R.string.ai_chat_thinking)
                            } else {
                                saveLabel
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                uiState.isAiLoading -> MaterialTheme.colorScheme.primary
                                uiState.saveState is SaveState.Failed -> MaterialTheme.colorScheme.error
                                uiState.saveState is SaveState.Saved -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (!uiState.isAiLoading) {
                                scope.launch { onFlushAndNavigateBack() }
                            }
                        },
                        enabled = !uiState.isAiLoading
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
                        },
                        enabled = !uiState.isAiLoading
                    ) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = stringResource(R.string.editor_share_untitled)
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            enabled = !uiState.isAiLoading
                        ) {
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
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.editor_export_txt)) },
                                onClick = {
                                    showMenu = false
                                    exportLauncher.launch(defaultExportName)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.editor_insert_image)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Image, contentDescription = null)
                                },
                                onClick = {
                                    showMenu = false
                                    imageLauncher.launch(arrayOf("image/*"))
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.editor_continue)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                                },
                                onClick = {
                                    showMenu = false
                                    currentAiAction = AiAction.CONTINUE
                                    showStreamDialog = true
                                    onAiActionStreaming(AiAction.CONTINUE)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.editor_rewrite)) },
                                onClick = {
                                    showMenu = false
                                    currentAiAction = AiAction.REWRITE
                                    showStreamDialog = true
                                    onAiActionStreaming(AiAction.REWRITE)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.editor_summarize)) },
                                onClick = {
                                    showMenu = false
                                    currentAiAction = AiAction.SUMMARIZE
                                    showStreamDialog = true
                                    onAiActionStreaming(AiAction.SUMMARIZE)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.editor_polish)) },
                                onClick = {
                                    showMenu = false
                                    currentAiAction = AiAction.POLISH
                                    showStreamDialog = true
                                    onAiActionStreaming(AiAction.POLISH)
                                }
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Image preview strip
            if (imageUris.isNotEmpty()) {
                ImagePreviewStrip(
                    imageUris = imageUris,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(76.dp)
                )
            }

            // Editor area with scrollbar
            Box(modifier = Modifier.weight(1f)) {
                val scrollState = rememberScrollState()
                BasicTextField(
                    value = textFieldValue,
                    onValueChange = { next ->
                        if (!uiState.isAiLoading) {
                            textFieldValue = next
                            onContentChanged(next.text)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp)
                        .verticalScroll(scrollState),
                    textStyle = TextStyle(
                        fontSize = editorFontSizeSp.sp,
                        lineHeight = (editorFontSizeSp * 1.75f).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = FontFamily.SansSerif
                    ),
                    enabled = uiState.saveState !is SaveState.Loading && !uiState.isAiLoading
                )

                AndroidVerticalScrollbar(
                    scrollState = scrollState,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                )

                if (uiState.isAiLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(40.dp)
                    )
                }
            }
        }
    }

    // Show stream dialog while loading OR when we have content and dialog hasn't been dismissed yet
    if (showStreamDialog && currentAiAction != null) {
        val isCompleteValue = !uiState.isAiLoading && uiState.aiStreamContent.isNotEmpty()
        AiStreamDialog(
            streamContent = uiState.aiStreamContent,
            isComplete = isCompleteValue,
            onStop = {
                onCancelAiAction()
                showStreamDialog = false
                currentAiAction = null
            },
            onApply = {
                currentAiAction?.let { action ->
                    onApplyStreamResult(action)
                }
                showStreamDialog = false
                currentAiAction = null
            },
            onDiscard = {
                onDiscardStreamResult()
                showStreamDialog = false
                currentAiAction = null
            }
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

internal fun scrollbarThumbHeight(
    trackHeight: Float,
    maxScroll: Int,
    minimumThumbHeight: Float
): Float {
    if (trackHeight <= 0f) return 0f
    if (maxScroll <= 0) return trackHeight

    val contentHeight = trackHeight + maxScroll
    val proportionalHeight = trackHeight * (trackHeight / contentHeight)
    return proportionalHeight.coerceIn(
        minimumValue = minimumThumbHeight.coerceAtMost(trackHeight),
        maximumValue = trackHeight
    )
}

internal fun scrollbarThumbOffset(
    scrollValue: Int,
    maxScroll: Int,
    trackHeight: Float,
    thumbHeight: Float
): Float {
    val availableTrack = trackHeight - thumbHeight
    if (maxScroll <= 0 || availableTrack <= 0f) return 0f
    return availableTrack * (scrollValue.coerceIn(0, maxScroll).toFloat() / maxScroll)
}

internal fun scrollbarScrollDelta(
    dragDelta: Float,
    maxScroll: Int,
    trackHeight: Float,
    thumbHeight: Float
): Float {
    val availableTrack = trackHeight - thumbHeight
    if (maxScroll <= 0 || availableTrack <= 0f) return 0f
    return dragDelta * maxScroll / availableTrack
}

@Composable
private fun AndroidVerticalScrollbar(
    scrollState: ScrollState,
    modifier: Modifier = Modifier
) {
    var trackHeight by remember { mutableStateOf(0f) }
    val density = LocalDensity.current
    val minimumThumbHeight = with(density) { 48.dp.toPx() }
    val thumbHeight = scrollbarThumbHeight(
        trackHeight = trackHeight,
        maxScroll = scrollState.maxValue,
        minimumThumbHeight = minimumThumbHeight
    )
    val thumbOffset = scrollbarThumbOffset(
        scrollValue = scrollState.value,
        maxScroll = scrollState.maxValue,
        trackHeight = trackHeight,
        thumbHeight = thumbHeight
    )

    Box(
        modifier = modifier
            .width(20.dp)
            .onSizeChanged { trackHeight = it.height.toFloat() }
    ) {
        if (scrollState.maxValue > 0 && thumbHeight > 0f) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(x = 0, y = thumbOffset.roundToInt()) }
                    .fillMaxWidth()
                    .height(with(density) { thumbHeight.toDp() })
                    .pointerInput(scrollState.maxValue, trackHeight, thumbHeight) {
                        detectVerticalDragGestures { _, dragAmount ->
                            scrollState.dispatchRawDelta(
                                scrollbarScrollDelta(
                                    dragDelta = dragAmount,
                                    maxScroll = scrollState.maxValue,
                                    trackHeight = trackHeight,
                                    thumbHeight = thumbHeight
                                )
                            )
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 2.dp)
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(2.dp)
                        )
                )
            }
        }
    }
}

@Composable
private fun ImagePreviewStrip(
    imageUris: List<String>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    ) {
        LazyRow(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(imageUris, key = { _, u -> u }) { _, uri ->
                Card(
                    modifier = Modifier
                        .size(56.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    AsyncImage(
                        model = uri,
                        contentDescription = "image preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

/**
 * Full-screen streaming AI dialog.
 *
 * While [isComplete] is false, shows a "Stop" button and a loading indicator.
 * When complete, shows "Apply" (replace content) and "Discard" buttons.
 */
@Composable
private fun AiStreamDialog(
    streamContent: String,
    isComplete: Boolean,
    onStop: () -> Unit,
    onApply: () -> Unit,
    onDiscard: () -> Unit
) {
    Dialog(onDismissRequest = { if (isComplete) onDiscard() }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 200.dp, max = 500.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = if (isComplete) stringResource(R.string.editor_ai_complete)
                    else stringResource(R.string.ai_chat_thinking),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Scrollable AI output
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 120.dp, max = 360.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text(
                        text = streamContent.ifEmpty { if (isComplete) "" else stringResource(R.string.ai_chat_thinking) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState()),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action buttons
                if (isComplete) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDiscard) {
                            Text(stringResource(R.string.common_cancel))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = onApply) {
                            Text(stringResource(R.string.editor_ai_apply))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = onStop
                        ) {
                            Text(stringResource(R.string.editor_ai_stop))
                        }
                    }
                }
            }
        }
    }
}
