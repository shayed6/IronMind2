package com.ironmind.app.util

/**
 * Centralized Google AdMob Configuration.
 * 
 * =========================================================================
 * RELEASE INSTRUCTIONS:
 * Before publishing your release APK/AAB to Google Play:
 * 1. Replace [SAMPLE_APP_ID] in AndroidManifest.xml (<meta-data android:name="com.google.android.gms.ads.APPLICATION_ID">)
 *    with your real AdMob Application ID: "ca-app-pub-XXXXXXXXXXXXXXXX~XXXXXXXXXX".
 * 2. Set [USE_TEST_ADS] to false below.
 * 3. Replace the placeholder IDs below with your production Ad Unit IDs.
 * =========================================================================
 */
object AdConfig {

    /**
     * TOGGLE: Set to true during development/testing, set to false for production release.
     */
    const val USE_TEST_ADS: Boolean = true

    // Official Google AdMob Sample App ID (Used only for testing/development)
    const val TEST_APP_ID: String = "ca-app-pub-3940256099942544~3347511713"

    // Official Google AdMob Test Ad Unit IDs (guaranteed to return test ads safely)
    private const val TEST_BANNER_AD_UNIT_ID: String = "ca-app-pub-3940256099942544/6300978111"
    private const val TEST_NATIVE_AD_UNIT_ID: String = "ca-app-pub-3940256099942544/2247696110"

    // -------------------------------------------------------------------------
    // PRODUCTION AD UNIT IDs (Replace these with your real AdMob unit IDs)
    // -------------------------------------------------------------------------
    private const val PROD_BANNER_HOME: String = "ca-app-pub-XXXXXXXXXXXXXXXX/YYYYYYYYYY"
    private const val PROD_BANNER_HABITS: String = "ca-app-pub-XXXXXXXXXXXXXXXX/YYYYYYYYYY"
    private const val PROD_BANNER_ROUTINE: String = "ca-app-pub-XXXXXXXXXXXXXXXX/YYYYYYYYYY"
    private const val PROD_BANNER_GOALS: String = "ca-app-pub-XXXXXXXXXXXXXXXX/YYYYYYYYYY"
    private const val PROD_BANNER_ANALYTICS: String = "ca-app-pub-XXXXXXXXXXXXXXXX/YYYYYYYYYY"
    private const val PROD_BANNER_CHALLENGES: String = "ca-app-pub-XXXXXXXXXXXXXXXX/YYYYYYYYYY"
    private const val PROD_BANNER_FOCUS_SUMMARY: String = "ca-app-pub-XXXXXXXXXXXXXXXX/YYYYYYYYYY"
    private const val PROD_NATIVE_LEARNING: String = "ca-app-pub-XXXXXXXXXXXXXXXX/YYYYYYYYYY"

    /**
     * Returns the appropriate Banner Ad Unit ID based on the active mode (test vs production).
     */
    fun getBannerAdUnitId(): String {
        return if (USE_TEST_ADS) TEST_BANNER_AD_UNIT_ID else PROD_BANNER_HOME
    }

    /**
     * Returns the appropriate Native Ad Unit ID based on the active mode (test vs production).
     */
    fun getNativeAdUnitId(): String {
        return if (USE_TEST_ADS) TEST_NATIVE_AD_UNIT_ID else PROD_NATIVE_LEARNING
    }

    /**
     * Safety check to ensure test IDs are never mistakenly deployed to production release builds.
     */
    fun assertProductionReady(isReleaseBuild: Boolean) {
        if (isReleaseBuild && USE_TEST_ADS) {
            android.util.Log.w(
                "AdConfig",
                "WARNING: [USE_TEST_ADS = true] is enabled in a Release Build. " +
                "Before publishing to Google Play, set USE_TEST_ADS = false and replace PROD_* unit IDs with your real AdMob IDs."
            )
        }
    }
}
