package com.proxioid.app.data.model

data class PluginInfo(
    val id: String,
    val name: String,
    val description: String,
    val version: String,
    val isRunning: Boolean
)
