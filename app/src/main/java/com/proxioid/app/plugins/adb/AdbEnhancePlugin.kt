package com.proxioid.app.plugins.adb

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.proxioid.app.R
import com.proxioid.app.plugins.Plugin
import com.proxioid.app.plugins.icons.AdbEnhanceIcon
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AdbEnhancePlugin : Plugin {
    override val id: String = "adb_enhance"
    override val route: String = "plugin/adb"
    override val nameRes: Int = R.string.plugin_adb_name
    override val descriptionRes: Int = R.string.plugin_adb_desc
    override val icon: ImageVector = AdbEnhanceIcon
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
