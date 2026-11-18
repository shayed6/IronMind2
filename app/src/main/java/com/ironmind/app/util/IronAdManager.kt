package com.ironmind.app.util

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Manages Google AdMob initialization, UMP GDPR/Privacy consent flow, and
 * privacy-safe ad request creation (strictly non-personalized ads, max ad content rating G,
 * and zero user-data / zero keywords).
 */
object IronAdManager {

    private const val TAG = "IronAdManager"
    private val isMobileAdsInitializeCalled = AtomicBoolean(false)

    /**
     * Call this in [Application.onCreate] or early startup.
     * Sets global request configurations for sensitive category blocking and content ratings:
     * - Content rating: G (General audiences)
     * - Child-directed tag: unspecified / false
     * - Under age of consent: false
     */
    fun configureRequestConfiguration() {
        try {
            val requestConfiguration = RequestConfiguration.Builder()
                // Restrict ads to maximum content rating 'G' to prevent mature, adult, and dating ads
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
                .build()
            MobileAds.setRequestConfiguration(requestConfiguration)
            Log.d(TAG, "RequestConfiguration applied: MaxAdContentRating=G")
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to apply RequestConfiguration: ${t.message}")
        }
    }

    /**
     * Initializes Google Mobile Ads SDK once per app process.
     */
    fun initializeMobileAds(context: Context) {
        if (isMobileAdsInitializeCalled.getAndSet(true)) {
            return
        }
        try {
            configureRequestConfiguration()
            MobileAds.initialize(context) { status ->
                Log.d(TAG, "MobileAds SDK initialized. Adapter status: ${status.adapterStatusMap}")
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Error initializing MobileAds SDK: ${t.message}")
        }
    }

    /**
     * Builds a privacy-safe [AdRequest] that:
     * 1. Strictly enforces Non-Personalized Ads (npa=1 via AdMobAdapter extras bundle).
     * 2. NEVER passes custom targeting, keywords, user habits, mood, or personal data.
     */
    fun buildPrivacySafeAdRequest(): AdRequest {
        val extras = Bundle().apply {
            // "npa" = "1" tells Google AdMob to only serve non-personalized ads
            putString("npa", "1")
        }
        return AdRequest.Builder()
            .addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
            .build()
    }

    /**
     * Initiates the Google User Messaging Platform (UMP) consent flow.
     * Complies with GDPR/CPRA/EEA privacy laws.
     *
     * @param activity The host Activity
     * @param onConsentGathered Callback invoked when consent handling finishes (or fails safely)
     */
    fun requestConsentAndInit(activity: Activity, onConsentGathered: () -> Unit = {}) {
        try {
            val params = ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(false)
                .build()

            val consentInformation: ConsentInformation = UserMessagingPlatform.getConsentInformation(activity)
            consentInformation.requestConsentInfoUpdate(
                activity,
                params,
                {
                    runCatching {
                        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                            if (formError != null) {
                                Log.w(TAG, "Consent form error: ${formError.errorCode}: ${formError.message}")
                            }
                            if (consentInformation.canRequestAds()) {
                                initializeMobileAds(activity.applicationContext)
                            }
                            onConsentGathered()
                        }
                    }.onFailure {
                        onConsentGathered()
                    }
                },
                { requestConsentError ->
                    Log.w(TAG, "Consent info update error: ${requestConsentError.errorCode}: ${requestConsentError.message}")
                    if (consentInformation.canRequestAds()) {
                        initializeMobileAds(activity.applicationContext)
                    }
                    onConsentGathered()
                }
            )

            // If consent is already obtained in prior sessions, initialize right away
            if (consentInformation.canRequestAds()) {
                initializeMobileAds(activity.applicationContext)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "UMP consent unavailable on this device: ${t.message}")
            onConsentGathered()
        }
    }
}
