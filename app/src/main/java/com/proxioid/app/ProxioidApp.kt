package com.proxioid.app

import android.app.Application
import com.proxioid.app.di.AppContainer
import com.proxioid.app.xposed.XposedStatus
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper

class ProxioidApp : Application(), XposedServiceHelper.OnServiceListener {

    companion object {
        @Volatile
        var xposedService: XposedService? = null
            private set
    }

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        XposedServiceHelper.registerListener(this)
    }

    override fun onServiceBind(service: XposedService) {
        xposedService = service
        XposedStatus.onServiceBound(service)
    }

    override fun onServiceDied(service: XposedService) {
        xposedService = null
        XposedStatus.onServiceDied()
    }
}
