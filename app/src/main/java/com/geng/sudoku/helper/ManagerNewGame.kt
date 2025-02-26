package com.geng.sudoku.helper

import android.app.Activity
import android.widget.Button
import android.widget.ImageButton
import com.geng.sudoku.R
import com.geng.sudoku.SystemApplication
import com.geng.sudoku.game.SudokuGenerator

class ManagerNewGame(private val activity: Activity) {

    fun newGamePage(manager: Manager){
        // init Language
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }

        activity.setContentView(R.layout.newgame_page)

        // listener back button
        val btnBack: ImageButton = activity.findViewById(R.id.btn_back)
        btnBack.setOnClickListener {
            manager.mainPage()
        }

        val btnL1: Button = activity.findViewById(R.id.btn_newgame_page_l1)
        btnL1.setOnClickListener {
            manager.gamePage(SudokuGenerator.Difficulty.SUPEREASY)
        }

        val btnL2: Button = activity.findViewById(R.id.btn_newgame_page_l2)
        btnL2.setOnClickListener {
            manager.gamePage(SudokuGenerator.Difficulty.EASY)
        }

        val btnL3: Button = activity.findViewById(R.id.btn_newgame_page_l3)
        btnL3.setOnClickListener {
            manager.gamePage(SudokuGenerator.Difficulty.MEDIUM)
        }

        val btnL4: Button = activity.findViewById(R.id.btn_newgame_page_l4)
        btnL4.setOnClickListener {
            manager.gamePage(SudokuGenerator.Difficulty.HARD)
        }

        val btnL5: Button = activity.findViewById(R.id.btn_newgame_page_l5)
        btnL5.setOnClickListener {
            manager.gamePage(SudokuGenerator.Difficulty.EXPERT)
        }

        // all textsizes to the same
        val language = ConfigMainHelper().readLanguage(activity)
        val localOfLanguage = language?.let { languageToLocale(it) }
        val textsize_mainpage = (SystemApplication.instance as SystemApplication).textsizes.getOrDefault(localOfLanguage+"_"+"newgamepage", 24f)
        btnL1.textSize = textsize_mainpage
        btnL2.textSize = textsize_mainpage
        btnL3.textSize = textsize_mainpage
        btnL4.textSize = textsize_mainpage
        btnL5.textSize = textsize_mainpage
    }
}