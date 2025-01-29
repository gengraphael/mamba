package com.geng.sudoku.helper

import android.app.Activity
import android.widget.Button
import com.geng.sudoku.R

class ManagerMainPage(private val activity: Activity){

    fun main_page(manager: Manager){
        // main page
        activity.setContentView(R.layout.main_page)

        // listener settings button
        val btn_settings: Button = activity.findViewById(R.id.btn_settings)
        btn_settings.setOnClickListener {
            manager.settings_page()
        }

        // listener noadds button
        val btn_noadds: Button = activity.findViewById(R.id.btn_noadds)
        btn_noadds.setOnClickListener {
            manager.noadds_page()
        }
    }
}