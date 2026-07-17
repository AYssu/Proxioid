package com.proxioid.app.xposed

import android.util.Log
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface

class XposedModuleEntry : XposedModule() {

    companion object {
        const val TAG = "Proxioid_Xposed"
    }

    private val ownPackage: String by lazy {
        moduleApplicationInfo.packageName
    }

    override fun onModuleLoaded(param: XposedModuleInterface.ModuleLoadedParam) {
        log(Log.INFO, TAG, "Module loaded in ${param.processName}")
    }

    override fun onSystemServerStarting(param: XposedModuleInterface.SystemServerStartingParam) {
        log(Log.INFO, TAG, "System server starting — registering WiFi callback")
        AdbSystemHooks.hookSystemServer(this, param.classLoader)
    }

    override fun onPackageLoaded(param: XposedModuleInterface.PackageLoadedParam) {
        val pkg = param.packageName
        if (pkg == ownPackage) {
            XposedStatus.markActive()
            log(Log.INFO, TAG, "Loaded into own process — marked active")
        }
        if (pkg == "com.android.settings") {
            log(Log.INFO, TAG, "Hooking com.android.settings for pairing code")
            SettingsHooks.hook(this, param.defaultClassLoader)
        }
    }
}
