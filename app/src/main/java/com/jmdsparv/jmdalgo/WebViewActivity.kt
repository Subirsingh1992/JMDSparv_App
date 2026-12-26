package com.jmdsparv.jmdalgo

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.jmdsparv.jmdalgo.databinding.ActivityWebviewBinding

class WebViewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWebviewBinding
    private val webViews = ArrayDeque<WebView>()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        binding = ActivityWebviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupSystemBars()
        setupInsets()

        val targetUrl = intent.getStringExtra(EXTRA_URL)
            ?.takeIf { it.isNotBlank() }
            ?: AppPrefs(this).savedUrl

        val primaryWebView = createConfiguredWebView(isPrimary = true)
        binding.webContainer.addView(
            primaryWebView,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        webViews.addLast(primaryWebView)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val current = webViews.lastOrNull()
                if (current != null && current.canGoBack()) {
                    current.goBack()
                } else if (webViews.size > 1) {
                    val popup = webViews.removeLast()
                    binding.webContainer.removeView(popup)
                    popup.destroy()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        if (targetUrl.isNotBlank()) {
            showLoader()
            primaryWebView.loadUrl(targetUrl)
        } else {
            hideLoader()
        }
    }

    private fun setupSystemBars() {
        val statusColor = Color.rgb(248, 249, 250) // #F8F9FA
        val navColor = Color.WHITE // #FFFFFF

        @Suppress("DEPRECATION")
        window.statusBarColor = statusColor
        @Suppress("DEPRECATION")
        window.navigationBarColor = navColor

        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = true
        controller.isAppearanceLightNavigationBars = true
    }

    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.webContainer) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val params = view.layoutParams as ViewGroup.MarginLayoutParams
            params.topMargin = bars.top
            params.bottomMargin = bars.bottom
            params.leftMargin = bars.left
            params.rightMargin = bars.right
            view.layoutParams = params
            insets
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(isPrimary: Boolean): WebView {
        return WebView(this).apply {
            settings.apply {
                javaScriptEnabled = true
                javaScriptCanOpenWindowsAutomatically = true
                domStorageEnabled = true
                databaseEnabled = true
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportMultipleWindows(true)
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                cacheMode = WebSettings.LOAD_DEFAULT
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = true
                allowContentAccess = true
            }

            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(this, true)

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    return false
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    if (isPrimary) showLoader()
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    if (isPrimary) hideLoader()
                    CookieManager.getInstance().flush()
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    if (isPrimary) {
                        if (newProgress >= 100) {
                            hideLoader()
                        } else if (binding.loaderOverlay.visibility != View.VISIBLE) {
                            showLoader()
                        }
                    }
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?
                ): Boolean {
                    val popupWebView = createConfiguredWebView(isPrimary = false)
                    binding.webContainer.addView(
                        popupWebView,
                        ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    )
                    webViews.addLast(popupWebView)

                    val transport = resultMsg?.obj as? WebView.WebViewTransport
                    transport?.webView = popupWebView
                    resultMsg?.sendToTarget()
                    return true
                }

                override fun onCloseWindow(window: WebView?) {
                    val target = window ?: return
                    if (webViews.size > 1 && webViews.lastOrNull() === target) {
                        webViews.removeLast()
                        binding.webContainer.removeView(target)
                        target.destroy()
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_YES
            }
        }
    }

    private fun showLoader() {
        binding.loaderOverlay.visibility = View.VISIBLE
    }

    private fun hideLoader() {
        binding.loaderOverlay.visibility = View.GONE
    }

    override fun onDestroy() {
        while (webViews.isNotEmpty()) {
            val wv = webViews.removeLast()
            wv.destroy()
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "extra_url"
    }
}
