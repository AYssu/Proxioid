package com.proxioid.app.plugins.adb

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.proxioid.app.ProxioidApp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AdbEnhanceScreen(
    onBack: () -> Unit,
    viewModel: AdbEnhanceViewModel = run {
        val context = LocalContext.current
        val app = context.applicationContext as ProxioidApp
        AdbEnhanceViewModel(app.container.adbService, app.container.adbEnhancePlugin)
    }
) {
    val isAdbEnabled by viewModel.isAdbEnabled.collectAsState()
    val adbPort by viewModel.adbPort.collectAsState()
    val deviceInfo by viewModel.deviceInfo.collectAsState()
    val commandResult by viewModel.commandResult.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var portInput by remember { mutableStateOf(adbPort.toString()) }
    var commandInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = "ADB 增强",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // ADB Toggle
            BasicComponent(
                title = "无线 ADB",
                summary = if (isAdbEnabled) "已开启" else "已关闭",
                endActions = {
                    Switch(
                        checked = isAdbEnabled,
                        onCheckedChange = { viewModel.toggleAdb() },
                        enabled = !isLoading
                    )
                }
            )

            HorizontalDivider()

            // Status
            BasicComponent(
                title = "当前状态",
                summary = "端口: $adbPort",
                endActions = {
                    Text(
                        text = if (isAdbEnabled) "运行中" else "已停止",
                        style = MiuixTheme.textStyles.footnote2,
                        color = if (isAdbEnabled) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            )

            HorizontalDivider()

            // Port Configuration
            BasicComponent(
                title = "端口配置",
                bottomAction = {
                    TextField(
                        value = portInput,
                        onValueChange = { portInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = "端口号"
                    )
                }
            )

            Button(
                onClick = {
                    portInput.toIntOrNull()?.let { port ->
                        viewModel.setPort(port)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("应用端口")
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()

            // Device Info
            deviceInfo?.let { info ->
                BasicComponent(
                    title = "设备信息",
                    bottomAction = {
                        Column {
                            InfoRow("品牌", info.brand)
                            InfoRow("型号", info.model)
                            InfoRow("设备", info.device)
                            InfoRow("Android 版本", info.androidVersion)
                            InfoRow("SDK 版本", info.sdkVersion.toString())
                        }
                    }
                )
                HorizontalDivider()
            }

            // Command Execution
            BasicComponent(
                title = "命令执行",
                bottomAction = {
                    Column {
                        TextField(
                            value = commandInput,
                            onValueChange = { commandInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = "输入命令"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.executeCommand(commandInput) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("执行")
                        }

                        commandResult?.let { result ->
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "输出:",
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            Text(
                                text = result.output.ifEmpty { "(无输出)" },
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            if (result.error.isNotEmpty()) {
                                Text(
                                    text = "错误:",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.error
                                )
                                Text(
                                    text = result.error,
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
        Text(
            text = value,
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurface
        )
    }
}
