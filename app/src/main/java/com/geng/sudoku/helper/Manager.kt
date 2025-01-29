package com.geng.sudoku.helper

import android.app.Activity

class Manager(private val activity: Activity) {
    fun main_page(){
        ManagerMainPage(activity).main_page(this)
    }

    fun settings_page(){
        ManagerSettings(activity).settings_page(this)
    }

    fun noadds_page(){
        ManagerNoAdds(activity).noadds_page(this)
    }

}