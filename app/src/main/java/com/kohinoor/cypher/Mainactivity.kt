package com.kohinoor.cypher

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.JavascriptInterface
import android.webkit.WebViewClient
import android.webkit.ValueCallback
import org.json.JSONObject
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.ComposeView
import com.kohinoor.cypher.nativeui.NativeHomeScreen
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : ComponentActivity() {

    private lateinit var webView: WebView
    private lateinit var appUpdater: AppUpdater
    private lateinit var consentManager: KCypherConsentManager
    private lateinit var appOpenAdManager: KCypherAppOpenAdManager
    private lateinit var rewardedAdManager: KCypherRewardedAdManager
    private lateinit var displayAdManager: KCypherDisplayAdManager
    private lateinit var bannerContainer: FrameLayout
    private lateinit var nativeHomeView: ComposeView
    private var isNativeHomeVisible = false
    private var returnToNativeAfterWeb = false
    private var pendingNativeSection: String? = null
    private var bannerHeightPx = 0
    private var isActivityResumed = false
    private var pendingFileChooserCallback: ValueCallback<Array<Uri>>? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result is handled by Android; users can change it in Settings. */ }

    // Delegate WebView uploads to Android's system document picker.
    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = pendingFileChooserCallback ?: return@registerForActivityResult
        pendingFileChooserCallback = null
        callback.onReceiveValue(
            WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        )
    }

    companion object {
        private const val HOME_HOST = "kohinoorprime.github.io"
        private const val HOME_URL = "https://kohinoorprime.github.io/K-CYPHER-/"
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createNotificationChannel()
        requestNotificationPermissionIfNeeded()
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            getSharedPreferences("kcypher_push", MODE_PRIVATE)
                .edit().putString("fcm_token", token).apply()
            deliverFcmTokenToWebView()
        }

        webView = WebView(this).apply {
            settings.apply {
                // JavaScript and DOM storage are required by the existing dashboard.
                javaScriptEnabled = true
                domStorageEnabled = true
                loadsImagesAutomatically = true
                // The muted K-CYPHER intro video must autoplay before the sign-in button appears.
                mediaPlaybackRequiresUserGesture = false

                // Keep the remote page isolated from local files and insecure content.
                allowFileAccess = false
                allowContentAccess = false
                allowFileAccessFromFileURLs = false
                allowUniversalAccessFromFileURLs = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                // Always fetch the live dashboard styles/scripts instead of retaining stale WebView cache.
                cacheMode = WebSettings.LOAD_NO_CACHE

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    safeBrowsingEnabled = true
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    view: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    if (filePathCallback == null || fileChooserParams == null) return false

                    pendingFileChooserCallback?.onReceiveValue(null)
                    pendingFileChooserCallback = filePathCallback

                    return try {
                        fileChooserLauncher.launch(fileChooserParams.createIntent())
                        true
                    } catch (_: ActivityNotFoundException) {
                        pendingFileChooserCallback?.onReceiveValue(null)
                        pendingFileChooserCallback = null
                        false
                    }
                }
            }
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    super.onPageFinished(view, url)
                    if (url.startsWith(HOME_URL)) {
                        deliverFcmTokenToWebView()
                        val savedLightMode = getSharedPreferences("kcypher_appearance", MODE_PRIVATE)
                            .getBoolean("light_mode", false)
                        syncWebAppearance(savedLightMode)
                        val path = Uri.parse(url).path.orEmpty()
                        val isHomeDocument = path == "/K-CYPHER-/" ||
                            path.equals("/K-CYPHER-/index.html", ignoreCase = true)
                        if (isHomeDocument && pendingNativeSection != null) {
                            val section = pendingNativeSection
                            pendingNativeSection = null
                            // Community and Profile are authenticated dashboard modules.
                            // Keep the WebView visible so the existing Supabase session,
                            // realtime feeds and RLS-protected operations remain in control.
                            showWebDashboard()
                            if (section != null) dispatchNativeWebSection(section)
                        } else if (returnToNativeAfterWeb && isHomeDocument) {
                            returnToNativeAfterWeb = false
                            showNativeDashboard()
                        }
                    }
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    val uri = request.url
                    val isTrustedAppPage =
                        uri.scheme.equals("https", ignoreCase = true) &&
                        uri.host.equals(HOME_HOST, ignoreCase = true)

                    if (isTrustedAppPage) {
                        val isCommunityTransition = uri.path?.endsWith("/community.html", ignoreCase = true) == true
                        if (isCommunityTransition && ::displayAdManager.isInitialized) {
                            displayAdManager.showInterstitialBeforeNavigation(uri.toString()) { destination ->
                                if (!isFinishing && !isDestroyed) view.loadUrl(destination)
                            }
                            return true
                        }
                        return false
                    }

                    // External HTTPS pages (for example, TradingView) open in the browser.
                    if (uri.scheme.equals("https", ignoreCase = true)) {
                        return try {
                            startActivity(Intent(Intent.ACTION_VIEW, uri))
                            true
                        } catch (_: ActivityNotFoundException) {
                            true
                        }
                    }

                    // Block HTTP, file, content, intent and unknown schemes in the WebView.
                    return true
                }

                override fun onReceivedSslError(
                    view: WebView,
                    handler: SslErrorHandler,
                    error: android.net.http.SslError
                ) {
                    // Never bypass certificate errors.
                    handler.cancel()
                }
            }
        }

        // Expose only the narrowly scoped UMP privacy-options action to the trusted dashboard.
        webView.addJavascriptInterface(AndroidPrivacyBridge(), "KCypherPrivacyBridge")
        webView.addJavascriptInterface(AndroidRewardBridge(), "KCypherRewardBridge")
        webView.addJavascriptInterface(AndroidNavigationBridge(), "KCypherNavigationBridge")

        // The WebView homepage owns the shared animated logo + sign-in intro.
        // Keeping one splash implementation prevents the native and web intros overlapping.
        val root = FrameLayout(this)
        root.addView(
            webView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        nativeHomeView = ComposeView(this).apply {
            visibility = View.GONE
            setContent {
                NativeHomeScreen(onSectionSelected = ::onNativeSectionSelected, onThemeChanged = ::onNativeThemeChanged)
            }
        }
        root.addView(
            nativeHomeView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        bannerContainer = FrameLayout(this)
        root.addView(
            bannerContainer,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        )
        setContentView(root)

        displayAdManager = KCypherDisplayAdManager(this, bannerContainer) { height ->
            bannerHeightPx = height
            if (::webView.isInitialized && !isFinishing && !isDestroyed) {
                val quotedHeight = height.toString()
                webView.post {
                    webView.evaluateJavascript(
                        "(function(){var n=document.getElementById('kc-bottom-nav');" +
                            "if(n)n.style.bottom='${quotedHeight}px';" +
                            "document.body.style.paddingBottom='${quotedHeight}px';})();",
                        null
                    )
                }
            }
        }

        // Refresh consent state on every launch and display any required UMP form.
        // The dashboard continues after consent completion or a consent-network error.
        consentManager = KCypherConsentManager(this)
        appOpenAdManager = KCypherAppOpenAdManager(this)
        rewardedAdManager = KCypherRewardedAdManager(::dispatchRewardAdStatus)
        appOpenAdManager.setSdkReadyListener {
            if (::rewardedAdManager.isInitialized) rewardedAdManager.onMobileAdsInitialized()
            if (::displayAdManager.isInitialized) displayAdManager.onMobileAdsInitialized()
        }
        consentManager.gatherConsent(this) { canRequestAds ->
            appOpenAdManager.onConsentReady(canRequestAds)
            rewardedAdManager.onConsentReady(canRequestAds)
            displayAdManager.onConsentReady(canRequestAds)
            if (isActivityResumed) appOpenAdManager.onAppForeground(this)
            if (!isFinishing && !isDestroyed) {
                // Restoring old WebView history can bring back a previous UI version.
                webView.loadUrl(HOME_URL)
            }
        }

        appUpdater = AppUpdater(this)
        appUpdater.start()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (::nativeHomeView.isInitialized && isNativeHomeVisible) {
                    nativeHomeView.visibility = View.GONE
                    webView.visibility = View.VISIBLE
                    isNativeHomeVisible = false
                } else if (returnToNativeAfterWeb && isTrustedAppPage()) {
                    showNativeDashboard()
                } else if (::webView.isInitialized && webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })
    }


    private fun isTrustedAppPage(): Boolean {
        if (!::webView.isInitialized) return false
        val currentUrl = webView.url ?: return false
        val uri = Uri.parse(currentUrl)
        return uri.scheme.equals("https", ignoreCase = true) &&
            uri.host.equals(HOME_HOST, ignoreCase = true) &&
            (uri.path ?: "").startsWith("/K-CYPHER-/")
    }

    private fun showNativeDashboard() {
        if (!isTrustedAppPage() || isFinishing || isDestroyed ||
            !::nativeHomeView.isInitialized
        ) return
        webView.visibility = View.GONE
        nativeHomeView.visibility = View.VISIBLE
        isNativeHomeVisible = true
    }

    private fun showWebDashboard() {
        if (!isTrustedAppPage() || isFinishing || isDestroyed ||
            !::nativeHomeView.isInitialized
        ) return
        nativeHomeView.visibility = View.GONE
        webView.visibility = View.VISIBLE
        isNativeHomeVisible = false
    }

    private fun onNativeThemeChanged(isLight: Boolean) {
        getSharedPreferences("kcypher_appearance", MODE_PRIVATE)
            .edit().putBoolean("light_mode", isLight).apply()
        syncWebAppearance(isLight)
    }

    private fun syncWebAppearance(isLight: Boolean) {
        if (!::webView.isInitialized || !isTrustedAppPage() || isFinishing || isDestroyed) return
        val theme = if (isLight) "light" else "dark"
        val script = """
            (function () {
              try { localStorage.setItem('kc_web_theme', '$theme'); } catch (_) {}
              var root = document.documentElement;
              var isLight = root.getAttribute('data-kc-theme') === 'light';
              var wantLight = '$theme' === 'light';
              if (isLight !== wantLight) {
                var toggle = document.getElementById('kc-theme-toggle');
                if (toggle) toggle.click();
                else if (wantLight) root.setAttribute('data-kc-theme', 'light');
                else root.removeAttribute('data-kc-theme');
              }
            })();
        """.trimIndent()
        webView.evaluateJavascript(script, null)
    }

    private fun onNativeSectionSelected(section: String) {
        when (section) {
            "Home", "Markets" -> showNativeDashboard()
            "Trade" -> showNativeDashboard()
            "Community" -> openNativeWebSection(section)
            "Account" -> openNativeWebSection("Account")
            "K-MIND" -> openNativeWebPage("k-mind.html")
        }
    }

    private fun openNativeWebPage(page: String) {
        if (!isTrustedAppPage() || isFinishing || isDestroyed) return
        showWebDashboard()
        returnToNativeAfterWeb = true
        pendingNativeSection = null
        webView.loadUrl(HOME_URL + page)
    }

    private fun openNativeWebSection(section: String) {
        if (!isTrustedAppPage() || isFinishing || isDestroyed) return
        showWebDashboard()
        returnToNativeAfterWeb = true
        when (section) {
            "Community" -> {
                pendingNativeSection = "Community"
                webView.loadUrl(HOME_URL)
            }
            "Trade", "Profile", "Account" -> {
                val path = Uri.parse(webView.url ?: HOME_URL).path.orEmpty()
                val onHomePage = path == "/K-CYPHER-/" ||
                    path.equals("/K-CYPHER-/index.html", ignoreCase = true)
                if (onHomePage) {
                    dispatchNativeWebSection(section)
                } else {
                    pendingNativeSection = section
                    webView.loadUrl(HOME_URL)
                }
            }
        }
    }

    private fun dispatchNativeWebSection(section: String) {
        if (!isTrustedAppPage() || isFinishing || isDestroyed) return
        val selector = when (section) {
            "Trade" -> "[data-kc=\"studio\"]"
            "Profile", "Account" -> "[data-kc=\"acc\"]"
            "Community" -> "#kc-community-open"
            else -> return
        }
        val script = "(function(){var b=document.querySelector(" +
            JSONObject.quote(selector) +
            ");if(b)b.click();})();"
        webView.evaluateJavascript(script, null)
    }

    private inner class AndroidNavigationBridge {
        @JavascriptInterface
        fun showNativeHome() {
            runOnUiThread {
                if (!isTrustedAppPage() || isFinishing || isDestroyed) return@runOnUiThread
                // Never replace the logo intro before its animation has finished.
                webView.evaluateJavascript(
                    "(!document.getElementById('kc-launch-splash'))",
                    ValueCallback { result ->
                        if (result == "true" && isTrustedAppPage() &&
                            !isFinishing && !isDestroyed
                        ) {
                            showNativeDashboard()
                        }
                    }
                )
            }
        }

        @JavascriptInterface
        fun showSignIn() {
            runOnUiThread {
                if (!isTrustedAppPage() || isFinishing || isDestroyed ||
                    !::nativeHomeView.isInitialized
                ) return@runOnUiThread
                returnToNativeAfterWeb = false
                showWebDashboard()
                webView.evaluateJavascript(
                    "(function(){var b=document.querySelector('[data-kc=\"acc\"]');if(b)b.click();})();",
                    null
                )
            }
        }
    }

    private inner class AndroidPrivacyBridge {
        @JavascriptInterface
        fun isPrivacyOptionsRequired(): Boolean =
            ::consentManager.isInitialized && consentManager.isPrivacyOptionsRequired

        @JavascriptInterface
        fun openPrivacyOptions() {
            runOnUiThread {
                if (isFinishing || isDestroyed || !::consentManager.isInitialized) return@runOnUiThread
                if (consentManager.isPrivacyOptionsRequired) {
                    consentManager.showPrivacyOptionsForm(this@MainActivity) {
                        val canRequestAds = consentManager.canRequestAds()
                        // A privacy-options change can move consent from denied to allowed,
                        // so refresh both ad managers rather than waiting for a process restart.
                        appOpenAdManager.onConsentReady(canRequestAds)
                        rewardedAdManager.onConsentReady(canRequestAds)
                        displayAdManager.onConsentReady(canRequestAds)
                        webView.evaluateJavascript(
                            "window.KCypherPrivacyOptions && window.KCypherPrivacyOptions.refresh();" +
                                "window.KCypherRewardUnlock && window.KCypherRewardUnlock.refresh();",
                            null
                        )
                    }
                }
            }
        }
    }

    private inner class AndroidRewardBridge {
        @JavascriptInterface
        fun isRewardedAdAvailable(): Boolean =
            ::rewardedAdManager.isInitialized &&
                rewardedAdManager.isAvailable &&
                !isFinishing &&
                !isDestroyed

        @JavascriptInterface
        fun cancelRewardedAd(requestId: String) {
            runOnUiThread {
                if (::rewardedAdManager.isInitialized) rewardedAdManager.cancel(requestId)
            }
        }

        @JavascriptInterface
        fun showRewardedAd(adUnitId: String, userId: String, customData: String, requestId: String) {
            runOnUiThread {
                if (isFinishing || isDestroyed || !::rewardedAdManager.isInitialized) {
                    dispatchRewardAdStatus(requestId, "not_ready")
                    return@runOnUiThread
                }
                rewardedAdManager.show(
                    this@MainActivity,
                    adUnitId,
                    userId,
                    customData,
                    requestId
                )
            }
        }
    }

    private fun dispatchRewardAdStatus(requestId: String, status: String) {
        if (!::webView.isInitialized || isFinishing || isDestroyed) return
        val payload = JSONObject()
            .put("requestId", requestId)
            .put("status", status)
            .toString()
        val quotedPayload = JSONObject.quote(payload)
        webView.post {
            if (!isFinishing && !isDestroyed) {
                webView.evaluateJavascript(
                    "(function(){var detail=JSON.parse($quotedPayload);" +
                        "window.dispatchEvent(new CustomEvent('kcypher:reward-ad-status',{detail:detail}));})();",
                    null
                )
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                KCypherMessagingService.CHANNEL_ID,
                "K-CYPHER Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Trading and community notifications" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun deliverFcmTokenToWebView() {
        if (!::webView.isInitialized) return
        val token = getSharedPreferences("kcypher_push", MODE_PRIVATE)
            .getString("fcm_token", null) ?: return
        val quotedToken = JSONObject.quote(token)
        val script = """
            (function () {
              var token = $quotedToken;
              var attempts = 0;
              var timer = setInterval(function () {
                if (window.KCypherPush && typeof window.KCypherPush.syncNativeToken === "function") {
                  clearInterval(timer);
                  window.KCypherPush.syncNativeToken(token).catch(function (error) {
                    console.warn("K-CYPHER Android push token sync failed:", error);
                  });
                } else if (++attempts >= 40) {
                  clearInterval(timer);
                }
              }, 250);
            })();
        """.trimIndent()
        webView.evaluateJavascript(script, null)
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        if (::appOpenAdManager.isInitialized) appOpenAdManager.onAppForeground(this)
        if (::appUpdater.isInitialized) appUpdater.onResume()
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            getSharedPreferences("kcypher_push", MODE_PRIVATE)
                .edit().putString("fcm_token", token).apply()
            deliverFcmTokenToWebView()
        }
    }

    override fun onPause() {
        isActivityResumed = false
        if (::appOpenAdManager.isInitialized) appOpenAdManager.onAppBackground()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (::webView.isInitialized) webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        pendingFileChooserCallback?.onReceiveValue(null)
        pendingFileChooserCallback = null
        if (::appUpdater.isInitialized) appUpdater.destroy()
        if (::rewardedAdManager.isInitialized) rewardedAdManager.destroy()
        if (::displayAdManager.isInitialized) displayAdManager.destroy()
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.removeAllViews()
            webView.destroy()
        }
        super.onDestroy()
    }
}
