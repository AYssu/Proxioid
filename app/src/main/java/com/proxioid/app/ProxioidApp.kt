package com.proxioid.app

import android.app.Application
import com.proxioid.app.di.AppContainer

class ProxioidApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
