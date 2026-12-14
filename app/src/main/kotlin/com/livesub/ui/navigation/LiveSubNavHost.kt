package com.livesub.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.livesub.ui.MainViewModel
import com.livesub.ui.screens.HelpScreen
import com.livesub.ui.screens.HomeScreen
import com.livesub.ui.screens.OnboardingScreen
import com.livesub.ui.screens.SettingsScreen
import com.livesub.ui.screens.SubtitleStyleScreen

private enum class TopTab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Home", Icons.Default.Home),
    STYLE("style", "Style", Icons.Default.Subtitles),
    SETTINGS("settings", "Settings", Icons.Default.Settings),
    HELP("help", "Help", Icons.Default.HelpOutline)
}

@Composable
fun LiveSubNavHost(
    viewModel: MainViewModel,
    onStartCapture: () -> Unit,
    onStopCapture: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestRuntimePermissions: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    hasOverlayPermission: () -> Boolean,
    isIgnoringBatteryOptimizations: () -> Boolean
) {
    val settings by viewModel.settings.collectAsState()
    if (!settings.onboardingCompleted) {
        OnboardingScreen(
            hasOverlayPermission = hasOverlayPermission,
            onRequestOverlay = onRequestOverlayPermission,
            onRequestRuntimePermissions = onRequestRuntimePermissions,
            onRequestBatteryOptimization = onRequestBatteryOptimization,
            onFinish = { viewModel.updateSettings { it.copy(onboardingCompleted = true) } }
        )
        return
    }

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                TopTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(TopTab.HOME.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopTab.HOME.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(TopTab.HOME.route) {
                HomeScreen(
                    viewModel = viewModel,
                    onStartCapture = onStartCapture,
                    onStopCapture = onStopCapture
                )
            }
            composable(TopTab.STYLE.route) {
                SubtitleStyleScreen(viewModel = viewModel)
            }
            composable(TopTab.SETTINGS.route) {
                SettingsScreen(
                    viewModel = viewModel,
                    isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations,
                    onRequestBatteryOptimization = onRequestBatteryOptimization
                )
            }
            composable(TopTab.HELP.route) {
                HelpScreen(onRequestBatteryOptimization = onRequestBatteryOptimization)
            }
        }
    }
}
