package com.proxioid.app.ui.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.proxioid.app.R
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

private const val TAB_TRANSITION_DURATION = 250

/** Instant fade transition for tab switches — avoids the slide animation between bottom nav tabs. */
private fun tabTransition(): ContentTransform = ContentTransform(
    targetContentEnter = fadeIn(tween(TAB_TRANSITION_DURATION)),
    initialContentExit = fadeOut(tween(TAB_TRANSITION_DURATION)),
)

/** Instant fade pop transition for detail screens — makes popping back to a tab feel instant. */
private fun instantPopTransition(): ContentTransform = ContentTransform(
    targetContentEnter = fadeIn(tween(TAB_TRANSITION_DURATION)),
    initialContentExit = fadeOut(tween(TAB_TRANSITION_DURATION)),
)

// Per-entry metadata: tab entries use instant fade for forward navigation (tab→tab switch)
private val tabTransitionMetadata = NavDisplay.transitionSpec { tabTransition() }

// Per-entry metadata: tab entries use instant fade for pop navigation (detail→tab back)
// NavDisplay checks the TARGET scene's PopTransitionKey, so tabs need this to avoid slide on pop
private val tabPopMetadata = NavDisplay.popTransitionSpec { instantPopTransition() }

// Per-entry metadata: detail entries use instant fade for pop navigation (detail→tab back)
private val instantPopMetadata = NavDisplay.popTransitionSpec { instantPopTransition() }

sealed class Screen(val route: String, val titleResId: Int, val icon: ImageVector) {
    data object Home : Screen("home", R.string.home, Icons.Default.Home)
    data object Plugins : Screen("plugins", R.string.plugins, Icons.Default.Extension)
    data object Settings : Screen("settings", R.string.settings, MiuixIcons.Settings)
}

sealed class DetailScreen(val route: String, val titleResId: Int) {
    data object AdbEnhance : DetailScreen("plugin/adb", R.string.adb_enhance)
    data object FrpConfig : DetailScreen("plugin/frp", R.string.frp_config)
    data object NginxConfig : DetailScreen("plugin/nginx", R.string.nginx_config)
    data object About : DetailScreen("about", R.string.about)
    data object LogViewer : DetailScreen("logs", R.string.logs)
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
                            label = stringResource(screen.titleResId),
                            selected = currentKey == screen,
                            onClick = {
                                if (currentKey != screen) {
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
                is Screen.Home -> NavEntry(key, metadata = tabTransitionMetadata + tabPopMetadata) {
                    HomeScreen(
                        contentPadding = innerPadding,
                        onNavigateToPlugins = {
                            backStack.add(Screen.Plugins)
                        }
                    )
                }
                is Screen.Plugins -> NavEntry(key, metadata = tabTransitionMetadata + tabPopMetadata) {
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
                is Screen.Settings -> NavEntry(key, metadata = tabTransitionMetadata + tabPopMetadata) {
                    SettingsScreen(
                        contentPadding = innerPadding,
                        onNavigateToAbout = { backStack.add(DetailScreen.About) },
                        onNavigateToLogs = { backStack.add(DetailScreen.LogViewer) }
                    )
                }
                is DetailScreen.AdbEnhance -> NavEntry(key, metadata = instantPopMetadata) {
                    AdbEnhanceScreen(onBack = { backStack.removeLastOrNull() })
                }
                is DetailScreen.FrpConfig -> NavEntry(key, metadata = instantPopMetadata) {
                    FrpConfigScreen(onBack = { backStack.removeLastOrNull() })
                }
                is DetailScreen.NginxConfig -> NavEntry(key, metadata = instantPopMetadata) {
                    NginxConfigScreen(onBack = { backStack.removeLastOrNull() })
                }
                is DetailScreen.About -> NavEntry(key, metadata = instantPopMetadata) {
                    AboutScreen(onBack = { backStack.removeLastOrNull() })
                }
                is DetailScreen.LogViewer -> NavEntry(key, metadata = instantPopMetadata) {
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
