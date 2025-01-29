package com.geng.sudoku.helper

import android.content.Context
import com.geng.sudoku.SystemApplication
import java.util.Locale


class LanguageHelper {

    fun changeLanguage(selected_language: String): Boolean{
        val context: Context? = (SystemApplication.instance as SystemApplication).context
        if (context != null) {
            val locale = Locale("ge")
            Locale.setDefault(locale)
            val config = context.resources.configuration
            config.setLocale(locale)
            context.resources.updateConfiguration(config, context.resources.displayMetrics)
            return true
        }
        return false
    }




}