package com.proxioid.app.plugins.frp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FrpConfigViewModel(
    private val frpService: FrpService,
    private val frpPlugin: FrpPlugin
) : ViewModel() {

    // ─── Config List ──────────────────────────────────────────

    private val _configs = MutableStateFlow<List<FrpConfigEntry>>(emptyList())
    val configs: StateFlow<List<FrpConfigEntry>> = _configs.asStateFlow()

    private val _activeConfigId = MutableStateFlow<String?>(null)
    val activeConfigId: StateFlow<String?> = _activeConfigId.asStateFlow()

    // ─── Current Editing Config ───────────────────────────────

    private val _editingConfig = MutableStateFlow<FrpConfigEntry?>(null)
    val editingConfig: StateFlow<FrpConfigEntry?> = _editingConfig.asStateFlow()

    // ─── FRP State ────────────────────────────────────────────

    private val _frpState = MutableStateFlow(FrpState())
    val frpState: StateFlow<FrpState> = _frpState.asStateFlow()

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
            _configs.value = frpService.loadAllConfigs()
            val activeId = frpService.getActiveConfigId()
            _activeConfigId.value = activeId.ifEmpty { null }
        }
    }

    fun addConfig(name: String) {
        viewModelScope.launch {
            frpService.createConfig(name)
            loadConfigs()
        }
    }

    fun deleteConfig(id: String) {
        viewModelScope.launch {
            frpService.deleteConfig(id)
            loadConfigs()
        }
    }

    fun switchConfig(id: String) {
        viewModelScope.launch {
            frpService.setActiveConfig(id)
            _activeConfigId.value = id
        }
    }

    fun renameConfig(id: String, name: String) {
        viewModelScope.launch {
            frpService.renameConfig(id, name)
            loadConfigs()
        }
    }

    fun openConfig(id: String) {
        // Find from current list, should be up to date
        val entry = _configs.value.find { it.id == id }
        if (entry != null) {
            _editingConfig.value = entry
        } else {
            // Fallback: reload and try again
            viewModelScope.launch {
                _configs.value = frpService.loadAllConfigs()
                _editingConfig.value = _configs.value.find { it.id == id }
            }
        }
    }

    fun closeConfig() {
        _editingConfig.value = null
    }

    fun saveEditingConfig() {
        val entry = _editingConfig.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            frpService.saveConfigEntry(entry)
            loadConfigs()
            _isLoading.value = false
        }
    }

    fun updateEditingConfig(config: FrpConfig) {
        val entry = _editingConfig.value ?: return
        val rawContent = frpService.generateToml(config)
        _editingConfig.value = entry.copy(config = config, rawContent = rawContent)
    }

    fun switchConfigMode(mode: String) {
        val entry = _editingConfig.value ?: return
        if (mode == entry.configMode) return

        if (mode == "visual") {
            // File → Visual: parse raw content back to structured fields
            val config = if (entry.rawContent.isNotBlank()) {
                frpService.parseConfig(entry.rawContent)
            } else {
                entry.config
            }
            val rawContent = frpService.generateToml(config)
            _editingConfig.value = entry.copy(configMode = mode, config = config, rawContent = rawContent)
        } else {
            // Visual → File: generate raw content from current fields
            val rawContent = frpService.generateToml(entry.config)
            _editingConfig.value = entry.copy(configMode = mode, rawContent = rawContent)
        }
    }

    fun updateRawContent(content: String) {
        val entry = _editingConfig.value ?: return
        _editingConfig.value = entry.copy(rawContent = content)
    }

    // ─── Binary ───────────────────────────────────────────────

    private fun checkBinary() {
        viewModelScope.launch {
            _hasBinary.value = frpService.checkBinary()
            if (_hasBinary.value) {
                _version.value = frpService.getVersion()
            }
        }
    }

    fun extractBinary() {
        viewModelScope.launch {
            _isLoading.value = true
            frpService.extractBinary()
            _hasBinary.value = frpService.checkBinary()
            if (_hasBinary.value) {
                _version.value = frpService.getVersion()
            }
            _isLoading.value = false
        }
    }

    // ─── FRP Process ──────────────────────────────────────────

    private fun observeState() {
        viewModelScope.launch {
            frpService.frpState.collect { state ->
                _frpState.value = state
            }
        }
        viewModelScope.launch {
            frpService.logs.collect { logs ->
                _logs.value = logs
            }
        }
    }

    fun startFrp() {
        viewModelScope.launch {
            _isLoading.value = true
            frpService.startFrp()
            frpPlugin.onStart()
            _isLoading.value = false
        }
    }

    fun stopFrp() {
        viewModelScope.launch {
            _isLoading.value = true
            frpService.stopFrp()
            frpPlugin.onStop()
            _isLoading.value = false
        }
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }
}
