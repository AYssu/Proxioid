package com.proxioid.app.data.model

data class ServerStatus(
    val isRunning: Boolean,
    val port: Int,
    val connectedClients: Int = 0
)
