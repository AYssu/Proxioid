package com.proxioid.app

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.proxioid.app.ui.navigation.ProxioidApp
import com.proxioid.app.ui.theme.HyperOSTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(applyLocale(newBase))
    }

    private fun applyLocale(context: Context): Context {
        val prefs = context.getSharedPreferences("app_settings", MODE_PRIVATE)
        val index = prefs.getInt("language", 0)
        if (index == 0) return context

        val locale = when (index) {
            1 -> Locale.forLanguageTag("en")
            2 -> Locale.forLanguageTag("zh-CN")
            else -> return context
        }
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HyperOSTheme {
                ProxioidApp()
            }
        }
    }
}
