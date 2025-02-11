package com.geng.sudoku.game
import kotlin.random.Random

class SudokuGenerator {

    enum class Difficulty {
        SUPEREASY, EASY, MEDIUM, HARD, EXPERT
    }

    private val initialSudoku: MutableMap<Int, MutableMap<Int, Int>> = mutableMapOf()
    private val solutionSudoku: MutableMap<Int, MutableMap<Int, Int>> = mutableMapOf()

    fun generateSudoku(difficulty: Difficulty): Pair<MutableMap<Int, MutableMap<Int, Int>>, MutableMap<Int, MutableMap<Int, Int>>> {
        // Clear previous values
        initialSudoku.clear()
        solutionSudoku.clear()

        // Generate a complete Sudoku solution
        generateSolution()

        // Create the initial Sudoku based on difficulty
        createInitialSudoku(difficulty)

        return Pair(initialSudoku, solutionSudoku)
    }

    private fun generateSolution() {
        // Initialize the solution grid with zeros
        for (i in 0..8) {
            solutionSudoku[i] = mutableMapOf()
            for (j in 0..8) {
                solutionSudoku[i]!![j] = 0
            }
        }

        // Use backtracking to fill the grid with a valid Sudoku solution
        fillGrid()
    }

    private fun fillGrid(): Boolean {
        for (row in 0..8) {
            for (col in 0..8) {
                if (solutionSudoku[row]!![col] == 0) {
                    val numbers = (1..9).shuffled()
                    for (num in numbers) {
                        if (isValid(row, col, num)) {
                            solutionSudoku[row]!![col] = num
                            if (fillGrid()) {
                                return true
                            }
                            solutionSudoku[row]!![col] = 0
                        }
                    }
                    return false
                }
            }
        }
        return true
    }

    private fun isValid(row: Int, col: Int, num: Int): Boolean {
        // Check if the number is not in the current row, column, and 3x3 subgrid
        for (i in 0..8) {
            if (solutionSudoku[row]!![i] == num || solutionSudoku[i]!![col] == num) {
                return false
            }
        }

        val startRow = row / 3 * 3
        val startCol = col / 3 * 3
        for (i in startRow until startRow + 3) {
            for (j in startCol until startCol + 3) {
                if (solutionSudoku[i]!![j] == num) {
                    return false
                }
            }
        }
        return true
    }

    private fun createInitialSudoku(difficulty: Difficulty) {
        // Copy the solution to the initial Sudoku
        for (i in 0..8) {
            initialSudoku[i] = mutableMapOf()
            for (j in 0..8) {
                initialSudoku[i]!![j] = solutionSudoku[i]!![j]!!
            }
        }

        // Remove numbers based on difficulty
        val numbersToRemove = when (difficulty) {
            Difficulty.SUPEREASY -> 15
            Difficulty.EASY -> 25
            Difficulty.MEDIUM -> 40
            Difficulty.HARD -> 50
            Difficulty.EXPERT -> 60
        }

        removeNumbers(numbersToRemove)
    }

    private fun removeNumbers(count: Int) {
        var removed = 0
        while (removed < count) {
            val row = Random.nextInt(0, 9)
            val col = Random.nextInt(0, 9)
            if (initialSudoku[row]!![col] != 0) {
                initialSudoku[row]!![col] = 0
                removed++
            }
        }
    }
}