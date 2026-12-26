package com.jmdsparv.jmdalgo

import android.content.Context
import android.content.SharedPreferences

class AppPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("jmd_algo_prefs", Context.MODE_PRIVATE)

    var savedUrl: String
        get() = prefs.getString(KEY_SAVED_URL, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_SAVED_URL, value.trim()).apply()

    var notifEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIF_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_NOTIF_ENABLED, value).apply()

    var targetPackage: String
        get() = prefs.getString(KEY_TARGET_PACKAGE, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_TARGET_PACKAGE, value.trim()).apply()

    var forwardUrl: String
        get() = prefs.getString(KEY_FORWARD_URL, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_FORWARD_URL, value.trim()).apply()

    companion object {
        private const val KEY_SAVED_URL = "saved_url"
        private const val KEY_NOTIF_ENABLED = "notif_enabled"
        private const val KEY_TARGET_PACKAGE = "target_package"
        private const val KEY_FORWARD_URL = "forward_url"
    }
}
