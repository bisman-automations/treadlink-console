package com.bismanautomations.treadlink.console

import android.content.Context
import java.util.UUID

/** Where a control's on-screen button is, in screen pixels (from calibration). */
data class TapTarget(val x: Int, val y: Int)

/** What pairing and calibration saved. Stays on the console only. */
class Settings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("treadlink", Context.MODE_PRIVATE)

    /** A random ID for this install, so Home Assistant can tell consoles apart. */
    val consoleId: String
        get() = prefs.getString(KEY_CONSOLE_ID, null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString(KEY_CONSOLE_ID, it).apply()
        }

    var name: String
        get() = prefs.getString(KEY_NAME, null) ?: "Treadmill"
        set(value) = prefs.edit().putString(KEY_NAME, value).apply()

    val baseUrl: String? get() = prefs.getString(KEY_BASE_URL, null)
    val webhookId: String? get() = prefs.getString(KEY_WEBHOOK_ID, null)
    val isPaired: Boolean get() = baseUrl != null && webhookId != null

    fun savePairing(baseUrl: String, webhookId: String) {
        prefs.edit().putString(KEY_BASE_URL, baseUrl).putString(KEY_WEBHOOK_ID, webhookId).apply()
    }

    fun forgetPairing() {
        prefs.edit().remove(KEY_BASE_URL).remove(KEY_WEBHOOK_ID).apply()
    }

    // --- Control overlay (opt-in; off by default) ---

    /** Whether the floating control panel is shown over the treadmill's screen. */
    var overlayEnabled: Boolean
        get() = prefs.getBoolean(KEY_OVERLAY_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_OVERLAY_ENABLED, value).apply()

    /** The treadmill's own app, launched by the "launch treadmill" control. */
    var treadmillPackage: String
        get() = prefs.getString(KEY_TREADMILL_PACKAGE, DEFAULT_TREADMILL_PACKAGE) ?: DEFAULT_TREADMILL_PACKAGE
        set(value) = prefs.edit().putString(KEY_TREADMILL_PACKAGE, value).apply()

    fun tapTarget(action: ControlAction): TapTarget? {
        val raw = prefs.getString(tapKey(action), null) ?: return null
        val (x, y) = raw.split(",").takeIf { it.size == 2 } ?: return null
        val px = x.toIntOrNull() ?: return null
        val py = y.toIntOrNull() ?: return null
        return TapTarget(px, py)
    }

    fun saveTapTarget(action: ControlAction, target: TapTarget) {
        prefs.edit().putString(tapKey(action), "${target.x},${target.y}").apply()
    }

    fun clearTapTargets() {
        prefs.edit().apply {
            CALIBRATABLE.forEach { remove(tapKey(it)) }
        }.apply()
    }

    /** True once at least stop and the speed controls have been calibrated. */
    val isCalibrated: Boolean
        get() = REQUIRED_TARGETS.all { tapTarget(it) != null }

    private fun tapKey(action: ControlAction) = "tap_${action.wire}"

    companion object {
        const val DEFAULT_TREADMILL_PACKAGE = "com.ifit.rivendell"

        /** Treadmill controls that calibration can record. */
        val CALIBRATABLE: List<ControlAction> = ControlAction.entries
            .filter { it.category == ControlAction.Category.TREADMILL }

        /** The minimum set of controls before control is useful. */
        val REQUIRED_TARGETS = listOf(
            ControlAction.STOP,
            ControlAction.SPEED_UP,
            ControlAction.SPEED_DOWN,
        )

        private const val KEY_CONSOLE_ID = "console_id"
        private const val KEY_NAME = "name"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_WEBHOOK_ID = "webhook_id"
        private const val KEY_OVERLAY_ENABLED = "overlay_enabled"
        private const val KEY_TREADMILL_PACKAGE = "treadmill_package"
    }
}
