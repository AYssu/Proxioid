package com.proxioid.app.features.logs

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Share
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proxioid.app.ProxioidApp
import com.proxioid.app.R
import com.proxioid.app.log.LogEntry
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LogViewerScreen(
    onBack: () -> Unit,
    viewModel: LogViewerViewModel = run {
        val context = LocalContext.current
        val app = context.applicationContext as ProxioidApp
        LogViewerViewModel(app.container.appLogger)
    }
) {
    val context = LocalContext.current
    val allLogs by viewModel.logs.collectAsState()

    val listState = rememberLazyListState()
    var expandedIndex by remember { mutableStateOf<Int?>(null) }

    val shareLogsText = stringResource(R.string.share_logs)
    val copiedText = stringResource(R.string.copied)

    // Auto-scroll to bottom when new logs arrive
    LaunchedEffect(allLogs.size) {
        if (allLogs.isNotEmpty()) {
            listState.animateScrollToItem(allLogs.size - 1)
        }
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = stringResource(R.string.logs),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = MiuixIcons.Back,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val text = allLogs.joinToString("\n") { it.formatted() }
                        val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(android.content.Intent.createChooser(shareIntent, shareLogsText))
                    }) {
                        Icon(
                            imageVector = MiuixIcons.Share,
                            contentDescription = stringResource(R.string.share)
                        )
                    }
                    IconButton(onClick = { viewModel.clear() }) {
                        Icon(
                            imageVector = MiuixIcons.Delete,
                            contentDescription = stringResource(R.string.clear)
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
                .padding(horizontal = 12.dp)
        ) {
            // Log count
            Text(
                text = stringResource(R.string.log_count, allLogs.size),
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            HorizontalDivider()

            // Log list
            if (allLogs.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.no_logs),
                            style = MiuixTheme.textStyles.body1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                        Text(
                            text = stringResource(R.string.no_logs_hint),
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    items(
                        items = allLogs,
                        key = { "${it.timestamp}_${it.hashCode()}" }
                    ) { entry ->
                        val index = allLogs.indexOf(entry)
                        LogItem(
                            entry = entry,
                            isExpanded = expandedIndex == index,
                            onClick = {
                                expandedIndex = if (expandedIndex == index) null else index
                            },
                            onLongClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("log", entry.formatted())
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LogItem(
    entry: LogEntry,
    isExpanded: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val monospace = FontFamily.Monospace

    val levelColor = when (entry.level) {
        LogEntry.Level.D -> MiuixTheme.colorScheme.onSurfaceVariantSummary
        LogEntry.Level.I -> MiuixTheme.colorScheme.primary
        LogEntry.Level.W -> MiuixTheme.colorScheme.error
        LogEntry.Level.E -> MiuixTheme.colorScheme.error
    }

    val levelBg = when (entry.level) {
        LogEntry.Level.D -> MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        LogEntry.Level.I -> MiuixTheme.colorScheme.primary.copy(alpha = 0.1f)
        LogEntry.Level.W -> MiuixTheme.colorScheme.error.copy(alpha = 0.1f)
        LogEntry.Level.E -> MiuixTheme.colorScheme.error.copy(alpha = 0.15f)
    }

    val timeStr = remember(entry.timestamp) {
        java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.getDefault())
            .format(java.util.Date(entry.timestamp))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(levelBg)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        // Header line: time + level + tag
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = timeStr,
                fontSize = 11.sp,
                fontFamily = monospace,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.width(82.dp)
            )
            Text(
                text = entry.level.label,
                fontSize = 11.sp,
                fontFamily = monospace,
                color = levelColor,
                modifier = Modifier.width(14.dp)
            )
            Text(
                text = entry.tag,
                fontSize = 11.sp,
                fontFamily = monospace,
                color = MiuixTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Message
        Text(
            text = entry.message,
            fontSize = 12.sp,
            fontFamily = monospace,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = if (isExpanded) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
