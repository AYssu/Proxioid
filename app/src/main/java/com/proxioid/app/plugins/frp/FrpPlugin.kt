package com.proxioid.app.plugins.frp

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.proxioid.app.R
import com.proxioid.app.plugins.Plugin
import com.proxioid.app.plugins.icons.FrpIcon
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FrpPlugin(frpService: FrpService? = null) : Plugin {
    override val id: String = "frp_config"
    override val route: String = "plugin/frp"
    override val nameRes: Int = R.string.plugin_frp_name
    override val descriptionRes: Int = R.string.plugin_frp_desc
    override val icon: ImageVector = FrpIcon
    override val version: String = "1.0.0"

    private val _isRunning = MutableStateFlow(false)
    override val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    init {
        frpService?.let { service ->
            CoroutineScope(Dispatchers.Main).launch {
                service.frpState.collect { state ->
                    _isRunning.value = state.isRunning
                }
            }
        }
    }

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
