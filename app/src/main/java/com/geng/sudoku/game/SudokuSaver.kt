package com.geng.sudoku.game

import android.app.Activity
import android.os.Build
import androidx.annotation.RequiresApi
import com.geng.sudoku.SystemApplication
import com.geng.sudoku.helper.ConfigMainHelper
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.util.Base64

const val file_name_save = "save.json"

class SudokuSaver(private val playfield: Playfield, private val engine: SudokuEngine) {
    val cmh =  ConfigMainHelper()
    val key_durationseconds = "durationseconds"
    val key_durationminutes = "durationminutes"
    val key_hardeness = "hardeness"
    val key_start = "start"
    val key_field = "field"
    val key_solution = "solution"
    val key_action = "action"
    val separator = "#"

    fun save(activity: Activity) {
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
        write(activity, sudokuStateMap)
        cmh.writeContinue(activity, true)
    }

    fun clear(activity: Activity) {
        val sudokuStateMap = emptyMap<String, Any>().toMutableMap()
        write(activity, sudokuStateMap)
        cmh.writeContinue(activity, false)
    }

    fun write(activity: Activity, sudokuStateMap: MutableMap<String, Any>) {
        val byteArrayOutputStream = ByteArrayOutputStream()
        val objectOutputStream = ObjectOutputStream(byteArrayOutputStream)
        objectOutputStream.writeObject(sudokuStateMap)
        objectOutputStream.close()
        cmh.writeContinueValues(activity, Base64.getEncoder().encodeToString(byteArrayOutputStream.toByteArray()))
    }


    @RequiresApi(Build.VERSION_CODES.O)
    fun read(activity: Activity): Map<String, Any> {
        val contentBase64 = cmh.readContinueValues(activity)
        val bytes = Base64.getDecoder().decode(contentBase64)
        val byteArrayInputStream = ByteArrayInputStream(bytes)
        val objectInputStream = ObjectInputStream(byteArrayInputStream)
        val saveFileContent = objectInputStream.readObject()

        if (saveFileContent is String){
            return mutableMapOf<String, Any>()
        }
        return  saveFileContent as MutableMap<String, Any>
    }

    fun restore(activity: Activity, checkOnly: Boolean): Boolean {
        val sudokuStateMap = read(activity)

        if (checkOnly){
            if (sudokuStateMap is Map<*, *> && sudokuStateMap.isEmpty()){
                return false
            }
            return true
        }

        // json back to map
        //val jsonObject = JSONObject(saveFileContent)
        //val sudokuStateMap = mutableMapOf<String, Any>()
        //jsonObject.keys().forEach { key ->
        //    sudokuStateMap[key] = jsonObject.get(key)
        //}

        //var sudokuStateMap = mutableMapOf<String, Any>()
        //if (savefile is Map<*, *>){
        //    sudokuStateMap = savefile as MutableMap<String, Any>
        //}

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