package com.geng.sudoku.helper

import android.app.Activity
import com.geng.sudoku.game.SudokuGenerator

class Manager(private val activity: Activity) {
    fun mainPage(){
        ManagerMainPage(activity).mainPage(this)
    }

    fun newGamePage(){
        ManagerNewGame(activity).newGamePage(this)
    }

    fun settingsPage(){
        ManagerSettings(activity).settingsPage(this)
    }

    fun noaddsPage(){
        ManagerNoAdds(activity).noaddsPage(this)
    }

    fun gamePage(difficulty: SudokuGenerator.Difficulty) {
        ManagerGame(activity).gamePage(this, difficulty)
    }

    fun gamePageContinue() {
        ManagerGame(activity).gamePageContinue(this)
    }



}