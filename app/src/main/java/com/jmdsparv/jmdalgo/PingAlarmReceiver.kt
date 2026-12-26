package com.jmdsparv.jmdalgo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class PingAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = AppPrefs(context)
        if (!prefs.notifEnabled) return
        val forwardUrl = prefs.forwardUrl.trim()
        if (forwardUrl.isEmpty()) return

        PingDispatcher.sendDefaultTestingPing(forwardUrl)
    }
}
