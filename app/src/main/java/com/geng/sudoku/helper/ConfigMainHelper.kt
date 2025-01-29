package com.geng.sudoku.helper

import android.content.Context
import com.geng.sudoku.SystemApplication
import com.google.gson.Gson
import java.io.File
import java.io.FileWriter
import java.io.IOException
import java.io.FileInputStream

val file_name_config = "config_main.json"

data class ConfigMain(
    var language_selected: String,
    val language_available: List<String>,
    val name: String)

class ConfigMainHelper{


        fun hasContext(): Boolean {
            if ((SystemApplication.instance as SystemApplication).context != null){
                return true
            } else {
                return false
            }
        }

        fun read(): ConfigMain? {
            val context: Context? = (SystemApplication.instance as SystemApplication).context
            if (context != null){
                //val assetManager = context.assets
                //val inputStream = assetManager.open(file_name_config)
                //val reader = InputStreamReader(inputStream)
                //return Gson().fromJson(reader, ConfigMain::class.java)

                val file = File(context.filesDir, file_name_config)
                return try {
                    FileInputStream(file).use { inputStream ->
                        val content = inputStream.bufferedReader().use { it.readText() }
                        return Gson().fromJson(content, ConfigMain::class.java)
                    }
                } catch (e: IOException) {
                    e.printStackTrace()
                    println("Fehler beim Lesen der JSON-Datei: ${e.message}")
                    null
                }
            } else {
                return null
            }
        }

        fun write_language_selected(language: String): Boolean {
            if (ConfigMainHelper().hasContext()){
                val config: ConfigMain? = ConfigMainHelper().read()
                if (config != null) {
                    println("Config - readed: $config")
                    val newconfig = config.copy(language_selected = language)
                    ConfigMainHelper().write(newconfig)
                    println("Config - write_language_selected: $newconfig")
                    return true
                }
            }
            return false
        }

        fun write(config: ConfigMain){
            val context: Context? = (SystemApplication.instance as SystemApplication).context
            if (context != null){
                val jsonString = Gson().toJson(config)
                //val file = File(context.filesDir, file_name_config)
                //file.writeText(jsonString)

                val file = File(context.filesDir, file_name_config)
                try {
                    FileWriter(file).use { writer ->
                        writer.write(jsonString)
                    }
                    println("JSON-Datei erfolgreich geschrieben: ${file.absolutePath}")
                } catch (e: IOException) {
                    e.printStackTrace()
                    println("Fehler beim Schreiben der JSON-Datei: ${e.message}")
                }

            }
        }

}


