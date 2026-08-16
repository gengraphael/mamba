package com.geng.mamba.helper

import android.app.Activity
import com.geng.mamba.game.Gameplay
import com.geng.mamba.game.PlayfieldType
import com.geng.mamba.game.Point
import com.geng.mamba.game.Spider
import org.json.JSONArray
import org.json.JSONObject

data class ContinueState(
    val stageIndex: Int,
    val playfieldType: PlayfieldType,
    val totalPoints: Int,
    val mambaPosition: Point,
    val spiderPosition: Point,
    val spiderWayLineUnbiten: Boolean,
    val spiderWayPoints: List<Point>,
    val spiderNetSegments: List<List<Point>>,
    val spiderNets: List<List<Point>>,
    val occupiedAreaPercentageLast: Double,
    val elapsedDurationMillis: Long,
    val stageElapsedDurationMillis: Long,
    val remainingLives: Int,
    val lifeBonusAwardedForCurrentStage: Boolean
)

class Continue {
    companion object {
        private const val continueVersion = 8
        private const val legacyStageBonusElapsedFallbackMillis = 60_000L
        private var allowSaveOnBack = true
    }

    /**
     * Erlaubt das Speichern eines Continue-Spielstands beim Zuruecknavigieren.
     */
    fun allowSavingOnBack() {
        allowSaveOnBack = true
    }

    /**
     * Beendet Continue-Speicherung nach Gameover und loescht alte Spielstaende.
     */
    fun onGameOver(activity: Activity) {
        allowSaveOnBack = false
        clear(activity)
    }

    /**
     * Bereitet einen neuen Spielstart vor und entfernt vorhandene Continue-Daten.
     */
    fun onNewGameStart(activity: Activity) {
        allowSaveOnBack = true
        clear(activity)
    }

    /**
     * Speichert den aktuellen Spielzustand, wenn der Spieler die Spielseite verlaesst.
     */
    fun onBackPressed(activity: Activity, gameplay: Gameplay) {
        saveRunningGame(activity, gameplay)
    }

    /**
     * Speichert einen laufenden Spielstand auch bei Hintergrundwechseln oder Activity-Neustarts.
     */
    fun saveRunningGame(activity: Activity, gameplay: Gameplay) {
        if (!allowSaveOnBack) {
            return
        }
        saveState(activity, createState(gameplay))
    }

    private fun createState(gameplay: Gameplay): ContinueState {
        return ContinueState(
            stageIndex = gameplay.currentStageIndex,
            playfieldType = Masterdata.playfieldType,
            totalPoints = Masterdata.totalPoints,
            mambaPosition = Masterdata.mambaPosition.deepCopy(),
            spiderPosition = Masterdata.spiderPosition.deepCopy(),
            spiderWayLineUnbiten = Masterdata.isSpiderWayLineUnbiten(),
            spiderWayPoints = Masterdata.spiderWayPointsSnapshot().map { it.deepCopy() },
            spiderNetSegments = Masterdata.spiderNetSegmentsSnapshot().map { segment -> segment.map { it.deepCopy() } },
            spiderNets = Masterdata.spiderNetsSnapshot().map { polygon -> polygon.map { it.deepCopy() } },
            occupiedAreaPercentageLast = Masterdata.occupiedAreaPercentageLast,
            elapsedDurationMillis = Masterdata.currentGameDurationMillis(),
            stageElapsedDurationMillis = Masterdata.currentStageDurationMillis(),
            remainingLives = Masterdata.remainingLives,
            lifeBonusAwardedForCurrentStage = Masterdata.lifeBonusAwardedForCurrentStage
        )
    }

    /**
     * Prueft, ob ein lesbarer Continue-Spielstand vorhanden ist.
     */
    fun hasValidContinue(activity: Activity): Boolean {
        val state = readState(activity)
        if (state == null) {
            clear(activity)
        }
        return state != null
    }

    /**
     * Liest den gespeicherten Continue-Spielstand aus den Preferences.
     */
    fun readState(activity: Activity): ContinueState? {
        if (!ConfigMainHelper().readContinue(activity)) {
            return null
        }
        val raw = ConfigMainHelper().readContinueValues(activity)
        if (raw.isNullOrBlank()) {
            return null
        }
        return parseState(raw)
    }

    /**
     * Liest einen Continue-Spielstand und verwirft ungueltige Stage-Indizes.
     */
    fun readValidState(activity: Activity): ContinueState? {
        val state = readState(activity) ?: return null
        if (state.stageIndex < 0) {
            return null
        }
        return state
    }

    /**
     * Uebertraegt einen gespeicherten Continue-Spielstand in Masterdata und sichtbare Views.
     */
    fun applyState(
        activity: Activity,
        spider: Spider,
        state: ContinueState
    ): ContinueState {
        if (state.stageIndex < 0) {
            throw IllegalArgumentException("Invalid continue stage index.")
        }

        Masterdata.defaults(activity)
        Masterdata.setSpiderWayLineUnbiten(state.spiderWayLineUnbiten)
        Masterdata.totalPoints = state.totalPoints
        Masterdata.occupiedAreaPercentageLast = state.occupiedAreaPercentageLast
        Masterdata.remainingLives = state.remainingLives.coerceAtLeast(0)
        Masterdata.lifeBonusAwardedForCurrentStage = state.lifeBonusAwardedForCurrentStage
        Masterdata.mambaPosition = state.mambaPosition.deepCopy()
        Masterdata.spiderPosition = state.spiderPosition.deepCopy()
        Masterdata.replaceSpiderWayPoints(state.spiderWayPoints)
        Masterdata.restoreSpiderNetSegments(state.spiderNetSegments, activity)
        Masterdata.startGameTimer(activity, state.elapsedDurationMillis)

        state.spiderNets.forEach { polygon ->
            Masterdata.addSpiderNetPolygon(polygon.map { it.deepCopy() }.toMutableList(), activity)
        }

        Masterdata.updatePointsText(activity, Masterdata.totalPoints)
        Masterdata.updateLivesText(activity)
        Masterdata.updateOccupiedAreaText(activity)
        Masterdata.updateStageAreaText(activity, (state.stageIndex + 1).toString())

        spider.ensureSpiderNetsView()
        spider.ensureSpiderWayLine()

        return state
    }

    /**
     * Serialisiert und speichert einen Continue-Spielstand in SharedPreferences.
     */
    private fun saveState(activity: Activity, state: ContinueState) {
        val json = JSONObject().apply {
            put("version", continueVersion)
            put("stageIndex", state.stageIndex)
            put("playfieldType", state.playfieldType.storageValue)
            put("totalPoints", state.totalPoints)
            put("mambaPosition", encodePoint(state.mambaPosition))
            put("spiderPosition", encodePoint(state.spiderPosition))
            put("spiderWayLineUnbiten", state.spiderWayLineUnbiten)
            put("spiderWayPoints", encodePoints(state.spiderWayPoints))
            put("spiderNetSegments", encodePolygons(state.spiderNetSegments))
            put("spiderNets", encodePolygons(state.spiderNets))
            put("occupiedAreaPercentageLast", state.occupiedAreaPercentageLast)
            put("elapsedDurationMillis", state.elapsedDurationMillis)
            put("stageElapsedDurationMillis", state.stageElapsedDurationMillis)
            put("remainingLives", state.remainingLives)
            put("lifeBonusAwardedForCurrentStage", state.lifeBonusAwardedForCurrentStage)
        }
        ConfigMainHelper().writeContinueValues(activity, json.toString())
        ConfigMainHelper().writeContinue(activity, true)
    }

    /**
     * Dekodiert einen gespeicherten JSON-Spielstand oder gibt null bei Fehlern zurueck.
     */
    private fun parseState(raw: String): ContinueState? {
        return try {
            val json = JSONObject(raw)
            val version = json.optInt("version", 0)
            if (version !in 2..continueVersion) {
                return null
            }
            val stageIndex = if (json.has("stageIndex")) {
                json.getInt("stageIndex")
            } else {
                json.getInt("levelIndex")
            }
            val playfieldType = if (version >= 6) {
                PlayfieldType.fromStorageValue(json.optString("playfieldType"))
            } else {
                PlayfieldType.SQUARE
            }
            val totalPoints = json.getInt("totalPoints")
            val mambaPosition = decodePoint(json.getJSONObject("mambaPosition")) ?: return null
            val spiderPosition = decodePoint(json.getJSONObject("spiderPosition")) ?: return null
            val spiderWayLineUnbiten = json.optBoolean("spiderWayLineUnbiten", true)
            val spiderWayPoints = decodePoints(json.getJSONArray("spiderWayPoints"))
            val spiderNetSegments = if (json.has("spiderNetSegments")) {
                decodePolygons(json.getJSONArray("spiderNetSegments"))
            } else {
                emptyList()
            }
            val spiderNets = decodePolygons(json.getJSONArray("spiderNets"))
            val occupiedAreaPercentageLast = json.optDouble("occupiedAreaPercentageLast", 0.0)
            val elapsedDurationMillis = json.optLong("elapsedDurationMillis", 0L)
            val stageElapsedDurationMillis = if (json.has("stageElapsedDurationMillis")) {
                json.optLong("stageElapsedDurationMillis", legacyStageBonusElapsedFallbackMillis)
            } else {
                legacyStageBonusElapsedFallbackMillis
            }
            val remainingLives = json.optInt("remainingLives", 0)
            val lifeBonusAwardedForCurrentStage = if (json.has("lifeBonusAwardedForCurrentStage")) {
                json.optBoolean("lifeBonusAwardedForCurrentStage", false)
            } else {
                json.optBoolean("lifeBonusAwardedForCurrentLevel", false)
            }
            ContinueState(
                stageIndex = stageIndex,
                playfieldType = playfieldType,
                totalPoints = totalPoints,
                mambaPosition = mambaPosition,
                spiderPosition = spiderPosition,
                spiderWayLineUnbiten = spiderWayLineUnbiten,
                spiderWayPoints = spiderWayPoints,
                spiderNetSegments = spiderNetSegments,
                spiderNets = spiderNets,
                occupiedAreaPercentageLast = occupiedAreaPercentageLast,
                elapsedDurationMillis = elapsedDurationMillis,
                stageElapsedDurationMillis = stageElapsedDurationMillis,
                remainingLives = remainingLives,
                lifeBonusAwardedForCurrentStage = lifeBonusAwardedForCurrentStage
            )
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Kodiert einen Punkt als JSON-Objekt.
     */
    private fun encodePoint(point: Point): JSONObject {
        return JSONObject().apply {
            put("x", point.x)
            put("y", point.y)
        }
    }

    /**
     * Dekodiert einen Punkt aus einem JSON-Objekt.
     */
    private fun decodePoint(json: JSONObject): Point? {
        return if (json.has("x") && json.has("y")) {
            Point(json.getInt("x"), json.getInt("y"))
        } else {
            null
        }
    }

    /**
     * Kodiert eine Punktliste als JSON-Array.
     */
    private fun encodePoints(points: List<Point>): JSONArray {
        val array = JSONArray()
        points.forEach { point ->
            array.put(encodePoint(point))
        }
        return array
    }

    /**
     * Dekodiert eine Punktliste aus einem JSON-Array.
     */
    private fun decodePoints(array: JSONArray): List<Point> {
        val points = mutableListOf<Point>()
        for (index in 0 until array.length()) {
            val point = decodePoint(array.getJSONObject(index)) ?: continue
            points.add(point)
        }
        return points
    }

    /**
     * Kodiert mehrere Polygone als verschachteltes JSON-Array.
     */
    private fun encodePolygons(polygons: List<List<Point>>): JSONArray {
        val array = JSONArray()
        polygons.forEach { polygon ->
            array.put(encodePoints(polygon))
        }
        return array
    }

    /**
     * Dekodiert mehrere Polygone aus einem verschachtelten JSON-Array.
     */
    private fun decodePolygons(array: JSONArray): List<List<Point>> {
        val polygons = mutableListOf<List<Point>>()
        for (index in 0 until array.length()) {
            val points = decodePoints(array.getJSONArray(index))
            polygons.add(points)
        }
        return polygons
    }

    /**
     * Loescht gespeicherte Continue-Daten und deaktiviert den Continue-Status.
     */
    fun clear(activity: Activity) {
        ConfigMainHelper().writeContinueValues(activity, "")
        ConfigMainHelper().writeContinue(activity, false)
    }
}
