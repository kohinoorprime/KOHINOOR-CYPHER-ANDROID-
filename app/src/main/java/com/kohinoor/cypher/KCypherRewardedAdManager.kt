package com.kohinoor.cypher

import android.app.Activity
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewarded.ServerSideVerificationOptions

/**
 * Rewarded-ad presentation only. Entitlements are granted exclusively by the
 * server after Google SSV verification; the SDK callback is informational.
 *
 * This PR intentionally uses Google's official test rewarded unit only.
 */
class KCypherRewardedAdManager(
    private val statusCallback: (requestId: String, status: String) -> Unit
) {
    companion object {
        const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

        private val UUID_PATTERN = Regex(
            "^[a-f0-9]{8}-[a-f0-9]{4}-[1-8][a-f0-9]{3}-[89ab][a-f0-9]{3}-[a-f0-9]{12}$",
            RegexOption.IGNORE_CASE
        )
    }

    @Volatile private var consentAllowsAds = false
    @Volatile private var sdkReady = false
    private var isLoading = false
    private var isShowing = false
    private var activeRequestId: String? = null
    private var rewardedAd: RewardedAd? = null

    fun onConsentReady(canRequestAds: Boolean) {
        consentAllowsAds = canRequestAds
        if (!canRequestAds) {
            rewardedAd = null
            activeRequestId = null
            isLoading = false
            isShowing = false
        }
    }

    fun onMobileAdsInitialized() {
        sdkReady = true
    }

    val isAvailable: Boolean
        get() = consentAllowsAds && sdkReady

    fun show(
        activity: Activity,
        adUnitId: String,
        userId: String,
        customData: String,
        requestId: String
    ) {
        if (!consentAllowsAds || !sdkReady) {
            emitStatus(requestId, "not_ready")
            return
        }
        if (adUnitId != TEST_REWARDED_AD_UNIT_ID) {
            // Production units must not be requested by this test-only build.
            emitStatus(requestId, "not_allowed")
            return
        }
        if (!UUID_PATTERN.matches(userId) ||
            !UUID_PATTERN.matches(customData) ||
            !UUID_PATTERN.matches(requestId)
        ) {
            emitStatus(requestId, "invalid_request")
            return
        }
        if (activity.isFinishing || activity.isDestroyed || isLoading || isShowing) {
            emitStatus(requestId, "busy")
            return
        }

        activeRequestId = requestId
        isLoading = true
        rewardedAd = null
        emitStatus(requestId, "loading")

        RewardedAd.load(
            activity,
            TEST_REWARDED_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    isLoading = false
                    if (activeRequestId != requestId ||
                        !consentAllowsAds ||
                        activity.isFinishing ||
                        activity.isDestroyed
                    ) {
                        activeRequestId = null
                        return
                    }

                    val verificationOptions = ServerSideVerificationOptions.Builder()
                        .setUserId(userId)
                        .setCustomData(customData)
                        .build()
                    ad.setServerSideVerificationOptions(verificationOptions)

                    var clientReportedEarned = false
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdShowedFullScreenContent() {
                            isShowing = true
                            emitStatus(requestId, "shown")
                        }

                        override fun onAdDismissedFullScreenContent() {
                            isShowing = false
                            rewardedAd = null
                            activeRequestId = null
                            emitStatus(requestId, if (clientReportedEarned) "earned_closed" else "closed")
                        }

                        override fun onAdFailedToShowFullScreenContent(error: AdError) {
                            isShowing = false
                            rewardedAd = null
                            activeRequestId = null
                            emitStatus(requestId, "failed")
                        }
                    }

                    rewardedAd = ad
                    ad.show(activity) {
                        clientReportedEarned = true
                        // This is only a client-side display event. It never
                        // grants access; the Web app waits for signed SSV state.
                        emitStatus(requestId, "client_earned")
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoading = false
                    rewardedAd = null
                    if (activeRequestId == requestId) activeRequestId = null
                    emitStatus(requestId, "failed")
                }
            }
        )
    }

    fun cancel(requestId: String) {
        if (activeRequestId != requestId || isShowing) return
        activeRequestId = null
        isLoading = false
        rewardedAd = null
    }

    fun destroy() {
        rewardedAd = null
        activeRequestId = null
        isLoading = false
        isShowing = false
        consentAllowsAds = false
        sdkReady = false
    }

    private fun emitStatus(requestId: String, status: String) {
        statusCallback.invoke(requestId, status)
    }
}
