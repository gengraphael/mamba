package com.geng.mamba.helper

import android.app.Activity
import android.widget.ImageButton
import com.geng.mamba.R

class ManagerHowto(private val activity: Activity) {

    fun howtoPage(manager: Manager){
        // init Language
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }
    }
}