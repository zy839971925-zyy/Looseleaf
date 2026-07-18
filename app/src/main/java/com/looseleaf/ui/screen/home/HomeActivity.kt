package com.looseleaf.ui.screen.home

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.looseleaf.AppInitializationState
import com.looseleaf.LooseleafApp
import com.looseleaf.R
import com.looseleaf.ui.component.LooseleafScaffold
import com.looseleaf.ui.navigation.MainNavGraph
import com.looseleaf.ui.navigation.Route
import com.looseleaf.ui.theme.LooseleafTheme

/**
 * 主页活动
 * 应用唯一入口，使用 Compose Navigation 管理所有屏幕
 * 处理来自其他应用的共享文本（ACTION_SEND deep link）
 */
class HomeActivity : ComponentActivity() {

    private val sharedTextState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        sharedTextState.value = extractSharedText(intent)
        val application = applicationContext as LooseleafApp

        setContent {
            val initializationState by application.initializationState.collectAsStateWithLifecycle()

            LooseleafTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                    tonalElevation = 0.dp
                ) {
                    when (initializationState) {
                        AppInitializationState.Initializing -> InitializationProgress()
                        is AppInitializationState.Failed -> InitializationError()
                        is AppInitializationState.Ready -> ReadyAppContent(
                            sharedText = sharedTextState.value,
                            onSharedTextConsumed = { sharedTextState.value = null }
                        )
                    }
                }
            }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedText(intent)?.let { sharedTextState.value = it }
    }

    private fun extractSharedText(intent: Intent): String? {
        return intent.takeIf { it.action == Intent.ACTION_SEND }
            ?.getStringExtra(Intent.EXTRA_TEXT)
    }
}

@Composable
private fun ReadyAppContent(
    sharedText: String?,
    onSharedTextConsumed: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val ctx = LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination?.route ?: Route.Home.route

    LaunchedEffect(sharedText) {
        sharedText?.let { text ->
            if (text.isNotBlank()) {
                navController.navigate(Route.Import.createRoute(-1, ctx.getString(R.string.nav_shared_import))) {
                    popUpTo(Route.Home.route) { inclusive = true }
                }
                onSharedTextConsumed()
            }
        }
    }

    LooseleafScaffold(
        currentDestination = currentDestination,
        onNavigate = { route ->
            val target = when (route) {
                Route.Home -> Route.Home.route
                Route.Search -> Route.Search.createRoute("global")
                Route.Settings -> Route.Settings.route
                else -> null
            } ?: return@LooseleafScaffold
            navController.navigate(target) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        },
        snackbarHostState = snackbarHostState
    ) { padding ->
        MainNavGraph(
            navController = navController,
            modifier = Modifier.padding(padding),
            sharedText = sharedText,
            snackbarHostState = snackbarHostState
        )
    }
}

@Composable
private fun InitializationProgress() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
        Text(
            text = stringResource(R.string.startup_loading),
            modifier = Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun InitializationError() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.startup_error_title),
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = stringResource(R.string.startup_error_message),
            modifier = Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
