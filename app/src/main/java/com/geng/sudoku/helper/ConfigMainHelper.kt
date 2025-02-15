package com.geng.sudoku.helper

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import com.geng.sudoku.SystemApplication
import com.google.gson.Gson
import java.io.File
import java.io.FileWriter
import java.io.IOException
import java.io.FileInputStream

const val file_name_config = "config_main.json"

const val preferenceName = "SudokuPreference"
const val preferenceKeyHelp = "SettingsHelp"
const val preferenceKeyLanguage = "SettingsLanguageSelected"

data class ConfigMain(
    var languageSelected: String,
    val languageAvailable: List<String>,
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

        fun writeLanguageSelected(language: String): Boolean {
            if (ConfigMainHelper().hasContext()){
                val config: ConfigMain? = ConfigMainHelper().read()
                if (config != null) {
                    println("Config - readed: $config")
                    val newconfig = config.copy(languageSelected = language)
                    ConfigMainHelper().write(newconfig)
                    println("Config - write_languageSelected: $newconfig")
                    return true
                }
            }
            return false
        }

        private fun write(config: ConfigMain){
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

    @SuppressLint("CommitPrefEdits")
    fun writeHelp(activity: Activity, active: Boolean) {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.putBoolean(preferenceKeyHelp, active)
        editor.apply()
    }

    fun readHelp(activity: Activity): Boolean {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        return sharedPreferences.getBoolean(preferenceKeyHelp, false)
    }

    @SuppressLint("CommitPrefEdits")
    fun writeLanguage(activity: Activity, language: String) {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.putString(preferenceKeyLanguage, language)
        editor.apply()
    }

    fun readLanguage(activity: Activity): String? {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        return sharedPreferences.getString(preferenceKeyLanguage, "English")
    }

}


