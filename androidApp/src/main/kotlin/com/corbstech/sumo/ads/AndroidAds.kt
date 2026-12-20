package com.corbstech.sumo.ads

import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import com.corbstech.sumo.BuildConfig
import com.corbstech.sumo.R
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.google.firebase.analytics.FirebaseAnalytics

internal const val TAG = "SumoAds"
internal val bannerUnitId = if (BuildConfig.DEBUG) {
    "ca-app-pub-3940256099942544/9214589741"
} else {
    "ca-app-pub-1684349878228891/7683969340"
}
private val interstitialUnitId = if (BuildConfig.DEBUG) {
    "ca-app-pub-3940256099942544/1033173712"
} else {
    "ca-app-pub-1684349878228891/3936296023"
}

internal class AndroidAds(private val activity: ComponentActivity, private var enabled: Boolean) {
    private val consent = UserMessagingPlatform.getConsentInformation(activity)
    private var initialized = false
    private var initializing = false
    private var destroyed = false
    private var consentInProgress = false
    private var loading = false
    private var generation = 0
    private var interstitial: InterstitialAd? = null
    private var pendingShowResult: ((Boolean) -> Unit)? = null
    private var loadedAt = 0L

    var canLoadAds by mutableStateOf(false)
        private set
    var privacyOptionsRequired by mutableStateOf(false)
        private set

    fun start() {
        consentInProgress = true
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                if (destroyed || activity.isFinishing || activity.isDestroyed) return@requestConsentInfoUpdate
                updatePrivacyOptions()
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.w(TAG, "Consent form: ${error.message}")
                    consentInProgress = false
                    updateConsent(allowUnregulatedAnalytics = error == null)
                }
            },
            { error ->
                Log.w(TAG, "Consent update: ${error.message}")
                consentInProgress = false
                updateConsent()
            },
        )
    }

    fun showPrivacyOptions() {
        if (consentInProgress) return
        consentInProgress = true
        invalidateAds()
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) {
                Log.w(TAG, "Privacy options: ${error.message}")
                Toast.makeText(activity, R.string.privacy_options_error, Toast.LENGTH_LONG).show()
            }
            consentInProgress = false
            updateConsent()
        }
    }

    fun setEnabled(value: Boolean) {
        if (enabled == value) return
        enabled = value
        if (enabled) updateConsent() else invalidateAds()
    }

    private fun updatePrivacyOptions() {
        privacyOptionsRequired = consent.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun updateConsent(allowUnregulatedAnalytics: Boolean = false) {
        if (destroyed || consentInProgress) return
        updatePrivacyOptions()
        if (allowUnregulatedAnalytics && consent.consentStatus == ConsentInformation.ConsentStatus.NOT_REQUIRED) {
            FirebaseAnalytics.getInstance(activity).setConsent(
                mapOf(
                    FirebaseAnalytics.ConsentType.ANALYTICS_STORAGE to
                        FirebaseAnalytics.ConsentStatus.GRANTED,
                )
            )
        }
        if (!enabled || !consent.canRequestAds()) {
            invalidateAds()
            return
        }
        if (initialized) {
            canLoadAds = true
            loadInterstitial()
        } else if (!initializing) {
            initializing = true
            MobileAds.initialize(activity) {
                activity.runOnUiThread {
                    initializing = false
                    initialized = true
                    if (!destroyed && enabled && !consentInProgress && consent.canRequestAds()) {
                        canLoadAds = true
                        loadInterstitial()
                    }
                }
            }
        }
    }

    private fun invalidateAds() {
        canLoadAds = false
        interstitial = null
        generation++
        loading = false
    }

    private fun loadInterstitial() {
        if (!canLoadAds || loading || interstitial != null || destroyed) return
        loading = true
        val requestGeneration = generation
        InterstitialAd.load(
            activity,
            interstitialUnitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    if (destroyed || generation != requestGeneration || !canLoadAds) return
                    loading = false
                    interstitial = ad
                    loadedAt = SystemClock.elapsedRealtime()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    if (generation != requestGeneration || destroyed) return
                    loading = false
                    Log.w(TAG, "Interstitial load failed: ${error.message}")
                }
            },
        )
    }

    fun showInterstitial(onResult: (Boolean) -> Unit): Boolean {
        if (destroyed || !canLoadAds || !consent.canRequestAds() ||
            !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        ) return false
        if (SystemClock.elapsedRealtime() - loadedAt >= 3_600_000L) interstitial = null
        val ad = interstitial
        if (ad == null) {
            loadInterstitial()
            return false
        }
        interstitial = null
        pendingShowResult = onResult
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                reportShowResult(true)
            }

            override fun onAdDismissedFullScreenContent() {
                reportShowResult(false)
                loadInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.w(TAG, "Interstitial show failed: ${error.message}")
                reportShowResult(false)
                loadInterstitial()
            }
        }
        ad.show(activity)
        return true
    }

    fun destroy() {
        destroyed = true
        reportShowResult(false)
        invalidateAds()
    }

    private fun reportShowResult(shown: Boolean) {
        val result = pendingShowResult
        pendingShowResult = null
        result?.invoke(shown)
    }
}
