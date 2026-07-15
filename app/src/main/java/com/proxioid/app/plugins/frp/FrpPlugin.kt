package com.proxioid.app.plugins.frp

import androidx.compose.runtime.Composable
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Router
import com.proxioid.app.plugins.Plugin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FrpPlugin : Plugin {
    override val id: String = "frp_config"
    override val route: String = "plugin/frp"
    override val name: String = "FRP 配置"
    override val description: String = "远程 FRP 服务端配置、启动/停止控制"
    override val icon: ImageVector = Icons.Default.Router
    override val version: String = "1.0.0"

    private val _isRunning = MutableStateFlow(false)
    override val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    @Composable
    override fun Screen() {
        FrpConfigScreen(onBack = {})
    }

    override suspend fun onStart() {
        _isRunning.value = true
    }

    override suspend fun onStop() {
        _isRunning.value = false
    }
}
