package com.proxioid.app.plugins.adb

import android.content.ContentResolver
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AdbService(
    private val contentResolver: ContentResolver
) {
    suspend fun isAdbWifiEnabled(): Boolean = withContext(Dispatchers.IO) {
        getCurrentPort().isNotEmpty()
    }

    suspend fun setAdbWifiEnabled(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (enabled) {
            RootShell.execSu("setprop service.adb.tcp.port 5555")
            RootShell.execSu("setprop service.adb.tls.port 5555")
            RootShell.execSu("settings put global adb_wifi_enabled 1")
            restartAdbDaemon()
        } else {
            RootShell.execSu("settings put global adb_wifi_enabled 0")
            RootShell.execSu("setprop service.adb.tcp.port 0")
            RootShell.execSu("setprop service.adb.tls.port 0")
            stopAdbDaemon()
        }
        true
    }

    suspend fun getCurrentPort(): String = withContext(Dispatchers.IO) {
        val nonRoot = getCurrentPortNonRoot()
        if (nonRoot.isNotEmpty()) return@withContext nonRoot
        if (!RootShell.hasRoot()) return@withContext ""
        for (prop in arrayOf("service.adb.tls.port", "service.adb.tcp.port")) {
            val r = RootShell.execSu("getprop $prop")
            if (r.isSuccess()) {
                val out = r.output.trim()
                if (out.isNotEmpty() && out != "0" && out.all { it.isDigit() }) {
                    return@withContext out.take(5)
                }
            }
        }
        ""
    }

    private fun getCurrentPortNonRoot(): String {
        for (prop in arrayOf("service.adb.tls.port", "service.adb.tcp.port")) {
            val out = RootShell.execSh("getprop $prop").output.trim()
            if (out.isNotEmpty() && out != "0" && out.all { it.isDigit() }) {
                return out.take(5)
            }
        }
        return ""
    }

    suspend fun setFixedPort(port: Int): Boolean = withContext(Dispatchers.IO) {
        RootShell.execSu("setprop service.adb.tcp.port $port")
        RootShell.execSu("setprop service.adb.tls.port $port")
        RootShell.execSu("settings put global adb_wifi_enabled 1")
        restartAdbDaemon()
        true
    }

    private suspend fun restartAdbDaemon() {
        RootShell.execSu("stop adbd")
        RootShell.execSu("start adbd")
    }

    private suspend fun stopAdbDaemon() {
        RootShell.execSu("stop adbd")
    }

    suspend fun getDeviceInfo(): DeviceInfo = withContext(Dispatchers.IO) {
        DeviceInfo(
            model = Build.MODEL,
            brand = Build.BRAND,
            androidVersion = Build.VERSION.RELEASE,
            sdkVersion = Build.VERSION.SDK_INT,
            device = Build.DEVICE
        )
    }

    suspend fun executeCommand(command: String): CommandResult = withContext(Dispatchers.IO) {
        val result = RootShell.execSh(command)
        CommandResult(
            output = result.output,
            error = if (result.exitCode != 0) result.output else "",
            exitCode = result.exitCode
        )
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
