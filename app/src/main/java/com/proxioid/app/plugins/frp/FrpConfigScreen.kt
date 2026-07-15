package com.proxioid.app.plugins.frp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun FrpConfigScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: FrpConfigViewModel = remember {
        val app = context.applicationContext as ProxioidApp
        FrpConfigViewModel(app.container.frpService, app.container.frpPlugin)
    }

    val editingConfig by viewModel.editingConfig.collectAsState()

    // Intercept system back button when in edit mode
    BackHandler(enabled = editingConfig != null) {
        viewModel.closeConfig()
    }

    AnimatedContent(
        targetState = editingConfig != null,
        transitionSpec = {
            if (targetState) {
                slideInHorizontally { it } togetherWith slideOutHorizontally { -it / 3 }
            } else {
                slideInHorizontally { -it / 3 } togetherWith slideOutHorizontally { it }
            }
        },
        label = "frp_config_content"
    ) { isEditing ->
        if (isEditing) {
            ConfigEditView(
                viewModel = viewModel,
                onBack = { viewModel.closeConfig() }
            )
        } else {
            ConfigListView(
                viewModel = viewModel,
                onBack = onBack
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════
// Layer 1: Config List
// ═══════════════════════════════════════════════════════════════

@Composable
private fun ConfigListView(
    viewModel: FrpConfigViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val configs by viewModel.configs.collectAsState()
    val activeConfigId by viewModel.activeConfigId.collectAsState()
    val hasBinary by viewModel.hasBinary.collectAsState()
    val version by viewModel.version.collectAsState()
    val frpState by viewModel.frpState.collectAsState()
    val logs by viewModel.logs.collectAsState()

    // Battery optimization
    fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    var isBatteryOptimized by remember { mutableStateOf(isIgnoringBatteryOptimizations()) }

    var showAddDialog by remember { mutableStateOf(false) }
    var newConfigName by remember { mutableStateOf("") }

    val logListState = rememberLazyListState()

    // Auto-scroll logs
    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            logListState.animateScrollToItem(logs.size - 1)
        }
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = "FRP 配置",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "新增配置"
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

            // Binary Status
            BasicComponent(
                title = "FRP 二进制",
                summary = buildString {
                    append(if (hasBinary) "已就绪" else "未找到")
                    if (version.isNotEmpty()) append(" · $version")
                },
                endActions = {
                    Text(
                        text = if (hasBinary) "正常" else "缺失",
                        style = MiuixTheme.textStyles.footnote2,
                        color = if (hasBinary) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.error
                    )
                }
            )

            if (!hasBinary) {
                Button(
                    onClick = { viewModel.extractBinary() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("释放二进制")
                }
            }

            HorizontalDivider()

            // Battery Optimization
            BasicComponent(
                title = "后台常驻",
                summary = if (isBatteryOptimized) "已加入白名单，后台不会被杀" else "未加入白名单，后台可能被系统杀死",
                endActions = {
                    if (!isBatteryOptimized) {
                        TextButton(
                            text = "设置",
                            onClick = {
                                try {
                                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                    context.startActivity(intent)
                                }
                            }
                        )
                    }
                }
            )

            HorizontalDivider()

            // FRP Control
            BasicComponent(
                title = "FRP 控制",
                summary = if (frpState.isRunning) "运行中" else "已停止",
                bottomAction = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (frpState.isRunning) {
                            // Running: stop button is prominent
                            Button(
                                onClick = { viewModel.stopFrp() },
                                modifier = Modifier.weight(1f),
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                                    color = MiuixTheme.colorScheme.error,
                                    contentColor = MiuixTheme.colorScheme.onError
                                )
                            ) {
                                Text("停止")
                            }
                        } else {
                            // Stopped: start button is prominent
                            Button(
                                onClick = { viewModel.startFrp() },
                                modifier = Modifier.weight(1f),
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary()
                            ) {
                                Text("启动")
                            }
                        }
                    }
                }
            )

            HorizontalDivider()

            // Config List Header
            Text(
                text = "配置列表 (${configs.size})",
                style = MiuixTheme.textStyles.title3,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            // Config Items
            if (configs.isEmpty()) {
                BasicComponent(
                    title = "暂无配置",
                    summary = "点击右上角 + 新增配置"
                )
            } else {
                configs.forEach { entry ->
                    val isActive = entry.id == activeConfigId
                    BasicComponent(
                        title = entry.name,
                        summary = "${entry.config.type.uppercase()} · ${entry.config.localPort} → ${entry.config.remotePort}",
                        onClick = { viewModel.switchConfig(entry.id) },
                        startAction = {
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "当前选中",
                                    modifier = Modifier.size(20.dp),
                                    tint = MiuixTheme.colorScheme.primary
                                )
                            }
                        },
                        endActions = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isActive) {
                                    Text(
                                        text = "使用中",
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = MiuixTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                IconButton(onClick = { viewModel.openConfig(entry.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Create,
                                        contentDescription = "编辑",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    )
                }
            }

            // Real-time Logs
            if (frpState.isRunning || logs.isNotEmpty()) {
                HorizontalDivider()

                Text(
                    text = "运行日志",
                    style = MiuixTheme.textStyles.title3,
                    color = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                if (logs.isEmpty()) {
                    BasicComponent(
                        title = "等待日志...",
                        summary = "启动后将显示实时日志"
                    )
                } else {
                    LazyColumn(
                        state = logListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(logs.takeLast(50)) { log ->
                            val context = LocalContext.current
                            Text(
                                text = log,
                                style = MiuixTheme.textStyles.body2,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                color = if (log.contains("Error") || log.contains("error")) {
                                    MiuixTheme.colorScheme.error
                                } else {
                                    MiuixTheme.colorScheme.onSurface
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            val clip = ClipData.newPlainText("log", log)
                                            clipboard.setPrimaryClip(clip)
                                            Toast.makeText(context, "已复制", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                    .padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Add Config BottomSheet
    top.yukonga.miuix.kmp.overlay.OverlayBottomSheet(
        show = showAddDialog,
        title = "新增配置",
        startAction = {
            IconButton(onClick = {
                newConfigName = ""
                showAddDialog = false
            }) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "取消"
                )
            }
        },
        endAction = {
            IconButton(onClick = {
                viewModel.addConfig(newConfigName.ifEmpty { "新配置" })
                newConfigName = ""
                showAddDialog = false
            }) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "确定",
                    tint = MiuixTheme.colorScheme.primary
                )
            }
        },
        onDismissRequest = {
            newConfigName = ""
            showAddDialog = false
        }
    ) {
        val focusRequester = remember { FocusRequester() }

        // Auto-focus the input field when dialog opens
        LaunchedEffect(showAddDialog) {
            if (showAddDialog) {
                focusRequester.requestFocus()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TextField(
                value = newConfigName,
                onValueChange = { newConfigName = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                label = "配置名称"
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════
// Layer 2: Config Edit
// ═══════════════════════════════════════════════════════════════

@Composable
private fun ConfigEditView(
    viewModel: FrpConfigViewModel,
    onBack: () -> Unit
) {
    val editingConfig by viewModel.editingConfig.collectAsState()
    val entry = editingConfig ?: return

    var serverAddr by remember(entry.id) { mutableStateOf(entry.config.serverAddr) }
    var serverPort by remember(entry.id) { mutableStateOf(entry.config.serverPort.toString()) }
    var token by remember(entry.id) { mutableStateOf(entry.config.token) }
    var proxyName by remember(entry.id) { mutableStateOf(entry.config.proxyName) }
    var localPort by remember(entry.id) { mutableStateOf(entry.config.localPort.toString()) }
    var remotePort by remember(entry.id) { mutableStateOf(entry.config.remotePort.toString()) }
    var type by remember(entry.id) { mutableStateOf(entry.config.type) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = entry.name,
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

            // Server Config
            BasicComponent(
                title = "服务端配置",
                bottomAction = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = serverAddr,
                            onValueChange = { serverAddr = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = "服务器地址"
                        )
                        TextField(
                            value = serverPort,
                            onValueChange = { serverPort = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = "服务器端口"
                        )
                        TextField(
                            value = token,
                            onValueChange = { token = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = "Token"
                        )
                    }
                }
            )

            HorizontalDivider()

            // Proxy Config
            BasicComponent(
                title = "代理配置",
                bottomAction = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = proxyName,
                            onValueChange = { proxyName = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = "代理名称"
                        )
                        TextField(
                            value = type,
                            onValueChange = { type = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = "类型 (tcp/udp)"
                        )
                        TextField(
                            value = localPort,
                            onValueChange = { localPort = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = "本地端口"
                        )
                        TextField(
                            value = remotePort,
                            onValueChange = { remotePort = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = "远程端口"
                        )
                    }
                }
            )

            HorizontalDivider()

            // Save / Set Active / Delete
            BasicComponent(
                title = "操作",
                bottomAction = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.updateEditingConfig(
                                    FrpConfig(
                                        serverAddr = serverAddr,
                                        serverPort = serverPort.toIntOrNull() ?: 7000,
                                        token = token,
                                        proxyName = proxyName.ifEmpty { "ssh" },
                                        localPort = localPort.toIntOrNull() ?: 22,
                                        remotePort = remotePort.toIntOrNull() ?: 6000,
                                        type = type
                                    )
                                )
                                viewModel.saveEditingConfig()
                                viewModel.switchConfig(entry.id)
                                viewModel.closeConfig()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("保存并使用")
                        }
                        Button(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("删除此配置")
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Delete Confirm Dialog
    top.yukonga.miuix.kmp.overlay.OverlayDialog(
        show = showDeleteDialog,
        title = "确认删除",
        onDismissRequest = { showDeleteDialog = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "确定要删除配置「${entry.name}」吗？此操作不可撤销。",
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    text = "取消",
                    onClick = { showDeleteDialog = false }
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    text = "删除",
                    onClick = {
                        viewModel.deleteConfig(entry.id)
                        viewModel.closeConfig()
                        showDeleteDialog = false
                    }
                )
            }
        }
    }
}
