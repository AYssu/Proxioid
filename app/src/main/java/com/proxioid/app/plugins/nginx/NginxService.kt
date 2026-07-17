package com.proxioid.app.plugins.nginx

import android.content.Context
import android.content.SharedPreferences
import com.proxioid.app.log.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class NginxService(
    private val context: Context,
    private val appLogger: AppLogger
) {
    private val _nginxState = MutableStateFlow(NginxState())
    val nginxState: StateFlow<NginxState> = _nginxState.asStateFlow()

    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    private var nginxProcess: Process? = null

    // Paths
    private val nativeDir get() = context.applicationInfo.nativeLibraryDir
    private val nginxBinary get() = File(nativeDir, "libnginx.so")
    private val nginxDir get() = File(context.filesDir, "nginx")
    private val confDir get() = File(nginxDir, "conf")
    private val logsDir get() = File(nginxDir, "logs")
    private val confFile get() = File(confDir, "nginx.conf")
    private val configsDir get() = File(nginxDir, "configs")
    private val indexFile get() = File(nginxDir, "configs.json")

    // Public paths for ViewModel config generation
    val nginxDirPath: String get() = nginxDir.absolutePath
    val confDirPath: String get() = confDir.absolutePath
    val logsDirPath: String get() = logsDir.absolutePath

    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences("nginx_state", Context.MODE_PRIVATE)
    }

    init {
        restoreRunningState()
        loadPersistedLogs()
    }

    // ─── Binary ───────────────────────────────────────────────

    suspend fun checkBinary(): Boolean = withContext(Dispatchers.IO) {
        nginxBinary.exists() && nginxBinary.canExecute()
    }

    suspend fun getVersion(): String = withContext(Dispatchers.IO) {
        try {
            if (!nginxBinary.exists()) return@withContext ""
            val process = ProcessBuilder(nginxBinary.absolutePath, "-v")
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText().trim()
            process.waitFor()
            output
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun extractBinary(): Boolean = withContext(Dispatchers.IO) {
        nginxBinary.exists()
    }

    // ─── Config List Management ───────────────────────────────

    suspend fun loadAllConfigs(): List<NginxConfigEntry> = withContext(Dispatchers.IO) {
        try {
            if (!indexFile.exists()) return@withContext emptyList()
            val json = JSONObject(indexFile.readText())
            val entries = mutableListOf<NginxConfigEntry>()
            val arr = json.getJSONArray("entries")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.getString("id")
                val name = obj.getString("name")
                val configMode = obj.optString("configMode", "visual")
                val configFile = File(configsDir, "$id.conf")
                if (configFile.exists()) {
                    val content = configFile.readText()
                    val nginxConfig = if (configMode == "visual") {
                        try { parseNginxConf(content) } catch (_: Exception) { NginxConfig() }
                    } else {
                        NginxConfig()
                    }
                    entries.add(NginxConfigEntry(id, name, content, nginxConfig, configMode))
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

    suspend fun createConfig(
        name: String,
        configMode: String = "visual",
        nginxConfig: NginxConfig = NginxConfig()
    ): NginxConfigEntry = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val content = if (configMode == "visual") {
            nginxConfig.generateConf(
                logsDir = logsDir.absolutePath,
                confDir = confDir.absolutePath,
                nginxDir = nginxDir.absolutePath
            )
        } else {
            generateDefaultConf()
        }
        val entry = NginxConfigEntry(id, name, content, nginxConfig, configMode)
        saveConfigEntry(entry)
        val index = loadIndex()
        if (index.getJSONArray("entries").length() == 1) {
            setActiveConfig(id)
        }
        entry
    }

    suspend fun saveConfigEntry(entry: NginxConfigEntry): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!configsDir.exists()) configsDir.mkdirs()
            val configFile = File(configsDir, "${entry.id}.conf")
            configFile.writeText(entry.content)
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
            val configFile = File(configsDir, "$id.conf")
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

    private fun generateDefaultConf(): String {
        val d = '$'
        val htmlRoot = "/storage/emulated/0/Proxioid/example"
        return """# Proxioid Nginx Configuration
# 编辑此文件自定义配置

worker_processes 1;
daemon off;
master_process off;

error_log ${logsDir.absolutePath}/error.log warn;
pid ${logsDir.absolutePath}/nginx.pid;

events {
    worker_connections 128;
}

http {
    include       ${confDir.absolutePath}/mime.types;
    default_type  application/octet-stream;
    sendfile      on;
    keepalive_timeout 65;

    access_log ${logsDir.absolutePath}/access.log;
    error_log  ${logsDir.absolutePath}/error.log;

    proxy_temp_path       ${nginxDir}/temp/proxy;
    client_body_temp_path ${nginxDir}/temp/client_body;
    fastcgi_temp_path     ${nginxDir}/temp/fastcgi;
    proxy_temp_path       ${nginxDir}/temp/proxy;
    scgi_temp_path        ${nginxDir}/temp/scgi;
    uwsgi_temp_path       ${nginxDir}/temp/uwsgi; 
    
    server {
        listen 8080;
        server_name localhost;

        # 隐藏文件禁止访问
        location ~ ^/\\. {
            deny all;
        }

        # 图片缓存 30天
        location ~ .*\.(gif|jpg|jpeg|png|bmp|webp|ico|svg)$ {
            root $htmlRoot;
            expires 30d;
        }

        # JS/CSS 缓存 12小时
        location ~ .*\.(js|css)$ {
            root $htmlRoot;
            expires 12h;
        }

        # 字体缓存 30天
        location ~ .*\.(woff|woff2|ttf|eot|otf)$ {
            root $htmlRoot;
            expires 30d;
        }

        # SPA 路由
        location / {
            root $htmlRoot;
            try_files ${d}uri ${d}uri/ /index.html;
            index index.html index.htm;
        }
    }
}
"""
    }

    // ─── Directories & MIME ───────────────────────────────────

    private fun ensureDirectories() {
        if (!confDir.exists()) confDir.mkdirs()
        if (!logsDir.exists()) logsDir.mkdirs()
        File(nginxDir, "temp").mkdirs()
        ensureMimeTypes()
        ensureHtmlDir()
    }

    private fun ensureMimeTypes() {
        val mimeFile = File(confDir, "mime.types")
        mimeFile.writeText(MIME_TYPES)
    }

    private fun ensureHtmlDir() {
        val htmlDir = File("/storage/emulated/0/Proxioid/example")
        if (!htmlDir.exists()) htmlDir.mkdirs()
        val indexFile = File(htmlDir, "index.html")
        if (!indexFile.exists()) {
            indexFile.writeText(DEFAULT_INDEX_HTML)
        }
    }

    // ─── Process Control ──────────────────────────────────────

    private fun restoreRunningState() {
        val running = prefs.getBoolean("is_running", false)
        if (running) {
            prefs.edit().putBoolean("is_running", false).apply()
            _nginxState.value = NginxState(isRunning = false)
        }
    }

    private fun saveRunningState(running: Boolean) {
        prefs.edit().putBoolean("is_running", running).apply()
    }

    suspend fun startNginx(): Boolean = withContext(Dispatchers.IO) {
        try {
            if (nginxProcess != null) {
                addLog("Nginx already running")
                return@withContext false
            }

            ensureDirectories()

            if (!nginxBinary.exists()) {
                addLog("Nginx binary not found")
                return@withContext false
            }

            // Load active config
            val activeId = getActiveConfigId()
            if (activeId.isEmpty()) {
                addLog("No config selected")
                return@withContext false
            }

            val configFile = File(configsDir, "$activeId.conf")
            if (!configFile.exists()) {
                addLog("Config file not found")
                return@withContext false
            }

            // Write selected config to conf dir
            confFile.writeText(configFile.readText())

            addLog("Starting Nginx...")
            val process = ProcessBuilder(
                nginxBinary.absolutePath,
                "-c", confFile.absolutePath
            )
                .directory(nginxDir)
                .redirectErrorStream(true)
                .start()

            nginxProcess = process
            saveRunningState(true)
            _nginxState.value = NginxState(isRunning = true, configId = activeId)

            // Start foreground service
            try {
                com.proxioid.app.service.ProxyForegroundService.start(
                    context,
                    com.proxioid.app.service.ProxyForegroundService.TYPE_NGINX,
                    "Nginx 运行中",
                    "端口 8080 · http://localhost:8080"
                )
            } catch (_: Exception) {}

            addLog("Nginx started")

            // Read process output
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    process.inputStream.bufferedReader().forEachLine { line ->
                        addLog(line)
                    }
                    val exitCode = process.waitFor()
                    addLog("Nginx process exited with code: $exitCode")
                } catch (e: Exception) {
                    addLog("Error reading output: ${e.message}")
                } finally {
                    nginxProcess = null
                    saveRunningState(false)
                    _nginxState.value = NginxState(isRunning = false)
                }
            }

            true
        } catch (e: Exception) {
            addLog("Failed to start Nginx: ${e.message}")
            appLogger.e("Nginx", "startNginx failed", e)
            false
        }
    }

    suspend fun stopNginx(): Boolean = withContext(Dispatchers.IO) {
        try {
            if (nginxBinary.exists() && confFile.exists()) {
                try {
                    val process = ProcessBuilder(
                        nginxBinary.absolutePath,
                        "-s", "stop",
                        "-c", confFile.absolutePath
                    )
                        .start()
                    process.waitFor()
                } catch (_: Exception) {}
            }
            nginxProcess?.destroy()
            nginxProcess = null
            saveRunningState(false)
            _nginxState.value = NginxState(isRunning = false)

            // Stop foreground service
            try {
                com.proxioid.app.service.ProxyForegroundService.stop(
                    context,
                    com.proxioid.app.service.ProxyForegroundService.TYPE_NGINX
                )
            } catch (_: Exception) {}

            addLog("Nginx stopped")
            true
        } catch (e: Exception) {
            appLogger.e("Nginx", "stopNginx failed", e)
            false
        }
    }

    // ─── Logging ──────────────────────────────────────────────

    private fun addLog(message: String) {
        val timestamp = System.currentTimeMillis()
        val timeStr = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date(timestamp))
        val formatted = "[$timeStr] $message"
        _logs.value = _logs.value + formatted
        if (_logs.value.size > 200) {
            _logs.value = _logs.value.takeLast(200)
        }
        appLogger.i("Nginx", message)
    }

    private fun loadPersistedLogs() {
        val recentLogs = appLogger.getRecentLogs()
            .filter { it.tag == "Nginx" }
            .takeLast(100)
            .map { it.formatted() }
        _logs.value = recentLogs
    }
}

private const val DEFAULT_INDEX_HTML = """<!DOCTYPE html>
<html lang="zh">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Proxioid Nginx</title>
    <style>
        body { font-family: sans-serif; max-width: 500px; margin: 60px auto; padding: 20px; background: #f5f5f5; }
        .card { background: #fff; border-radius: 12px; padding: 28px; box-shadow: 0 2px 12px rgba(0,0,0,0.08); }
        h1 { margin: 0 0 12px; font-size: 22px; }
        .ok { color: #16a34a; font-weight: 600; }
        hr { border: none; border-top: 1px solid #eee; margin: 16px 0; }
        p { color: #666; font-size: 14px; line-height: 1.6; margin: 6px 0; }
        code { background: #f0f0f0; padding: 2px 6px; border-radius: 4px; font-size: 13px; }
    </style>
</head>
<body>
    <div class="card">
        <h1>🌐 Proxioid Nginx</h1>
        <p class="ok">✓ Nginx 运行中</p>
        <hr>
        <p>将你的网页文件放到 <code>/storage/emulated/0/Proxioid/example/</code> 目录下即可访问。</p>
    </div>
</body>
</html>
"""

private const val MIME_TYPES = """types {
    text/html                html htm shtml;
    text/css                 css;
    text/plain               txt;
    application/json         json;
    application/javascript   js;
    application/xml          xml;
    application/rss+xml      rss;
    application/atom+xml     atom;
    application/pdf          pdf;
    application/zip          zip;
    application/gzip         gz;
    application/octet-stream bin exe dll;
    image/gif                gif;
    image/jpeg               jpeg jpg;
    image/png                png;
    image/svg+xml            svg svgz;
    image/webp               webp;
    image/x-icon             ico;
    audio/mpeg               mp3;
    audio/ogg                ogg;
    audio/x-wav              wav;
    video/mp4                mp4;
    video/mpeg               mpeg mpg;
    video/webm               webm;
    video/x-msvideo          avi;
    font/woff                woff;
    font/woff2               woff2;
    font/ttf                 ttf;
    font/otf                 otf;
}"""
