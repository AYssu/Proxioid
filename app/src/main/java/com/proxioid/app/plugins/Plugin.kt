package com.proxioid.app.plugins

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.flow.StateFlow

interface Plugin {
    val id: String
    val route: String
    val name: String
    val description: String
    val icon: ImageVector
    val version: String
    val isRunning: StateFlow<Boolean>

    @Composable
    fun Screen()

    suspend fun onStart()
    suspend fun onStop()
}
