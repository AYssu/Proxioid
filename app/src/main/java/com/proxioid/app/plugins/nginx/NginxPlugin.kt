package com.proxioid.app.plugins.nginx

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.proxioid.app.R
import com.proxioid.app.plugins.Plugin
import com.proxioid.app.plugins.icons.NginxIcon
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NginxPlugin(nginxService: NginxService? = null) : Plugin {
    override val id: String = "nginx"
    override val route: String = "plugin/nginx"
    override val nameRes: Int = R.string.plugin_nginx_name
    override val descriptionRes: Int = R.string.plugin_nginx_desc
    override val icon: ImageVector = NginxIcon
    override val version: String = "1.0.0"

    private val _isRunning = MutableStateFlow(false)
    override val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    init {
        nginxService?.let { service ->
            CoroutineScope(Dispatchers.Main).launch {
                service.nginxState.collect { state ->
                    _isRunning.value = state.isRunning
                }
            }
        }
    }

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
