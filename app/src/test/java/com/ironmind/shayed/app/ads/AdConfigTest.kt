package com.ironmind.shayed.app.ads

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdSize
import com.ironmind.shayed.app.BuildConfig
import com.ironmind.shayed.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdConfigTest {

    @Test
    fun `ad config holds exact production and google test ids`() {
        assertEquals("ca-app-pub-9575263119240521~3455471680", AdConfig.APP_ID)
        assertEquals("ca-app-pub-9575263119240521/4214019585", AdConfig.BANNER_ID_RELEASE)
        assertEquals("ca-app-pub-3940256099942544~3347511713", AdConfig.TEST_APP_ID)
        assertEquals("ca-app-pub-3940256099942544/6300978111", AdConfig.TEST_BANNER_ID)
    }

    @Test
    fun `debug builds always use google test banner id and release resolves real id`() {
        assertTrue(BuildConfig.DEBUG)
        assertEquals(AdConfig.TEST_BANNER_ID, AdConfig.activeBannerAdUnitId())
        assertEquals(AdConfig.TEST_BANNER_ID, AdConfig.resolveBannerAdUnitId(isDebugBuild = true))
        assertEquals(AdConfig.BANNER_ID_RELEASE, AdConfig.resolveBannerAdUnitId(isDebugBuild = false))
    }

    @Test
    fun `ad request enforces npa equals 1 with zero keywords content url or targeting`() {
        val request = AdMobManager.buildNonPersonalizedAdRequest()
        val extras = request.getNetworkExtrasBundle(AdMobAdapter::class.java)
        assertEquals("1", extras?.getString("npa"))
        assertTrue(request.keywords.isEmpty())
        assertTrue(request.customTargeting.isEmpty)
        assertNull(request.contentUrl)
    }

    @Test
    fun `current orientation anchored adaptive banner height is compact phone height not large banner`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        @Suppress("DEPRECATION")
        val size360 = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, 360)
        @Suppress("DEPRECATION")
        val size412 = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, 412)

        assertTrue("Expected 360dp adaptive height in 50..65dp, was ${size360.height}", size360.height in 50..65)
        assertTrue("Expected 412dp adaptive height in 50..65dp, was ${size412.height}", size412.height in 50..65)
        assertTrue("Adaptive height must stay well below LARGE_BANNER (${AdSize.LARGE_BANNER.height}dp)", size412.height < AdSize.LARGE_BANNER.height)
    }

    @Test
    fun `merged manifest strips Privacy Sandbox AdServices permissions while keeping network permissions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        @Suppress("DEPRECATION")
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val permissions = packageInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(permissions.contains(Manifest.permission.INTERNET))
        assertTrue(permissions.contains(Manifest.permission.ACCESS_NETWORK_STATE))
        assertFalse(permissions.contains("android.permission.ACCESS_ADSERVICES_ATTRIBUTION"))
        assertFalse(permissions.contains("android.permission.ACCESS_ADSERVICES_AD_ID"))
        assertFalse(permissions.contains("android.permission.ACCESS_ADSERVICES_TOPICS"))
    }

    @Test
    fun `privacy terms about and onboarding strings contain ads disclosures and no offline or zero-ads claims`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val bnConfig = Configuration(baseContext.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("bn"))
        }
        val bnContext = baseContext.createConfigurationContext(bnConfig)

        val enIds = listOf(
            R.string.onboarding_1_body,
            R.string.onboarding_3_body,
            R.string.profile_guest_badge,
            R.string.settings_about_body,
            R.string.settings_privacy_policy_body,
            R.string.settings_terms_body,
            R.string.settings_feedback_body,
            R.string.terms_data_body,
            R.string.terms_privacy_design_body,
            R.string.terms_ads_title,
            R.string.terms_ads_body,
            R.string.privacy_collect_body,
            R.string.privacy_ads_title,
            R.string.privacy_ads_body
        )

        val forbiddenEnPhrases = listOf(
            "100% offline",
            "completely offline",
            "zero ads",
            "zero advertisements",
            "completely ad-free",
            "zero tracking",
            "zero trackers",
            "no data leaves",
            "never leave this device",
            "requires no internet"
        )
        enIds.forEach { resId ->
            val value = baseContext.getString(resId).lowercase(Locale.US)
            forbiddenEnPhrases.forEach { forbidden ->
                assertFalse("Found '$forbidden' in string ${baseContext.resources.getResourceEntryName(resId)}", value.contains(forbidden))
            }
        }

        // Verify EN Advertisements sections
        assertTrue(baseContext.getString(R.string.privacy_ads_title).contains("Advertisements"))
        assertTrue(baseContext.getString(R.string.terms_ads_title).contains("Advertisements"))
        val enPrivacyAds = baseContext.getString(R.string.privacy_ads_body)
        assertTrue(enPrivacyAds.contains("banner", ignoreCase = true))
        assertTrue(enPrivacyAds.contains("non-personalized", ignoreCase = true))
        assertTrue(enPrivacyAds.contains("AdMob"))
        assertTrue(enPrivacyAds.contains("sensitive screens", ignoreCase = true))

        // Verify BN Advertisements sections & absence of stale offline/ad-free claims
        val forbiddenBnPhrases = listOf(
            "১০০% অফলাইন",
            "সম্পূর্ণ অফলাইন",
            "বিজ্ঞাপনমুক্ত",
            "কোনো বিজ্ঞাপন বা ট্র্যাকিং নেই",
            "ইন্টারনেট ছাড়াই"
        )
        enIds.forEach { resId ->
            val value = bnContext.getString(resId)
            forbiddenBnPhrases.forEach { forbidden ->
                assertFalse("Found '$forbidden' in BN string ${bnContext.resources.getResourceEntryName(resId)}", value.contains(forbidden))
            }
        }
        assertTrue(bnContext.getString(R.string.privacy_ads_title).contains("Advertisements"))
        assertTrue(bnContext.getString(R.string.terms_ads_title).contains("Advertisements"))
        assertTrue(bnContext.getString(R.string.privacy_ads_body).contains("AdMob"))
        assertTrue(bnContext.getString(R.string.terms_ads_body).contains("AdMob"))
    }
}
