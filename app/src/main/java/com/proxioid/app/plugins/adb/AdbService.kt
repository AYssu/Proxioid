package com.proxioid.app.plugins.adb

import android.content.ContentResolver
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AdbService(
    private val contentResolver: ContentResolver
) {
    companion object {
        private const val ADB_WIFI_ENABLED = "adb_wifi_enabled"
        private const val ADB_WIFI_PORT = "adb_wifi_port"
    }

    suspend fun isAdbWifiEnabled(): Boolean = withContext(Dispatchers.IO) {
        try {
            Settings.Global.getInt(contentResolver, ADB_WIFI_ENABLED, 0) == 1
        } catch (e: Exception) {
            false
        }
    }

    suspend fun setAdbWifiEnabled(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        try {
            Settings.Global.putInt(
                contentResolver,
                ADB_WIFI_ENABLED,
                if (enabled) 1 else 0
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getAdbPort(): Int = withContext(Dispatchers.IO) {
        try {
            Settings.Global.getInt(contentResolver, ADB_WIFI_PORT, 5555)
        } catch (e: Exception) {
            5555
        }
    }

    suspend fun setAdbPort(port: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            Settings.Global.putInt(
                contentResolver,
                ADB_WIFI_PORT,
                port
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getDeviceInfo(): DeviceInfo = withContext(Dispatchers.IO) {
        DeviceInfo(
            model = android.os.Build.MODEL,
            brand = android.os.Build.BRAND,
            androidVersion = android.os.Build.VERSION.RELEASE,
            sdkVersion = android.os.Build.VERSION.SDK_INT,
            device = android.os.Build.DEVICE
        )
    }

    suspend fun executeCommand(command: String): CommandResult = withContext(Dispatchers.IO) {
        try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            val output = process.inputStream.bufferedReader().readText()
            val error = process.errorStream.bufferedReader().readText()
            val exitCode = process.waitFor()
            CommandResult(
                output = output,
                error = error,
                exitCode = exitCode
            )
        } catch (e: Exception) {
            CommandResult(
                output = "",
                error = e.message ?: "Unknown error",
                exitCode = -1
            )
        }
    }
}

data class DeviceInfo(
    val model: String,
    val brand: String,
    val androidVersion: String,
    val sdkVersion: Int,
    val device: String
)

data class CommandResult(
    val output: String,
    val error: String,
    val exitCode: Int
)
