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
    fun general(){
        // listen to button actions
        GlobalScope.launch {
            listenButtons()
        }
    }

    fun continueGame() {
        this.waitPlayfieldReady()
        saver.restore(checkOnly=false)
        general()
    }

    fun setupGame(hardness: ManagerNewGame.GAMEHARDNESS) {
        saver.clear()
        this.waitPlayfieldReady()
        engine.newGame(hardness)
        general()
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

                    if (action.buttonType == ButtonType.REVERT.toString()){
                        val lastAction = playfield.actions[playfield.actions.size - 2]
                        if(lastAction.buttonType == )
                    }
                }
                saver.save()
            }
        }
    }


    fun saveAndStop() {
        running = false
    }


}