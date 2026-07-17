package com.proxioid.app.xposed

import android.util.Log
import com.proxioid.app.ProxioidApp
import io.github.libxposed.service.XposedService

object XposedStatus {

    private const val TAG = "Proxioid_XposedStatus"

    enum class State {
        ACTIVE,
        ENABLED_NOT_LOADED,
        UNKNOWN
    }

    data class Info(
        val state: State,
        val frameworkHint: String,
        val frameworkName: String = "",
        val frameworkVersion: String = "",
        val apiVersion: Int = 0
    )

    @Volatile
    private var loadedIntoSelf: Boolean = false

    private var onStateChanged: ((Info) -> Unit)? = null

    fun markActive() {
        loadedIntoSelf = true
        notifyStateChanged()
    }

    fun setOnStateChangedListener(listener: (Info) -> Unit) {
        onStateChanged = listener
    }

    fun onServiceBound(service: XposedService) {
        notifyStateChanged()
    }

    fun onServiceDied() {
        notifyStateChanged()
    }

    private fun notifyStateChanged() {
        onStateChanged?.invoke(probe())
    }

    fun probe(): Info {
        // 1) Hook loaded into this process — definitive proof
        if (loadedIntoSelf) {
            return Info(State.ACTIVE, "模块已激活")
        }

        // 2) Check if XposedService is bound
        val service = ProxioidApp.xposedService
        if (service != null) {
            return Info(
                state = State.ACTIVE,
                frameworkHint = "模块已激活",
                frameworkName = service.frameworkName,
                frameworkVersion = service.frameworkVersion,
                apiVersion = service.apiVersion
            )
        }

        // 3) Service not bound — check if framework is installed
        if (isFrameworkInstalled()) {
            return Info(
                state = State.ENABLED_NOT_LOADED,
                frameworkHint = "框架已安装，模块待生效"
            )
        }

        // 4) Unknown state
        return Info(
            state = State.UNKNOWN,
            frameworkHint = "未检测到框架"
        )
    }

    private fun isFrameworkInstalled(): Boolean {
        val paths = listOf(
            "/data/adb/lspd",
            "/data/adb/modules/zygisk_lsposed",
            "/data/adb/modules/riru_lsposed",
            "/data/adb/zygisksu/lsposed"
        )
        return paths.any { java.io.File(it).exists() }
    }
}
