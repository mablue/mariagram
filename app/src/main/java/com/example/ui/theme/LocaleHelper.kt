package com.example.ui.theme

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

object LocaleHelper {
    const val LANG_SYSTEM = "system"
    const val LANG_ENGLISH = "en"
    const val LANG_PERSIAN = "fa"
    const val LANG_ARABIC = "ar"

    val SUPPORTED_LANGUAGES = listOf(
        LANG_SYSTEM,
        LANG_ENGLISH,
        LANG_PERSIAN,
        LANG_ARABIC
    )

    fun resolveLocale(appLanguage: String): Locale {
        return when (appLanguage.lowercase(Locale.US)) {
            LANG_ENGLISH -> Locale("en")
            LANG_PERSIAN -> Locale("fa")
            LANG_ARABIC -> Locale("ar")
            else -> Locale.getDefault()
        }
    }

    fun layoutDirectionFor(appLanguage: String): LayoutDirection {
        val lang = resolveLocale(appLanguage).language.lowercase(Locale.US)
        return if (lang == "fa" || lang == "ar" || lang == "he" || lang == "ur") {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }
    }

    fun createLocalizedConfiguration(baseContext: Context, appLanguage: String): Configuration {
        val locale = resolveLocale(appLanguage)
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        config.setLayoutDirection(locale)
        return config
    }

    fun wrapContext(baseContext: Context, appLanguage: String): Context {
        val config = createLocalizedConfiguration(baseContext, appLanguage)
        val localizedBase = baseContext.createConfigurationContext(config)
        return object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = localizedBase.resources

            override fun getAssets(): AssetManager = localizedBase.assets

            override fun createConfigurationContext(overrideConfiguration: Configuration): Context {
                return baseContext.createConfigurationContext(overrideConfiguration)
            }
        }
    }
}

@Composable
fun rememberLocalizedContextAndConfig(appLanguage: String): Triple<Context, Configuration, LayoutDirection> {
    val base = LocalContext.current
    return remember(base, appLanguage) {
        val config = LocaleHelper.createLocalizedConfiguration(base, appLanguage)
        val wrapped = LocaleHelper.wrapContext(base, appLanguage)
        val dir = LocaleHelper.layoutDirectionFor(appLanguage)
        Triple(wrapped, config, dir)
    }
}
