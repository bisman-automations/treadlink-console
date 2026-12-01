package com.bismanautomations.treadlink.console

import android.content.Context
import java.util.UUID

/** What pairing saved. Stays on the console only. */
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

    private companion object {
        const val KEY_CONSOLE_ID = "console_id"
        const val KEY_NAME = "name"
        const val KEY_BASE_URL = "base_url"
        const val KEY_WEBHOOK_ID = "webhook_id"
    }
}
