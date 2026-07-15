package com.proxioid.app.plugins.nginx

import androidx.compose.runtime.Composable
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Router
import com.proxioid.app.plugins.Plugin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NginxPlugin : Plugin {
    override val id: String = "nginx"
    override val route: String = "plugin/nginx"
    override val name: String = "Nginx 服务器"
    override val description: String = "本地 HTTP/HTTPS 反向代理、静态文件服务"
    override val icon: ImageVector = Icons.Default.Router
    override val version: String = "1.0.0"

    private val _isRunning = MutableStateFlow(false)
    override val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    @Composable
    override fun Screen() {
        NginxConfigScreen(onBack = {})
    }

    override suspend fun onStart() {
        _isRunning.value = true
    }

    override suspend fun onStop() {
        _isRunning.value = false
    }
}
