package com.proxioid.app.plugins

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PluginManager {
    private val _plugins = MutableStateFlow<List<Plugin>>(emptyList())
    val plugins: StateFlow<List<Plugin>> = _plugins.asStateFlow()

    private val _runningPlugins = MutableStateFlow<Set<String>>(emptySet())
    val runningPlugins: StateFlow<Set<String>> = _runningPlugins.asStateFlow()

    fun registerPlugin(plugin: Plugin) {
        _plugins.value = _plugins.value + plugin
    }

    fun registerPlugins(plugins: List<Plugin>) {
        _plugins.value = _plugins.value + plugins
    }

    suspend fun startPlugin(pluginId: String) {
        val plugin = _plugins.value.find { it.id == pluginId } ?: return
        plugin.onStart()
        _runningPlugins.value = _runningPlugins.value + pluginId
    }

    suspend fun stopPlugin(pluginId: String) {
        val plugin = _plugins.value.find { it.id == pluginId } ?: return
        plugin.onStop()
        _runningPlugins.value = _runningPlugins.value - pluginId
    }

    fun isPluginRunning(pluginId: String): Boolean {
        return _runningPlugins.value.contains(pluginId)
    }

    fun getPluginCount(): Int = _plugins.value.size

    fun getRunningCount(): Int = _runningPlugins.value.size
}
