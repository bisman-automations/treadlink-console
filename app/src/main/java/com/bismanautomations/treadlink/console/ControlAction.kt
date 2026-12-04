package com.bismanautomations.treadlink.console

/**
 * Something Home Assistant can ask the console to do. Two kinds:
 *
 * - [Category.TREADMILL] presses one of the treadmill's own on-screen controls
 *   (through a calibrated tap, see [Controller]), so the treadmill's own software
 *   still runs the motor and keeps every safety limit and stop. The console never
 *   drives the motor itself.
 * - [Category.TABLET] controls the Android console itself (screen, brightness,
 *   volume, which app is showing). Nothing to do with the belt.
 *
 * The wire name is what the command channel sends; keep it stable, it is part of
 * the contract with ha-treadmill-mgmt.
 */
enum class ControlAction(val wire: String, val category: Category) {
    // Treadmill controls (calibrated taps on the treadmill's own screen).
    STOP("stop", Category.TREADMILL),
    START("start", Category.TREADMILL),
    PAUSE("pause", Category.TREADMILL),
    SPEED_UP("speed_up", Category.TREADMILL),
    SPEED_DOWN("speed_down", Category.TREADMILL),
    INCLINE_UP("incline_up", Category.TREADMILL),
    INCLINE_DOWN("incline_down", Category.TREADMILL),

    // Console tablet controls (shell, no treadmill involvement).
    SCREEN_ON("screen_on", Category.TABLET),
    SCREEN_OFF("screen_off", Category.TABLET),
    BRIGHTNESS("brightness", Category.TABLET),
    VOLUME_UP("volume_up", Category.TABLET),
    VOLUME_DOWN("volume_down", Category.TABLET),
    VOLUME_MUTE("volume_mute", Category.TABLET),
    LAUNCH_TREADMILL("launch_treadmill", Category.TABLET),
    HOME("home", Category.TABLET);

    enum class Category { TREADMILL, TABLET }

    companion object {
        private val byWire = entries.associateBy { it.wire }

        fun fromWire(wire: String): ControlAction? = byWire[wire]
    }
}

/** A parsed command: what to do, how many times, and an optional value (brightness 0-255). */
data class Command(val action: ControlAction, val count: Int = 1, val value: Int? = null)
