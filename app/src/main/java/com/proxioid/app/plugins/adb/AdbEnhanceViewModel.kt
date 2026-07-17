package com.proxioid.app.plugins.adb

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.proxioid.app.xposed.SettingsHooks
import com.proxioid.app.xposed.XposedStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdbEnhanceViewModel(
    application: Application,
    private val adbService: AdbService,
    private val adbEnhancePlugin: AdbEnhancePlugin
) : AndroidViewModel(application) {

    private val _isAdbEnabled = MutableStateFlow(false)
    val isAdbEnabled: StateFlow<Boolean> = _isAdbEnabled.asStateFlow()

    private val _adbPort = MutableStateFlow("")
    val adbPort: StateFlow<String> = _adbPort.asStateFlow()

    private val _hasRoot = MutableStateFlow(false)
    val hasRoot: StateFlow<Boolean> = _hasRoot.asStateFlow()

    private val _xposedInfo = MutableStateFlow<XposedStatus.Info?>(null)
    val xposedInfo: StateFlow<XposedStatus.Info?> = _xposedInfo.asStateFlow()

    private val _pairingCode = MutableStateFlow("")
    val pairingCode: StateFlow<String> = _pairingCode.asStateFlow()

    private val _deviceInfo = MutableStateFlow<DeviceInfo?>(null)
    val deviceInfo: StateFlow<DeviceInfo?> = _deviceInfo.asStateFlow()

    private val _commandResult = MutableStateFlow<CommandResult?>(null)
    val commandResult: StateFlow<CommandResult?> = _commandResult.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        viewModelScope.launch {
            _hasRoot.value = RootShell.hasRoot()
            _adbPort.value = adbService.getCurrentPort()
            _isAdbEnabled.value = _adbPort.value.isNotEmpty()
            _xposedInfo.value = XposedStatus.probe()
            _pairingCode.value = SettingsHooks.readPairingCode()
            _deviceInfo.value = adbService.getDeviceInfo()
        }
    }

    fun toggleAdb() {
        viewModelScope.launch {
            _isLoading.value = true
            val newState = !_isAdbEnabled.value
            adbService.setAdbWifiEnabled(newState)
            _isAdbEnabled.value = newState
            _adbPort.value = if (newState) adbService.getCurrentPort() else ""
            if (newState) adbEnhancePlugin.onStart() else adbEnhancePlugin.onStop()
            _isLoading.value = false
        }
    }

    fun setFixedPort(port: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            val ok = adbService.setFixedPort(port)
            if (ok) {
                _adbPort.value = port.toString()
                _isAdbEnabled.value = true
                adbEnhancePlugin.onStart()
            }
            _isLoading.value = false
        }
    }

    fun executeCommand(command: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _commandResult.value = adbService.executeCommand(command)
            _isLoading.value = false
        }
    }

    fun refreshPairingCode() {
        viewModelScope.launch {
            _pairingCode.value = SettingsHooks.readPairingCode()
        }
    }
}
