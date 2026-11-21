package com.ironmind.shayed.app.ads

import android.util.Log
import com.ironmind.shayed.app.BuildConfig

/**
 * Single centralized configuration for all Google AdMob identifiers in IRON MIND.
 *
 * How to verify the real production ad on a physical device during testing:
 * 1. Run the app on your phone and inspect Logcat for a message similar to:
 *    `Use RequestConfiguration.Builder().setTestDeviceIds(Arrays.asList("33BE2250B43518CCDA7DE426D04EE231")) to get test ads on this device.`
 * 2. Temporarily pass that 32-character device hash into
 *    `RequestConfiguration.Builder().setTestDeviceIds(listOf("<DEVICE_HASH>"))` inside [AdMobManager].
 * 3. Even when using [BANNER_ID_RELEASE] (for example, in a release-signed verification build),
 *    that registered test device will safely receive test-labeled ads rather than live ad traffic.
 */
object AdConfig {

    private const val TAG = "AdConfig"

    /** Production AdMob App ID (also configured in AndroidManifest.xml meta-data). */
    const val APP_ID: String = "ca-app-pub-9575263119240521~3455471680"

    /** Google's official sample Test App ID (reference only for debug validation). */
    const val TEST_APP_ID: String = "ca-app-pub-3940256099942544~3347511713"

    /** Production adaptive banner ad unit ID serving all 7 enabled banner slots. */
    const val BANNER_ID_RELEASE: String = "ca-app-pub-9575263119240521/4214019585"

    /** Google's official Test Banner ad unit ID (always used in debug builds). */
    const val TEST_BANNER_ID: String = "ca-app-pub-3940256099942544/6300978111"

    /**
     * Resolves which banner unit ID to request based on build type.
     * Debug builds ALWAYS use [TEST_BANNER_ID]; release builds use [BANNER_ID_RELEASE].
     */
    fun activeBannerAdUnitId(): String = resolveBannerAdUnitId(isDebugBuild = BuildConfig.DEBUG)

    internal fun resolveBannerAdUnitId(isDebugBuild: Boolean): String {
        val selectedId = if (isDebugBuild) TEST_BANNER_ID else BANNER_ID_RELEASE
        // Release guard: log a single short warning if a test unit ID were ever active in release.
        if (!isDebugBuild && selectedId == TEST_BANNER_ID) {
            Log.w(TAG, "Test banner ad unit ID selected in a release build.")
        }
        return selectedId
    }
}
