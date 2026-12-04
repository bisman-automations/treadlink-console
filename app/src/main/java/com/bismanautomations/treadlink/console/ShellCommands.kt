package com.bismanautomations.treadlink.console

/**
 * Builds the shell lines the console runs (through Shizuku, as the shell user) for
 * tablet controls and for calibrated taps on the treadmill's own screen.
 *
 * All of these are standard `input` / `settings` commands available since old
 * Android releases; the console runs Android 7, so nothing here needs a newer API.
 * Pure strings, so they can be unit tested.
 */
object ShellCommands {
    // Android key codes (stable since API 21 or earlier).
    private const val KEYCODE_HOME = 3
    private const val KEYCODE_VOLUME_UP = 24
    private const val KEYCODE_VOLUME_DOWN = 25
    private const val KEYCODE_SLEEP = 223
    private const val KEYCODE_WAKEUP = 224
    private const val KEYCODE_VOLUME_MUTE = 164

    const val MIN_BRIGHTNESS = 0
    const val MAX_BRIGHTNESS = 255

    /** Tap a point, for pressing the treadmill's own on-screen controls. */
    fun tap(x: Int, y: Int): String = "input tap $x $y"

    /** Grab the current screen to a PNG, for calibration. */
    fun screencap(path: String): String = "screencap -p ${shellArg(path)}"

    /** The shell line for a tablet action, or null if the action isn't a tablet one. */
    fun tabletCommand(action: ControlAction, value: Int?, treadmillPackage: String): String? = when (action) {
        ControlAction.SCREEN_ON -> keyevent(KEYCODE_WAKEUP)
        ControlAction.SCREEN_OFF -> keyevent(KEYCODE_SLEEP)
        ControlAction.VOLUME_UP -> keyevent(KEYCODE_VOLUME_UP)
        ControlAction.VOLUME_DOWN -> keyevent(KEYCODE_VOLUME_DOWN)
        ControlAction.VOLUME_MUTE -> keyevent(KEYCODE_VOLUME_MUTE)
        ControlAction.HOME -> keyevent(KEYCODE_HOME)
        ControlAction.BRIGHTNESS -> {
            val level = (value ?: MAX_BRIGHTNESS).coerceIn(MIN_BRIGHTNESS, MAX_BRIGHTNESS)
            // Turn off auto-brightness first, or the value won't stick.
            "settings put system screen_brightness_mode 0; settings put system screen_brightness $level"
        }
        ControlAction.LAUNCH_TREADMILL ->
            "monkey -p ${shellArg(treadmillPackage)} -c android.intent.category.LAUNCHER 1"
        else -> null
    }

    private fun keyevent(code: Int): String = "input keyevent $code"

    /** Single-quote an argument for sh, so a package name can't inject anything. */
    private fun shellArg(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}
