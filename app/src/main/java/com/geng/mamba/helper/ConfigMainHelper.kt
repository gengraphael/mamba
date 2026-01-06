package com.geng.mamba.helper

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import com.geng.mamba.SystemApplication
import org.json.JSONObject


const val preferenceName = "SudokuPreference"
const val preferenceKeyHelp = "SettingsHelp"
const val preferenceKeyLanguage = "SettingsLanguageSelected"
const val preferenceKeyDifficulty = "SettingsDifficultySelected"
const val preferenceKeyContinue = "ContinueValue"
const val preferenceKeyContinueState = "ContinueState"
const val preferenceKeyHighscores = "Highscores"
const val preferenceKeyGameStats = "GameStats"

data class HighscoreEntry(val points: Int, val timestamp: Long)
data class GameStats(val gamesPlayed: Int, val metadata: Map<String, String> = emptyMap())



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

    fun writeHighscores(activity: Activity, highscores: List<HighscoreEntry>) {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        val encoded = highscores.joinToString(";") { "${it.points}|${it.timestamp}" }
        editor.putString(preferenceKeyHighscores, encoded)
        editor.apply()
    }

    fun readHighscores(activity: Activity): List<HighscoreEntry> {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val raw = sharedPreferences.getString(preferenceKeyHighscores, "") ?: ""
        if (raw.isBlank()) {
            return emptyList()
        }
        return raw.split(";")
            .mapNotNull { entry ->
                val parts = entry.split("|")
                if (parts.size != 2) {
                    null
                } else {
                    val points = parts[0].toIntOrNull()
                    val timestamp = parts[1].toLongOrNull()
                    if (points == null || timestamp == null) null else HighscoreEntry(points, timestamp)
                }
            }
    }

    fun addHighscore(activity: Activity, points: Int, timestamp: Long) {
        val highscores = readHighscores(activity).toMutableList()
        highscores.add(HighscoreEntry(points, timestamp))
        val trimmed = highscores.sortedBy { it.timestamp }.takeLast(100)
        writeHighscores(activity, trimmed)
    }

    fun writeGameStats(context: Context, stats: GameStats) {
        val sharedPreferences = context.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        val metadataJson = JSONObject()
        for ((key, value) in stats.metadata) {
            metadataJson.put(key, value)
        }
        val root = JSONObject()
        root.put("gamesPlayed", stats.gamesPlayed)
        root.put("metadata", metadataJson)
        editor.putString(preferenceKeyGameStats, root.toString())
        editor.apply()
    }

    fun readGameStats(context: Context): GameStats {
        val sharedPreferences = context.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val raw = sharedPreferences.getString(preferenceKeyGameStats, "") ?: ""
        if (raw.isBlank()) {
            return GameStats(gamesPlayed = 0)
        }
        return try {
            val root = JSONObject(raw)
            val gamesPlayed = root.optInt("gamesPlayed", 0)
            val metadataObject = root.optJSONObject("metadata") ?: JSONObject()
            val metadata = mutableMapOf<String, String>()
            val keys = metadataObject.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                metadata[key] = metadataObject.optString(key, "")
            }
            GameStats(gamesPlayed = gamesPlayed, metadata = metadata)
        } catch (e: Exception) {
            GameStats(gamesPlayed = 0)
        }
    }

    fun incrementGamesPlayed(context: Context) {
        val stats = readGameStats(context)
        writeGameStats(context, stats.copy(gamesPlayed = stats.gamesPlayed + 1))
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
            "easy" -> 50.0 //TODO
            "medium" -> 60.0
            "hard" -> 70.0
            else -> 50.0
        }
    }



}
