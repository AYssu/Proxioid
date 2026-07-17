package com.proxioid.app.xposed

import android.util.Log
import io.github.libxposed.api.XposedInterface
import java.io.File
import java.lang.reflect.Method

object SettingsHooks {

    private const val PAIRING_FILE = "/data/local/tmp/proxioid_pairing_code"

    fun hook(api: XposedInterface, classLoader: ClassLoader) {
        val candidates = listOf(
            "com.android.settings.development.AdbWirelessDebuggingPreferenceController",
            "com.android.settings.development.AdbWirelessDebuggingFragment",
            "com.android.settings.development.AdbPairingDialogFragment"
        )
        for (className in candidates) {
            try {
                val clazz = Class.forName(className, false, classLoader)
                for (method in clazz.declaredMethods) {
                    if (method.parameterCount == 1 && method.parameterTypes[0] == String::class.java) {
                        api.hook(method).intercept { chain ->
                            val arg = chain.getArg(0) as? String
                            if (arg != null && arg.matches(Regex("\\d{6,8}"))) {
                                savePairingCode(arg)
                                api.log(Log.INFO, XposedModuleEntry.TAG, "Pairing code captured: $arg")
                            }
                            chain.proceed()
                        }
                        api.log(Log.INFO, XposedModuleEntry.TAG, "Hooked ${method.name} in $className")
                    }
                }
            } catch (_: Throwable) {
                // class not found on this OEM / version
            }
        }
    }

    private fun savePairingCode(code: String) {
        try {
            File(PAIRING_FILE).writeText(code)
        } catch (_: Exception) {}
    }

    fun readPairingCode(): String {
        return try {
            val file = File(PAIRING_FILE)
            if (file.exists()) file.readText().trim() else ""
        } catch (_: Exception) {
            ""
        }
    }
}
