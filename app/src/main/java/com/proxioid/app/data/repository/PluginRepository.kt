package com.proxioid.app.data.repository

import com.proxioid.app.plugins.Plugin
import com.proxioid.app.plugins.PluginManager
import kotlinx.coroutines.flow.StateFlow

class PluginRepository(
    private val pluginManager: PluginManager
) {
    val plugins: StateFlow<List<Plugin>> = pluginManager.plugins
    val runningPlugins: StateFlow<Set<String>> = pluginManager.runningPlugins

    fun getPluginCount(): Int = pluginManager.getPluginCount()
    fun getRunningCount(): Int = pluginManager.getRunningCount()

    suspend fun startPlugin(pluginId: String) {
        pluginManager.startPlugin(pluginId)
    }

    suspend fun stopPlugin(pluginId: String) {
        pluginManager.stopPlugin(pluginId)
    }

    fun isPluginRunning(pluginId: String): Boolean {
        return pluginManager.isPluginRunning(pluginId)
    }
}
