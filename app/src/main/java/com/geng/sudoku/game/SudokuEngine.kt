package com.geng.sudoku.game

import android.annotation.SuppressLint
import android.widget.Button
import com.geng.sudoku.helper.ManagerNewGame

class SudokuLogEntry(val valueOld: Int, val valueNew: Int, val x:Int, val y:Int)

class SudokuEngine(private val playfield: Playfield) {
    var sudoku_log: MutableList<SudokuLogEntry> = mutableListOf()
    var sudoku_field: MutableList<MutableList<Int>> = mutableListOf()
    var sudoku_start: MutableList<MutableList<Int>> = mutableListOf()
    var sudoku_solution: MutableList<MutableList<Int>> = mutableListOf()
    var hardness_level: String = SudokuGenerator.Difficulty.SUPEREASY.toString()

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

    fun translateCreator2internal(created: MutableMap<Int, MutableMap<Int, Int>>): MutableList<MutableList<Int>> {
        var internal: MutableList<MutableList<Int>> = mutableListOf()
        for (x in 0..8){
            val y:MutableList<Int> = mutableListOf(0,0,0,0,0,0,0,0,0)
            internal.add(y)
        }

        for (row in 0..8) {
            for (col in 0..8) {
                internal[row][col]= created[row]?.get(col)!!
            }
        }
        return internal
    }

    fun newGame(hardness: SudokuGenerator.Difficulty): Boolean {

        hardness_level = hardness.toString()

        val generator = SudokuGenerator()

        val (initialSudoku, solutionSudoku)  = generator.generateSudoku(hardness)

        sudoku_start = translateCreator2internal(initialSudoku)
        sudoku_solution = translateCreator2internal(solutionSudoku)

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