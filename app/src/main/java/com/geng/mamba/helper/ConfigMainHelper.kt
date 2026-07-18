package com.geng.mamba.helper

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import com.geng.mamba.SystemApplication
import com.geng.mamba.game.PlayfieldType
import org.json.JSONObject


const val preferenceName = "SudokuPreference"
const val preferenceKeyHelp = "SettingsHelp"
const val preferenceKeyLanguage = "SettingsLanguageSelected"
const val preferenceKeyDifficulty = "SettingsDifficultySelected"
const val preferenceKeyPlayfieldType = "SettingsPlayfieldTypeSelected"
const val preferenceKeyContinue = "ContinueValue"
const val preferenceKeyContinueState = "ContinueState"
const val preferenceKeyHighscores = "Highscores"
const val preferenceKeyGameStats = "GameStats"

data class HighscoreEntry(
    val points: Int,
    val timestamp: Long,
    val difficulty: String = "medium",
    val playfieldType: String = PlayfieldType.SQUARE.storageValue
)
data class GameStats(val gamesPlayed: Int, val metadata: Map<String, String> = emptyMap())



class ConfigMainHelper{
    private val defaultDifficulty = "medium"

    /**
     * Prueft, ob die Application bereits einen Context haelt.
     */
    fun hasContext(): Boolean {
        if ((SystemApplication.instance as SystemApplication).context != null){
            return true
        } else {
            return false
        }
    }

    /**
     * Speichert, ob ein Continue-Spielstand verfuegbar ist.
     */
    fun writeContinue(activity: Activity, continueState: Boolean) {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.putBoolean(preferenceKeyContinueState, continueState)
        editor.apply()
    }

    /**
     * Liest, ob ein Continue-Spielstand verfuegbar ist.
     */
    fun readContinue(activity: Activity): Boolean {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        return sharedPreferences.getBoolean(preferenceKeyContinueState, false)
    }

    /**
     * Speichert den serialisierten Continue-Spielstand.
     */
    fun writeContinueValues(activity: Activity, encodeToString: String) {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.putString(preferenceKeyContinue, encodeToString)
        editor.apply()
    }

    /**
     * Liest den serialisierten Continue-Spielstand.
     */
    fun readContinueValues(activity: Activity): String? {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        return sharedPreferences.getString(preferenceKeyContinue, "")
    }

    /**
     * Speichert die Highscore-Liste als kompakten Preference-String.
     */
    fun writeHighscores(activity: Activity, highscores: List<HighscoreEntry>) {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        val encoded = highscores.joinToString(";") {
            "${it.points}|${it.timestamp}|${normalizeDifficulty(it.difficulty)}|" +
                normalizePlayfieldType(it.playfieldType)
        }
        editor.putString(preferenceKeyHighscores, encoded)
        editor.apply()
    }

    /**
     * Liest und dekodiert die gespeicherte Highscore-Liste.
     */
    fun readHighscores(activity: Activity): List<HighscoreEntry> {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val raw = sharedPreferences.getString(preferenceKeyHighscores, "") ?: ""
        if (raw.isBlank()) {
            return emptyList()
        }
        return raw.split(";")
            .mapNotNull { entry ->
                val parts = entry.split("|")
                if (parts.size < 2) {
                    null
                } else {
                    val points = parts[0].toIntOrNull()
                    val timestamp = parts[1].toLongOrNull()
                    val difficulty = normalizeDifficulty(parts.getOrNull(2) ?: defaultDifficulty)
                    val playfieldType = normalizePlayfieldType(
                        parts.getOrNull(3) ?: PlayfieldType.SQUARE.storageValue
                    )
                    if (points == null || timestamp == null) {
                        null
                    } else {
                        HighscoreEntry(points, timestamp, difficulty, playfieldType)
                    }
                }
            }
    }

    /**
     * Fuegt einen Highscore hinzu und begrenzt die Liste auf die letzten 100 Eintraege.
     */
    fun addHighscore(
        activity: Activity,
        points: Int,
        timestamp: Long,
        difficulty: String = readDifficulty(activity),
        playfieldType: String = readPlayfieldType(activity).storageValue
    ) {
        val highscores = readHighscores(activity).toMutableList()
        highscores.add(
            HighscoreEntry(
                points,
                timestamp,
                normalizeDifficulty(difficulty),
                normalizePlayfieldType(playfieldType)
            )
        )
        val trimmed = highscores
            .groupBy {
                normalizeDifficulty(it.difficulty) to normalizePlayfieldType(it.playfieldType)
            }
            .values
            .flatMap { entries -> entries.sortedBy { it.timestamp }.takeLast(100) }
        writeHighscores(activity, trimmed)
    }

    /**
     * Vereinheitlicht gespeicherte und angezeigte Schwierigkeitsbezeichnungen.
     */
    fun normalizeDifficulty(difficulty: String): String {
        return when (difficulty.lowercase()) {
            "easy" -> "easy"
            "hard", "difficult" -> "hard"
            else -> "medium"
        }
    }

    fun normalizePlayfieldType(playfieldType: String?): String {
        return PlayfieldType.fromStorageValue(playfieldType).storageValue
    }

    /**
     * Speichert Spielstatistiken inklusive optionaler Metadaten als JSON.
     */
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

    /**
     * Liest Spielstatistiken und faellt bei ungueltigem JSON auf leere Stats zurueck.
     */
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

    /**
     * Erhoeht den Zaehler der gespielten Runden um eins.
     */
    fun incrementGamesPlayed(context: Context) {
        val stats = readGameStats(context)
        writeGameStats(context, stats.copy(gamesPlayed = stats.gamesPlayed + 1))
    }

    /**
     * Speichert, ob die Hilfe aktiv ist.
     */
    @SuppressLint("CommitPrefEdits")
    fun writeHelp(activity: Activity, active: Boolean) {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.putBoolean(preferenceKeyHelp, active)
        editor.apply()
    }

    /**
     * Liest, ob die Hilfe aktiv ist.
     */
    fun readHelp(activity: Activity): Boolean {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        return sharedPreferences.getBoolean(preferenceKeyHelp, false)
    }

    /**
     * Speichert beim ersten App-Start einmalig die passende Geraetesprache.
     */
    fun initializeLanguage(activity: Activity): String {
        val preferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        if (preferences.contains(preferenceKeyLanguage)) {
            return preferences.getString(preferenceKeyLanguage, "English") ?: "English"
        }
        val initialLanguage = getDefaultLanguage()
        preferences.edit().putString(preferenceKeyLanguage, initialLanguage).apply()
        return initialLanguage
    }

    /**
     * Speichert die ausgewaehlte Sprache.
     */
    @SuppressLint("CommitPrefEdits")
    fun writeLanguage(activity: Activity, language: String) {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.putString(preferenceKeyLanguage, language)
        editor.apply()
    }

    /**
     * Liest die ausgewaehlte Sprache fuer eine Activity.
     */
    fun readLanguage(activity: Activity): String? {
        //val sharedPreferences2 = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        //val editor = sharedPreferences2.edit()
        //editor.remove(preferenceKeyLanguage)
        //editor.apply()

        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        return sharedPreferences.getString(preferenceKeyLanguage, getDefaultLanguage())
    }

    /**
     * Liest die ausgewaehlte Sprache fuer einen beliebigen Context.
     */
    fun readLanguage(context: Context): String? {
        val sharedPreferences = context.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        return sharedPreferences.getString(preferenceKeyLanguage, getDefaultLanguage())
    }

    /**
     * Speichert die ausgewaehlte Schwierigkeit.
     */
    fun writeDifficulty(activity: Activity, difficulty: String) {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.putString(preferenceKeyDifficulty, difficulty)
        editor.apply()
    }

    /**
     * Liest die Schwierigkeit und initialisiert bei fehlendem Wert den Standard.
     */
    fun readDifficulty(activity: Activity): String {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val storedDifficulty = sharedPreferences.getString(preferenceKeyDifficulty, null)
        if (storedDifficulty == null) {
            writeDifficulty(activity, defaultDifficulty)
            return defaultDifficulty
        }
        return storedDifficulty
    }

    fun writePlayfieldType(activity: Activity, playfieldType: PlayfieldType) {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val previousType = PlayfieldType.fromStorageValue(
            sharedPreferences.getString(
                preferenceKeyPlayfieldType,
                PlayfieldType.SQUARE.storageValue
            )
        )
        sharedPreferences
            .edit()
            .putString(preferenceKeyPlayfieldType, playfieldType.storageValue)
            .apply()
        if (previousType != playfieldType) {
            Continue().clear(activity)
        }
    }

    fun readPlayfieldType(activity: Activity): PlayfieldType {
        val sharedPreferences = activity.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        return PlayfieldType.fromStorageValue(
            sharedPreferences.getString(
                preferenceKeyPlayfieldType,
                PlayfieldType.SQUARE.storageValue
            )
        )
    }

    /**
     * Uebersetzt eine Schwierigkeit in das Ziel fuer besetzte Spielflaeche.
     */
    fun occupiedAreaGoalForDifficulty(difficulty: String): Double {
        return when (difficulty.lowercase()) {
            "easy" -> 50.0 //TODO
            "medium" -> 60.0
            "hard" -> 70.0
            else -> 50.0
        }
    }

    /**
     * Liefert die zusaetzlichen Leben fuer eine Schwierigkeit.
     */
    fun extraLivesForDifficulty(difficulty: String): Int {
        return when (difficulty.lowercase()) {
            "easy" -> 2
            "medium" -> 1
            "hard" -> 0
            else -> 1
        }
    }



}
