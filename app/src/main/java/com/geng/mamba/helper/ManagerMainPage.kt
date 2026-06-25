package com.geng.mamba.helper

import android.app.Activity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Space
import com.geng.mamba.R
import com.geng.mamba.SystemApplication

class ManagerMainPage(private val activity: Activity){

    /**
     * Baut die Hauptseite auf und verdrahtet Navigation, Continue-Button und Textgroessen.
     */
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

        // listener highscore button
        val btnHighscore: Button = activity.findViewById(R.id.btn_highscore)
        btnHighscore.setOnClickListener {
            manager.highscorePage()
        }

        // listener newgame button
        val btnNewGame: Button = activity.findViewById((R.id.btn_new_game))
        btnNewGame.setOnClickListener{
            Continue().onNewGameStart(activity)
            manager.gamePage()
        }

        // listener continue
        val btnContinueGame: Button = activity.findViewById((R.id.btn_continue))
        btnContinueGame.setOnClickListener{
            manager.gamePageContinue()
        }
        val continueGame = Continue().hasValidContinue(activity)
        if(!continueGame){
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
        btnHighscore.textSize = textsize_mainpage
        btnHowto.textSize = textsize_mainpage
        DoodleStyle.applyToTree(activity.window.decorView)

    }


}
