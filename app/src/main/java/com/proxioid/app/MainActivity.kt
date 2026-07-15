package com.proxioid.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.proxioid.app.ui.navigation.ProxioidApp
import com.proxioid.app.ui.theme.HyperOSTheme

class MainActivity : ComponentActivity() {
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
