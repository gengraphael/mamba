package com.geng.mamba.helper

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

private val languageNamesByLocale = linkedMapOf(
    "de" to "Deutsch",
    "en" to "English",
    "fr" to "Fran\u00E7ais",
    "es" to "Espa\u00F1ol",
    "zh" to "\u7B80\u4F53\u4E2D\u6587",
    "hi" to "\u0939\u093F\u0928\u094D\u0926\u0940",
    "ar" to "\u0627\u0644\u0639\u0631\u0628\u064A\u0629",
    "bn" to "\u09AC\u09BE\u0982\u09B2\u09BE",
    "pt" to "Portugu\u00EAs",
    "ru" to "\u0420\u0443\u0441\u0441\u043A\u0438\u0439",
    "ur" to "\u0627\u0631\u062F\u0648",
    "id" to "Bahasa Indonesia",
    "mr" to "\u092E\u0930\u093E\u0920\u0940",
    "te" to "\u0C24\u0C46\u0C32\u0C41\u0C17\u0C41",
    "ja" to "\u65E5\u672C\u8A9E",
    "tr" to "T\u00FCrk\u00E7e",
    "it" to "Italiano"
)

private val localeTagsByLanguageName = languageNamesByLocale.entries.associate { (locale, name) ->
    name to if (locale == "zh") "zh-CN" else locale
}

/** Ermittelt einmalig die passende App-Sprache aus der Geraete-Locale. */
fun getDefaultLanguage(): String {
    return languageNamesByLocale[Locale.getDefault().language] ?: "English"
}

/** Uebersetzt den gespeicherten Sprachnamen in einen stabilen Locale-Code. */
fun languageToLocale(language: String): String {
    if (language == "undefined") {
        val deviceLanguage = Locale.getDefault().language
        return if (deviceLanguage == "zh") "zh-CN"
            else deviceLanguage.takeIf { it in languageNamesByLocale } ?: "en"
    }
    return localeTagsByLanguageName[language]
        ?: when (language) {
            "Fran\u00C3\u00A7ais" -> "fr"
            "Espa\u00C3\u00B1ol" -> "es"
            else -> "en"
        }
}

fun normalizedLanguageName(language: String): String {
    val locale = languageToLocale(language).substringBefore('-')
    return languageNamesByLocale[locale] ?: "English"
}

private fun localeForLanguage(language: String): Locale {
    return Locale.forLanguageTag(languageToLocale(language))
}

fun contextWithLanguage(base: Context, selectedLanguage: String): Context {
    val locale = localeForLanguage(selectedLanguage)
    Locale.setDefault(locale)
    val configuration = Configuration(base.resources.configuration)
    configuration.setLocale(locale)
    configuration.setLayoutDirection(locale)
    return base.createConfigurationContext(configuration)
}

private fun applyLanguageToResources(context: Context, selectedLanguage: String) {
    val locale = localeForLanguage(selectedLanguage)
    Locale.setDefault(locale)
    val configuration = Configuration(context.resources.configuration)
    configuration.setLocale(locale)
    configuration.setLayoutDirection(locale)
    @Suppress("DEPRECATION")
    context.resources.updateConfiguration(configuration, context.resources.displayMetrics)
    @Suppress("DEPRECATION")
    context.applicationContext.resources.updateConfiguration(
        configuration,
        context.applicationContext.resources.displayMetrics
    )
}

class LanguageHelper {
    fun changeLanguage(selectedLanguage: String, context: Context? = null): Boolean {
        val languageTag = languageToLocale(selectedLanguage)
        context?.let { applyLanguageToResources(it, selectedLanguage) }
        val currentTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        if (currentTags == languageTag) {
            return false
        }
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag))
        return true
    }
}
