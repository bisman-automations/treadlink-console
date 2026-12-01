package com.bismanautomations.treadlink.console

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Starts sending again when the console boots or the app is updated. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED ->
                if (Settings(context).isPaired) TreadLinkService.start(context)
        }
    }
}
