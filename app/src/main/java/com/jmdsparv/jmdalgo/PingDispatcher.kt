package com.jmdsparv.jmdalgo

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

object PingDispatcher {
    private const val PING_REQUEST_CODE = 9015
    private const val INTERVAL_15_MIN_MS = 15L * 60L * 1000L
    private val executor = Executors.newCachedThreadPool()

    fun dispatchAsync(baseUrl: String, title: String, text: String) {
        val cleanBase = baseUrl.trim()
        if (cleanBase.isEmpty()) return

        executor.execute {
            try {
                val encodedTitle = URLEncoder.encode(title, "UTF-8")
                val encodedText = URLEncoder.encode(text, "UTF-8")
                val separator = if (cleanBase.contains("?")) "&" else "?"
                val finalUrl = "${cleanBase}${separator}title=$encodedTitle&text=$encodedText"

                val connection = (URL(finalUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                    instanceFollowRedirects = true
                }
                connection.inputStream.use { }
                connection.disconnect()
            } catch (_: Exception) {
                // Ignore transient errors so listener/alarm never crash
            }
        }
    }

    fun sendDefaultTestingPing(forwardUrl: String) {
        dispatchAsync(forwardUrl, "Default", "Testing")
    }

    fun scheduleRepeatingPing(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(context)
        val triggerAt = SystemClock.elapsedRealtime() + INTERVAL_15_MIN_MS

        alarmManager.setInexactRepeating(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            triggerAt,
            INTERVAL_15_MIN_MS,
            pendingIntent
        )
    }

    fun cancelRepeatingPing(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context))
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, PingAlarmReceiver::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, PING_REQUEST_CODE, intent, flags)
    }
}
