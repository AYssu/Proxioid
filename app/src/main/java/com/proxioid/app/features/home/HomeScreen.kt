package com.proxioid.app.features.home

import android.app.Application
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.proxioid.app.ProxioidApp
import com.proxioid.app.R
import com.proxioid.app.plugins.icons.AddIcon
import com.proxioid.app.ui.theme.StatusRunning
import com.proxioid.app.ui.theme.StatusStopped
import com.proxioid.app.xposed.XposedStatus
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
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Info
import androidx.compose.ui.graphics.Color

@Composable
fun HomeScreen(
    contentPadding: PaddingValues = PaddingValues(),
    onNavigateToPlugins: () -> Unit,
    viewModel: HomeViewModel = run {
        val context = LocalContext.current
        val app = context.applicationContext as ProxioidApp
        HomeViewModel(app as Application, app.container.pluginManager)
    }
) {
    val pluginCount by viewModel.pluginCount.collectAsState()
    val runningCount by viewModel.runningCount.collectAsState()
    val runningPlugins by viewModel.runningPlugins.collectAsState()
    val hasRoot by viewModel.hasRoot.collectAsState()
    val xposedInfo by viewModel.xposedInfo.collectAsState()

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

            // Module description card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.defaultColors()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MiuixTheme.colorScheme.primary
                        )
                        Text(
                            text = "Proxioid",
                            style = MiuixTheme.textStyles.title3,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.home_description),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            }

            // Stats Card — root / xposed / plugin count / running count
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.defaultColors()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    // Root & Xposed row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatusItem(
                            label = "Root",
                            value = if (hasRoot) stringResource(R.string.root_obtained) else stringResource(R.string.root_not_obtained),
                            active = hasRoot,
                            modifier = Modifier.weight(1f)
                        )
                        HorizontalDivider(
                            modifier = Modifier
                                .height(48.dp)
                                .width(1.dp)
                                .padding(vertical = 4.dp),
                            color = MiuixTheme.colorScheme.dividerLine
                        )
                        XposedStatusItem(
                            info = xposedInfo,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MiuixTheme.colorScheme.dividerLine
                    )

                    // Plugin count & running count row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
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
                                text = stringResource(R.string.installed),
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier
                                .height(48.dp)
                                .width(1.dp)
                                .padding(vertical = 4.dp),
                            color = MiuixTheme.colorScheme.dividerLine
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (runningCount > 0) MiuixIcons.Play else AddIcon,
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
                                text = stringResource(R.string.running),
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                }
            }

            // Xposed restart hint
            if (xposedInfo?.state == XposedStatus.State.ENABLED_NOT_LOADED) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.defaultColors()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = Color(0xFFFF9800)
                        )
                        Text(
                            text = stringResource(R.string.restart_hint),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurface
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
                            text = stringResource(R.string.running_plugins),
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
                                    text = stringResource(plugin.nameRes),
                                    style = MiuixTheme.textStyles.body1,
                                    color = MiuixTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.running),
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
                title = stringResource(R.string.view_all_plugins),
                summary = stringResource(R.string.view_all_plugins_summary),
                onClick = onNavigateToPlugins
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun StatusItem(
    label: String,
    value: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MiuixTheme.textStyles.body1,
            color = if (active) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun XposedStatusItem(
    info: XposedStatus.Info?,
    modifier: Modifier = Modifier
) {
    val label = "Xposed"
    val (value, active) = when (info?.state) {
        XposedStatus.State.ACTIVE -> stringResource(R.string.activated) to true
        XposedStatus.State.ENABLED_NOT_LOADED -> stringResource(R.string.pending_restart) to false
        XposedStatus.State.UNKNOWN, null -> stringResource(R.string.not_detected) to false
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MiuixTheme.textStyles.body1,
            color = when {
                active -> MiuixTheme.colorScheme.primary
                info?.state == XposedStatus.State.ENABLED_NOT_LOADED -> Color(0xFFFF9800)
                else -> MiuixTheme.colorScheme.onSurface
            }
        )
    }
}
