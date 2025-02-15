package com.geng.sudoku.game

import android.content.Context
import com.geng.sudoku.SystemApplication
import com.google.gson.Gson
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileWriter
import java.io.IOException

const val file_name_save = "save.json"

class SudokuSaver(private val playfield: Playfield, private val engine: SudokuEngine) {
    val key_durationseconds = "durationseconds"
    val key_durationminutes = "durationminutes"
    val key_hardeness = "hardeness"
    val key_start = "start"
    val key_field = "field"
    val key_solution = "solution"
    val key_action = "action"
    val separator = "#"

    fun save() {
        var sudokuStateMap = emptyMap<String, Any>().toMutableMap()

        //duration
        sudokuStateMap[key_durationminutes] = engine.durationMinutes
        sudokuStateMap[key_durationseconds] = engine.durationSeconds

        //hardeness
        sudokuStateMap[key_hardeness] = engine.hardness_level

        //start values
        for (x in 0..8){
            for (y in 0..8){
                val value = engine.sudoku_start[x][y]
                val key ="$key_start$separator${x.toString()}$separator${y.toString()}"
                sudokuStateMap[key] = value
            }
        }

        //field values
        for (x in 0..8){
            for (y in 0..8){
                val value = engine.sudoku_field[x][y]
                val key ="$key_field$separator${x.toString()}$separator${y.toString()}"
                sudokuStateMap[key] = value
            }
        }

        //sudoku solution
        for (x in 0..8){
            for (y in 0..8){
                val value = engine.sudoku_solution[x][y]
                val key ="$key_solution$separator${x.toString()}$separator${y.toString()}"
                sudokuStateMap[key] = value
            }
        }

        if (false){
            //actions
            var counter = 0
            for (action:PlayfieldAction in playfield.actions){
                val row = action.row.toString()
                val col = action.col.toString()
                val action = action.buttonType.toString()

                val value = "$action$separator$row$separator$col"
                val key ="$key_action$separator${counter.toString()}"
                sudokuStateMap[key] = value
                counter += 1
            }
        }


        // write file
        write(sudokuStateMap)
        (SystemApplication.instance as SystemApplication).continueGame = true
    }

    fun clear() {
        val sudokuStateMap = emptyMap<String, Any>().toMutableMap()
        write(sudokuStateMap)
        (SystemApplication.instance as SystemApplication).continueGame = false
    }

    fun write(sudokuStateMap: MutableMap<String, Any>) {
        val context: Context? = (SystemApplication.instance as SystemApplication).context
        if (context != null) {
            val jsonString = Gson().toJson(sudokuStateMap)
            val file = File(context.filesDir, file_name_save)
            try {
                FileWriter(file).use { writer ->
                    writer.write(jsonString)
                }
                println("Savefile erfolgreich geschrieben: ${file.absolutePath}")
            } catch (e: IOException) {
                e.printStackTrace()
                println("Fehler beim Schreiben des Savefile: ${e.message}")
            }
        }
    }


    fun read(): String {
        val context: Context? = (SystemApplication.instance as SystemApplication).context
        if (context != null){
            val file = File(context.filesDir, file_name_save)
            return try {
                FileInputStream(file).use { inputStream ->
                    val content = inputStream.bufferedReader().use { it.readText() }
                    return content
                }
            } catch (e: IOException) {
                e.printStackTrace()
                println("Fehler beim Lesen der JSON-Datei: ${e.message}")
                return ""
            }
        } else {
            return ""
        }
    }

    fun restore(checkOnly: Boolean): Boolean {
        val saveFileContent: String = read()

        if (checkOnly){
            if (saveFileContent == "{}"){
                return false
            }
            return true
        }

        // json back to map
        val jsonObject = JSONObject(saveFileContent)
        val sudokuStateMap = mutableMapOf<String, Any>()
        jsonObject.keys().forEach { key ->
            sudokuStateMap[key] = jsonObject.get(key)
        }

        engine.durationMinutes = sudokuStateMap[key_durationminutes].toString().toInt()
        engine.durationSeconds = sudokuStateMap[key_durationseconds].toString().toInt()

        //hardeness
        engine.hardness_level = sudokuStateMap[key_hardeness].toString()

        //iterate map and revert previous game state
        for ((key,value) in sudokuStateMap) {

            // start fields
            if (key.startsWith(key_start)){
                val parts = key.split("#")
                val x = parts[1].toInt()
                val y = parts[2].toInt()
                engine.sudoku_start[x][y]=value as Int
            }

            // start fields
            if (key.startsWith(key_field)){
                val parts = key.split("#")
                val x = parts[1].toInt()
                val y = parts[2].toInt()
                engine.sudoku_field[x][y]=value as Int
            }

            // start solution
            if (key.startsWith(key_solution)){
                val parts = key.split("#")
                val x = parts[1].toInt()
                val y = parts[2].toInt()
                engine.sudoku_solution[x][y]=value as Int
            }
        }

        engine.sudoku_fields_2_buttons(engine.sudoku_field, false)
        engine.sudoku_fields_2_buttons(engine.sudoku_start, true)

        if (false) {
            // after the start field because they will recreate the last state
            var numberActions = 0
            for ((key,value) in sudokuStateMap) {
                if (key.startsWith(key_action)){
                    numberActions+=1
                }
            }
            val waitBetweenAction = (2000 / numberActions).toLong()
            for ((key,value) in sudokuStateMap) {
                // actions
                if (key.startsWith(key_action)){
                    val parts = value.toString().split("#")
                    val action = parts[0]
                    val row = parts[1].toInt()
                    val col = parts[2].toInt()
                    playfield.actions.add(PlayfieldAction(action, row, col))
                    //Thread.sleep(waitBetweenAction)
                }
            }
        }

        return true
    }


}