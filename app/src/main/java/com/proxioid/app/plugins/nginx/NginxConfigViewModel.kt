package com.proxioid.app.plugins.nginx

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NginxConfigViewModel(
    private val nginxService: NginxService,
    private val nginxPlugin: NginxPlugin
) : ViewModel() {

    // ─── Config List ──────────────────────────────────────────

    private val _configs = MutableStateFlow<List<NginxConfigEntry>>(emptyList())
    val configs: StateFlow<List<NginxConfigEntry>> = _configs.asStateFlow()

    private val _activeConfigId = MutableStateFlow<String?>(null)
    val activeConfigId: StateFlow<String?> = _activeConfigId.asStateFlow()

    // ─── Current Editing Config ───────────────────────────────

    private val _editingConfig = MutableStateFlow<NginxConfigEntry?>(null)
    val editingConfig: StateFlow<NginxConfigEntry?> = _editingConfig.asStateFlow()

    // ─── Nginx State ──────────────────────────────────────────

    private val _nginxState = MutableStateFlow(NginxState())
    val nginxState: StateFlow<NginxState> = _nginxState.asStateFlow()

    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _hasBinary = MutableStateFlow(false)
    val hasBinary: StateFlow<Boolean> = _hasBinary.asStateFlow()

    private val _version = MutableStateFlow("")
    val version: StateFlow<String> = _version.asStateFlow()

    init {
        loadConfigs()
        checkBinary()
        observeState()
    }

    // ─── Config Operations ────────────────────────────────────

    private fun loadConfigs() {
        viewModelScope.launch {
            _configs.value = nginxService.loadAllConfigs()
            val activeId = nginxService.getActiveConfigId()
            _activeConfigId.value = activeId.ifEmpty { null }
        }
    }

    fun addConfig(name: String) {
        viewModelScope.launch {
            nginxService.createConfig(name)
            loadConfigs()
        }
    }

    fun deleteConfig(id: String) {
        viewModelScope.launch {
            nginxService.deleteConfig(id)
            loadConfigs()
        }
    }

    fun switchConfig(id: String) {
        viewModelScope.launch {
            nginxService.setActiveConfig(id)
            _activeConfigId.value = id
        }
    }

    fun renameConfig(id: String, name: String) {
        viewModelScope.launch {
            nginxService.renameConfig(id, name)
            loadConfigs()
        }
    }

    fun openConfig(id: String) {
        val entry = _configs.value.find { it.id == id }
        if (entry != null) {
            _editingConfig.value = entry
        } else {
            viewModelScope.launch {
                _configs.value = nginxService.loadAllConfigs()
                _editingConfig.value = _configs.value.find { it.id == id }
            }
        }
    }

    fun closeConfig() {
        _editingConfig.value = null
    }

    fun updateEditingContent(content: String) {
        val entry = _editingConfig.value ?: return
        _editingConfig.value = entry.copy(content = content)
    }

    fun saveEditingConfig() {
        val entry = _editingConfig.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            nginxService.saveConfigEntry(entry)
            loadConfigs()
            _isLoading.value = false
        }
    }

    // ─── Binary ───────────────────────────────────────────────

    private fun checkBinary() {
        viewModelScope.launch {
            _hasBinary.value = nginxService.checkBinary()
            if (_hasBinary.value) {
                _version.value = nginxService.getVersion()
            }
        }
    }

    fun extractBinary() {
        viewModelScope.launch {
            _isLoading.value = true
            nginxService.extractBinary()
            _hasBinary.value = nginxService.checkBinary()
            if (_hasBinary.value) {
                _version.value = nginxService.getVersion()
            }
            _isLoading.value = false
        }
    }

    // ─── Nginx Process ────────────────────────────────────────

    private fun observeState() {
        viewModelScope.launch {
            nginxService.nginxState.collect { state ->
                _nginxState.value = state
            }
        }
        viewModelScope.launch {
            nginxService.logs.collect { logs ->
                _logs.value = logs
            }
        }
    }

    fun startNginx() {
        viewModelScope.launch {
            _isLoading.value = true
            nginxService.startNginx()
            nginxPlugin.onStart()
            _isLoading.value = false
        }
    }

    fun stopNginx() {
        viewModelScope.launch {
            _isLoading.value = true
            nginxService.stopNginx()
            nginxPlugin.onStop()
            _isLoading.value = false
        }
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }
}
