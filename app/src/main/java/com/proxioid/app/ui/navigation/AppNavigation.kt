package com.proxioid.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.compose.material.icons.filled.Extension
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.proxioid.app.features.about.AboutScreen
import com.proxioid.app.features.home.HomeScreen
import com.proxioid.app.features.logs.LogViewerScreen
import com.proxioid.app.features.plugins.PluginsScreen
import com.proxioid.app.features.settings.SettingsScreen
import com.proxioid.app.plugins.adb.AdbEnhanceScreen
import com.proxioid.app.plugins.frp.FrpConfigScreen
import com.proxioid.app.plugins.nginx.NginxConfigScreen
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    data object Home : Screen("home", "首页", Icons.Default.Home)
    data object Plugins : Screen("plugins", "插件", Icons.Default.Extension)
    data object Settings : Screen("settings", "设置", Icons.Default.Settings)
}

sealed class DetailScreen(val route: String, val title: String) {
    data object AdbEnhance : DetailScreen("plugin/adb", "ADB 增强")
    data object FrpConfig : DetailScreen("plugin/frp", "FRP 配置")
    data object NginxConfig : DetailScreen("plugin/nginx", "Nginx 配置")
    data object About : DetailScreen("about", "关于")
    data object LogViewer : DetailScreen("logs", "日志")
}

val bottomNavRoutes = setOf(
    Screen.Home.route,
    Screen.Plugins.route,
    Screen.Settings.route,
)

private const val TRANSITION_DURATION = 250

@Composable
fun ProxioidApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = currentDestination?.route in bottomNavRoutes

    val navigationEventDispatcherOwner = rememberNavigationEventDispatcherOwner(parent = null)

    CompositionLocalProvider(
        LocalNavigationEventDispatcherOwner provides navigationEventDispatcherOwner
    ) {
    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { screen ->
                        NavigationBarItem(
                            icon = screen.icon,
                            label = screen.title,
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it / 3 },
                    animationSpec = tween(TRANSITION_DURATION)
                ) + fadeIn(animationSpec = tween(TRANSITION_DURATION))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -it / 3 },
                    animationSpec = tween(TRANSITION_DURATION)
                ) + fadeOut(animationSpec = tween(TRANSITION_DURATION))
            },
            popEnterTransition = {
                slideInHorizontally(
                    initialOffsetX = { -it / 3 },
                    animationSpec = tween(TRANSITION_DURATION)
                ) + fadeIn(animationSpec = tween(TRANSITION_DURATION))
            },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it / 3 },
                    animationSpec = tween(TRANSITION_DURATION)
                ) + fadeOut(animationSpec = tween(TRANSITION_DURATION))
            }
        ) {
            // Bottom nav tabs — use the same popUpTo pattern for all
            composable(Screen.Home.route) {
                HomeScreen(
                    contentPadding = innerPadding,
                    onNavigateToPlugins = {
                        navController.navigate(Screen.Plugins.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable(Screen.Plugins.route) {
                PluginsScreen(
                    contentPadding = innerPadding,
                    onPluginClick = { pluginRoute ->
                        navController.navigate(pluginRoute)
                    }
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    contentPadding = innerPadding,
                    onNavigateToAbout = {
                        navController.navigate(DetailScreen.About.route)
                    },
                    onNavigateToLogs = {
                        navController.navigate(DetailScreen.LogViewer.route)
                    }
                )
            }

            // Detail screens
            composable(DetailScreen.AdbEnhance.route) {
                AdbEnhanceScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(DetailScreen.FrpConfig.route) {
                FrpConfigScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(DetailScreen.About.route) {
                AboutScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(DetailScreen.NginxConfig.route) {
                NginxConfigScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(DetailScreen.LogViewer.route) {
                LogViewerScreen(
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
    } // CompositionLocalProvider
}

val bottomNavItems = listOf(
    Screen.Home,
    Screen.Plugins,
    Screen.Settings
)
