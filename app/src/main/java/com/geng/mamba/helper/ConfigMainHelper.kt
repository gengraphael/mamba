package com.geng.mamba.helper

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import com.geng.mamba.SystemApplication


const val preferenceName = "SudokuPreference"
const val preferenceKeyHelp = "SettingsHelp"
const val preferenceKeyLanguage = "SettingsLanguageSelected"
const val preferenceKeyDifficulty = "SettingsDifficultySelected"
const val preferenceKeyContinue = "ContinueValue"
const val preferenceKeyContinueState = "ContinueState"



class ConfigMainHelper{
    private val defaultDifficulty = "medium"

    fun hasContext(): Boolean {
        if ((SystemApplication.instance as SystemApplication).context != null){
            return true
        } else {
            return false
        }
    }

    fun writeContinue(activity: Activity, continueState: Boolean) {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.putBoolean(preferenceKeyContinueState, continueState)
        editor.apply()
    }

    fun readContinue(activity: Activity): Boolean {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        return sharedPreferences.getBoolean(preferenceKeyContinueState, false)
    }

    fun writeContinueValues(activity: Activity, encodeToString: String) {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.putString(preferenceKeyContinue, encodeToString)
        editor.apply()
    }

    fun readContinueValues(activity: Activity): String? {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        return sharedPreferences.getString(preferenceKeyContinue, "")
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
        //val sharedPreferences2 = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        //val editor = sharedPreferences2.edit()
        //editor.remove(preferenceKeyLanguage)
        //editor.apply()

        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        return sharedPreferences.getString(preferenceKeyLanguage, getDefaultLanguage())
    }

    fun readLanguage(context: Context): String? {
        val sharedPreferences = context.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        return sharedPreferences.getString(preferenceKeyLanguage, getDefaultLanguage())
    }

    fun writeDifficulty(activity: Activity, difficulty: String) {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.putString(preferenceKeyDifficulty, difficulty)
        editor.apply()
    }

    fun readDifficulty(activity: Activity): String {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val storedDifficulty = sharedPreferences.getString(preferenceKeyDifficulty, null)
        if (storedDifficulty == null) {
            writeDifficulty(activity, defaultDifficulty)
            return defaultDifficulty
        }
        return storedDifficulty
    }

    fun occupiedAreaGoalForDifficulty(difficulty: String): Double {
        return when (difficulty.lowercase()) {
            "easy" -> 10.0 //TODO
            "hard" -> 70.0
            else -> 60.0
        }
    }



}

