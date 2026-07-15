package com.proxioid.app.data.repository

import android.content.Context

class SettingsRepository(
    private val context: Context
) {
    private val prefs = context.getSharedPreferences("proxioid_settings", Context.MODE_PRIVATE)

    fun isDarkMode(): Boolean = prefs.getBoolean("dark_mode", false)

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean("dark_mode", enabled).apply()
    }

    fun getAdbPort(): Int = prefs.getInt("adb_port", 5555)

    fun setAdbPort(port: Int) {
        prefs.edit().putInt("adb_port", port).apply()
    }

    fun getLogLevel(): String = prefs.getString("log_level", "INFO") ?: "INFO"

    fun setLogLevel(level: String) {
        prefs.edit().putString("log_level", level).apply()
    }
}
