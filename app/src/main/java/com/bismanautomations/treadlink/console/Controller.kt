package com.bismanautomations.treadlink.console

import android.content.Context

/**
 * Carries out a [Command] on the console. Treadmill controls become calibrated
 * taps on the treadmill's own screen (so its software keeps control of the motor);
 * tablet controls become shell lines. Everything runs through [ShizukuShell].
 */
class Controller(context: Context, private val settings: Settings) {
    private val appContext = context.applicationContext

    enum class Result { DONE, NOT_CALIBRATED, NO_SHIZUKU, FAILED }

    fun execute(command: Command): Result {
        if (!ShizukuShell.isReady()) return Result.NO_SHIZUKU
        return when (command.action.category) {
            ControlAction.Category.TABLET -> {
                val line = ShellCommands.tabletCommand(command.action, command.value, settings.treadmillPackage)
                    ?: return Result.FAILED
                if (ShizukuShell.run(appContext, line)) Result.DONE else Result.FAILED
            }
            ControlAction.Category.TREADMILL -> {
                val target = settings.tapTarget(command.action) ?: return Result.NOT_CALIBRATED
                var allOk = true
                repeat(command.count) { i ->
                    if (!ShizukuShell.run(appContext, ShellCommands.tap(target.x, target.y))) allOk = false
                    if (i < command.count - 1) Thread.sleep(TAP_GAP_MS)
                }
                if (allOk) Result.DONE else Result.FAILED
            }
        }
    }

    private companion object {
        // A short gap between repeated presses so the treadmill UI registers each one.
        const val TAP_GAP_MS = 150L
    }
}
