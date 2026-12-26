package com.jmdsparv.jmdalgo

import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import android.os.Bundle
import android.provider.Settings
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.graphics.Typeface
import android.view.View
import android.webkit.URLUtil
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.jmdsparv.jmdalgo.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: AppPrefs

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        prefs = AppPrefs(this)
        if (prefs.savedUrl.isNotBlank()) {
            openWebView(prefs.savedUrl)
            finish()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootContainer) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        styleCompanyTexts()

        binding.cbNotifForwarding.isChecked = false
        binding.groupNotifInputs.visibility = View.GONE

        binding.cbNotifForwarding.setOnCheckedChangeListener { _, isChecked ->
            binding.groupNotifInputs.visibility = if (isChecked) View.VISIBLE else View.GONE
            if (isChecked && !isNotificationListenerEnabled()) {
                Toast.makeText(
                    this,
                    getString(R.string.enable_notification_access_hint),
                    Toast.LENGTH_LONG
                ).show()
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        }

        binding.btnGo.setOnClickListener {
            val rawUrl = binding.etWebsiteUrl.text?.toString()?.trim().orEmpty()
            val normalizedUrl = normalizeUrl(rawUrl)

            if (normalizedUrl.isEmpty() || !URLUtil.isNetworkUrl(normalizedUrl)) {
                binding.etWebsiteUrl.error = getString(R.string.error_invalid_url)
                return@setOnClickListener
            }

            val notifEnabled = binding.cbNotifForwarding.isChecked
            val targetPkg = binding.etTargetPackage.text?.toString()?.trim().orEmpty()
            val forwardUrl = normalizeUrl(binding.etForwardUrl.text?.toString()?.trim().orEmpty())

            if (notifEnabled && forwardUrl.isEmpty()) {
                binding.etForwardUrl.error = getString(R.string.error_forward_url_required)
                return@setOnClickListener
            }

            prefs.savedUrl = normalizedUrl
            prefs.notifEnabled = notifEnabled
            prefs.targetPackage = targetPkg
            prefs.forwardUrl = if (notifEnabled) forwardUrl else ""

            if (notifEnabled && forwardUrl.isNotEmpty()) {
                PingDispatcher.sendDefaultTestingPing(forwardUrl)
                PingDispatcher.scheduleRepeatingPing(this)
            } else {
                PingDispatcher.cancelRepeatingPing(this)
            }

            openWebView(normalizedUrl)
            finish()
        }
    }

    private fun styleCompanyTexts() {
        val fullTitle = "JMD Sparv Technologies"
        val titleSpan = SpannableString(fullTitle)
        val sparvStart = fullTitle.indexOf("Sparv")
        if (sparvStart >= 0) {
            titleSpan.setSpan(
                ForegroundColorSpan(Color.parseColor("#0B2344")),
                0,
                sparvStart,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            titleSpan.setSpan(
                ForegroundColorSpan(Color.parseColor("#0077FF")),
                sparvStart,
                fullTitle.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            titleSpan.setSpan(
                StyleSpan(Typeface.BOLD_ITALIC),
                sparvStart,
                fullTitle.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        binding.tvCompanyName.text = titleSpan

        val footerFull = "Powered by JMD Sparv Technologies"
        val footerSpan = SpannableString(footerFull)
        val jmdStart = footerFull.indexOf("JMD")
        if (jmdStart >= 0) {
            footerSpan.setSpan(
                ForegroundColorSpan(Color.parseColor("#0077FF")),
                jmdStart,
                footerFull.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            footerSpan.setSpan(
                StyleSpan(Typeface.BOLD_ITALIC),
                jmdStart,
                footerFull.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        binding.tvFooter.text = footerSpan

        binding.btnGo.post {
            val w = binding.btnGo.width.toFloat()
            if (w > 0f) {
                binding.btnGo.paint.shader = LinearGradient(
                    0f, 0f, w, 0f,
                    intArrayOf(
                        Color.parseColor("#00A8FF"),
                        Color.parseColor("#0077FF"),
                        Color.parseColor("#0047CC")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                binding.btnGo.invalidate()
            }
        }
    }

    private fun normalizeUrl(input: String): String {
        if (input.isEmpty()) return ""
        return if (input.startsWith("http://") || input.startsWith("https://")) {
            input
        } else {
            "https://$input"
        }
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val enabledListeners = Settings.Secure.getString(
            contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        val component = ComponentName(this, JmdNotificationListener::class.java)
        return enabledListeners.contains(component.flattenToString()) ||
            enabledListeners.contains(component.flattenToShortString())
    }

    private fun openWebView(url: String) {
        val intent = Intent(this, WebViewActivity::class.java).apply {
            putExtra(WebViewActivity.EXTRA_URL, url)
        }
        startActivity(intent)
    }
}
