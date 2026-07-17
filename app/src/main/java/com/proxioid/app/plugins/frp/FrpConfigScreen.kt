package com.proxioid.app.plugins.frp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.ui.res.stringResource
import com.proxioid.app.R
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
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
import top.yukonga.miuix.kmp.basic.TabRow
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

    var showAddDialog by remember { mutableStateOf(false) }
    var newConfigName by remember { mutableStateOf("") }

    val logListState = rememberLazyListState()

    // Auto-scroll logs
    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            logListState.animateScrollToItem(logs.size - 1)
        }
    }

    val backText = stringResource(R.string.back)
    val addConfigText = stringResource(R.string.add_config)
    val readyText = stringResource(R.string.ready)
    val notFoundText = stringResource(R.string.not_found)
    val normalText = stringResource(R.string.normal)
    val missingText = stringResource(R.string.missing)
    val extractBinaryText = stringResource(R.string.extract_binary)
    val runningText = stringResource(R.string.running)
    val stoppedText = stringResource(R.string.stopped)
    val stopText = stringResource(R.string.stop)
    val startText = stringResource(R.string.start)
    val copiedText = stringResource(R.string.copied)
    val newConfigDefault = stringResource(R.string.new_config)
    val editConfigText = stringResource(R.string.edit_config)
    val confirmDeleteText = stringResource(R.string.confirm_delete)
    val deleteConfirmMsgText = stringResource(R.string.delete_confirm_msg)
    val cancelText = stringResource(R.string.cancel)
    val deleteText = stringResource(R.string.delete)
    val saveAndApplyText = stringResource(R.string.save_and_apply)
    val deleteThisConfigText = stringResource(R.string.delete_this_config)
    val previewText = stringResource(R.string.preview)
    val editText = stringResource(R.string.edit)
    val visualConfigText = stringResource(R.string.visual_config)
    val configFileText = stringResource(R.string.config_file)
    val serverConfigText = stringResource(R.string.server_config)
    val proxyConfigText = stringResource(R.string.proxy_config)
    val operationsText = stringResource(R.string.operations)
    val serverAddressText = stringResource(R.string.server_address)
    val serverPortText = stringResource(R.string.server_port)
    val proxyNameText = stringResource(R.string.proxy_name)
    val proxyTypeText = stringResource(R.string.proxy_type)
    val localPortText = stringResource(R.string.local_port)
    val remotePortText = stringResource(R.string.remote_port)

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = stringResource(R.string.frp_config),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = MiuixIcons.Back,
                            contentDescription = backText
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(
                            imageVector = MiuixIcons.Add,
                            contentDescription = addConfigText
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
                title = stringResource(R.string.frp_binary),
                summary = buildString {
                    append(if (hasBinary) readyText else notFoundText)
                    if (version.isNotEmpty()) append(" · $version")
                },
                endActions = {
                    Text(
                        text = if (hasBinary) normalText else missingText,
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
                    Text(extractBinaryText)
                }
            }

            HorizontalDivider()

            // FRP Control
            BasicComponent(
                title = stringResource(R.string.frp_control),
                summary = if (frpState.isRunning) runningText else stoppedText,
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
                                Text(stopText)
                            }
                        } else {
                            // Stopped: start button is prominent
                            Button(
                                onClick = { viewModel.startFrp() },
                                modifier = Modifier.weight(1f),
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary()
                            ) {
                                Text(startText)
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

            // Config Items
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
                            summary = "${entry.config.type.uppercase()} · ${entry.config.localPort} → ${entry.config.remotePort}",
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
            if (frpState.isRunning || logs.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.running_log),
                    style = MiuixTheme.textStyles.title3,
                    color = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(vertical = 12.dp)
                )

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
                                            Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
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
        title = addConfigText,
        startAction = {
            IconButton(onClick = {
                newConfigName = ""
                showAddDialog = false
            }) {
                Icon(
                    imageVector = MiuixIcons.Close,
                    contentDescription = cancelText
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
                label = stringResource(R.string.config_name)
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════
// TOML Syntax Highlighting
// ═══════════════════════════════════════════════════════════════

private fun highlightTomlLine(text: String): androidx.compose.ui.text.AnnotatedString {
    val commentColor = Color(0xFF6A9955)
    val sectionColor = Color(0xFF569CD6)
    val keyColor = Color(0xFF9CDCFE)
    val valueColor = Color(0xFFCE9178)
    val numberColor = Color(0xFFB5CEA8)

    return buildAnnotatedString {
        val trimmed = text.trimStart()
        when {
            // Comment
            trimmed.startsWith("#") -> {
                withStyle(SpanStyle(color = commentColor)) { append(text) }
            }
            // Section header [section] or [[array]]
            trimmed.startsWith("[") -> {
                withStyle(SpanStyle(color = sectionColor)) { append(text) }
            }
            // Key = Value
            trimmed.contains("=") -> {
                val eqIndex = text.indexOf('=')
                if (eqIndex > 0) {
                    val key = text.substring(0, eqIndex)
                    val rest = text.substring(eqIndex)
                    withStyle(SpanStyle(color = keyColor)) { append(key) }
                    withStyle(SpanStyle(color = Color.White)) { append("=") }
                    // Parse value
                    val value = rest.removePrefix("=").trim()
                    when {
                        value.startsWith("\"") || value.startsWith("'") -> {
                            withStyle(SpanStyle(color = valueColor)) { append(rest.removePrefix("=")) }
                        }
                        value.all { it.isDigit() || it == '.' } -> {
                            withStyle(SpanStyle(color = numberColor)) { append(rest.removePrefix("=")) }
                        }
                        value == "true" || value == "false" -> {
                            withStyle(SpanStyle(color = numberColor)) { append(rest.removePrefix("=")) }
                        }
                        else -> {
                            withStyle(SpanStyle(color = valueColor)) { append(rest.removePrefix("=")) }
                        }
                    }
                } else {
                    append(text)
                }
            }
            else -> append(text)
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
    var configMode by remember(entry.id, entry.configMode) { mutableStateOf(entry.configMode) }
    var rawContent by remember(entry.id) { mutableStateOf(entry.rawContent) }
    var isEditing by remember(entry.id) { mutableStateOf(false) }

    val backText = stringResource(R.string.back)
    val visualConfigText = stringResource(R.string.visual_config)
    val configFileText = stringResource(R.string.config_file)
    val serverConfigText = stringResource(R.string.server_config)
    val proxyConfigText = stringResource(R.string.proxy_config)
    val operationsText = stringResource(R.string.operations)
    val serverAddressText = stringResource(R.string.server_address)
    val serverPortText = stringResource(R.string.server_port)
    val proxyNameText = stringResource(R.string.proxy_name)
    val proxyTypeText = stringResource(R.string.proxy_type)
    val localPortText = stringResource(R.string.local_port)
    val remotePortText = stringResource(R.string.remote_port)
    val saveAndApplyText = stringResource(R.string.save_and_apply)
    val deleteThisConfigText = stringResource(R.string.delete_this_config)
    val previewText = stringResource(R.string.preview)
    val editText = stringResource(R.string.edit)
    val confirmDeleteText = stringResource(R.string.confirm_delete)
    val deleteConfirmMsgText = stringResource(R.string.delete_confirm_msg)
    val cancelText = stringResource(R.string.cancel)
    val deleteText = stringResource(R.string.delete)
    val copiedText = stringResource(R.string.copied)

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

            when (configMode) {
                "visual" -> {
                    // Visual form mode
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))

                        BasicComponent(
                            title = serverConfigText,
                            bottomAction = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextField(
                                        value = serverAddr,
                                        onValueChange = { serverAddr = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = serverAddressText
                                    )
                                    TextField(
                                        value = serverPort,
                                        onValueChange = { serverPort = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = serverPortText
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

                        BasicComponent(
                            title = proxyConfigText,
                            bottomAction = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextField(
                                        value = proxyName,
                                        onValueChange = { proxyName = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = proxyNameText
                                    )
                                    TextField(
                                        value = type,
                                        onValueChange = { type = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = proxyTypeText
                                    )
                                    TextField(
                                        value = localPort,
                                        onValueChange = { localPort = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = localPortText
                                    )
                                    TextField(
                                        value = remotePort,
                                        onValueChange = { remotePort = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = remotePortText
                                    )
                                }
                            }
                        )

                        HorizontalDivider()

                        BasicComponent(
                            title = operationsText,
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
                                        Text(stringResource(R.string.save_and_apply))
                                    }
                                    Button(
                                        onClick = { showDeleteDialog = true },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(stringResource(R.string.delete_this_config))
                                    }
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
                "file" -> {
                    // File editor mode
                    Column(modifier = Modifier.weight(1f)) {
                        // Top action bar for file mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                text = if (isEditing) stringResource(R.string.preview) else stringResource(R.string.edit),
                                onClick = { isEditing = !isEditing }
                            )
                        }

                        // Code display / editor
                        if (isEditing) {
                            val scrollState = rememberScrollState()
                            val hScrollState = rememberScrollState()
                            BasicTextField(
                                value = rawContent,
                                onValueChange = { rawContent = it; viewModel.updateRawContent(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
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
                            val lines = rawContent.split("\n")
                            val lineNumberColor = MiuixTheme.colorScheme.outline.copy(alpha = 0.6f)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(
                                        color = MiuixTheme.colorScheme.surface,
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
                                                text = highlightTomlLine(line),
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

                        // Save / Delete buttons for file mode
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                viewModel.updateRawContent(rawContent)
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
            }
        }
    }

    // Delete Confirm Dialog
    top.yukonga.miuix.kmp.overlay.OverlayDialog(
        show = showDeleteDialog,
        title = confirmDeleteText,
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
                    text = cancelText,
                    onClick = { showDeleteDialog = false }
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    text = deleteText,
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
