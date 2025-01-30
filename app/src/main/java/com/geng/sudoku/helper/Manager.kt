package com.geng.sudoku.helper

import android.app.Activity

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

    fun gamePage(){
        ManagerGame(activity).gamePage(this)
    }



}