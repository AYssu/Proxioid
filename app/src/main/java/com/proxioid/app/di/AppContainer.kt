package com.proxioid.app.di

import android.content.ContentResolver
import android.content.Context
import com.proxioid.app.plugins.PluginManager
import com.proxioid.app.plugins.adb.AdbEnhancePlugin
import com.proxioid.app.plugins.adb.AdbService
import com.proxioid.app.plugins.frp.FrpPlugin
import com.proxioid.app.log.AppLogger
import com.proxioid.app.plugins.frp.FrpService
import com.proxioid.app.plugins.nginx.NginxPlugin
import com.proxioid.app.plugins.nginx.NginxService

class AppContainer(context: Context) {
    private val contentResolver: ContentResolver = context.contentResolver

    val appLogger: AppLogger by lazy { AppLogger(context) }

    val pluginManager: PluginManager by lazy {
        PluginManager().apply {
            registerPlugins(listOf(adbEnhancePlugin, frpPlugin, nginxPlugin))
        }
    }

    val adbService: AdbService by lazy {
        AdbService(contentResolver)
    }

    val adbEnhancePlugin: AdbEnhancePlugin by lazy {
        AdbEnhancePlugin()
    }

    val frpService: FrpService by lazy {
        FrpService(context, appLogger)
    }

    val frpPlugin: FrpPlugin by lazy {
        FrpPlugin(frpService)
    }

    val nginxService: NginxService by lazy {
        NginxService(context, appLogger)
    }

    val nginxPlugin: NginxPlugin by lazy {
        NginxPlugin(nginxService)
    }
}
