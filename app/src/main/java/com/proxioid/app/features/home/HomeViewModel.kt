package com.proxioid.app.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proxioid.app.plugins.Plugin
import com.proxioid.app.plugins.PluginManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val pluginManager: PluginManager
) : ViewModel() {

    private val _pluginCount = MutableStateFlow(0)
    private val _runningCount = MutableStateFlow(0)
    private val _runningPlugins = MutableStateFlow<List<Plugin>>(emptyList())

    val pluginCount: StateFlow<Int> = _pluginCount.asStateFlow()
    val runningCount: StateFlow<Int> = _runningCount.asStateFlow()
    val runningPlugins: StateFlow<List<Plugin>> = _runningPlugins.asStateFlow()

    init {
        // Observe plugin list changes
        viewModelScope.launch {
            pluginManager.plugins.collect { plugins ->
                updateStats(plugins)
            }
        }
        // Observe running plugin changes
        viewModelScope.launch {
            pluginManager.runningPlugins.collect { _ ->
                val plugins = pluginManager.plugins.value
                updateStats(plugins)
            }
        }
        // Also observe individual plugin running states
        viewModelScope.launch {
            pluginManager.plugins.collect { plugins ->
                plugins.forEach { plugin ->
                    launch {
                        plugin.isRunning.collect { _ ->
                            updateStats(pluginManager.plugins.value)
                        }
                    }
                }
            }
        }
    }

    private fun updateStats(plugins: List<Plugin>) {
        _pluginCount.value = plugins.size
        val running = plugins.filter { it.isRunning.value }
        _runningCount.value = running.size
        _runningPlugins.value = running
    }
}
