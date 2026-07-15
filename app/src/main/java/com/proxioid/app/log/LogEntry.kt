package com.proxioid.app.log

data class LogEntry(
    val level: Level,
    val tag: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
) {
    enum class Level(val label: String) {
        D("D"), I("I"), W("W"), E("E")
    }

    fun formatted(): String {
        val time = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.getDefault())
            .format(java.util.Date(timestamp))
        return "[$time] ${level.label}/$tag: $message"
    }
}
