package com.proxioid.app.plugins.adb

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdbEnhanceViewModel(
    private val adbService: AdbService,
    private val adbEnhancePlugin: AdbEnhancePlugin
) : ViewModel() {

    private val _isAdbEnabled = MutableStateFlow(false)
    val isAdbEnabled: StateFlow<Boolean> = _isAdbEnabled.asStateFlow()

    private val _adbPort = MutableStateFlow(5555)
    val adbPort: StateFlow<Int> = _adbPort.asStateFlow()

    private val _deviceInfo = MutableStateFlow<DeviceInfo?>(null)
    val deviceInfo: StateFlow<DeviceInfo?> = _deviceInfo.asStateFlow()

    private val _commandResult = MutableStateFlow<CommandResult?>(null)
    val commandResult: StateFlow<CommandResult?> = _commandResult.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadAdbStatus()
        loadDeviceInfo()
    }

    private fun loadAdbStatus() {
        viewModelScope.launch {
            _isAdbEnabled.value = adbService.isAdbWifiEnabled()
            _adbPort.value = adbService.getAdbPort()
        }
    }

    private fun loadDeviceInfo() {
        viewModelScope.launch {
            _deviceInfo.value = adbService.getDeviceInfo()
        }
    }

    fun toggleAdb() {
        viewModelScope.launch {
            _isLoading.value = true
            val newState = !_isAdbEnabled.value
            if (adbService.setAdbWifiEnabled(newState)) {
                _isAdbEnabled.value = newState
                if (newState) {
                    adbEnhancePlugin.onStart()
                } else {
                    adbEnhancePlugin.onStop()
                }
            }
            _isLoading.value = false
        }
    }

    fun setPort(port: Int) {
        viewModelScope.launch {
            if (adbService.setAdbPort(port)) {
                _adbPort.value = port
            }
        }
    }

    fun executeCommand(command: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _commandResult.value = adbService.executeCommand(command)
            _isLoading.value = false
        }
    }

    fun clearCommandResult() {
        _commandResult.value = null
    }
}
