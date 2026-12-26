package com.jmdsparv.jmdalgo

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class JmdNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val item = sbn ?: return
        val prefs = AppPrefs(this)

        if (!prefs.notifEnabled) return
        val targetPackage = prefs.targetPackage.trim()
        val forwardUrl = prefs.forwardUrl.trim()

        if (targetPackage.isEmpty() || forwardUrl.isEmpty()) return
        if (item.packageName != targetPackage) return

        val extras = item.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

        PingDispatcher.dispatchAsync(forwardUrl, title, text)
    }
}
