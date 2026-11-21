package com.ironmind.shayed.app.ads

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.annotation.VisibleForTesting
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.ironmind.shayed.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Coordinates User Messaging Platform (UMP) consent, child/content ratings,
 * Mobile Ads initialization, and strictly non-personalized ad requests.
 *
 * Zero personal data (habits, journal, mood, self-control, religion, prayer, place,
 * or location) is ever attached to ad requests or configuration.
 */
object AdMobManager {

    private const val TAG = "AdMobManager"

    private val _canRequestAds = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val isMobileAdsInitialized = AtomicBoolean(false)
    private val isConsentFlowInFlight = AtomicBoolean(false)
    private val hasLoggedBannerHeight = AtomicBoolean(false)

    /**
     * Runs UMP consent discovery and presents the consent form if required by region
     * BEFORE initializing MobileAds or emitting `canRequestAds = true`.
     */
    fun requestConsentAndInitialize(activity: Activity) {
        applyGlobalRequestConfiguration()

        if (!isConsentFlowInFlight.compareAndSet(false, true)) {
            return
        }

        val appContext = activity.applicationContext
        try {
            val consentInformation = UserMessagingPlatform.getConsentInformation(activity)

            if (consentInformation.canRequestAds()) {
                initializeMobileAdsOnce(appContext)
                _canRequestAds.value = true
            }

            val params = ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(false)
                .build()

            consentInformation.requestConsentInfoUpdate(
                activity,
                params,
                {
                    if (activity.isFinishing || activity.isDestroyed) {
                        isConsentFlowInFlight.set(false)
                        return@requestConsentInfoUpdate
                    }
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { loadError ->
                        if (loadError != null) {
                            Log.w(TAG, "Consent form notice (${loadError.errorCode})")
                        }
                        val ready = try {
                            consentInformation.canRequestAds()
                        } catch (_: Throwable) {
                            false
                        }
                        if (ready) {
                            initializeMobileAdsOnce(appContext)
                        }
                        _canRequestAds.value = ready
                        isConsentFlowInFlight.set(false)
                    }
                },
                { updateError ->
                    Log.w(TAG, "Consent info update unavailable (${updateError.errorCode})")
                    val ready = try {
                        consentInformation.canRequestAds()
                    } catch (_: Throwable) {
                        false
                    }
                    if (ready) {
                        initializeMobileAdsOnce(appContext)
                    }
                    _canRequestAds.value = ready
                    isConsentFlowInFlight.set(false)
                }
            )
        } catch (_: Throwable) {
            // Fail closed on platforms without Play Services / UMP (e.g. offline JVM tests).
            isConsentFlowInFlight.set(false)
        }
    }

    /**
     * Builds a strictly non-personalized AdRequest (`npa=1`) with no keywords,
     * no content URL, no custom targeting, and no user or location signals.
     */
    fun buildNonPersonalizedAdRequest(): AdRequest {
        val extras = Bundle().apply {
            putString("npa", "1")
        }
        return AdRequest.Builder()
            .addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
            .build()
    }

    internal fun logBannerHeightOnceInDebug(heightDp: Int) {
        if (BuildConfig.DEBUG && hasLoggedBannerHeight.compareAndSet(false, true)) {
            Log.d(TAG, "Adaptive banner height: ${heightDp}dp")
        }
    }

    private fun applyGlobalRequestConfiguration() {
        try {
            val configuration = RequestConfiguration.Builder()
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG)
                .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE)
                .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE)
                .build()
            MobileAds.setRequestConfiguration(configuration)
        } catch (_: Throwable) {
            // Safe guard for unit test environments without Play Services runtime.
        }
    }

    private fun initializeMobileAdsOnce(appContext: Context) {
        if (!isMobileAdsInitialized.compareAndSet(false, true)) {
            return
        }
        try {
            MobileAds.initialize(appContext) { }
        } catch (_: Throwable) {
            isMobileAdsInitialized.set(false)
        }
    }

    @VisibleForTesting
    internal fun setCanRequestAdsForTesting(ready: Boolean) {
        _canRequestAds.value = ready
    }

    @VisibleForTesting
    internal fun resetForTesting() {
        _canRequestAds.value = false
        isMobileAdsInitialized.set(false)
        isConsentFlowInFlight.set(false)
    }
}
