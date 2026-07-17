package com.proxioid.app.plugins.frp

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import com.proxioid.app.log.AppLogger
import java.io.File
import java.util.UUID

class FrpService(
    private val context: Context,
    private val appLogger: AppLogger
) {
    private val _frpState = MutableStateFlow(FrpState())
    val frpState: StateFlow<FrpState> = _frpState.asStateFlow()

    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    private var frpProcess: Process? = null

    // nativeLibraryDir has SELinux execute permission on Android 10+
    private val nativeDir get() = context.applicationInfo.nativeLibraryDir
    private val frpBinary get() = File(nativeDir, "libfrpc.so")
    private val configDir get() = File(context.filesDir, "frp")
    private val configsDir get() = File(configDir, "configs")
    private val indexFile get() = File(configDir, "configs.json")

    // Persistent preferences for running state
    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences("frp_state", Context.MODE_PRIVATE)
    }

    init {
        // Restore running state on startup
        restoreRunningState()
        // Load persisted logs
        loadPersistedLogs()
    }

    // ─── Binary ───────────────────────────────────────────────

    suspend fun checkBinary(): Boolean = withContext(Dispatchers.IO) {
        appLogger.d("Frp", "checkBinary: path=${frpBinary.absolutePath} exists=${frpBinary.exists()} canExec=${frpBinary.canExecute()}")
        frpBinary.exists() && frpBinary.canExecute()
    }

    suspend fun getVersion(): String = withContext(Dispatchers.IO) {
        try {
            if (!frpBinary.exists()) {
                appLogger.w("Frp", "getVersion: binary not found at ${frpBinary.absolutePath}")
                return@withContext ""
            }
            appLogger.d("Frp", "getVersion: binary=${frpBinary.absolutePath} canExec=${frpBinary.canExecute()}")

            for (flag in listOf("-v", "--version")) {
                try {
                    appLogger.d("Frp", "getVersion: executing '$flag'")
                    val process = ProcessBuilder(frpBinary.absolutePath, flag)
                        .redirectErrorStream(true)
                        .start()
                    val output = process.inputStream.bufferedReader().readLine()?.trim() ?: ""
                    val exitCode = process.waitFor()
                    appLogger.d("Frp", "getVersion: exit=$exitCode output='$output'")
                    if (output.isNotEmpty()) return@withContext output
                } catch (e: Exception) {
                    appLogger.w("Frp", "getVersion: $flag failed: ${e.message}")
                }
            }
            appLogger.w("Frp", "getVersion: no version obtained")
            ""
        } catch (e: Exception) {
            appLogger.e("Frp", "getVersion error", e)
            ""
        }
    }

    suspend fun extractBinary(): Boolean = withContext(Dispatchers.IO) {
        val exists = frpBinary.exists()
        appLogger.d("Frp", "extractBinary: binary=${frpBinary.absolutePath} exists=$exists")
        exists
    }

    // ─── Config List Management ───────────────────────────────

    suspend fun loadAllConfigs(): List<FrpConfigEntry> = withContext(Dispatchers.IO) {
        try {
            if (!indexFile.exists()) return@withContext emptyList()
            val json = JSONObject(indexFile.readText())
            val entries = mutableListOf<FrpConfigEntry>()
            val arr = json.getJSONArray("entries")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.getString("id")
                val name = obj.getString("name")
                val configMode = obj.optString("configMode", "visual")
                val configFile = File(configsDir, "$id.toml")
                if (configFile.exists()) {
                    val rawContent = configFile.readText()
                    val config = parseConfig(rawContent)
                    entries.add(FrpConfigEntry(id, name, config, configMode, rawContent))
                }
            }
            entries
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getActiveConfigId(): String = withContext(Dispatchers.IO) {
        try {
            if (!indexFile.exists()) return@withContext ""
            val json = JSONObject(indexFile.readText())
            json.optString("activeId", "")
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun createConfig(name: String, config: FrpConfig = FrpConfig()): FrpConfigEntry =
        withContext(Dispatchers.IO) {
            val id = UUID.randomUUID().toString()
            val entry = FrpConfigEntry(id, name, config)
            saveConfigEntry(entry)
            val index = loadIndex()
            if (index.getJSONArray("entries").length() == 1) {
                setActiveConfig(id)
            }
            entry
        }

    suspend fun saveConfigEntry(entry: FrpConfigEntry): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!configsDir.exists()) configsDir.mkdirs()
            val configFile = File(configsDir, "${entry.id}.toml")
            // Save raw content if in file mode, otherwise generate from structured config
            val content = if (entry.configMode == "file" && entry.rawContent.isNotBlank()) {
                entry.rawContent
            } else {
                generateToml(entry.config)
            }
            configFile.writeText(content)
            val index = loadIndex()
            val arr = index.getJSONArray("entries")
            var found = false
            for (i in 0 until arr.length()) {
                if (arr.getJSONObject(i).getString("id") == entry.id) {
                    arr.getJSONObject(i).put("name", entry.name)
                    arr.getJSONObject(i).put("configMode", entry.configMode)
                    found = true
                    break
                }
            }
            if (!found) {
                arr.put(
                    JSONObject()
                        .put("id", entry.id)
                        .put("name", entry.name)
                        .put("configMode", entry.configMode)
                )
            }
            saveIndex(index)
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun deleteConfig(id: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val configFile = File(configsDir, "$id.toml")
            if (configFile.exists()) configFile.delete()
            val index = loadIndex()
            val arr = index.getJSONArray("entries")
            val newArr = JSONArray()
            for (i in 0 until arr.length()) {
                if (arr.getJSONObject(i).getString("id") != id) {
                    newArr.put(arr.getJSONObject(i))
                }
            }
            index.put("entries", newArr)
            if (index.optString("activeId") == id) {
                index.put("activeId", if (newArr.length() > 0) newArr.getJSONObject(0).getString("id") else "")
            }
            saveIndex(index)
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun setActiveConfig(id: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val index = loadIndex()
            index.put("activeId", id)
            saveIndex(index)
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun renameConfig(id: String, name: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val index = loadIndex()
            val arr = index.getJSONArray("entries")
            for (i in 0 until arr.length()) {
                if (arr.getJSONObject(i).getString("id") == id) {
                    arr.getJSONObject(i).put("name", name)
                    break
                }
            }
            saveIndex(index)
            true
        } catch (e: Exception) {
            false
        }
    }

    // ─── Config File I/O ──────────────────────────────────────

    private fun loadIndex(): JSONObject {
        return if (indexFile.exists()) {
            JSONObject(indexFile.readText())
        } else {
            JSONObject().put("activeId", "").put("entries", JSONArray())
        }
    }

    private fun saveIndex(index: JSONObject) {
        indexFile.writeText(index.toString(2))
    }

    // ─── TOML Generation & Parsing ────────────────────────────

    fun generateToml(config: FrpConfig): String {
        return """# Proxioid FRP Client Configuration
# https://gofrp.org/zh-cn/docs/

[common]
server_addr = "${config.serverAddr}"
server_port = ${config.serverPort}
dns_server = "114.114.114.114"
login_fail_exit = false
${if (config.token.isNotEmpty()) "token = \"${config.token}\"" else ""}

[log]
level = "info"
disable_print_color = true

[[proxies]]
name = "${config.proxyName}"
type = "${config.type}"
local_ip = "127.0.0.1"
local_port = ${config.localPort}
remote_port = ${config.remotePort}
"""
    }

    fun parseConfig(content: String): FrpConfig {
        var serverAddr = ""
        var serverPort = 7000
        var token = ""
        var proxyName = "ssh"
        var localPort = 22
        var remotePort = 6000
        var type = "tcp"

        content.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.startsWith("#") || trimmed.isEmpty()) return@forEach
            when {
                trimmed.startsWith("server_addr") || trimmed.startsWith("serverAddr") -> {
                    serverAddr = trimmed.substringAfter("=").trim().removeSurrounding("\"")
                }
                trimmed.startsWith("server_port") || trimmed.startsWith("serverPort") -> {
                    serverPort = trimmed.substringAfter("=").trim().toIntOrNull() ?: 7000
                }
                trimmed.startsWith("token") -> {
                    token = trimmed.substringAfter("=").trim().removeSurrounding("\"")
                }
                trimmed.startsWith("name") -> {
                    proxyName = trimmed.substringAfter("=").trim().removeSurrounding("\"")
                }
                trimmed.startsWith("local_port") || trimmed.startsWith("localPort") -> {
                    localPort = trimmed.substringAfter("=").trim().toIntOrNull() ?: 22
                }
                trimmed.startsWith("remote_port") || trimmed.startsWith("remotePort") -> {
                    remotePort = trimmed.substringAfter("=").trim().toIntOrNull() ?: 6000
                }
                trimmed.startsWith("type") -> {
                    type = trimmed.substringAfter("=").trim().removeSurrounding("\"")
                }
            }
        }

        return FrpConfig(
            serverAddr = serverAddr,
            serverPort = serverPort,
            token = token,
            proxyName = proxyName,
            localPort = localPort,
            remotePort = remotePort,
            type = type
        )
    }

    // ─── FRP Process Control ──────────────────────────────────

    private fun restoreRunningState() {
        val runningConfigId = prefs.getString("running_config_id", null)
        if (runningConfigId != null) {
            // App restarted but process is gone — mark as stopped
            prefs.edit().remove("running_config_id").apply()
            _frpState.value = FrpState(isRunning = false)
            appLogger.w("Frp", "Restored state: previous run config=$runningConfigId (process lost)")
        }
    }

    private fun saveRunningState(configId: String) {
        prefs.edit().putString("running_config_id", configId).apply()
    }

    private fun clearRunningState() {
        prefs.edit().remove("running_config_id").apply()
    }

    suspend fun startFrp(): Boolean = withContext(Dispatchers.IO) {
        try {
            if (frpProcess != null) {
                addLog("FRP already running")
                return@withContext false
            }

            val activeId = getActiveConfigId()
            if (activeId.isEmpty()) {
                addLog("No config selected")
                return@withContext false
            }
            val configFile = File(configsDir, "$activeId.toml")
            if (!frpBinary.exists() || !configFile.exists()) {
                addLog("Binary or config not found")
                return@withContext false
            }

            addLog("Starting FRP with config: $activeId")
            val process = ProcessBuilder(
                frpBinary.absolutePath,
                "-c",
                configFile.absolutePath
            )
                .directory(configDir)
                .redirectErrorStream(true)
                .start()

            frpProcess = process
            saveRunningState(activeId)
            _frpState.value = FrpState(isRunning = true, configId = activeId)

            // Start foreground service
            try {
                com.proxioid.app.service.ProxyForegroundService.start(
                    context,
                    com.proxioid.app.service.ProxyForegroundService.TYPE_FRP,
                    "FRP 运行中",
                    "配置: $activeId"
                )
            } catch (_: Exception) {}

            addLog("FRP started (PID: ${process.hashCode()})")

            // Read process output in background
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    process.inputStream.bufferedReader().forEachLine { line ->
                        addLog(line)
                    }
                    // Process exited
                    val exitCode = process.waitFor()
                    addLog("FRP process exited with code: $exitCode")
                } catch (e: Exception) {
                    addLog("Error reading output: ${e.message}")
                } finally {
                    frpProcess = null
                    clearRunningState()
                    _frpState.value = FrpState(isRunning = false)
                }
            }

            true
        } catch (e: Exception) {
            addLog("Failed to start FRP: ${e.message}")
            appLogger.e("Frp", "startFrp failed", e)
            false
        }
    }

    suspend fun stopFrp(): Boolean = withContext(Dispatchers.IO) {
        try {
            frpProcess?.destroy()
            frpProcess = null
            clearRunningState()
            _frpState.value = FrpState(isRunning = false)

            // Stop foreground service
            try {
                com.proxioid.app.service.ProxyForegroundService.stop(
                    context,
                    com.proxioid.app.service.ProxyForegroundService.TYPE_FRP
                )
            } catch (_: Exception) {}

            addLog("FRP stopped")
            true
        } catch (e: Exception) {
            appLogger.e("Frp", "stopFrp failed", e)
            false
        }
    }

    private fun addLog(message: String) {
        val timestamp = System.currentTimeMillis()
        val timeStr = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date(timestamp))
        val formatted = "[$timeStr] $message"
        _logs.value = _logs.value + formatted
        // Keep last 200 lines in memory
        if (_logs.value.size > 200) {
            _logs.value = _logs.value.takeLast(200)
        }
        appLogger.i("Frp", message)
    }

    private fun loadPersistedLogs() {
        // Load recent logs from AppLogger
        val recentLogs = appLogger.getRecentLogs()
            .filter { it.tag == "Frp" }
            .takeLast(100)
            .map { it.formatted() }
        _logs.value = recentLogs
    }
}

data class FrpState(
    val isRunning: Boolean = false,
    val isConnected: Boolean = false,
    val configId: String? = null
)

data class FrpConfigEntry(
    val id: String,
    val name: String,
    val config: FrpConfig,
    val configMode: String = "visual", // "visual" | "file"
    val rawContent: String = ""        // raw TOML content for file mode
)

data class FrpConfig(
    val serverAddr: String = "",
    val serverPort: Int = 7000,
    val token: String = "",
    val proxyName: String = "ssh",
    val localPort: Int = 22,
    val remotePort: Int = 6000,
    val type: String = "tcp"
)
