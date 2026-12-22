package com.example.ui.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.BuildConfig
import com.example.R
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorkersScreen
import com.example.ui.state.PayAlarmUiState
import com.example.ui.state.PayAlarmViewModel

enum class PayAlarmRoute(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    OVERVIEW(
        route = "overview",
        labelRes = R.string.nav_overview,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard
    ),
    WORKERS(
        route = "workers",
        labelRes = R.string.nav_workers,
        selectedIcon = Icons.Filled.Group,
        unselectedIcon = Icons.Outlined.Group
    ),
    PAYMENTS(
        route = "payments",
        labelRes = R.string.nav_payments,
        selectedIcon = Icons.Filled.Payments,
        unselectedIcon = Icons.Outlined.Payments
    ),
    ALARMS(
        route = "alarms",
        labelRes = R.string.nav_alarms,
        selectedIcon = Icons.Filled.AccessAlarm,
        unselectedIcon = Icons.Outlined.AccessAlarm
    ),
    SETTINGS(
        route = "settings",
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
}

@Composable
fun PayAlarmAppShell(
    uiState: PayAlarmUiState,
    viewModel: PayAlarmViewModel,
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: PayAlarmRoute.OVERVIEW.route

    LaunchedEffect(uiState.message) {
        val msg = uiState.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeMessage()
    }

    val navigateTo: (PayAlarmRoute) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        PayAlarmRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        PayAlarmRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = PayAlarmRoute.OVERVIEW.route
                    ) {
                        composable(PayAlarmRoute.OVERVIEW.route) {
                            OverviewScreen(
                                uiState = uiState,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onRequestExactAlarmPermission = onRequestExactAlarmPermission,
                                onOpenWorkers = { navigateTo(PayAlarmRoute.WORKERS) },
                                onOpenPayments = { navigateTo(PayAlarmRoute.PAYMENTS) },
                                onOpenAlarms = { navigateTo(PayAlarmRoute.ALARMS) }
                            )
                        }
                        composable(PayAlarmRoute.WORKERS.route) {
                            WorkersScreen(
                                uiState = uiState,
                                onAddWorker = viewModel::addWorker,
                                onToggleActive = viewModel::toggleWorkerActive,
                                onDeleteWorker = viewModel::deleteWorker
                            )
                        }
                        composable(PayAlarmRoute.PAYMENTS.route) {
                            PaymentsScreen(
                                uiState = uiState,
                                onSchedulePayment = viewModel::schedulePayment,
                                onMarkPaid = viewModel::markPaymentPaid,
                                onToggleAlarm = viewModel::togglePaymentAlarm,
                                onDeletePayment = viewModel::deletePayment,
                                onNavigateToWorkers = { navigateTo(PayAlarmRoute.WORKERS) }
                            )
                        }
                        composable(PayAlarmRoute.ALARMS.route) {
                            AlarmsScreen(
                                uiState = uiState,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onRequestExactAlarmPermission = onRequestExactAlarmPermission,
                                onSendTestAlert = viewModel::sendTestNotification,
                                onResyncAlarms = viewModel::resyncAlarms
                            )
                        }
                        composable(PayAlarmRoute.SETTINGS.route) {
                            SettingsScreen(
                                uiState = uiState,
                                onSelectSoundMode = viewModel::updateSoundMode,
                                onToggleVibration = viewModel::updateVibration,
                                onSelectLeadTime = viewModel::updateLeadTime,
                                onSelectCurrency = viewModel::updateCurrency,
                                onToggleAutoCheckUpdates = viewModel::updateAutoCheckUpdates,
                                onCheckForUpdatesNow = viewModel::checkForUpdatesNow,
                                onClearPaidHistory = viewModel::clearPaidHistory
                            )
                        }
                    }
                }
            }
        }
    }

    val availableUpdate = uiState.updateState.availableUpdate
    if (availableUpdate != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissUpdateDialog,
            title = { Text("Update Available (${availableUpdate.latestTag})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Installed: v${BuildConfig.VERSION_NAME} → Latest: ${availableUpdate.latestTag}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (availableUpdate.releaseNotesSummary.isNotBlank()) {
                        Text(
                            text = availableUpdate.releaseNotesSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(availableUpdate.downloadUrl))
                        runCatching { context.startActivity(intent) }
                        viewModel.dismissUpdateDialog()
                    },
                    modifier = Modifier.testTag("download_update_button")
                ) {
                    Text("Download Update")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissUpdateDialog) {
                    Text("Later")
                }
            }
        )
    }
}
