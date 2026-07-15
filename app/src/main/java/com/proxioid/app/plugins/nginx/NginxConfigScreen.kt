package com.proxioid.app.plugins.nginx

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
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
fun NginxConfigScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: NginxConfigViewModel = remember {
        val app = context.applicationContext as ProxioidApp
        NginxConfigViewModel(app.container.nginxService, app.container.nginxPlugin)
    }

    val editingConfig by viewModel.editingConfig.collectAsState()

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
        label = "nginx_config_content"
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
    viewModel: NginxConfigViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val configs by viewModel.configs.collectAsState()
    val activeConfigId by viewModel.activeConfigId.collectAsState()
    val hasBinary by viewModel.hasBinary.collectAsState()
    val version by viewModel.version.collectAsState()
    val nginxState by viewModel.nginxState.collectAsState()
    val logs by viewModel.logs.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var newConfigName by remember { mutableStateOf("") }

    val logListState = rememberLazyListState()

    // Storage permission
    fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    var hasStoragePermissionState by remember { mutableStateOf(hasStoragePermission()) }
    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        hasStoragePermissionState = hasStoragePermission()
    }

    fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = android.net.Uri.parse("package:${context.packageName}")
                }
                storagePermissionLauncher.launch(intent)
            } catch (_: Exception) {
                val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                storagePermissionLauncher.launch(intent)
            }
        }
    }

    LaunchedEffect(Unit) {
        hasStoragePermissionState = hasStoragePermission()
    }

    // Battery optimization
    fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    var isBatteryOptimized by remember { mutableStateOf(isIgnoringBatteryOptimizations()) }

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            logListState.animateScrollToItem(logs.size - 1)
        }
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = "Nginx 配置",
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
                title = "Nginx 二进制",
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

            // Storage Permission
            BasicComponent(
                title = "存储权限",
                summary = if (hasStoragePermissionState) "已授权 · /storage/emulated/0/Proxioid/example/" else "未授权，无法读取网页文件",
                endActions = {
                    if (!hasStoragePermissionState) {
                        TextButton(
                            text = "授权",
                            onClick = { requestStoragePermission() }
                        )
                    }
                }
            )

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

            // Nginx Control
            BasicComponent(
                title = "Nginx 控制",
                summary = if (nginxState.isRunning) "运行中" else "已停止",
                bottomAction = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (nginxState.isRunning) {
                            Button(
                                onClick = { viewModel.stopNginx() },
                                modifier = Modifier.weight(1f),
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                                    color = MiuixTheme.colorScheme.error,
                                    contentColor = MiuixTheme.colorScheme.onError
                                )
                            ) {
                                Text("停止")
                            }
                        } else {
                            Button(
                                onClick = { viewModel.startNginx() },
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
                        summary = buildString {
                            // Extract port from config content
                            val portMatch = Regex("""listen\s+(\d+)""").find(entry.content)
                            append("port=${portMatch?.groupValues?.get(1) ?: "8080"}")
                        },
                        onClick = { viewModel.switchConfig(entry.id) },
                        startAction = {
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Default.Check,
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
            if (nginxState.isRunning || logs.isNotEmpty()) {
                HorizontalDivider()

                var selectionMode by remember { mutableStateOf(false) }
                var selectedLogs by remember { mutableStateOf(setOf<Int>()) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectionMode) "已选 ${selectedLogs.size} 条" else "运行日志",
                        style = MiuixTheme.textStyles.title3,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                    if (selectionMode) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                text = "全选",
                                onClick = {
                                    selectedLogs = if (selectedLogs.size == logs.takeLast(50).size) {
                                        emptySet()
                                    } else {
                                        (0 until logs.takeLast(50).size).toSet()
                                    }
                                }
                            )
                            TextButton(
                                text = "复制",
                                onClick = {
                                    val selected = logs.takeLast(50).filterIndexed { i, _ -> i in selectedLogs }
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("logs", selected.joinToString("\n"))
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "已复制 ${selected.size} 条", Toast.LENGTH_SHORT).show()
                                    selectionMode = false
                                    selectedLogs = emptySet()
                                }
                            )
                            TextButton(
                                text = "取消",
                                onClick = {
                                    selectionMode = false
                                    selectedLogs = emptySet()
                                }
                            )
                        }
                    }
                }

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
                        itemsIndexed(logs.takeLast(50)) { index, log ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            if (selectionMode) {
                                                selectedLogs = if (index in selectedLogs) selectedLogs - index else selectedLogs + index
                                            }
                                        },
                                        onLongClick = {
                                            if (!selectionMode) {
                                                selectionMode = true
                                                selectedLogs = selectedLogs + index
                                            }
                                        }
                                    )
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selectionMode) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (index in selectedLogs) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.width(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = log,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (log.contains("error", ignoreCase = true)) {
                                        MiuixTheme.colorScheme.error
                                    } else {
                                        MiuixTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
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
// Layer 2: Config Edit (syntax-highlighted viewer + editor)
// ═══════════════════════════════════════════════════════════════

private fun highlightNginxConf(text: String): androidx.compose.ui.text.AnnotatedString {
    val commentColor = androidx.compose.ui.graphics.Color(0xFF6A9955)
    val directiveColor = androidx.compose.ui.graphics.Color(0xFF569CD6)
    val stringColor = androidx.compose.ui.graphics.Color(0xFFCE9178)
    val numberColor = androidx.compose.ui.graphics.Color(0xFFB5CEA8)
    val variableColor = androidx.compose.ui.graphics.Color(0xFFDCDCAA)
    val directives = setOf(
        "worker_processes", "daemon", "master_process", "error_log", "pid",
        "events", "worker_connections", "http", "include", "default_type",
        "sendfile", "tcp_nopush", "tcp_nodelay", "keepalive_timeout",
        "access_log", "server", "listen", "server_name", "root", "index",
        "location", "try_files", "if", "return", "rewrite", "proxy_pass",
        "proxy_set_header", "expires", "add_header", "deny", "allow",
        "client_body_temp_path", "proxy_temp_path", "fastcgi_temp_path",
        "set", "types", "charset", "gzip", "client_max_body_size"
    )
    return buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            when {
                text[i] == '#' -> {
                    val end = text.indexOf('\n', i).let { if (it == -1) text.length else it }
                    withStyle(SpanStyle(color = commentColor)) { append(text.substring(i, end)) }
                    i = end
                }
                text[i] == '"' -> {
                    val end = text.indexOf('"', i + 1).let { if (it == -1) text.length else it + 1 }
                    withStyle(SpanStyle(color = stringColor)) { append(text.substring(i, end)) }
                    i = end
                }
                text[i].isLetter() && (i == 0 || text[i - 1] == '\n' || text[i - 1] == ' ' || text[i - 1] == '\t') -> {
                    var end = i
                    while (end < text.length && text[end].isLetterOrDigit() || end < text.length && text[end] == '_') end++
                    val word = text.substring(i, end)
                    if (word in directives) {
                        withStyle(SpanStyle(color = directiveColor)) { append(word) }
                    } else {
                        append(word)
                    }
                    i = end
                }
                text[i].isDigit() -> {
                    var end = i
                    while (end < text.length && (text[end].isDigit() || text[end] == '.')) end++
                    withStyle(SpanStyle(color = numberColor)) { append(text.substring(i, end)) }
                    i = end
                }
                text[i] == '$' -> {
                    var end = i + 1
                    while (end < text.length && (text[end].isLetterOrDigit() || text[end] == '_')) end++
                    withStyle(SpanStyle(color = variableColor)) { append(text.substring(i, end)) }
                    i = end
                }
                else -> {
                    append(text[i])
                    i++
                }
            }
        }
    }
}

@Composable
private fun ConfigEditView(
    viewModel: NginxConfigViewModel,
    onBack: () -> Unit
) {
    val editingConfig by viewModel.editingConfig.collectAsState()
    val entry = editingConfig ?: return

    var content by remember(entry.id) { mutableStateOf(entry.content) }
    var isEditing by remember(entry.id) { mutableStateOf(false) }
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
                },
                actions = {
                    TextButton(
                        text = if (isEditing) "预览" else "编辑",
                        onClick = { isEditing = !isEditing }
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Code display / editor
            if (isEditing) {
                val scrollState = rememberScrollState()
                val hScrollState = rememberScrollState()
                BasicTextField(
                    value = content,
                    onValueChange = { content = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 8.dp)
                        .background(
                            color = MiuixTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp)
                        .verticalScroll(scrollState)
                        .horizontalScroll(hScrollState),
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurface
                    ),
                    decorationBox = { innerTextField -> innerTextField() }
                )
            } else {
                val scrollState = rememberScrollState()
                val hScrollState = rememberScrollState()
                Text(
                    text = highlightNginxConf(content),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 8.dp)
                        .background(
                            color = MiuixTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp)
                        .verticalScroll(scrollState)
                        .horizontalScroll(hScrollState),
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                )
            }

            // Save / Delete buttons
            Button(
                onClick = {
                    viewModel.updateEditingContent(content)
                    viewModel.saveEditingConfig()
                    viewModel.switchConfig(entry.id)
                    viewModel.closeConfig()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("保存并使用")
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("删除此配置")
            }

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
