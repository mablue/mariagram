package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

object LocaleHelper {
    const val LANG_SYSTEM = "system"
    const val LANG_ENGLISH = "en"
    const val LANG_PERSIAN = "fa"
    const val LANG_ARABIC = "ar"

    private const val PREFS_NAME = "mariagram_locale"
    private const val KEY_APP_LANGUAGE = "app_language"

    val SUPPORTED_LANGUAGES = listOf(
        LANG_SYSTEM,
        LANG_ENGLISH,
        LANG_PERSIAN,
        LANG_ARABIC
    )

    fun normalizeLanguage(lang: String?): String = when (lang?.lowercase(Locale.US)) {
        LANG_ENGLISH -> LANG_ENGLISH
        LANG_PERSIAN -> LANG_PERSIAN
        LANG_ARABIC -> LANG_ARABIC
        else -> LANG_SYSTEM
    }

    private fun prefs(context: Context) =
        (context.applicationContext ?: context).getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasSavedLanguage(context: Context): Boolean =
        prefs(context).contains(KEY_APP_LANGUAGE)

    fun getSavedLanguage(context: Context): String =
        normalizeLanguage(prefs(context).getString(KEY_APP_LANGUAGE, LANG_SYSTEM))

    fun saveLanguage(context: Context, lang: String): String {
        val clean = normalizeLanguage(lang)
        prefs(context).edit().putString(KEY_APP_LANGUAGE, clean).commit()
        return clean
    }

    private fun systemLocale(): Locale {
        return try {
            val sysLocales = Resources.getSystem().configuration.locales
            if (!sysLocales.isEmpty) sysLocales.get(0) else Locale.getDefault()
        } catch (_: Exception) {
            Locale.getDefault()
        }
    }

    fun resolveLocale(appLanguage: String): Locale {
        return when (appLanguage.lowercase(Locale.US)) {
            LANG_ENGLISH -> Locale("en")
            LANG_PERSIAN -> Locale("fa")
            LANG_ARABIC -> Locale("ar")
            else -> systemLocale()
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

    fun isRtlLanguage(appLanguage: String): Boolean =
        layoutDirectionFor(appLanguage) == LayoutDirection.Rtl

    fun createLocalizedConfiguration(baseContext: Context, appLanguage: String): Configuration {
        val clean = normalizeLanguage(appLanguage)
        val locale = resolveLocale(clean)
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        config.setLayoutDirection(locale)
        return config
    }

    fun ltrIsolate(text: String): String = "\u2066$text\u2069"

    /**
     * Wraps [baseContext] with a ConfigurationContext pinned to [appLanguage] WITHOUT mutating
     * process-global Locale.setDefault(), so switching between en, fa, ar, and system always works.
     */
    fun wrapContext(baseContext: Context, appLanguage: String): Context {
        val clean = normalizeLanguage(appLanguage)
        val locale = resolveLocale(clean)
        val config = createLocalizedConfiguration(baseContext, clean)
        val localizedBase = baseContext.createConfigurationContext(config)
        return object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = localizedBase.resources

            override fun getAssets(): AssetManager = localizedBase.assets

            override fun createConfigurationContext(overrideConfiguration: Configuration): Context {
                val merged = Configuration(overrideConfiguration)
                merged.setLocale(locale)
                merged.setLocales(LocaleList(locale))
                merged.setLayoutDirection(locale)
                return baseContext.createConfigurationContext(merged)
            }
        }
    }

    fun findActivity(context: Context): Activity? {
        var cur: Context? = context
        while (cur is ContextWrapper) {
            if (cur is Activity) return cur
            cur = cur.baseContext
        }
        return null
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

@Composable
fun ProvideLocalizedContent(
    appLanguage: String,
    content: @Composable () -> Unit
) {
    val (locCtx, locCfg, layoutDir) = rememberLocalizedContextAndConfig(appLanguage)
    CompositionLocalProvider(
        LocalContext provides locCtx,
        LocalConfiguration provides locCfg,
        LocalLayoutDirection provides layoutDir
    ) {
        content()
    }
}
