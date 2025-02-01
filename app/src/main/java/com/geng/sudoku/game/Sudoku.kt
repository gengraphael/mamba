package com.geng.sudoku.game

import com.geng.sudoku.helper.ManagerNewGame

class Sudoku(private val playfield: Playfield) {
    val engine: SudokuEngine = SudokuEngine(playfield)

    fun waitPlayfieldReady() {
        //todo abbruchkriterium
        while(playfield.initialized==false){
            Thread.sleep(25)
        }
    }

    fun setupGame(hardness: ManagerNewGame.GAMEHARDNESS) {
        // wait until playfield intialized
        this.waitPlayfieldReady()

        // todo
        val continue_game: Boolean = this.checkContinue()

        if (continue_game) {
            // todo
        } else {
            // new game
            engine.newGame(hardness)

        }
    }

    private fun checkContinue(): Boolean {
        //todo
        return false
    }
}