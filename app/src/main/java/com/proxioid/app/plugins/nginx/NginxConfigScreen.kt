package com.proxioid.app.plugins.nginx

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.ui.res.stringResource
import com.proxioid.app.R
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.Ok
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proxioid.app.ProxioidApp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.TabRow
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
    val copiedCountText = stringResource(R.string.copied_count)
    val newConfigDefault = stringResource(R.string.new_config)

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            logListState.animateScrollToItem(logs.size - 1)
        }
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = stringResource(R.string.nginx_config),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = MiuixIcons.Back,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(
                            imageVector = MiuixIcons.Add,
                            contentDescription = stringResource(R.string.add_config)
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
                title = stringResource(R.string.nginx_binary),
                summary = buildString {
                    append(if (hasBinary) stringResource(R.string.ready) else stringResource(R.string.not_found))
                    if (version.isNotEmpty()) append(" · $version")
                },
                endActions = {
                    Text(
                        text = if (hasBinary) stringResource(R.string.normal) else stringResource(R.string.missing),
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
                    Text(stringResource(R.string.extract_binary))
                }
            }

            HorizontalDivider()

            // Nginx Control
            BasicComponent(
                title = stringResource(R.string.nginx_control),
                summary = if (nginxState.isRunning) stringResource(R.string.running) else stringResource(R.string.stopped),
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
                                Text(stringResource(R.string.stop))
                            }
                        } else {
                            Button(
                                onClick = { viewModel.startNginx() },
                                modifier = Modifier.weight(1f),
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary()
                            ) {
                                Text(stringResource(R.string.start))
                            }
                        }
                    }
                }
            )

            HorizontalDivider()

            // Config List Header
            Text(
                text = stringResource(R.string.config_list, configs.size),
                style = MiuixTheme.textStyles.title3,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            if (configs.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiuixTheme.colorScheme.surface)
                ) {
                    BasicComponent(
                        title = stringResource(R.string.no_config),
                        summary = stringResource(R.string.no_config_summary)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiuixTheme.colorScheme.surface)
                ) {
                    configs.forEachIndexed { index, entry ->
                        val isActive = entry.id == activeConfigId
                        BasicComponent(
                            title = entry.name,
                            summary = buildString {
                                val portMatch = Regex("""listen\s+(\d+)""").find(entry.content)
                                append("port=${portMatch?.groupValues?.get(1) ?: "8080"}")
                            },
                            onClick = { viewModel.switchConfig(entry.id) },
                            startAction = {
                                if (isActive) {
                                    Icon(
                                        imageVector = MiuixIcons.Ok,
                                        contentDescription = stringResource(R.string.current_active),
                                        modifier = Modifier.size(20.dp),
                                        tint = MiuixTheme.colorScheme.primary
                                    )
                                }
                            },
                            endActions = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isActive) {
                                        Text(
                                            text = stringResource(R.string.in_use),
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = MiuixTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    IconButton(onClick = { viewModel.openConfig(entry.id) }) {
                                        Icon(
                                            imageVector = MiuixIcons.Edit,
                                            contentDescription = stringResource(R.string.edit),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        )
                        if (index < configs.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Real-time Logs
            if (nginxState.isRunning || logs.isNotEmpty()) {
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
                        text = if (selectionMode) stringResource(R.string.selected_count, selectedLogs.size) else stringResource(R.string.running_log),
                        style = MiuixTheme.textStyles.title3,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                    if (selectionMode) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                text = stringResource(R.string.select_all),
                                onClick = {
                                    selectedLogs = if (selectedLogs.size == logs.takeLast(50).size) {
                                        emptySet()
                                    } else {
                                        (0 until logs.takeLast(50).size).toSet()
                                    }
                                }
                            )
                            TextButton(
                                text = stringResource(R.string.copy),
                                onClick = {
                                    val selected = logs.takeLast(50).filterIndexed { i, _ -> i in selectedLogs }
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("logs", selected.joinToString("\n"))
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, copiedCountText.format(selected.size), Toast.LENGTH_SHORT).show()
                                    selectionMode = false
                                    selectedLogs = emptySet()
                                }
                            )
                            TextButton(
                                text = stringResource(R.string.cancel),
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
                        title = stringResource(R.string.waiting_log),
                        summary = stringResource(R.string.waiting_log_summary)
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
                                        imageVector = MiuixIcons.Ok,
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
        title = stringResource(R.string.add_config),
        startAction = {
            IconButton(onClick = {
                newConfigName = ""
                showAddDialog = false
            }) {
                Icon(
                    imageVector = MiuixIcons.Close,
                    contentDescription = stringResource(R.string.cancel)
                )
            }
        },
        endAction = {
            IconButton(onClick = {
                viewModel.addConfig(newConfigName.ifEmpty { newConfigDefault })
                newConfigName = ""
                showAddDialog = false
            }) {
                Icon(
                    imageVector = MiuixIcons.Ok,
                    contentDescription = stringResource(R.string.confirm),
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
                label = stringResource(R.string.config_name)
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════
// Layer 2: Config Edit (visual form + file editor)
// ═══════════════════════════════════════════════════════════════

@Composable
private fun NginxVisualForm(
    nginxConfig: NginxConfig,
    onConfigChange: (NginxConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Server section
        BasicComponent(
            title = stringResource(R.string.listen_port),
            summary = stringResource(R.string.nginx_listen_port_summary),
            endActions = {
                BasicTextField(
                    value = nginxConfig.listenPort.toString(),
                    onValueChange = { port ->
                        port.toIntOrNull()?.let { onConfigChange(nginxConfig.copy(listenPort = it)) }
                    },
                    modifier = Modifier
                        .width(100.dp)
                        .background(
                            color = MiuixTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    textStyle = TextStyle(
                        color = MiuixTheme.colorScheme.onSurface,
                        fontSize = MiuixTheme.textStyles.body1.fontSize
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        )

        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

        BasicComponent(
            title = stringResource(R.string.server_name),
            summary = stringResource(R.string.nginx_server_name_summary),
            endActions = {
                BasicTextField(
                    value = nginxConfig.serverName,
                    onValueChange = { onConfigChange(nginxConfig.copy(serverName = it)) },
                    modifier = Modifier
                        .width(140.dp)
                        .background(
                            color = MiuixTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    textStyle = TextStyle(
                        color = MiuixTheme.colorScheme.onSurface,
                        fontSize = MiuixTheme.textStyles.body1.fontSize
                    ),
                    singleLine = true
                )
            }
        )

        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

        // Site section
        BasicComponent(
            title = stringResource(R.string.root_dir),
            summary = nginxConfig.rootDir.ifBlank { stringResource(R.string.not_set) }
        )

        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

        BasicComponent(
            title = stringResource(R.string.proxy_target),
            summary = stringResource(R.string.proxy_target_summary),
            endActions = {
                BasicTextField(
                    value = nginxConfig.proxyTarget,
                    onValueChange = { onConfigChange(nginxConfig.copy(proxyTarget = it)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MiuixTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    textStyle = TextStyle(
                        color = MiuixTheme.colorScheme.onSurface,
                        fontSize = MiuixTheme.textStyles.body1.fontSize
                    ),
                    singleLine = true,
                    decorationBox = { innerTextField ->
                        Box {
                            if (nginxConfig.proxyTarget.isEmpty()) {
                                Text(
                                    text = "http://127.0.0.1:3000",
                                    style = TextStyle(
                                        color = MiuixTheme.colorScheme.outline,
                                        fontSize = MiuixTheme.textStyles.body1.fontSize
                                    )
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }
        )

        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

        // Options section
        BasicComponent(
            title = stringResource(R.string.spa_support),
            summary = stringResource(R.string.spa_support_summary),
            endActions = {
                Switch(
                    checked = nginxConfig.enableSpa,
                    onCheckedChange = { onConfigChange(nginxConfig.copy(enableSpa = it)) }
                )
            }
        )

        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

        BasicComponent(
            title = stringResource(R.string.security_headers),
            summary = stringResource(R.string.security_headers_summary),
            endActions = {
                Switch(
                    checked = nginxConfig.customHeaders,
                    onCheckedChange = { onConfigChange(nginxConfig.copy(customHeaders = it)) }
                )
            }
        )
    }
}

@Composable
private fun NginxFileEditor(
    content: String,
    onContentChange: (String) -> Unit,
    isEditing: Boolean,
    modifier: Modifier = Modifier
) {
    if (isEditing) {
        val scrollState = rememberScrollState()
        val hScrollState = rememberScrollState()
        BasicTextField(
            value = content,
            onValueChange = onContentChange,
            modifier = modifier
                .fillMaxWidth()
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
        val lines = content.split("\n")
        val lineNumberColor = MiuixTheme.colorScheme.outline.copy(alpha = 0.6f)
        val codeBg = MiuixTheme.colorScheme.surface

        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .background(
                    color = codeBg,
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .horizontalScroll(hScrollState)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .padding(end = 4.dp)
                ) {
                    lines.forEachIndexed { index, _ ->
                        Text(
                            text = "${index + 1}",
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = lineNumberColor
                            ),
                            modifier = Modifier.height(18.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .padding(vertical = 12.dp)
                        .width(1.dp)
                        .height(18.dp * lines.size)
                        .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.2f))
                )

                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    lines.forEach { line ->
                        Text(
                            text = highlightNginxLine(line),
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.height(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun highlightNginxLine(text: String): androidx.compose.ui.text.AnnotatedString {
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
    var configMode by remember(entry.id, entry.configMode) { mutableStateOf(entry.configMode) }
    var nginxConfig by remember(entry.id) { mutableStateOf(entry.nginxConfig) }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = entry.name,
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = MiuixIcons.Back,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    if (configMode == "file") {
                        TextButton(
                            text = if (isEditing) stringResource(R.string.preview) else stringResource(R.string.edit),
                            onClick = { isEditing = !isEditing }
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
        ) {
            // Mode switcher
            TabRow(
                tabs = listOf(stringResource(R.string.visual_config), stringResource(R.string.config_file)),
                selectedTabIndex = if (configMode == "visual") 0 else 1,
                onTabSelected = { idx ->
                    val newMode = if (idx == 0) "visual" else "file"
                    if (newMode != configMode) {
                        configMode = newMode
                        viewModel.switchConfigMode(newMode)
                    }
                },
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // Content area
            when (configMode) {
                "visual" -> {
                    NginxVisualForm(
                        nginxConfig = nginxConfig,
                        onConfigChange = { newConfig ->
                            nginxConfig = newConfig
                            viewModel.updateNginxConfig(newConfig)
                            content = viewModel.generateContentFromVisual()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                "file" -> {
                    NginxFileEditor(
                        content = content,
                        onContentChange = { content = it },
                        isEditing = isEditing,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Save / Delete buttons
            Button(
                onClick = {
                    if (configMode == "file") {
                        viewModel.updateEditingContent(content)
                    }
                    viewModel.saveEditingConfig()
                    viewModel.switchConfig(entry.id)
                    viewModel.closeConfig()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.save_and_apply))
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.delete_this_config))
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Delete Confirm Dialog
    top.yukonga.miuix.kmp.overlay.OverlayDialog(
        show = showDeleteDialog,
        title = stringResource(R.string.confirm_delete),
        onDismissRequest = { showDeleteDialog = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.delete_confirm_msg, entry.name),
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    text = stringResource(R.string.cancel),
                    onClick = { showDeleteDialog = false }
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    text = stringResource(R.string.delete),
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
