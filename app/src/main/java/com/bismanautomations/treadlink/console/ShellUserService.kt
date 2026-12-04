package com.bismanautomations.treadlink.console

import kotlin.system.exitProcess

/**
 * Runs inside the process Shizuku starts for us, which has the shell user's
 * privileges (uid 2000) — enough to inject taps and change tablet settings, with
 * no root. Each [exec] runs one shell line and reports only success or a short
 * error; nothing here ever touches the treadmill's motor directly.
 */
class ShellUserService : IUserService.Stub() {
    override fun destroy() {
        exitProcess(0)
    }

    override fun exec(command: String): String = try {
        val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
        val error = process.errorStream.bufferedReader().use { it.readText() }
        process.inputStream.bufferedReader().use { it.readText() }
        val code = process.waitFor()
        if (code == 0) "" else "exit $code${if (error.isBlank()) "" else ": ${error.trim()}"}"
    } catch (e: Exception) {
        "error: ${e.message ?: e.javaClass.simpleName}"
    }
}
