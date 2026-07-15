package com.proxioid.app.plugins.adb

import androidx.compose.runtime.Composable
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Terminal
import com.proxioid.app.plugins.Plugin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AdbEnhancePlugin : Plugin {
    override val id: String = "adb_enhance"
    override val route: String = "plugin/adb"
    override val name: String = "ADB 增强"
    override val description: String = "无线 ADB 管理、配对码显示、端口配置"
    override val icon: ImageVector = Icons.Default.Terminal
    override val version: String = "1.0.0"

    private val _isRunning = MutableStateFlow(false)
    override val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    @Composable
    override fun Screen() {
        AdbEnhanceScreen(onBack = {})
    }

    override suspend fun onStart() {
        _isRunning.value = true
    }

    override suspend fun onStop() {
        _isRunning.value = false
    }
}
