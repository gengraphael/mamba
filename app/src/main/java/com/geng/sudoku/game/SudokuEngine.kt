package com.geng.sudoku.game

import android.annotation.SuppressLint
import android.widget.Button
import com.geng.sudoku.helper.ManagerNewGame
import kotlin.random.Random

class SudokuLogEntry(val valueOld: Int, val valueNew: Int, val x:Int, val y:Int)

class SudokuEngine(private val playfield: Playfield) {
    var sudoku_log: MutableList<SudokuLogEntry> = mutableListOf()
    var sudoku_field: MutableList<MutableList<Int>> = mutableListOf()
    var sudoku_start: MutableList<MutableList<Int>> = mutableListOf()
    var sudoku_solution: MutableList<MutableList<Int>> = mutableListOf()
    var hardness_level: String = SudokuGenerator.Difficulty.SUPEREASY.toString()
    var errorCounter = 0
    var durationMinutes = 0
    var durationSeconds = 0

    init {
        for (x in 0..8){
            var y:MutableList<Int> = mutableListOf(0,0,0,0,0,0,0,0,0)
            sudoku_start.add(y)
        }

        for (x in 0..8){
            var y:MutableList<Int> = mutableListOf(0,0,0,0,0,0,0,0,0)
            sudoku_field.add(y)
        }

        for (x in 0..8){
            var y:MutableList<Int> = mutableListOf(0,0,0,0,0,0,0,0,0)
            sudoku_solution.add(y)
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

    fun validateForErrors(): MutableList<Pair<Int, Int>> {
        errorCounter = 0
        val errors = mutableListOf<Pair<Int,Int>>()

        // Check rows
        for (row in 0 until 9) {
            val numbers = findDuplicateNumber(sudoku_field[row])
            errorCounter += numbers.distinct().size
            if (numbers.isNotEmpty()) {
                for (duplicateNumber in numbers) {
                    for (col in 0 until 9){
                        if (sudoku_field[row][col]==duplicateNumber){
                            errors.add(Pair(row, col))
                        }
                    }
                }
            }
        }

        // Check columns
        for (col in 0 until 9) {
            val column = List(9) { sudoku_field[it][col] }
            val numbers = findDuplicateNumber(column)
            errorCounter += numbers.distinct().size
            if (numbers.isNotEmpty()) {
                for (duplicateNumber in numbers) {
                    for (row in 0 until 9){
                        if (sudoku_field[row][col]==duplicateNumber){
                            errors.add(Pair(row, col))
                        }
                    }
                }
            }

        }

        // Check 3x3 subgrids
        for (i in 0 until 9 step 3) {
            for (j in 0 until 9 step 3) {
                val subgrid = mutableListOf<Int>()
                for (k in 0 until 3) {
                    for (l in 0 until 3) {
                        subgrid.add(sudoku_field[i + k][j + l])
                    }
                }
                val numbers = findDuplicateNumber(subgrid)
                errorCounter += numbers.distinct().size
                if (numbers.isNotEmpty()) {
                    for (duplicateNumber in numbers) {
                        for (k in 0 until 3) {
                            for (l in 0 until 3) {
                                if (sudoku_field[i + k][j + l]==duplicateNumber){
                                    errors.add(Pair(i + k, j + l))
                                }
                            }
                        }
                    }
                }
            }
        }

        // distinct
        val distinctErrors = errors.distinct().toMutableList()
        val cleanedErrors= mutableListOf<Pair<Int,Int>>()
        // remove inital fields
        for (row in 0..8) {
            for (col in 0..8) {
                if (distinctErrors.contains(Pair(row, col)) && sudoku_start[row][col]==0){
                    cleanedErrors.add(Pair(row, col))
                }
            }
        }
        errorCounter = cleanedErrors.size
        return errors
    }

    fun isValidGroup(group: List<Int>): Boolean {
        val filteredGroup = group.filter { it != 0 }
        return filteredGroup.sorted() == (1..9).toList().take(filteredGroup.size)
    }

    fun <T> findDuplicateNumber(list: List<T>): List<T> {
        val countMap = mutableMapOf<T, Int>()

        // Count occurrences of each element
        for (item in list) {
            if (item != 0){
                countMap[item] = countMap.getOrDefault(item, 0) + 1
            }
        }

        // Filter keys that have more than one occurrence
        return countMap.filter { it.value > 1 }.keys.toList()
    }

    fun wizard(): Pair<Int,Int> {
        var emptyFields = mutableListOf<Pair<Int,Int>>()
        for(row in 0..8){
            for (col in 0..8){
                if (sudoku_field[row][col]==0){
                    emptyFields.add(Pair(row, col))
                }
            }
        }
        if (emptyFields.size == 1){
            return emptyFields.get(0)
        }
        val randomIndex = Random.nextInt(0, emptyFields.size-1)
        return emptyFields.get(randomIndex)
    }

    fun validateFinish(): Boolean {
        val errors = if (validateForErrors().size==0) false else true
        var complete = true
        for(row in 0..8){
            for (col in 0..8){
                if (sudoku_field[row][col]==0){
                    complete = false
                }
            }
        }
        return (!errors && complete)
    }

    fun validateOpenFields(): Int {
        var totalOpenFields = 0
        for(row in 0..8){
            for (col in 0..8){
                if (sudoku_field[row][col]==0){
                    totalOpenFields+=1
                }
            }
        }
        return totalOpenFields
    }
}