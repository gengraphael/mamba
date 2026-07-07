package com.geng.mamba.helper

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

private val availableLanguages = listOf("en", "de", "fr", "es")

/**
 * Ermittelt den Anzeigenamen der Standardsprache aus der Geraete-Locale.
 */
fun getDefaultLanguage(): String {
    return when (Locale.getDefault().language.takeIf { it in availableLanguages }) {
        "de" -> "Deutsch"
        "fr" -> "Fran\u00E7ais"
        "es" -> "Espa\u00F1ol"
        else -> "English"
    }
}

/**
 * Uebersetzt den gespeicherten Sprachnamen in einen stabilen Locale-Code.
 */
fun languageToLocale(language: String): String {
    return when (language) {
        "undefined" -> Locale.getDefault().language.takeIf { it in availableLanguages } ?: "en"
        "Deutsch" -> "de"
        "Fran\u00E7ais", "Fran\u00C3\u00A7ais" -> "fr"
        "Espa\u00F1ol", "Espa\u00C3\u00B1ol" -> "es"
        else -> "en"
    }
}

fun normalizedLanguageName(language: String): String {
    return when (languageToLocale(language)) {
        "de" -> "Deutsch"
        "fr" -> "Fran\u00E7ais"
        "es" -> "Espa\u00F1ol"
        else -> "English"
    }
}

class LanguageHelper {
    /**
     * Setzt die AppCompat-Locale. Bei einer Aenderung wird die Activity automatisch neu erstellt,
     * sodass alle Views Ressourcen aus dem passenden values-Ordner erhalten.
     */
    fun changeLanguage(selectedLanguage: String): Boolean {
        val languageTag = languageToLocale(selectedLanguage)
        val currentTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        if (currentTags == languageTag) {
            return false
        }
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag))
        return true
    }
}
