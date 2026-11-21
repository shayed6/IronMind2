package com.ironmind.shayed.app.util.locale

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.ironmind.shayed.app.data.local.datastore.AppLanguage
import java.util.Locale

val LocalAppLanguage = staticCompositionLocalOf<AppLanguage?> { null }
val LocalAppLocale = staticCompositionLocalOf<Locale?> { null }

/**
 * Resolves the active [AppLanguage] reactively from [LocalAppLanguage], falling back
 * to [LocalConfiguration] (which preserves support for standalone composable tests).
 */
@Composable
fun currentAppLanguage(): AppLanguage {
    return LocalAppLanguage.current
        ?: AppLanguage.fromCode(LocalConfiguration.current.locales[0]?.language)
}

/**
 * Resolves the active [Locale] reactively from [LocalAppLocale], falling back
 * to [LocalConfiguration].
 */
@Composable
fun currentAppLocale(): Locale {
    return LocalAppLocale.current
        ?: (LocalConfiguration.current.locales[0] ?: Locale.getDefault())
}

/**
 * ContextWrapper preserving baseContext (so Activity/Window/FragmentActivity unwrapping keeps working)
 * while serving resources and assets from a locale-configured context.
 */
class LocalizedActivityContextWrapper(
    base: Context,
    private val localizedResourcesContext: Context
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResourcesContext.resources
    override fun getAssets(): AssetManager = localizedResourcesContext.assets
}

/**
 * Creates a context whose resources and assets are localized to [languageCode].
 */
fun Context.createLocalizedContext(languageCode: String): Context {
    val safeLanguage = AppLanguage.fromCode(languageCode)
    val locale = safeLanguage.toLocale()
    val config = Configuration(resources.configuration).apply {
        setLocale(locale)
        setLayoutDirection(locale)
    }
    val resContext = createConfigurationContext(config)
    return LocalizedActivityContextWrapper(this, resContext)
}

/**
 * Provides global reactive locale state ([LocalAppLanguage], [LocalAppLocale],
 * [LocalConfiguration], and [LocalContext]) to the entire Compose hierarchy.
 */
@Composable
fun ProvideAppLocale(
    languageCode: String,
    content: @Composable () -> Unit
) {
    val appLanguage = AppLanguage.fromCode(languageCode)
    val baseContext = LocalContext.current
    val configuration = LocalConfiguration.current

    val locale = remember(appLanguage) {
        appLanguage.toLocale()
    }
    val localizedConfig = remember(appLanguage, configuration) {
        Configuration(configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
    }
    val localizedContext = remember(appLanguage, localizedConfig, baseContext) {
        Locale.setDefault(locale)
        val resContext = baseContext.createConfigurationContext(localizedConfig)
        LocalizedActivityContextWrapper(
            base = baseContext,
            localizedResourcesContext = resContext
        )
    }

    CompositionLocalProvider(
        LocalConfiguration provides localizedConfig,
        LocalContext provides localizedContext,
        LocalAppLanguage provides appLanguage,
        LocalAppLocale provides locale,
        content = content
    )
}
