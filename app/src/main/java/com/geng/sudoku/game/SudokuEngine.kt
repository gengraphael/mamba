package com.geng.sudoku.game

import android.annotation.SuppressLint
import android.widget.Button
import com.geng.sudoku.helper.ManagerNewGame

class SudokuEngine(private val playfield: Playfield) {
    var sudoku_field: MutableList<MutableList<Int>> = mutableListOf()

    fun newGame(hardness: ManagerNewGame.GAMEHARDNESS): Boolean {

        for (x in 0..8){
            var y:MutableList<Int> = mutableListOf(0,0,0,0,0,0,0,0,0)
            sudoku_field.add(y)
        }

        sudoku_field[0][0]=1
        sudoku_field[1][1]=2
        sudoku_field[2][2]=3
        sudoku_field[3][3]=4
        sudoku_field[4][4]=5
        sudoku_field[5][5]=6
        sudoku_field[6][6]=7
        sudoku_field[7][7]=8
        sudoku_field[8][8]=9

        this.sudoku_fields_2_buttons()

        return true
    }

    @SuppressLint("SetTextI18n")
    fun sudoku_fields_2_buttons(){
        for (x in 0..8){
            for (y in 0..8){
                val value = sudoku_field[x][y]
                if (value != 0){
                    val button:Button = playfield.buttons[x][y]
                    button.text = value.toString()
                }
            }
        }
    }
}