package com.geng.sudoku.game

import com.geng.sudoku.SystemApplication
import com.geng.sudoku.helper.ManagerNewGame
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

class Sudoku(private val playfield: Playfield) {
    val engine: SudokuEngine = SudokuEngine(playfield)
    val saver: SudokuSaver = SudokuSaver(playfield, engine)
    var running: Boolean = true

    fun waitPlayfieldReady() {
        //todo abbruchkriterium
        while(playfield.initialized==false){
            Thread.sleep(25)
        }
    }

    @OptIn(DelicateCoroutinesApi::class)
    fun setupGame(hardness: ManagerNewGame.GAMEHARDNESS) {
        // wait until playfield intialized
        this.waitPlayfieldReady()

        // todo
        val continueGame: Boolean = this.isContinue()

        if (continueGame) {
            // continue with previous game
            saver.restore(checkOnly=false)
        } else {
            // new game
            engine.newGame(hardness)
        }

        // listen to button actions
        GlobalScope.launch {
            listenButtons()
        }
    }

    private fun listenButtons(){
        var listState = 0
        while (running) {
            Thread.sleep(250)
            var newState = playfield.actions.size
            if (listState != newState){
                if ((SystemApplication.instance as SystemApplication).verbose) println("action.list.change: ${playfield.actions} ")
                val oldstate = listState
                listState = newState
                val actions = playfield.actions.subList(oldstate, newState)
                for (action:PlayfieldAction in actions){
                    val row = action.row
                    val col = action.col
                    if (action.buttonType == ButtonType.NUMPAD.toString()){
                        val (hrow, hcol) = playfield.highlighted
                        var button = playfield.numpad[row][col]
                        val value = button.text.toString()
                        val changed = playfield.setNumber2HighlightedButton(value)

                        // update the value in the engine
                        if (changed){
                            engine.updateSudoku(value.toInt(), hrow, hcol)
                        }
                        //engine todo
                    }

                    if (action.buttonType == ButtonType.FIELD.toString()){
                        var button = playfield.buttons[row][col]
                        val buttonText = button.text.toString()

                        if (buttonText == ""){
                            playfield.highlightButton(button, row, col)
                        } else {
                            button.text = ""
                        }
                    }
                }
                saver.save()
            }
        }
    }

    private fun isContinue(): Boolean {
        return saver.restore(checkOnly=true)
    }

    fun saveAndStop() {
        running = false
    }
}