package com.proxioid.app.features.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.proxioid.app.plugins.Plugin
import com.proxioid.app.plugins.PluginManager
import com.proxioid.app.plugins.adb.RootShell
import com.proxioid.app.xposed.SettingsHooks
import com.proxioid.app.xposed.XposedStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    application: Application,
    private val pluginManager: PluginManager
) : AndroidViewModel(application) {

    private val _pluginCount = MutableStateFlow(0)
    private val _runningCount = MutableStateFlow(0)
    private val _runningPlugins = MutableStateFlow<List<Plugin>>(emptyList())
    private val _hasRoot = MutableStateFlow(false)
    private val _xposedInfo = MutableStateFlow<XposedStatus.Info?>(null)

    val pluginCount: StateFlow<Int> = _pluginCount.asStateFlow()
    val runningCount: StateFlow<Int> = _runningCount.asStateFlow()
    val runningPlugins: StateFlow<List<Plugin>> = _runningPlugins.asStateFlow()
    val hasRoot: StateFlow<Boolean> = _hasRoot.asStateFlow()
    val xposedInfo: StateFlow<XposedStatus.Info?> = _xposedInfo.asStateFlow()

    init {
        loadStatus()
        XposedStatus.setOnStateChangedListener { info ->
            _xposedInfo.value = info
        }
        viewModelScope.launch {
            pluginManager.plugins.collect { plugins ->
                updateStats(plugins)
            }
        }
        viewModelScope.launch {
            pluginManager.runningPlugins.collect { _ ->
                updateStats(pluginManager.plugins.value)
            }
        }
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

    private fun loadStatus() {
        viewModelScope.launch {
            _hasRoot.value = RootShell.hasRoot()
            _xposedInfo.value = XposedStatus.probe()
        }
    }

    override fun onCleared() {
        super.onCleared()
        XposedStatus.setOnStateChangedListener { }
    }

    private fun updateStats(plugins: List<Plugin>) {
        _pluginCount.value = plugins.size
        val running = plugins.filter { it.isRunning.value }
        _runningCount.value = running.size
        _runningPlugins.value = running
    }
}
