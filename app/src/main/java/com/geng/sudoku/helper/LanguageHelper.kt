package com.geng.sudoku.helper

import android.content.Context
import com.geng.sudoku.SystemApplication
import java.util.Locale

fun languageToLocale(language: String): String{
    var new_local = "en"
    if (language == "English"){
        new_local = "en"
    } else if (language == "Deutsch"){
        new_local = "ge"
    }
    return new_local
}

class LanguageHelper {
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