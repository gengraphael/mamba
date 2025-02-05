package com.geng.sudoku.game

import android.content.Context
import android.widget.Button
import com.geng.sudoku.SystemApplication
import com.geng.sudoku.helper.ConfigMain
import com.geng.sudoku.helper.file_name_config
import com.google.gson.Gson
import java.io.File
import java.io.FileInputStream
import java.io.FileWriter
import java.io.IOException

const val file_name_save = "save.json"

class SudokuSaver(private val playfield: Playfield, private val engine: SudokuEngine) {
    val key_hardeness = "hardeness"
    val key_start = "start"
    val key_field = "field"
    val key_action = "action"
    val separator = "#"

    fun save() {
        var sudokuStateMap = emptyMap<String, Any>().toMutableMap()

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

        // write file
        // sudokuStateMap = emptyMap<String, Any>().toMutableMap()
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
        val saveFileContent = read()

        if (checkOnly){
            if (saveFileContent == "{}"){
                return false
            }
            return true
        }
        return true
    }
}