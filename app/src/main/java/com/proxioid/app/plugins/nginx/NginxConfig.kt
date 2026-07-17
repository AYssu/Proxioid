package com.proxioid.app.plugins.nginx

data class NginxConfigEntry(
    val id: String,
    val name: String,
    val content: String,
    val nginxConfig: NginxConfig = NginxConfig(),
    val configMode: String = "visual" // "visual" | "file"
)

/**
 * Structured Nginx configuration for the visual/simple mode.
 * Fields map to common nginx.conf directives.
 */
data class NginxConfig(
    val listenPort: Int = 8080,
    val serverName: String = "localhost",
    val rootDir: String = "/storage/emulated/0/Proxioid/example",
    val proxyTarget: String = "",     // empty = static file mode, non-empty = reverse proxy mode
    val enableSpa: Boolean = true,    // SPA route support (try_files $uri $uri/ /index.html)
    val customHeaders: Boolean = true // Add common security/cache headers
)

/**
 * Generate a complete nginx.conf from structured [NginxConfig] fields.
 */
fun NginxConfig.generateConf(logsDir: String, confDir: String, nginxDir: String): String {
    val d = '$'
    val isProxy = proxyTarget.isNotBlank()

    return buildString {
        appendLine("# Proxioid Nginx Configuration")
        appendLine("# Generated from visual mode")
        appendLine()
        appendLine("worker_processes 1;")
        appendLine("daemon off;")
        appendLine("master_process off;")
        appendLine()
        appendLine("error_log $logsDir/error.log warn;")
        appendLine("pid $logsDir/nginx.pid;")
        appendLine()
        appendLine("events {")
        appendLine("    worker_connections 128;")
        appendLine("}")
        appendLine()
        appendLine("http {")
        appendLine("    include       $confDir/mime.types;")
        appendLine("    default_type  application/octet-stream;")
        appendLine("    sendfile      on;")
        appendLine("    keepalive_timeout 65;")
        appendLine()
        appendLine("    access_log $logsDir/access.log;")
        appendLine("    error_log  $logsDir/error.log;")
        appendLine()
        appendLine("    proxy_temp_path       $nginxDir/temp/proxy;")
        appendLine("    client_body_temp_path $nginxDir/temp/client_body;")
        appendLine("    fastcgi_temp_path     $nginxDir/temp/fastcgi;")
        appendLine("    scgi_temp_path        $nginxDir/temp/scgi;")
        appendLine("    uwsgi_temp_path       $nginxDir/temp/uwsgi;")
        appendLine()
        appendLine("    server {")
        appendLine("        listen $listenPort;")
        appendLine("        server_name $serverName;")
        appendLine()

        if (customHeaders) {
            appendLine("        # Security headers")
            appendLine("        add_header X-Content-Type-Options \"nosniff\";")
            appendLine("        add_header X-Frame-Options \"SAMEORIGIN\";")
            appendLine("        add_header X-XSS-Protection \"1; mode=block\";")
            appendLine()
        }

        if (isProxy) {
            // Reverse proxy mode
            appendLine("        # Reverse proxy")
            appendLine("        location / {")
            appendLine("            proxy_pass $proxyTarget;")
            appendLine("            proxy_set_header Host ${d}host;")
            appendLine("            proxy_set_header X-Real-IP ${d}remote_addr;")
            appendLine("            proxy_set_header X-Forwarded-For ${d}proxy_add_x_forwarded_for;")
            appendLine("            proxy_set_header X-Forwarded-Proto ${d}scheme;")
            appendLine("        }")
        } else {
            // Static file mode
            appendLine("        # Hide hidden files")
            appendLine("        location ~ ^/\\. {")
            appendLine("            deny all;")
            appendLine("        }")
            appendLine()
            appendLine("        # Image cache 30 days")
            appendLine("""        location ~ .*\.(gif|jpg|jpeg|png|bmp|webp|ico|svg)$ {""")
            appendLine("            root $rootDir;")
            appendLine("            expires 30d;")
            appendLine("        }")
            appendLine()
            appendLine("        # JS/CSS cache 12 hours")
            appendLine("""        location ~ .*\.(js|css)$ {""")
            appendLine("            root $rootDir;")
            appendLine("            expires 12h;")
            appendLine("        }")
            appendLine()
            appendLine("        # Font cache 30 days")
            appendLine("""        location ~ .*\.(woff|woff2|ttf|eot|otf)$ {""")
            appendLine("            root $rootDir;")
            appendLine("            expires 30d;")
            appendLine("        }")
            appendLine()

            if (enableSpa) {
                appendLine("        # SPA routing")
                appendLine("        location / {")
                appendLine("            root $rootDir;")
                appendLine("            try_files ${d}uri ${d}uri/ /index.html;")
                appendLine("            index index.html index.htm;")
                appendLine("        }")
            } else {
                appendLine("        # Static files")
                appendLine("        location / {")
                appendLine("            root $rootDir;")
                appendLine("            index index.html index.htm;")
                appendLine("        }")
            }
        }

        appendLine("    }")
        appendLine("}")
    }
}

/**
 * Try to parse a raw nginx.conf back into structured [NginxConfig] fields.
 * This is a best-effort parser — it handles common patterns but may not cover all cases.
 */
fun parseNginxConf(content: String): NginxConfig {
    var listenPort = 8080
    var serverName = "localhost"
    var rootDir = "/storage/emulated/0/Proxioid/example"
    var proxyTarget = ""
    var enableSpa = false
    var customHeaders = false

    val lines = content.lines()
    var inServerBlock = false
    var braceDepth = 0

    for (line in lines) {
        val trimmed = line.trim()

        // Track server block depth
        if (trimmed.startsWith("server") && trimmed.contains("{")) {
            inServerBlock = true
            braceDepth = 1
            continue
        }
        if (inServerBlock) {
            braceDepth += trimmed.count { it == '{' } - trimmed.count { it == '}' }
            if (braceDepth <= 0) {
                inServerBlock = false
                continue
            }
        }

        if (trimmed.startsWith("#") || trimmed.isEmpty()) continue

        when {
            // listen directive
            trimmed.startsWith("listen") && inServerBlock -> {
                val port = trimmed.substringAfter("listen").trim()
                    .removeSuffix(";").split("\\s+".toRegex()).firstOrNull()
                listenPort = port?.toIntOrNull() ?: 8080
            }
            // server_name directive
            trimmed.startsWith("server_name") && inServerBlock -> {
                serverName = trimmed.substringAfter("server_name").trim()
                    .removeSuffix(";").split("\\s+".toRegex()).firstOrNull()
                    ?: "localhost"
            }
            // root directive (inside location or server)
            trimmed.startsWith("root") && !trimmed.contains("proxy_") -> {
                val root = trimmed.substringAfter("root").trim().removeSuffix(";")
                if (root.isNotBlank() && root != "/") {
                    rootDir = root
                }
            }
            // proxy_pass directive
            trimmed.startsWith("proxy_pass") -> {
                proxyTarget = trimmed.substringAfter("proxy_pass").trim().removeSuffix(";").removeSurrounding("\"")
            }
            // try_files with /index.html (SPA indicator)
            trimmed.startsWith("try_files") && trimmed.contains("index.html") -> {
                enableSpa = true
            }
            // X-Content-Type-Options header
            trimmed.contains("X-Content-Type-Options") -> {
                customHeaders = true
            }
        }
    }

    return NginxConfig(
        listenPort = listenPort,
        serverName = serverName,
        rootDir = rootDir,
        proxyTarget = proxyTarget,
        enableSpa = enableSpa,
        customHeaders = customHeaders
    )
}

data class NginxState(
    val isRunning: Boolean = false,
    val configId: String? = null
)
