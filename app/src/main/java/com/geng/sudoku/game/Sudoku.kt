package com.geng.sudoku.game

import android.app.Activity
import android.os.Build
import androidx.annotation.RequiresApi
import com.geng.sudoku.R
import com.geng.sudoku.SystemApplication
import com.geng.sudoku.helper.ConfigMainHelper
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class Sudoku(private val activity: Activity, private val playfield: Playfield) {
    val engine: SudokuEngine = SudokuEngine(playfield)
    val saver: SudokuSaver = SudokuSaver(playfield, engine)
    var running: Boolean = true
    var help: Boolean = ConfigMainHelper().readHelp(activity)

    fun waitPlayfieldReady() {
        //todo abbruchkriterium
        while(playfield.initialized==false){
            Thread.sleep(25)
        }
    }

    @OptIn(DelicateCoroutinesApi::class)
    fun general() {
        var finished = false
        // listen to button actions
        GlobalScope.launch {
            Thread.sleep(500)
            listenButtons()
        }

        GlobalScope.launch {
            Thread.sleep(500)
            updateMeatadata()
        }
    }

    fun continueGame() {
        this.waitPlayfieldReady()
        saver.restore(checkOnly=false)
        general()
    }

    fun setupGame(difficulty: SudokuGenerator.Difficulty) {
        saver.clear()
        this.waitPlayfieldReady()
        activity.runOnUiThread(Runnable {
            engine.newGame(difficulty)
        })
        general()
    }

    private fun listenButtons(): Boolean {
        var listState = 0
        while (running) {
            Thread.sleep(50)
            var newState = playfield.actions.size
            if (listState != newState){
                if ((SystemApplication.instance as SystemApplication).verbose) println("action.list.change: ${playfield.actions} ")
                val oldstate = listState
                listState = newState
                val actions = playfield.actions.subList(oldstate, newState)
                //val actionsCopy = actions.toList()
                synchronized(actions) {
                    for (action: PlayfieldAction in actions) {
                        val row = action.row
                        val col = action.col
                        if (action.buttonType == ButtonType.NUMPAD.toString()) {
                            val (hrow, hcol) = playfield.highlighted
                            var button = playfield.numpad[row][col]
                            val value = button.text.toString()
                            val changed = playfield.setNumber2HighlightedButton(value)

                            // update the value in the engine
                            if (changed) {
                                engine.updateSudoku(value.toInt(), hrow, hcol)
                            }
                            //engine todo

                        }

                        if (action.buttonType == ButtonType.FIELD.toString()) {
                            playfield.removeErrors() // remove and came back later if not corrected
                            var button = playfield.buttons[row][col]
                            val buttonText = button.text.toString()

                            if (buttonText == "") {
                                playfield.highlightButton(button, row, col)
                            } else {
                                button.text = ""
                                engine.updateSudoku(0, row, col)
                            }
                        }

                        if (action.buttonType == ButtonType.REVERT.toString()) {
                            playfield.removeErrors() // remove and came back later if not corrected
                            if (engine.sudoku_log.size >= 1) {
                                val logEntry = engine.sudoku_log.last()
                                engine.updateSudoku(logEntry.valueOld, logEntry.x, logEntry.y)
                                var button = playfield.buttons[logEntry.x][logEntry.y]
                                button.text =
                                    if (logEntry.valueOld == 0) "" else logEntry.valueOld.toString()
                                engine.sudoku_log = engine.sudoku_log.dropLast(2).toMutableList()
                            }
                        }

                        if (action.buttonType == ButtonType.WIZARD.toString()) {
                            if (help){
                                try {
                                    if(engine.validateOpenFields()>0) {
                                        val (row, col) = engine.wizard()
                                        val valueWizardField = engine.sudoku_solution[row][col]
                                        playfield.setWizardField(row, col, valueWizardField)
                                        engine.updateSudoku(valueWizardField, row, col)
                                    }
                                } catch (e: Exception) {
                                    println("An error occurred: ${e.message}")
                                } finally {
                                    println("")
                                }
                            } else {
                                playfield.helpNotActivated()
                            }
                        }
                    }
                }

                // save
                saver.save()

                // errors
                if (help){
                    playfield.setErrors(engine.validateForErrors())
                }

                // check finished
                if (engine.validateFinish()) {
                    saver.clear()
                    playfield.finish()
                }
            }
        }
        return false
    }


    fun saveAndStop() {
        running = false
    }

    private fun updateMeatadata() {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        val startTime = LocalDateTime.now()
        val savedDuration = Duration.ofMinutes(engine.durationMinutes.toLong()).plusSeconds(engine.durationSeconds.toLong())


        var metaTextvieldText = ""
        if (engine.hardness_level == SudokuGenerator.Difficulty.SUPEREASY.toString()){
            metaTextvieldText = playfield.activity.getString(R.string.btn_newgame_page_l1)
        }
        else if (engine.hardness_level == SudokuGenerator.Difficulty.EASY.toString()){
            metaTextvieldText = playfield.activity.getString(R.string.btn_newgame_page_l2)
        }
        else if (engine.hardness_level == SudokuGenerator.Difficulty.MEDIUM.toString()){
            metaTextvieldText = playfield.activity.getString(R.string.btn_newgame_page_l3)
        }
        else if (engine.hardness_level == SudokuGenerator.Difficulty.HARD.toString()){
            metaTextvieldText = playfield.activity.getString(R.string.btn_newgame_page_l4)
        }
        else if (engine.hardness_level == SudokuGenerator.Difficulty.EXPERT.toString()){
            metaTextvieldText = playfield.activity.getString(R.string.btn_newgame_page_l5)
        }
        activity.runOnUiThread(Runnable {
            val metaTextfieldLevel = playfield.textFieldLevel
            if (metaTextfieldLevel != null) {
                metaTextfieldLevel.text = metaTextvieldText
            }
        })

        while (running){

            // time
            val endTime = LocalDateTime.now()
            var duration = Duration.between(startTime, endTime)
            duration = duration.plus(savedDuration)
            val minutes = duration.toMinutes()
            engine.durationMinutes = minutes.toInt()
            val seconds = duration.seconds % 60
            engine.durationSeconds = seconds.toInt()
            val durationFormatted = String.format("%02d:%02d", minutes, seconds)

            // open
            val totalOpenFields = engine.validateOpenFields()
            activity.runOnUiThread(Runnable {
                playfield.updateMetadata(
                    durationFormatted,
                    totalOpenFields.toString(),
                    engine.errorCounter.toString()
                )
            })

            Thread.sleep(999)
        }

    }


}