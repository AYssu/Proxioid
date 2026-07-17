package com.proxioid.app.xposed

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.provider.Settings
import io.github.libxposed.api.XposedInterface
import java.util.concurrent.atomic.AtomicBoolean

object AdbSystemHooks {

    private const val TAG = "Proxioid_AdbHooks"
    private val registered = AtomicBoolean(false)

    @Volatile var currentSsid: String = ""
        private set

    @Volatile var currentIp: String = ""
        private set

    @Volatile var isWifiConnected: Boolean = false
        private set

    private var context: Context? = null

    fun hookSystemServer(api: XposedInterface, classLoader: ClassLoader) {
        if (!registered.compareAndSet(false, true)) return
        api.log(android.util.Log.INFO, TAG, "Registering WiFi network callback")

        try {
            val atClass = Class.forName("android.app.ActivityThread", false, classLoader)
            val activityThread = atClass.getMethod("currentActivityThread").invoke(null)
            val ctx = activityThread.javaClass.getMethod("getSystemContext").invoke(activityThread) as Context
            context = ctx

            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()

            cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    handleWifiConnected(ctx, api)
                }
                override fun onLost(network: Network) {
                    isWifiConnected = false
                    currentSsid = ""
                    currentIp = ""
                    api.log(android.util.Log.INFO, TAG, "WiFi disconnected")
                }
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                        handleWifiConnected(ctx, api)
                    }
                }
            })

            api.log(android.util.Log.INFO, TAG, "WiFi callback registered")
        } catch (t: Throwable) {
            api.log(android.util.Log.ERROR, TAG, "Init failed: ${t.message}")
            registered.set(false)
        }
    }

    private fun handleWifiConnected(context: Context, api: XposedInterface) {
        val wm = context.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val ssid = try {
            wm.connectionInfo?.ssid?.trim()?.removeSurrounding("\"") ?: ""
        } catch (_: Exception) { "" }

        if (ssid.isBlank() || ssid == "<unknown ssid>") return

        val ip = getWifiIpAddress(context)
        if (ip.isBlank()) return

        if (ssid == currentSsid && isWifiConnected) return

        currentSsid = ssid
        currentIp = ip
        isWifiConnected = true

        api.log(android.util.Log.INFO, TAG, "WiFi connected: $ssid ($ip)")

        // Auto enable ADB
        try {
            Settings.Global.putInt(context.contentResolver, "adb_wifi_enabled", 1)
            api.log(android.util.Log.INFO, TAG, "ADB auto-enabled for WiFi: $ssid")
        } catch (t: Throwable) {
            api.log(android.util.Log.ERROR, TAG, "Failed to enable ADB: ${t.message}")
        }
    }

    private fun getWifiIpAddress(context: Context): String {
        val wm = context.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val ip = wm.connectionInfo?.ipAddress ?: return ""
        if (ip == 0) return ""
        return "${ip and 0xFF}.${ip shr 8 and 0xFF}.${ip shr 16 and 0xFF}.${ip shr 24 and 0xFF}"
    }
}
