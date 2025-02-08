package com.geng.sudoku.game

import android.annotation.SuppressLint
import android.widget.Button
import com.geng.sudoku.helper.ManagerNewGame

class SudokuLogEntry(val valueOld: Int, val valueNew: Int, val x:Int, val y:Int)

class SudokuEngine(private val playfield: Playfield) {
    var sudoku_log: MutableList<SudokuLogEntry> = mutableListOf()
    var sudoku_field: MutableList<MutableList<Int>> = mutableListOf()
    var sudoku_start: MutableList<MutableList<Int>> = mutableListOf()
    var hardness_level: String = ManagerNewGame.GAMEHARDNESS.L1.toString()

    init {
        for (x in 0..8){
            var y:MutableList<Int> = mutableListOf(0,0,0,0,0,0,0,0,0)
            sudoku_start.add(y)
        }

        for (x in 0..8){
            var y:MutableList<Int> = mutableListOf(0,0,0,0,0,0,0,0,0)
            sudoku_field.add(y)
        }
    }

    fun newGame(hardness: ManagerNewGame.GAMEHARDNESS): Boolean {

        hardness_level = hardness.toString()

        sudoku_start[0][0]=1
        sudoku_start[1][1]=2
        sudoku_start[2][2]=3
        sudoku_start[3][3]=4
        sudoku_start[4][4]=5
        sudoku_start[5][5]=6
        sudoku_start[6][6]=7
        sudoku_start[7][7]=8
        sudoku_start[8][8]=9

        // copy start to field
        sudoku_field = copySudoku(sudoku_start)

        // set the intial numbers to the buttons and disable them
        this.sudoku_fields_2_buttons(sudoku_start, true)

        return true
    }

    private fun copySudoku(sudoku: MutableList<MutableList<Int>>): MutableList<MutableList<Int>> {
        return sudoku.map { it.toMutableList() }.toMutableList()
    }


    @SuppressLint("SetTextI18n")
    fun sudoku_fields_2_buttons(sudokuStart: MutableList<MutableList<Int>>, isStart: Boolean) {
        for (x in 0..8){
            for (y in 0..8){
                val value = sudokuStart[x][y]
                if (value != 0){
                    val button:Button = playfield.buttons[x][y]
                    val buttonText = value.toString()
                    button.text = buttonText
                    if (isStart) {
                        playfield.makeButtonStatic(button, buttonText)
                    }
                }
            }
        }
    }

    fun updateSudoku(value: Int, x: Int, y: Int) {
        if(value!=0){
            sudoku_log.add(SudokuLogEntry(valueNew=value, valueOld=0, x=x, y=y))
        } else {
            sudoku_log.add(SudokuLogEntry(valueNew=value, valueOld=sudoku_field[x][y], x=x, y=y))
        }
        sudoku_field[x][y]=value
    }
}