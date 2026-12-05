package com.example.ui.i18n

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

data class AppLanguageOption(
    val settingsName: String,
    val nativeLabel: String,
    val localeTag: String
)

object AppLocalization {
    private const val PREFS_NAME = "ridecircle_i18n_prefs"
    private const val KEY_LANGUAGE = "selected_language"

    val supportedLanguages: List<AppLanguageOption> = listOf(
        AppLanguageOption("English (India)", "English (India)", "en"),
        AppLanguageOption("Kannada", "ಕನ್ನಡ (Kannada)", "kn"),
        AppLanguageOption("Hindi", "हिन्दी (Hindi)", "hi"),
        AppLanguageOption("Marathi", "मराठी (Marathi)", "mr"),
        AppLanguageOption("Tamil", "தமிழ் (Tamil)", "ta")
    )

    fun localeTagFor(languageName: String): String =
        supportedLanguages.firstOrNull {
            it.settingsName.equals(languageName, ignoreCase = true) ||
                it.localeTag.equals(languageName, ignoreCase = true)
        }?.localeTag ?: "en"

    fun loadSavedLanguage(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LANGUAGE, "English (India)") ?: "English (India)"
    }

    fun saveLanguage(context: Context, languageName: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANGUAGE, languageName).apply()
    }

    fun createLocalizedContext(baseContext: Context, languageName: String): Context {
        val tag = localeTagFor(languageName)
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(locale)
        return baseContext.createConfigurationContext(config)
    }
}

val LocalLocalizedContext = staticCompositionLocalOf<Context> {
    error("LocalLocalizedContext not provided")
}

@Composable
fun ProvideAppLocalization(
    languageName: String,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val localizedContext = remember(baseContext, languageName) {
        AppLocalization.createLocalizedContext(baseContext, languageName)
    }
    CompositionLocalProvider(LocalLocalizedContext provides localizedContext) {
        content()
    }
}

@Composable
fun localizedString(@StringRes resId: Int, vararg formatArgs: Any): String {
    val ctx = LocalLocalizedContext.current
    return if (formatArgs.isEmpty()) {
        ctx.getString(resId)
    } else {
        ctx.getString(resId, *formatArgs)
    }
}
