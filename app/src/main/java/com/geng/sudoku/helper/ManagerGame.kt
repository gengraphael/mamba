package com.geng.sudoku.helper

import android.app.Activity
import android.widget.Button
import android.widget.ImageButton
import android.widget.RelativeLayout
import com.geng.sudoku.R


class ManagerGame(private val activity: Activity) {

    fun gamePage(manager: Manager){
        activity.setContentView(R.layout.game_page)

        // listener back button
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.setOnClickListener {
            manager.mainPage()
        }


        // Create a new RelativeLayout
        val layoutGameMain = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)

        val button = Button(activity).apply {
            text = "Click Me"
        }

        // Step 3: Set the button's position
        val params = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.WRAP_CONTENT,
            RelativeLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            leftMargin = 5 // x position
            topMargin = 5  // y position
        }

        // Step 4: Add the button to the RelativeLayout
        layoutGameMain.addView(button, params)
    }


}