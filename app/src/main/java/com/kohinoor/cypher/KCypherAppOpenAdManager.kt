package com.kohinoor.cypher

import android.app.Activity
import android.content.Context
import java.lang.ref.WeakReference
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd

/**
 * Consent-gated App Open ads with a three-hour minimum interval.
 *
 * Uses Google's official test App Open ad unit until a production unit is
 * explicitly configured. No reward or entitlement is granted by this format.
 */
class KCypherAppOpenAdManager(context: Context) {
    companion object {
        private const val PREFS_NAME = "kcypher_app_open_ads"
        private const val LAST_SHOWN_KEY = "last_shown_at"
        private const val AD_INTERVAL_MS = 3L * 60L * 60L * 1000L

        // Google's official Android App Open test ad unit. Replace only when
        // production ad activation and policy checks are explicitly approved.
        private const val TEST_APP_OPEN_AD_UNIT_ID = "ca-app-pub-3940256099942544/9257395921"
    }

    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private var appOpenAd: AppOpenAd? = null
    private var isLoading = false
    private var isShowing = false
    private var isForeground = false
    private var adsConsentGranted = false
    private var sdkInitialized = false
    private var sdkReady = false
    private var currentActivity = WeakReference<Activity>(null)
    private var sdkReadyListener: (() -> Unit)? = null

    fun setSdkReadyListener(listener: () -> Unit) {
        sdkReadyListener = listener
        if (sdkReady) listener()
    }

    fun onConsentReady(canRequestAds: Boolean) {
        adsConsentGranted = canRequestAds
        if (!canRequestAds) {
            // Do not keep a previously loaded ad available after consent is withdrawn.
            appOpenAd = null
            isLoading = false
            return
        }

        if (!sdkInitialized) {
            sdkInitialized = true
            MobileAds.initialize(appContext) {
                sdkReady = true
                sdkReadyListener?.invoke()
                currentActivity.get()?.let { activity ->
                    if (isForeground && !activity.isFinishing && !activity.isDestroyed) {
                        loadAd(activity)
                    }
                }
            }
        } else if (sdkReady) {
            currentActivity.get()?.let { activity ->
                if (isForeground && !activity.isFinishing && !activity.isDestroyed) {
                    loadAd(activity)
                }
            }
        }
    }

    fun onAppForeground(activity: Activity) {
        isForeground = true
        currentActivity = WeakReference(activity)
        if (!adsConsentGranted || !sdkReady || isShowing || !isEligible()) return

        val readyAd = appOpenAd
        if (readyAd != null) {
            showAd(activity, readyAd)
        } else {
            loadAd(activity)
        }
    }

    fun onAppBackground() {
        isForeground = false
        currentActivity.clear()
    }

    private fun isEligible(): Boolean {
        val lastShown = preferences.getLong(LAST_SHOWN_KEY, 0L)
        return System.currentTimeMillis() - lastShown >= AD_INTERVAL_MS
    }

    private fun loadAd(activity: Activity) {
        if (isLoading || !adsConsentGranted || !isEligible()) return
        isLoading = true

        AppOpenAd.load(
            appContext,
            TEST_APP_OPEN_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    isLoading = false
                    // A load may finish after the user withdraws consent. Discard it.
                    if (!adsConsentGranted) {
                        appOpenAd = null
                        return
                    }
                    appOpenAd = ad
                    if (isForeground && !activity.isFinishing && !activity.isDestroyed && isEligible()) {
                        showAd(activity, ad)
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoading = false
                    appOpenAd = null
                }
            }
        )
    }

    private fun showAd(activity: Activity, ad: AppOpenAd) {
        if (isShowing || !isForeground || !adsConsentGranted || !isEligible()) return

        isShowing = true
        appOpenAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                finishShowing()
            }

            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                finishShowing()
            }
        }

        preferences.edit().putLong(LAST_SHOWN_KEY, System.currentTimeMillis()).apply()
        ad.show(activity)
    }

    private fun finishShowing() {
        isShowing = false
    }
}
