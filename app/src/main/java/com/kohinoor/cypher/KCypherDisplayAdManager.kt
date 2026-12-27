package com.kohinoor.cypher

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * Consent-gated display ads. Interstitials are only considered at an explicit
 * navigation transition and are frequency-capped. If no ad is ready, navigation
 * proceeds immediately without blocking the user.
 */
class KCypherDisplayAdManager(
    private val activity: Activity,
    private val bannerContainer: FrameLayout,
    private val onBannerHeightChanged: (Int) -> Unit
) {
    companion object {
        private const val PREFS = "kcypher_display_ads"
        private const val LAST_INTERSTITIAL = "last_interstitial_at"
        private const val INTERSTITIAL_INTERVAL_MS = 10L * 60L * 1000L
    }

    private val appContext: Context = activity.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private var consentAllowsAds = false
    private var sdkReady = false
    private var bannerAd: AdView? = null
    private var interstitialAd: InterstitialAd? = null
    private var bannerLoading = false
    private var interstitialLoading = false
    private var interstitialShowing = false

    init {
        bannerContainer.setBackgroundColor(Color.WHITE)
        bannerContainer.visibility = View.GONE
    }

    fun onConsentReady(canRequestAds: Boolean) {
        consentAllowsAds = canRequestAds
        if (!canRequestAds) {
            destroyBanner()
            interstitialAd = null
            interstitialLoading = false
            return
        }
        loadIfReady()
    }

    fun onMobileAdsInitialized() {
        sdkReady = true
        loadIfReady()
    }

    private fun loadIfReady() {
        if (!consentAllowsAds || !sdkReady || activity.isFinishing || activity.isDestroyed) return
        loadBanner()
        loadInterstitial()
    }

    private fun loadBanner() {
        if (bannerAd != null || bannerLoading || !consentAllowsAds) return
        bannerLoading = true

        val metrics = activity.resources.displayMetrics
        val widthDp = (metrics.widthPixels / metrics.density).toInt().coerceAtLeast(320)
        val adSize = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, widthDp)
        val view = AdView(activity).apply {
            adUnitId = BuildConfig.ADMOB_BANNER_AD_UNIT_ID
            setAdSize(adSize)
            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    bannerLoading = false
                    if (!consentAllowsAds || activity.isFinishing || activity.isDestroyed) {
                        destroyBanner()
                        return
                    }
                    val height = adSize.getHeightInPixels(activity)
                    bannerContainer.removeAllViews()
                    bannerContainer.addView(
                        this@apply,
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            height,
                            Gravity.CENTER
                        )
                    )
                    bannerContainer.layoutParams = (bannerContainer.layoutParams
                        ?: FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            height,
                            Gravity.BOTTOM
                        )).apply { width = FrameLayout.LayoutParams.MATCH_PARENT; this.height = height }
                    bannerContainer.visibility = View.VISIBLE
                    onBannerHeightChanged(height)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    bannerLoading = false
                    bannerContainer.visibility = View.GONE
                    onBannerHeightChanged(0)
                }
            }
        }
        bannerAd = view
        view.loadAd(AdRequest.Builder().build())
    }

    private fun loadInterstitial() {
        if (interstitialAd != null || interstitialLoading || !consentAllowsAds || !sdkReady) return
        interstitialLoading = true
        InterstitialAd.load(
            activity,
            BuildConfig.ADMOB_INTERSTITIAL_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialLoading = false
                    if (!consentAllowsAds || activity.isFinishing || activity.isDestroyed) return
                    interstitialAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialLoading = false
                    interstitialAd = null
                }
            }
        )
    }

    /**
     * Called only for a user-initiated transition to another app page.
     * The destination always opens, whether the ad is ready or not.
     */
    fun showInterstitialBeforeNavigation(destination: String, navigate: (String) -> Unit) {
        val now = System.currentTimeMillis()
        val lastShown = preferences.getLong(LAST_INTERSTITIAL, 0L)
        val ad = interstitialAd
        if (!consentAllowsAds || !sdkReady || ad == null || interstitialShowing ||
            now - lastShown < INTERSTITIAL_INTERVAL_MS ||
            activity.isFinishing || activity.isDestroyed
        ) {
            navigate(destination)
            if (consentAllowsAds && sdkReady) loadInterstitial()
            return
        }

        interstitialAd = null
        interstitialShowing = true
        var navigated = false
        fun continueNavigation() {
            if (navigated) return
            navigated = true
            interstitialShowing = false
            navigate(destination)
            loadInterstitial()
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = continueNavigation()
            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) =
                continueNavigation()
        }
        preferences.edit().putLong(LAST_INTERSTITIAL, now).apply()
        try {
            ad.show(activity)
        } catch (_: Exception) {
            continueNavigation()
        }
    }

    private fun destroyBanner() {
        val old = bannerAd
        bannerAd = null
        bannerLoading = false
        bannerContainer.removeAllViews()
        old?.destroy()
        bannerContainer.visibility = View.GONE
        onBannerHeightChanged(0)
    }

    fun destroy() {
        destroyBanner()
        interstitialAd = null
        interstitialLoading = false
        interstitialShowing = false
        consentAllowsAds = false
        sdkReady = false
    }
}
