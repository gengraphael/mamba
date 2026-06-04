package com.geng.mamba.helper

import android.app.Activity
import android.widget.ImageButton
import com.geng.mamba.R

class ManagerHowto(private val activity: Activity) {

    /**
     * Bereitet die Anleitungseite vor und wendet die gespeicherte Sprache an.
     */
    fun howtoPage(manager: Manager){
        // init Language
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }
    }
}
