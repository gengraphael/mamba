package com.geng.sudoku.helper

import android.app.Activity
import android.widget.Button
import android.widget.ImageButton
import com.geng.sudoku.R

class ManagerNewGame(private val activity: Activity) {

    enum class GAMEHARDNESS {
        L1, L2, L3, L4
    }

    fun newGamePage(manager: Manager){
        activity.setContentView(R.layout.newgame_page)

        // listener back button
        val btnBack: ImageButton = activity.findViewById(R.id.btn_back)
        btnBack.setOnClickListener {
            manager.mainPage()
        }

        val btnL1: Button = activity.findViewById(R.id.btn_newgame_page_l1)
        btnL1.setOnClickListener {
            manager.gamePage(GAMEHARDNESS.L1)
        }

        val btnL2: Button = activity.findViewById(R.id.btn_newgame_page_l2)
        btnL2.setOnClickListener {
            manager.gamePage(GAMEHARDNESS.L2)
        }

        val btnL3: Button = activity.findViewById(R.id.btn_newgame_page_l3)
        btnL3.setOnClickListener {
            manager.gamePage(GAMEHARDNESS.L3)
        }

        val btnL4: Button = activity.findViewById(R.id.btn_newgame_page_l4)
        btnL4.setOnClickListener {
            manager.gamePage(GAMEHARDNESS.L4)
        }
    }
}