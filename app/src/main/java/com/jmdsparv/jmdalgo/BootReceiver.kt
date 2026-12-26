package com.jmdsparv.jmdalgo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            val prefs = AppPrefs(context)
            if (prefs.notifEnabled && prefs.forwardUrl.isNotBlank()) {
                PingDispatcher.scheduleRepeatingPing(context)
            }
        }
    }
}
