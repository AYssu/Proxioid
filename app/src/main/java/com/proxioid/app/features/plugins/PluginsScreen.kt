package com.proxioid.app.features.plugins

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.proxioid.app.ProxioidApp
import com.proxioid.app.plugins.Plugin
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun PluginsScreen(
    contentPadding: PaddingValues = PaddingValues(),
    onPluginClick: (String) -> Unit,
    viewModel: PluginsViewModel = run {
        val context = LocalContext.current
        val app = context.applicationContext as ProxioidApp
        PluginsViewModel(app.container.pluginManager)
    }
) {
    val plugins by viewModel.plugins.collectAsState()
    val scrollBehavior = MiuixScrollBehavior(state = rememberTopAppBarState())

    Scaffold(
        topBar = {
            TopAppBar(
                title = "插件",
                scrollBehavior = scrollBehavior
            )
        }
    ) { scaffoldPadding ->
        LazyColumn(
            modifier = Modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .padding(scaffoldPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
        ) {
            items(plugins) { plugin ->
                PluginItem(
                    plugin = plugin,
                    onClick = { onPluginClick(plugin.route) }
                )
            }
        }
    }
}

@Composable
private fun PluginItem(
    plugin: Plugin,
    onClick: () -> Unit
) {
    BasicComponent(
        title = plugin.name,
        summary = plugin.description,
        onClick = onClick,
        startAction = {
            Icon(
                imageVector = plugin.icon,
                contentDescription = plugin.name,
                modifier = Modifier.size(36.dp),
                tint = MiuixTheme.colorScheme.primary
            )
        },
        endActions = {
            Icon(
                imageVector = MiuixIcons.ChevronForward,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
    )
}
