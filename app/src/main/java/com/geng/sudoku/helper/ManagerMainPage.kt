package com.geng.sudoku.helper

import android.app.Activity
import android.widget.Button
import com.geng.sudoku.R

class ManagerMainPage(private val activity: Activity){

    fun mainPage(manager: Manager){
        // main page
        activity.setContentView(R.layout.main_page)

        // listener settings button
        val btnSettings: Button = activity.findViewById(R.id.btn_settings)
        btnSettings.setOnClickListener {
            manager.settingsPage()
        }

        // listener noadds button
        val btnNoadds: Button = activity.findViewById(R.id.btn_noadds)
        btnNoadds.setOnClickListener {
            manager.noaddsPage()
        }

        // listener newgame button
        val btnNewGame: Button = activity.findViewById((R.id.btn_new_game))
        btnNewGame.setOnClickListener{
            manager.newGamePage()
        }
    }
}