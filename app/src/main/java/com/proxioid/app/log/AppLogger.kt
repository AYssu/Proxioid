package com.proxioid.app.log

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

class AppLogger(context: Context) {

    private val logDir = File(context.filesDir, "logs").also { it.mkdirs() }
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val maxMemoryEntries = 500
    private val keepDays = 7

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    private val memoryBuffer = CopyOnWriteArrayList<LogEntry>()

    // ─── Public API ───────────────────────────────────────────

    fun d(tag: String, message: String) = log(LogEntry.Level.D, tag, message)
    fun i(tag: String, message: String) = log(LogEntry.Level.I, tag, message)
    fun w(tag: String, message: String) = log(LogEntry.Level.W, tag, message)
    fun e(tag: String, message: String, throwable: Throwable? = null) {
        val msg = if (throwable != null) "$message\n${throwable.stackTraceToString()}" else message
        log(LogEntry.Level.E, tag, msg)
    }

    fun getRecentLogs(): List<LogEntry> = memoryBuffer.toList()

    fun getLogsByLevel(level: LogEntry.Level): List<LogEntry> =
        memoryBuffer.filter { it.level == level }

    fun clear() {
        memoryBuffer.clear()
        _logs.value = emptyList()
        // Delete all log files
        logDir.listFiles()?.forEach { it.delete() }
    }

    // ─── Internal ─────────────────────────────────────────────

    private fun log(level: LogEntry.Level, tag: String, message: String) {
        val entry = LogEntry(level, tag, message)
        // Memory buffer
        memoryBuffer.add(entry)
        while (memoryBuffer.size > maxMemoryEntries) {
            memoryBuffer.removeAt(0)
        }
        _logs.value = memoryBuffer.toList()
        // File (async, non-blocking)
        writeToFile(entry)
    }

    private fun writeToFile(entry: LogEntry) {
        try {
            val today = dateFormat.format(Date(entry.timestamp))
            val logFile = File(logDir, "$today.log")
            logFile.appendText(entry.formatted() + "\n")
            cleanupOldLogs()
        } catch (_: Exception) {
            // Silent — don't recurse into logger on write failure
        }
    }

    private fun cleanupOldLogs() {
        val cutoff = System.currentTimeMillis() - keepDays * 86_400_000L
        logDir.listFiles()?.forEach { file ->
            val name = file.nameWithoutExtension // "2025-07-15"
            try {
                val fileDate = dateFormat.parse(name)
                if (fileDate != null && fileDate.time < cutoff) {
                    file.delete()
                }
            } catch (_: Exception) {
                // Not a date-named file, skip
            }
        }
    }
}
