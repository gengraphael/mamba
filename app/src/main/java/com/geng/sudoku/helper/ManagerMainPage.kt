package com.geng.sudoku.helper

import android.app.Activity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Space
import com.geng.sudoku.R
import com.geng.sudoku.SystemApplication

class ManagerMainPage(private val activity: Activity){

    fun mainPage(manager: Manager){
        // inti Language
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }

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
            manager.settingsPage()
        }

        // listener newgame button
        val btnNewGame: Button = activity.findViewById((R.id.btn_new_game))
        btnNewGame.setOnClickListener{
            manager.newGamePage()
        }

        // listener continue
        val btnContinueGame: Button = activity.findViewById((R.id.btn_continue))
        btnContinueGame.setOnClickListener{
            manager.gamePageContinue()
        }
        if((SystemApplication.instance as SystemApplication).continueGame == false){
            //btnContinueGame.isEnabled = false
            //btnContinueGame.alpha = 0.4f
            //btnContinueGame.setBackgroundColor(Color.WHITE)

            val layout: LinearLayout = activity.findViewById(R.id.button_container)
            val spacer: Space = activity.findViewById(R.id.spacer_continue)
            layout.removeView(spacer)
            layout.removeView(btnContinueGame)
        }

        // listener continue
        val btnHowto: Button = activity.findViewById((R.id.btn_howto))
        btnHowto.setOnClickListener{
            manager.howtoPage()
        }
    }
}