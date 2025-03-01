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

        val continueGame = ConfigMainHelper().readContinue(activity)
        if(!continueGame){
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


        // all textsizes to the same
        val language = ConfigMainHelper().readLanguage(activity)
        val localOfLanguage = language?.let { languageToLocale(it) }
        val textsize_mainpage = (SystemApplication.instance as SystemApplication).textsizes.getOrDefault(localOfLanguage+"_"+"mainpage", 24f)
        btnNewGame.textSize = textsize_mainpage
        btnContinueGame.textSize = textsize_mainpage
        btnSettings.textSize = textsize_mainpage
        btnNoadds.textSize = textsize_mainpage
        btnHowto.textSize = textsize_mainpage

    }


}