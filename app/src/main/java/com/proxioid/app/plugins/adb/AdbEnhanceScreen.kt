package com.proxioid.app.plugins.adb

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.proxioid.app.ProxioidApp
import com.proxioid.app.R
import com.proxioid.app.xposed.AdbSystemHooks
import com.proxioid.app.xposed.XposedStatus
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
        AdbEnhanceViewModel(app as Application, app.container.adbService, app.container.adbEnhancePlugin)
    }
) {
    val isAdbEnabled by viewModel.isAdbEnabled.collectAsState()
    val adbPort by viewModel.adbPort.collectAsState()
    val hasRoot by viewModel.hasRoot.collectAsState()
    val xposedInfo by viewModel.xposedInfo.collectAsState()
    val pairingCode by viewModel.pairingCode.collectAsState()
    val deviceInfo by viewModel.deviceInfo.collectAsState()
    val commandResult by viewModel.commandResult.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var portInput by remember { mutableStateOf("") }
    var commandInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = stringResource(R.string.adb_enhance),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = MiuixIcons.Back, contentDescription = stringResource(R.string.back))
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

            // Pairing Code
            BasicComponent(
                title = stringResource(R.string.pairing_code),
                summary = if (pairingCode.isNotEmpty()) pairingCode else stringResource(R.string.pairing_code_summary),
                endActions = {
                    Button(onClick = { viewModel.refreshPairingCode() }) {
                        Text(stringResource(R.string.refresh))
                    }
                }
            )

            HorizontalDivider()

            // ADB Toggle
            BasicComponent(
                title = stringResource(R.string.wireless_adb),
                summary = if (isAdbEnabled) stringResource(R.string.enabled) else stringResource(R.string.disabled),
                endActions = {
                    Switch(
                        checked = isAdbEnabled,
                        onCheckedChange = { viewModel.toggleAdb() },
                        enabled = !isLoading
                    )
                }
            )

            HorizontalDivider()

            // WiFi Info
            BasicComponent(
                title = stringResource(R.string.wifi_info),
                summary = if (AdbSystemHooks.isWifiConnected) {
                    "${AdbSystemHooks.currentSsid} (${AdbSystemHooks.currentIp})"
                } else {
                    stringResource(R.string.wifi_not_connected)
                },
                endActions = {
                    Text(
                        text = if (AdbSystemHooks.isWifiConnected) stringResource(R.string.connected) else stringResource(R.string.disconnected),
                        style = MiuixTheme.textStyles.footnote2,
                        color = if (AdbSystemHooks.isWifiConnected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            )

            HorizontalDivider()

            // Status
            BasicComponent(
                title = stringResource(R.string.current_status),
                summary = if (adbPort.isNotEmpty()) "${stringResource(R.string.port)}: $adbPort" else stringResource(R.string.not_running),
                endActions = {
                    Text(
                        text = if (isAdbEnabled) stringResource(R.string.running) else stringResource(R.string.stopped),
                        style = MiuixTheme.textStyles.footnote2,
                        color = if (isAdbEnabled) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            )

            HorizontalDivider()

            // Fixed Port Configuration
            BasicComponent(
                title = stringResource(R.string.fixed_port),
                summary = stringResource(R.string.fixed_port_summary),
                bottomAction = {
                    Column {
                        TextField(
                            value = portInput,
                            onValueChange = { portInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = stringResource(R.string.port_number_hint)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                portInput.toIntOrNull()?.let { port ->
                                    if (port in 1024..65535) {
                                        viewModel.setFixedPort(port)
                                        portInput = ""
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isLoading && hasRoot
                        ) {
                            Text(stringResource(R.string.apply_fixed_port))
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()

            // Device Info
            deviceInfo?.let { info ->
                BasicComponent(
                    title = stringResource(R.string.device_info),
                    bottomAction = {
                        Column {
                            InfoRow(stringResource(R.string.brand), info.brand)
                            InfoRow(stringResource(R.string.model), info.model)
                            InfoRow(stringResource(R.string.device), info.device)
                            InfoRow(stringResource(R.string.android_version), info.androidVersion)
                            InfoRow(stringResource(R.string.sdk_version), info.sdkVersion.toString())
                        }
                    }
                )
                HorizontalDivider()
            }

            // Command Execution
            BasicComponent(
                title = stringResource(R.string.command_executor),
                bottomAction = {
                    Column {
                        TextField(
                            value = commandInput,
                            onValueChange = { commandInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = stringResource(R.string.input_command)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.executeCommand(commandInput) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.execute))
                        }

                        commandResult?.let { result ->
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.output),
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            Text(
                                text = result.output.ifEmpty { stringResource(R.string.no_output) },
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            if (result.error.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.error),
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
