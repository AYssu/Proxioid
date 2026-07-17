package com.proxioid.app.plugins.adb

import com.topjohnwu.superuser.Shell

object RootShell {

    init {
        Shell.enableVerboseLogging = false
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setTimeout(10)
        )
    }

    fun hasRoot(): Boolean = Shell.getShell().isRoot

    fun execSu(command: String): ShellResult {
        val result = Shell.cmd(command).exec()
        return ShellResult(
            exitCode = if (result.isSuccess) 0 else 1,
            output = result.out.joinToString("\n")
        )
    }

    fun execSh(command: String): ShellResult {
        val result = Shell.cmd("/system/bin/sh", "-c", command).exec()
        return ShellResult(
            exitCode = if (result.isSuccess) 0 else 1,
            output = result.out.joinToString("\n")
        )
    }

    data class ShellResult(val exitCode: Int, val output: String) {
        fun isSuccess(): Boolean = exitCode == 0
    }
}
