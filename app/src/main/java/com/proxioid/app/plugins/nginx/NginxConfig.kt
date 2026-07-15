package com.proxioid.app.plugins.nginx

data class NginxConfigEntry(
    val id: String,
    val name: String,
    val content: String
)

data class NginxState(
    val isRunning: Boolean = false,
    val configId: String? = null
)
