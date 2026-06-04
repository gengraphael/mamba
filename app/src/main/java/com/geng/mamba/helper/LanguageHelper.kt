package com.geng.mamba.helper

import android.annotation.SuppressLint
import android.content.Context
import com.geng.mamba.SystemApplication
import java.util.Locale

private val availableLanguages = listOf("en", "de", "fr", "es")
@SuppressLint("ConstantLocale")
private val default_locale = Locale.getDefault().toString() //e.g. en_US
private val default_locale_parts = default_locale.split("_")

/**
 * Ermittelt den Anzeigenamen der Standardsprache aus der Geraete-Locale.
 */
fun getDefaultLanguage(): String {
    var default_language = "English"
    if (default_locale_parts[0] in availableLanguages){
        val default_local = default_locale_parts[0]
        if (default_local == "en"){
            return "English"
        } else if (default_local == "de"){
            return "Deutsch"
        }else if (default_local == "fr"){
            return "Français"
        }else if (default_local == "es"){
            return "Español"
        }
    }
    return default_language
}

/**
 * Uebersetzt den gespeicherten Sprachnamen in einen Locale-Code.
 */
fun languageToLocale(language: String): String{
    var new_local = "en"
    if (language == "undefined"){
        if (default_locale_parts[0] in availableLanguages){
            new_local = default_locale_parts[0]
        }
    } else if (language == "English"){
        new_local = "en"
    } else if (language == "Deutsch"){
        new_local = "de"
    } else if (language == "Français"){
        new_local = "fr"
    } else if (language == "Español"){
        new_local = "es"
    }
    return new_local
}

class LanguageHelper {
    /**
     * Aktualisiert die App-Konfiguration auf die gewaehlte Sprache.
     */
    fun changeLanguage(selectedLanguage: String): Context? {
        val context: Context? = (SystemApplication.instance as SystemApplication).context
        if (context != null) {

            var new_local = languageToLocale(selectedLanguage)

            val locale = Locale(new_local)
            Locale.setDefault(locale)
            val config = context.resources.configuration
            config.setLocale(locale)
            context.resources.updateConfiguration(config, context.resources.displayMetrics)
            return context.createConfigurationContext(config)
        }
        return null
    }




}
