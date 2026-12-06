package com.questiontimer.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.questiontimer.app.model.ThemeMode
import com.questiontimer.app.service.FloatingTimerService
import com.questiontimer.app.ui.components.AccessibilityConsentDialog
import com.questiontimer.app.ui.components.OverlayPermissionDialog
import com.questiontimer.app.ui.dashboard.DashboardScreen
import com.questiontimer.app.ui.dashboard.DashboardViewModel
import com.questiontimer.app.ui.history.HistoryScreen
import com.questiontimer.app.ui.history.HistoryViewModel
import com.questiontimer.app.ui.navigation.NavRoute
import com.questiontimer.app.ui.settings.SettingsScreen
import com.questiontimer.app.ui.settings.SettingsViewModel
import com.questiontimer.app.ui.stats.StatisticsScreen
import com.questiontimer.app.ui.stats.StatisticsViewModel
import com.questiontimer.app.ui.theme.QuestionTimerTheme
import com.questiontimer.app.util.PermissionHelper
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            QuestionTimerRoot()
        }
    }
}

@Composable
private fun QuestionTimerRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as QuestionTimerApp
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val themeMode by app.preferencesManager.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val floatingEnabled by app.preferencesManager.floatingEnabled.collectAsStateWithLifecycle(initialValue = false)

    var hasOverlayPermission by remember { mutableStateOf(PermissionHelper.hasOverlayPermission(context)) }
    var isAccessibilityEnabled by remember { mutableStateOf(PermissionHelper.isAccessibilityServiceEnabled(context)) }
    var showOverlayDialog by remember { mutableStateOf(false) }
    var showAccessibilityDialog by remember { mutableStateOf(false) }
    var pendingEnableOverlayAfterGrant by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        if (PermissionHelper.hasOverlayPermission(context)) {
            FloatingTimerService.startOverlayService(context)
        }
    }

    fun enableFloatingOverlay() {
        if (!PermissionHelper.hasOverlayPermission(context)) {
            pendingEnableOverlayAfterGrant = true
            showOverlayDialog = true
            return
        }
        scope.launch {
            app.preferencesManager.setFloatingEnabled(true)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PermissionHelper.hasNotificationPermission(context)
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        FloatingTimerService.startOverlayService(context)
    }

    fun disableFloatingOverlay() {
        scope.launch {
            app.preferencesManager.setFloatingEnabled(false)
        }
        FloatingTimerService.stopOverlayService(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = PermissionHelper.hasOverlayPermission(context)
                isAccessibilityEnabled = PermissionHelper.isAccessibilityServiceEnabled(context)
                if (pendingEnableOverlayAfterGrant && hasOverlayPermission) {
                    pendingEnableOverlayAfterGrant = false
                    enableFloatingOverlay()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(floatingEnabled, hasOverlayPermission) {
        if (floatingEnabled && hasOverlayPermission) {
            FloatingTimerService.startOverlayService(context)
        } else if (!floatingEnabled) {
            FloatingTimerService.stopOverlayService(context)
        }
    }

    QuestionTimerTheme(themeMode = themeMode) {
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }

        val dashboardViewModel: DashboardViewModel = viewModel()
        val historyViewModel: HistoryViewModel = viewModel()
        val statisticsViewModel: StatisticsViewModel = viewModel()
        val settingsViewModel: SettingsViewModel = viewModel()

        if (showOverlayDialog) {
            OverlayPermissionDialog(
                onConfirm = {
                    showOverlayDialog = false
                    context.startActivity(PermissionHelper.createOverlayPermissionIntent(context))
                },
                onDismiss = {
                    showOverlayDialog = false
                    pendingEnableOverlayAfterGrant = false
                }
            )
        }

        if (showAccessibilityDialog) {
            AccessibilityConsentDialog(
                onAcceptAndOpenSettings = {
                    showAccessibilityDialog = false
                    settingsViewModel.recordAccessibilityConsent()
                    context.startActivity(PermissionHelper.createAccessibilitySettingsIntent())
                },
                onDismiss = { showAccessibilityDialog = false }
            )
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination
                    NavRoute.entries.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = NavRoute.Dashboard.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(NavRoute.Dashboard.route) {
                    DashboardScreen(
                        viewModel = dashboardViewModel,
                        hasOverlayPermission = hasOverlayPermission,
                        isAccessibilityEnabled = isAccessibilityEnabled,
                        onToggleFloating = { enable ->
                            if (enable) enableFloatingOverlay() else disableFloatingOverlay()
                        },
                        onRequestOverlayPermission = {
                            pendingEnableOverlayAfterGrant = true
                            showOverlayDialog = true
                        },
                        onRequestAccessibilityConsent = {
                            showAccessibilityDialog = true
                        }
                    )
                }

                composable(NavRoute.History.route) {
                    HistoryScreen(viewModel = historyViewModel)
                }

                composable(NavRoute.Statistics.route) {
                    StatisticsScreen(viewModel = statisticsViewModel)
                }

                composable(NavRoute.Settings.route) {
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        hasOverlayPermission = hasOverlayPermission,
                        isAccessibilityEnabled = isAccessibilityEnabled,
                        onToggleFloating = { enable ->
                            if (enable) enableFloatingOverlay() else disableFloatingOverlay()
                        },
                        onOpenOverlaySettings = {
                            if (hasOverlayPermission) {
                                context.startActivity(PermissionHelper.createOverlayPermissionIntent(context))
                            } else {
                                pendingEnableOverlayAfterGrant = true
                                showOverlayDialog = true
                            }
                        },
                        onOpenAccessibilityConsent = {
                            if (isAccessibilityEnabled) {
                                context.startActivity(PermissionHelper.createAccessibilitySettingsIntent())
                            } else {
                                showAccessibilityDialog = true
                            }
                        },
                        onPositionResetFeedback = {
                            scope.launch {
                                snackbarHostState.showSnackbar("Floating button position reset")
                            }
                        }
                    )
                }
            }
        }
    }
}
