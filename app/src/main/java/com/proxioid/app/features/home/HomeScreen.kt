package com.proxioid.app.features.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.proxioid.app.ProxioidApp
import com.proxioid.app.ui.theme.StatusRunning
import com.proxioid.app.ui.theme.StatusStopped
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Stop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Play
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun HomeScreen(
    contentPadding: PaddingValues = PaddingValues(),
    onNavigateToPlugins: () -> Unit,
    viewModel: HomeViewModel = run {
        val context = LocalContext.current
        val app = context.applicationContext as ProxioidApp
        HomeViewModel(app.container.pluginManager)
    }
) {
    val pluginCount by viewModel.pluginCount.collectAsState()
    val runningCount by viewModel.runningCount.collectAsState()
    val runningPlugins by viewModel.runningPlugins.collectAsState()

    val scrollBehavior = MiuixScrollBehavior(state = rememberTopAppBarState())

    Scaffold(
        topBar = {
            TopAppBar(
                title = "Proxioid",
                scrollBehavior = scrollBehavior
            )
        }
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Stats Card — two stat items in a single card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.defaultColors()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Plugin count
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Extension,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = MiuixTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "$pluginCount",
                            style = MiuixTheme.textStyles.title1,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "已安装",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }

                    // Divider
                    HorizontalDivider(
                        modifier = Modifier
                            .height(48.dp)
                            .width(1.dp)
                            .padding(vertical = 4.dp),
                        color = MiuixTheme.colorScheme.dividerLine
                    )

                    // Running count
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (runningCount > 0) MiuixIcons.Play else Icons.Default.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = if (runningCount > 0) StatusRunning else StatusStopped
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "$runningCount",
                            style = MiuixTheme.textStyles.title1,
                            color = if (runningCount > 0) StatusRunning else MiuixTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "运行中",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }
            }

            // Running plugins section
            if (runningPlugins.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.defaultColors()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "运行中的插件",
                            style = MiuixTheme.textStyles.title3,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        runningPlugins.forEachIndexed { index, plugin ->
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MiuixTheme.colorScheme.dividerLine
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = plugin.name,
                                    style = MiuixTheme.textStyles.body1,
                                    color = MiuixTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "运行中",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = StatusRunning
                                )
                            }
                        }
                    }
                }
            }

            // Quick access
            BasicComponent(
                title = "查看所有插件",
                summary = "管理和配置所有插件",
                onClick = onNavigateToPlugins,
                endActions = {
                    Icon(
                        imageVector = Icons.Default.Extension,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.primary
                    )
                }
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
