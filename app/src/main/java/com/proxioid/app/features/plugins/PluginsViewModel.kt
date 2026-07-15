package com.proxioid.app.features.plugins

import androidx.lifecycle.ViewModel
import com.proxioid.app.plugins.Plugin
import com.proxioid.app.plugins.PluginManager
import kotlinx.coroutines.flow.StateFlow

class PluginsViewModel(
    private val pluginManager: PluginManager
) : ViewModel() {

    val plugins: StateFlow<List<Plugin>> = pluginManager.plugins
}
