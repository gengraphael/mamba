package com.geng.sudoku.helper

import android.app.Activity
import android.widget.ImageButton
import com.geng.sudoku.R

class ManagerHowto(private val activity: Activity) {

    fun howtoPage(manager: Manager){
        // init Language
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }

        activity.setContentView(R.layout.howto_page)

        // listener back button
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.setOnClickListener {
            manager.mainPage()
        }
    }
}