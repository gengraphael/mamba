package com.geng.sudoku.helper

import android.app.Activity
import android.view.ViewTreeObserver
import android.widget.Button
import android.widget.ImageButton
import android.widget.RelativeLayout
import com.geng.sudoku.R
import com.geng.sudoku.game.Buttons


class ManagerGame(private val activity: Activity) {

    val buttons: Buttons = Buttons(activity)

    fun gamePage(manager: Manager){

        activity.setContentView(R.layout.game_page)

        // listener back button
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.setOnClickListener {
            manager.mainPage()
        }

        // setup Buttons
        buttons.setupButtons()



    }


}