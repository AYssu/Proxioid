package com.proxioid.app.features.logs

import androidx.lifecycle.ViewModel
import com.proxioid.app.log.AppLogger
import com.proxioid.app.log.LogEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LogViewerViewModel(
    private val appLogger: AppLogger
) : ViewModel() {

    val logs: StateFlow<List<LogEntry>> = appLogger.logs

    private val _filterLevel = MutableStateFlow<LogEntry.Level?>(null)
    val filterLevel: StateFlow<LogEntry.Level?> = _filterLevel.asStateFlow()

    fun setFilter(level: LogEntry.Level?) {
        _filterLevel.value = level
    }

    fun getFilteredLogs(): List<LogEntry> {
        val level = _filterLevel.value
        val all = appLogger.getRecentLogs()
        return if (level == null) all else all.filter { it.level == level }
    }

    fun clear() {
        appLogger.clear()
    }
}
