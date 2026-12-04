package com.bismanautomations.treadlink.console

/**
 * The safety rules for the on-console control panel. Someone is standing on the
 * machine and using the panel in front of them, so this is lighter than a remote
 * policy would be, but it still guards the dangerous cases.
 *
 * - **Stop and pause are always allowed.**
 * - **Start requires an explicit confirm** in the UI (handled by the overlay); the
 *   belt never starts on a single stray tap.
 * - **Speed and incline only do something while the belt is moving.** If it's
 *   stopped, they're refused so a tap can't creep the belt before the user has
 *   started it.
 *
 * Pure logic, no state, so it can be unit tested.
 */
object ControlPolicy {
    /** Speed at or below this (km/h) counts as stopped. */
    const val MOVING_THRESHOLD_KPH = 0.1

    enum class Decision { ALLOW, NEEDS_CONFIRM, REFUSE_BELT_STOPPED }

    fun decide(action: ControlAction, beltSpeedKph: Double?): Decision {
        val moving = (beltSpeedKph ?: 0.0) > MOVING_THRESHOLD_KPH
        return when (action) {
            ControlAction.STOP,
            ControlAction.PAUSE,
            -> Decision.ALLOW

            ControlAction.START -> Decision.NEEDS_CONFIRM

            ControlAction.SPEED_UP,
            ControlAction.SPEED_DOWN,
            ControlAction.INCLINE_UP,
            ControlAction.INCLINE_DOWN,
            -> if (moving) Decision.ALLOW else Decision.REFUSE_BELT_STOPPED

            // Tablet controls: nothing to do with the belt.
            ControlAction.SCREEN_ON,
            ControlAction.SCREEN_OFF,
            ControlAction.BRIGHTNESS,
            ControlAction.VOLUME_UP,
            ControlAction.VOLUME_DOWN,
            ControlAction.VOLUME_MUTE,
            ControlAction.LAUNCH_TREADMILL,
            ControlAction.HOME,
            -> Decision.ALLOW
        }
    }
}
