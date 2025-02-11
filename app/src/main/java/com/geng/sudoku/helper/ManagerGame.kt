package com.geng.sudoku.helper

import android.app.Activity
import android.widget.ImageButton
import com.geng.sudoku.R
import com.geng.sudoku.game.Playfield
import com.geng.sudoku.game.Sudoku
import com.geng.sudoku.game.SudokuGenerator
import kotlinx.coroutines.*


class ManagerGame(private val activity: Activity) {

    val playfield: Playfield = Playfield(activity)
    val sudoku: Sudoku = Sudoku(playfield)

    fun general(manager: Manager) {
        activity.setContentView(R.layout.game_page)

        // listener back button
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.setOnClickListener {
            manager.mainPage()
            sudoku.saveAndStop()
        }

        // setup Buttons
        playfield.setupButtons()
    }

    @OptIn(DelicateCoroutinesApi::class)
    fun gamePage(manager: Manager, difficulty: SudokuGenerator.Difficulty){
        general(manager)

        // setup Game
        GlobalScope.launch{
            sudoku.setupGame(difficulty)
        }
    }

    @OptIn(DelicateCoroutinesApi::class)
    fun gamePageContinue(manager: Manager){
        general(manager)

        // continue Game
        GlobalScope.launch{
            sudoku.continueGame()
        }
    }
}