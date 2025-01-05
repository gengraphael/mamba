package com.geng.sudoku.helper

import android.content.Context
import com.google.gson.Gson
import java.io.InputStreamReader
import java.io.File

val file_name_config = "config_main.json"

data class ConfigMain(
    val language_selected: String,
    val language_available: List<String>,
    val name: String)

class ConfigMainHelper {
    companion object{
        fun read(context: Context): ConfigMain{
            val assetManager = context.assets
            val inputStream = assetManager.open(file_name_config)
            val reader = InputStreamReader(inputStream)
            return Gson().fromJson(reader, ConfigMain::class.java)
        }

        fun write(context: Context, config: ConfigMain){
            val jsonString = Gson().toJson(config)
            val file = File(context.filesDir, file_name_config)
            file.writeText(jsonString)
        }
    }
}


