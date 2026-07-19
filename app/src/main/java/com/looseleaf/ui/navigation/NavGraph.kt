package com.looseleaf.ui.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.looseleaf.LooseleafApp
import com.looseleaf.R
import com.looseleaf.domain.model.ExportFormat
import com.looseleaf.ui.component.OperationState
import com.looseleaf.ui.screen.ai_chat.AiChatScreen
import com.looseleaf.ui.screen.ai_chat.AiChatViewModel
import com.looseleaf.ui.screen.editor.EditorScreen
import com.looseleaf.ui.screen.editor.EditorViewModel
import com.looseleaf.ui.screen.export.ExportViewModel
import com.looseleaf.ui.screen.home.HomeScreen
import com.looseleaf.ui.screen.home.HomeViewModel
import com.looseleaf.ui.screen.import.ImportScreen
import com.looseleaf.ui.screen.import.ImportViewModel
import com.looseleaf.ui.screen.notebook.NotebookScreen
import com.looseleaf.ui.screen.notebook.NotebookViewModel
import com.looseleaf.ui.screen.search.SearchScreen
import com.looseleaf.ui.screen.search.SearchViewModel
import com.looseleaf.ui.screen.settings.BackupRestoreScreen
import com.looseleaf.ui.screen.settings.BackupRestoreViewModel
import com.looseleaf.ui.screen.settings.BatchExportScreen
import com.looseleaf.ui.screen.settings.BatchExportViewModel
import com.looseleaf.ui.screen.settings.SettingsScreen
import com.looseleaf.ui.screen.settings.SettingsViewModel
import com.looseleaf.ui.theme.LooseleafTokens
import com.looseleaf.ui.theme.ReducedMotionPreference

/**
 * 应用导航路由定义
 * 集中管理所有屏幕的路由地址和参数
 */
sealed class Route(val route: String) {
    object Home : Route("home")

    object Notebook : Route("notebook/{notebookId}/{notebookName}") {
        fun createRoute(notebookId: Long, notebookName: String): String {
            return "notebook/${notebookId}/${Uri.encode(notebookName)}"
        }
    }

    object Editor : Route("editor/{notebookId}/{pageId}") {
        fun createRoute(notebookId: Long, pageId: Long): String {
            return "editor/${notebookId}/${pageId}"
        }
    }

    object Import : Route("import/{notebookId}/{notebookName}") {
        fun createRoute(notebookId: Long, notebookName: String): String {
            return "import/${notebookId}/${Uri.encode(notebookName)}"
        }
    }

    object Search : Route("search/{mode}/{notebookId}") {
        fun createRoute(mode: String, notebookId: Long = -1L): String {
            return "search/${mode}/${notebookId}"
        }
    }

    object Settings : Route("settings")
    object BackupRestore : Route("backup_restore")
    object BatchExport : Route("batch_export")

    object AiChat : Route("ai_chat/{notebookId}") {
        fun createRoute(notebookId: Long): String {
            return "ai_chat/${notebookId}"
        }
    }

    object Export : Route("export/{notebookId}/{notebookName}") {
        fun createRoute(notebookId: Long, notebookName: String): String {
            return "export/${notebookId}/${Uri.encode(notebookName)}"
        }
    }
}

/**
 * 测试辅助函数：创建搜索目标地的 notebookId 导航参数
 * 使用 -1L 哨兵值表示全局搜索（无笔记本过滤），避免 nullable LongType 崩溃
 */
internal fun searchNotebookIdArgument() = navArgument("notebookId") {
    type = NavType.LongType
    defaultValue = -1L
}

/**
 * 主导航图
 * 包含所有屏幕目的地，通过单一 NavHost 管理。
 * 详情页使用 180ms 水平滑动 + 淡入淡出转场；根目的地切换保持轻量。
 * Reduced motion collapses transition duration to 0 ms via [ReducedMotionPreference].
 * [snackbarHostState] 由 [com.looseleaf.ui.component.LooseleafScaffold] 持有，供子页面反馈使用。
 */
@Composable
fun MainNavGraph(
    navController: NavHostController = androidx.navigation.compose.rememberNavController(),
    modifier: Modifier = Modifier,
    sharedText: String? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val context = LocalContext.current
    val application = context.applicationContext as LooseleafApp
    val database = LooseleafApp.getDatabase()
    val scope = rememberCoroutineScope()
    val reducedMotion by ReducedMotionPreference.reducedMotion.collectAsState()
    val transitionMillis =
        if (reducedMotion) 0 else com.looseleaf.util.AnimationConstants.NAVIGATION_ENTER_DURATION
    // Reserved for child pages that surface create/delete/import feedback through the shared host.
    @Suppress("UNUSED_VARIABLE")
    val feedbackHost = snackbarHostState

    NavHost(
        navController = navController,
        startDestination = Route.Home.route,
        modifier = modifier,
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(transitionMillis),
                initialOffset = { fullWidth -> fullWidth / 4 }
            ) + fadeIn(animationSpec = tween(transitionMillis))
        },
        exitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(transitionMillis),
                targetOffset = { fullWidth -> fullWidth / 4 }
            ) + fadeOut(animationSpec = tween(transitionMillis))
        },
        popEnterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(transitionMillis),
                initialOffset = { fullWidth -> fullWidth / 4 }
            ) + fadeIn(animationSpec = tween(transitionMillis))
        },
        popExitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(transitionMillis),
                targetOffset = { fullWidth -> fullWidth / 4 }
            ) + fadeOut(animationSpec = tween(transitionMillis))
        }
    ) {
        // ========== 主页 ==========
        composable(Route.Home.route) {
            val homeVm: HomeViewModel = viewModel(
                factory = HomeViewModel.Factory(database = database)
            )
            val homeUiState by homeVm.uiState.collectAsState()

            HomeScreen(
                uiState = homeUiState,
                snackbarHostState = snackbarHostState,
                onCreateNotebook = { name -> homeVm.createNotebook(name) },
                onRenameNotebook = { notebook, name -> homeVm.rename(notebook, name) },
                onRequestDelete = { notebook -> homeVm.requestDelete(notebook) },
                onDeleteConfirmed = { homeVm.deleteConfirmed() },
                onClearContextNotebook = { homeVm.clearContextNotebook() },
                onClearOperation = { homeVm.clearOperation() },
                onOpenNotebook = { notebook ->
                    navController.navigate(Route.Notebook.createRoute(notebook.id, notebook.name))
                },
                onExportNotebook = { notebook ->
                    navController.navigate(Route.Export.createRoute(notebook.id, notebook.name))
                },
                onImportContent = {
                    navController.navigate(
                        Route.Import.createRoute(-1L, context.getString(R.string.home_import_content))
                    )
                },
                onOpenPage = { page ->
                    navController.navigate(Route.Editor.createRoute(page.notebookId, page.id))
                },
                onChangeCoverColor = { notebook, color ->
                    homeVm.changeCoverColor(notebook.id, color)
                },
                onChangeCoverImage = { notebook, uri ->
                    homeVm.setCoverImage(notebook.id, uri)
                },
                onPinToTop = { notebook -> homeVm.pinToTop(notebook) },
                onNavigateToSearch = {
                    navController.navigate(Route.Search.createRoute("global"))
                },
                onNavigateToSettings = {
                    navController.navigate(Route.Settings.route)
                }
            )
        }

        // ========== 活页本详情 ==========
        composable(
            route = Route.Notebook.route,
            arguments = listOf(
                navArgument("notebookId") { type = NavType.LongType },
                navArgument("notebookName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val notebookId = backStackEntry.arguments?.getLong("notebookId") ?: -1
            val notebookNameArg = backStackEntry.arguments?.getString("notebookName")
                ?: context.getString(R.string.page_untitled)

            val notebookVm: NotebookViewModel = viewModel(
                factory = NotebookViewModel.Factory(
                    database = database,
                    application = application
                )
            )

            LaunchedEffect(notebookId) {
                notebookVm.initialize(notebookId)
            }

            val notebookUiState by notebookVm.uiState.collectAsState()
            val resolvedNotebookName = notebookUiState.notebook?.name?.takeIf { it.isNotBlank() }
                ?: notebookNameArg

            NotebookScreen(
                uiState = notebookUiState,
                snackbarHostState = snackbarHostState,
                onCreatePage = { notebookVm.createBlankPage() },
                onOpenPage = { pageId ->
                    navController.navigate(Route.Editor.createRoute(notebookId, pageId))
                },
                onDeletePage = { pageId -> notebookVm.deletePage(pageId) },
                onRenamePage = { page, name -> notebookVm.renamePage(page.id, name) },
                onImport = {
                    navController.navigate(
                        Route.Import.createRoute(notebookId, resolvedNotebookName)
                    )
                },
                onExportNotebook = {
                    navController.navigate(
                        Route.Export.createRoute(notebookId, resolvedNotebookName)
                    )
                },
                onNavigateToSearch = {
                    navController.navigate(Route.Search.createRoute("notebook", notebookId))
                },
                onNavigateToAiChat = {
                    navController.navigate(Route.AiChat.createRoute(notebookId))
                },
                onNavigateBack = { navController.popBackStack() },
                onClearOperation = { notebookVm.clearOperation() },
                onConsumeImportRequest = { notebookVm.consumeImportRequest() },
                onMovePageUp = { pageId -> notebookVm.movePageUp(pageId) },
                onMovePageDown = { pageId -> notebookVm.movePageDown(pageId) },
                onMoveToNotebook = { pageId -> notebookVm.movePageToFirstOtherNotebook(pageId) }
            )
        }

        // ========== 编辑器 ==========
        composable(
            route = Route.Editor.route,
            arguments = listOf(
                navArgument("notebookId") { type = NavType.LongType },
                navArgument("pageId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val pageId = backStackEntry.arguments?.getLong("pageId") ?: -1

            val editorVm: EditorViewModel = viewModel(
                factory = EditorViewModel.Factory(
                    database = database,
                    application = application
                )
            )

            LaunchedEffect(pageId) {
                editorVm.initialize(pageId)
            }

            val editorUiState by editorVm.uiState.collectAsState()

            EditorScreen(
                uiState = editorUiState,
                snackbarHostState = snackbarHostState,
                onContentChanged = { content -> editorVm.onContentChanged(content) },
                onRetrySave = { editorVm.retrySave() },
                onRenameTitle = { title -> editorVm.renameTitle(title) },
                onFlushAndNavigateBack = {
                    editorVm.flushSave()
                    navController.popBackStack()
                },
                onAiAction = { action -> editorVm.performAiAction(action) },
                onAiActionStreaming = { action -> editorVm.performAiActionStreaming(action) },
                onCancelAiAction = { editorVm.cancelAiAction() },
                onApplyStreamResult = { action -> editorVm.applyStreamResult(action) },
                onDiscardStreamResult = { editorVm.discardStreamResult() },
                onClearUserMessage = { editorVm.clearUserMessage() }
            )
        }

        // ========== 导入 ==========
        composable(
            route = Route.Import.route,
            arguments = listOf(
                navArgument("notebookId") { type = NavType.LongType },
                navArgument("notebookName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val notebookId = if (sharedText != null) -1L else (backStackEntry.arguments?.getLong("notebookId") ?: -1)
            val notebookName = if (sharedText != null) {
                context.getString(R.string.nav_shared_import)
            } else {
                backStackEntry.arguments?.getString("notebookName")
                    ?: context.getString(R.string.page_untitled)
            }

            val importVm: ImportViewModel = viewModel(
                factory = ImportViewModel.Factory(
                    database = database,
                    application = application
                )
            )

            // Seed notebook target once; keep PageRepository factory wiring (NotebookRepository injected).
            LaunchedEffect(notebookId, notebookName) {
                importVm.initialize(notebookId = notebookId, notebookName = notebookName)
            }

            val importUiState by importVm.uiState.collectAsState()
            val toastContext = LocalContext.current

            ImportScreen(
                uiState = importUiState,
                sharedText = sharedText,
                onNavigateBack = { navController.popBackStack() },
                onImportComplete = { summary ->
                    importVm.autoNamePages(summary.notebookId) { _, _ -> }
                    android.widget.Toast.makeText(
                        toastContext,
                        context.getString(R.string.nav_import_success, summary.importedCount),
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                    // Documented post-acknowledge route: open the notebook that received pages.
                    navController.popBackStack()
                    if (summary.notebookId >= 0L) {
                        navController.navigate(
                            Route.Notebook.createRoute(
                                summary.notebookId,
                                importUiState.notebookName.ifBlank { notebookName }
                            )
                        )
                    }
                },
                onImportText = { title, content -> importVm.importText(title, content) },
                onImportFile = { file -> importVm.importFile(file) },
                onSetSplitMode = { importVm.setSplitMode(it) },
                onSetEmptyLineThreshold = { importVm.setEmptyLineThreshold(it) },
                onSetUseMarkdownHeaders = { importVm.setUseMarkdownHeaders(it) },
                onSetUseChineseChapterPattern = { importVm.setUseChineseChapterPattern(it) },
                onSetDeduplicateEnabled = { importVm.setDeduplicateEnabled(it) },
                onClearOperation = { importVm.clearOperation() },
                onReportInputFailure = { importVm.reportInputFailure() },
                onEnsureNotebook = {
                    if (importVm.uiState.value.notebookId < 0L) {
                        importVm.createTempNotebook(notebookName)
                    }
                }
            )
        }

        // ========== 搜索 ==========
        // Global: bottom-nav root (mode=global, notebookId=-1) — no back icon.
        // Notebook-scoped: pushed from NotebookScreen (mode=notebook, notebookId>=0) — back pops.
        composable(
            route = Route.Search.route,
            arguments = listOf(
                navArgument("mode") { type = NavType.StringType },
                searchNotebookIdArgument()
            )
        ) { backStackEntry ->
            val mode = backStackEntry.arguments?.getString("mode") ?: "global"
            val notebookIdArg = backStackEntry.arguments?.getLong("notebookId") ?: -1L
            val effectiveNotebookId = if (notebookIdArg >= 0L) notebookIdArg else null
            val showBack = mode == "notebook" && effectiveNotebookId != null

            val searchVm: SearchViewModel = viewModel(
                factory = SearchViewModel.Factory(
                    database = database,
                    application = application,
                    notebookId = effectiveNotebookId
                )
            )
            val searchUiState by searchVm.uiState.collectAsState()

            SearchScreen(
                uiState = searchUiState,
                showBack = showBack,
                onQueryChanged = searchVm::onQueryChanged,
                onClear = searchVm::clear,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToEditor = { nbId, pgId ->
                    navController.navigate(Route.Editor.createRoute(nbId, pgId))
                }
            )
        }

        // ========== 设置 ==========
        composable(Route.Settings.route) {
            val settingsVm: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(database = database)
            )

            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = settingsVm
            )
        }

        // ========== 备份与恢复 ==========
        composable(Route.BackupRestore.route) {
            val backupVm: BackupRestoreViewModel = viewModel(
                factory = BackupRestoreViewModel.Factory(
                    database = database,
                    application = application
                )
            )

            BackupRestoreScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = backupVm
            )
        }

        // ========== 批量导出 ==========
        composable(Route.BatchExport.route) {
            val batchVm: BatchExportViewModel = viewModel(
                factory = BatchExportViewModel.Factory(
                    database = database,
                    application = application
                )
            )

            BatchExportScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = batchVm
            )
        }

        // ========== AI 知识库 ==========
        composable(
            route = Route.AiChat.route,
            arguments = listOf(
                navArgument("notebookId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val notebookId = backStackEntry.arguments?.getLong("notebookId") ?: -1

            val aiChatVm: AiChatViewModel = viewModel(
                factory = AiChatViewModel.Factory(
                    database = database,
                    application = application
                )
            )

            AiChatScreen(
                notebookId = notebookId,
                onNavigateBack = { navController.popBackStack() },
                viewModel = aiChatVm
            )
        }

        // ========== 导出整本 ==========
        composable(
            route = Route.Export.route,
            arguments = listOf(
                navArgument("notebookId") { type = NavType.LongType },
                navArgument("notebookName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val notebookId = backStackEntry.arguments?.getLong("notebookId") ?: -1L
            val notebookName = backStackEntry.arguments?.getString("notebookName")
                ?: context.getString(R.string.page_untitled)

            val exportVm: ExportViewModel = viewModel(
                factory = ExportViewModel.Factory(
                    database = database,
                    application = application,
                    notebookId = notebookId
                )
            )

            ExportScreenWrapper(
                notebookName = notebookName,
                viewModel = exportVm,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

/**
 * 导出屏幕包装器
 * 格式选择 → SAF CreateDocument → 真实写入 → 成功确认后才返回笔记本。
 */
@Composable
private fun ExportScreenWrapper(
    notebookName: String,
    viewModel: ExportViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val operation = uiState.operation
    val isRunning = operation is OperationState.Running
    val choicesEnabled = !isRunning && operation !is OperationState.Succeeded<*>

    // CreateDocument only after a format has been selected (see onFormatSelected).
    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportTo(uri)
        }
        // SAF cancel leaves selectedFormat set; user can re-pick or dismiss the dialog.
    }

    fun dismissExport() {
        viewModel.reset()
        onNavigateBack()
    }

    when (val op = operation) {
        is OperationState.Running -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(context.getString(op.labelResId))
                }
            }
        }
        is OperationState.Succeeded -> {
            AlertDialog(
                onDismissRequest = { /* require explicit acknowledge */ },
                title = {
                    Text(context.getString(R.string.export_complete))
                },
                text = {
                    Text(context.getString(R.string.export_complete))
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.reset()
                            onNavigateBack()
                        }
                    ) {
                        Text(context.getString(R.string.common_done))
                    }
                }
            )
        }
        is OperationState.Failed -> {
            AlertDialog(
                onDismissRequest = { viewModel.reset() },
                title = {
                    Text(context.getString(R.string.export_failed))
                },
                text = {
                    Text(context.getString(op.messageResId))
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.reset() }) {
                        Text(context.getString(R.string.common_retry))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { dismissExport() }) {
                        Text(context.getString(R.string.common_cancel))
                    }
                }
            )
        }
        else -> {
            // Idle (and post-reset): show dismissible format choice.
            ExportFormatDialog(
                choicesEnabled = choicesEnabled,
                onFormatSelected = { format ->
                    if (!choicesEnabled) return@ExportFormatDialog
                    viewModel.selectFormat(format)
                    val fileName = when (format) {
                        ExportFormat.TEXT -> "${notebookName}.txt"
                        ExportFormat.MARKDOWN -> "${notebookName}.md"
                        ExportFormat.ZIP -> "${notebookName}.zip"
                    }
                    saveLauncher.launch(fileName)
                },
                onDismissRequest = { dismissExport() }
            )
        }
    }
}

/**
 * 导出格式选择对话框 — onDismissRequest 始终回调调用方。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportFormatDialog(
    choicesEnabled: Boolean,
    onFormatSelected: (ExportFormat) -> Unit,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = context.getString(R.string.export_format_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                FormatOption(
                    label = context.getString(R.string.export_format_txt),
                    description = context.getString(R.string.export_dialog_txt_desc),
                    enabled = choicesEnabled,
                    onClick = { onFormatSelected(ExportFormat.TEXT) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                FormatOption(
                    label = context.getString(R.string.export_format_md),
                    description = context.getString(R.string.export_dialog_md_desc),
                    enabled = choicesEnabled,
                    onClick = { onFormatSelected(ExportFormat.MARKDOWN) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                FormatOption(
                    label = context.getString(R.string.export_format_zip),
                    description = context.getString(R.string.export_dialog_zip_desc),
                    enabled = choicesEnabled,
                    onClick = { onFormatSelected(ExportFormat.ZIP) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                HorizontalDivider()

                TextButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(context.getString(R.string.common_cancel))
                }
            }
        }
    }
}

@Composable
private fun FormatOption(
    label: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val contentAlpha = if (enabled) 1f else 0.38f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Outlined.Description,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha)
            )
        }
    }
}
