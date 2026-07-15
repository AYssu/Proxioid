package com.proxioid.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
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
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Settings

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    data object Home : Screen("home", "首页", Icons.Default.Home)
    data object Plugins : Screen("plugins", "插件", Icons.Default.Extension)
    data object Settings : Screen("settings", "设置", MiuixIcons.Settings)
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

@Composable
fun ProxioidApp() {
    val backStack = remember { mutableStateListOf<Any>(Screen.Home) }

    val currentKey = backStack.lastOrNull()
    val showBottomBar = when (currentKey) {
        is Screen -> currentKey.route in bottomNavRoutes
        else -> false
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { screen ->
                        NavigationBarItem(
                            icon = screen.icon,
                            label = screen.title,
                            selected = currentKey == screen,
                            onClick = {
                                if (currentKey != screen) {
                                    // Atomic stack replacement: pop to root + add new tab in one snapshot
                                    Snapshot.withMutableSnapshot {
                                        val rootIndex = backStack.indexOfFirst { it is Screen }
                                        if (rootIndex >= 0) {
                                            while (backStack.size > rootIndex + 1) {
                                                backStack.removeLast()
                                            }
                                        }
                                        if (backStack.lastOrNull() != screen) {
                                            backStack.add(screen)
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            onBack = {
                if (backStack.size > 1) {
                    backStack.removeLast()
                }
            },
        ) { key ->
            when (key) {
                is Screen.Home -> NavEntry(key) {
                    HomeScreen(
                        contentPadding = innerPadding,
                        onNavigateToPlugins = {
                            backStack.add(Screen.Plugins)
                        }
                    )
                }
                is Screen.Plugins -> NavEntry(key) {
                    PluginsScreen(
                        contentPadding = innerPadding,
                        onPluginClick = { pluginRoute ->
                            when (pluginRoute) {
                                "plugin/adb" -> backStack.add(DetailScreen.AdbEnhance)
                                "plugin/frp" -> backStack.add(DetailScreen.FrpConfig)
                                "plugin/nginx" -> backStack.add(DetailScreen.NginxConfig)
                                else -> backStack.add(Screen.Home)
                            }
                        }
                    )
                }
                is Screen.Settings -> NavEntry(key) {
                    SettingsScreen(
                        contentPadding = innerPadding,
                        onNavigateToAbout = { backStack.add(DetailScreen.About) },
                        onNavigateToLogs = { backStack.add(DetailScreen.LogViewer) }
                    )
                }
                is DetailScreen.AdbEnhance -> NavEntry(key) {
                    AdbEnhanceScreen(onBack = { backStack.removeLastOrNull() })
                }
                is DetailScreen.FrpConfig -> NavEntry(key) {
                    FrpConfigScreen(onBack = { backStack.removeLastOrNull() })
                }
                is DetailScreen.NginxConfig -> NavEntry(key) {
                    NginxConfigScreen(onBack = { backStack.removeLastOrNull() })
                }
                is DetailScreen.About -> NavEntry(key) {
                    AboutScreen(onBack = { backStack.removeLastOrNull() })
                }
                is DetailScreen.LogViewer -> NavEntry(key) {
                    LogViewerScreen(onBack = { backStack.removeLastOrNull() })
                }
                else -> NavEntry(Unit) { HomeScreen(contentPadding = innerPadding, onNavigateToPlugins = {}) }
            }
        }
    }
}

val bottomNavItems = listOf(
    Screen.Home,
    Screen.Plugins,
    Screen.Settings
)
