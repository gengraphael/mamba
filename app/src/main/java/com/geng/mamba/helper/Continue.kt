package com.geng.mamba.helper

import android.app.Activity
import android.widget.RelativeLayout
import com.geng.mamba.R
import com.geng.mamba.game.GameLine
import com.geng.mamba.game.Gametype
import com.geng.mamba.game.Gameplay
import com.geng.mamba.game.Level
import com.geng.mamba.game.Point
import com.geng.mamba.game.Spider
import org.json.JSONArray
import org.json.JSONObject

data class ContinueState(
    val gametype: Gametype,
    val levelIndex: Int,
    val totalPoints: Int,
    val mambaPosition: Point,
    val spiderPosition: Point,
    val spiderWayLineUnbiten: Boolean,
    val spiderWayPoints: List<Point>,
    val spiderNets: List<List<Point>>,
    val occupiedAreaPercentageLast: Double
)

class Continue {
    companion object {
        private const val continueVersion = 1
        private var allowSaveOnBack = true
    }

    fun allowSavingOnBack() {
        allowSaveOnBack = true
    }

    fun onGameOver(activity: Activity) {
        allowSaveOnBack = false
        clear(activity)
    }

    fun onNewGameStart(activity: Activity) {
        allowSaveOnBack = true
        clear(activity)
    }

    fun onBackPressed(activity: Activity, gametype: Gametype, gameplay: Gameplay) {
        if (!allowSaveOnBack) {
            return
        }
        val state = ContinueState(
            gametype = gametype,
            levelIndex = gameplay.currentlevel,
            totalPoints = Masterdata.totalPoints,
            mambaPosition = Masterdata.mambaPosition.deepCopy(),
            spiderPosition = Masterdata.spiderPosition.deepCopy(),
            spiderWayLineUnbiten = Masterdata.spiderWayLineUnbiten,
            spiderWayPoints = Masterdata.spiderWayPoints.map { it.deepCopy() },
            spiderNets = Masterdata.spiderNetsList.map { polygon -> polygon.map { it.deepCopy() } },
            occupiedAreaPercentageLast = Masterdata.occupiedAreaPercentageLast
        )
        saveState(activity, state)
    }

    fun hasValidContinue(activity: Activity): Boolean {
        val state = readState(activity)
        if (state == null) {
            clear(activity)
        }
        return state != null
    }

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

    fun readStateForLevels(activity: Activity, levels: List<Level>): ContinueState? {
        val state = readState(activity) ?: return null
        if (state.levelIndex < 0 || state.levelIndex >= levels.size) {
            return null
        }
        return state
    }

    fun applyState(
        activity: Activity,
        spider: Spider,
        state: ContinueState,
        levels: List<Level>
    ): ContinueState {
        if (state.levelIndex < 0 || state.levelIndex >= levels.size) {
            throw IllegalArgumentException("Invalid continue level index.")
        }

        Masterdata.defaults(activity)
        Masterdata.spiderWayLineUnbiten = state.spiderWayLineUnbiten
        Masterdata.totalPoints = state.totalPoints
        Masterdata.occupiedAreaPercentageLast = state.occupiedAreaPercentageLast
        Masterdata.spiderWayPoints.clear()
        Masterdata.spiderWayPoints.addAll(state.spiderWayPoints.map { it.deepCopy() })

        Masterdata.spiderNetsList.clear()
        state.spiderNets.forEach { polygon ->
            Masterdata.addSpiderNetPolygon(polygon.map { it.deepCopy() }.toMutableList(), activity)
        }

        Masterdata.mambaPosition = state.mambaPosition.deepCopy()
        Masterdata.spiderPosition = state.spiderPosition.deepCopy()
        Masterdata.updatePointsText(activity, Masterdata.totalPoints)
        Masterdata.updateOccupiedAreaText(activity)
        Masterdata.updateLevelAreaText(activity, (state.levelIndex + 1).toString())

        spider.ensureSpiderNetsView()

        activity.runOnUiThread {
            if (Masterdata.spiderWayLineUnbiten && Masterdata.spiderWayPoints.isNotEmpty()) {
                val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
                val layoutParams = RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.MATCH_PARENT,
                    RelativeLayout.LayoutParams.MATCH_PARENT
                )
                Masterdata.spiderWayLine = GameLine(activity).apply {
                    elevation = Masterdata.elevation_spider_line
                    setPoints(Masterdata.spiderWayPoints)
                }
                layout.addView(Masterdata.spiderWayLine, layoutParams)
            }
        }

        return state
    }

    private fun saveState(activity: Activity, state: ContinueState) {
        val json = JSONObject().apply {
            put("version", continueVersion)
            put("gametype", state.gametype.name)
            put("levelIndex", state.levelIndex)
            put("totalPoints", state.totalPoints)
            put("mambaPosition", encodePoint(state.mambaPosition))
            put("spiderPosition", encodePoint(state.spiderPosition))
            put("spiderWayLineUnbiten", state.spiderWayLineUnbiten)
            put("spiderWayPoints", encodePoints(state.spiderWayPoints))
            put("spiderNets", encodePolygons(state.spiderNets))
            put("occupiedAreaPercentageLast", state.occupiedAreaPercentageLast)
        }
        ConfigMainHelper().writeContinueValues(activity, json.toString())
        ConfigMainHelper().writeContinue(activity, true)
    }

    private fun parseState(raw: String): ContinueState? {
        return try {
            val json = JSONObject(raw)
            val version = json.optInt("version", 0)
            if (version != continueVersion) {
                return null
            }
            val gametype = Gametype.valueOf(json.getString("gametype"))
            val levelIndex = json.getInt("levelIndex")
            val totalPoints = json.getInt("totalPoints")
            val mambaPosition = decodePoint(json.getJSONObject("mambaPosition")) ?: return null
            val spiderPosition = decodePoint(json.getJSONObject("spiderPosition")) ?: return null
            val spiderWayLineUnbiten = json.optBoolean("spiderWayLineUnbiten", true)
            val spiderWayPoints = decodePoints(json.getJSONArray("spiderWayPoints"))
            val spiderNets = decodePolygons(json.getJSONArray("spiderNets"))
            val occupiedAreaPercentageLast = json.optDouble("occupiedAreaPercentageLast", 0.0)
            ContinueState(
                gametype = gametype,
                levelIndex = levelIndex,
                totalPoints = totalPoints,
                mambaPosition = mambaPosition,
                spiderPosition = spiderPosition,
                spiderWayLineUnbiten = spiderWayLineUnbiten,
                spiderWayPoints = spiderWayPoints,
                spiderNets = spiderNets,
                occupiedAreaPercentageLast = occupiedAreaPercentageLast
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun encodePoint(point: Point): JSONObject {
        return JSONObject().apply {
            put("x", point.x)
            put("y", point.y)
        }
    }

    private fun decodePoint(json: JSONObject): Point? {
        return if (json.has("x") && json.has("y")) {
            Point(json.getInt("x"), json.getInt("y"))
        } else {
            null
        }
    }

    private fun encodePoints(points: List<Point>): JSONArray {
        val array = JSONArray()
        points.forEach { point ->
            array.put(encodePoint(point))
        }
        return array
    }

    private fun decodePoints(array: JSONArray): List<Point> {
        val points = mutableListOf<Point>()
        for (index in 0 until array.length()) {
            val point = decodePoint(array.getJSONObject(index)) ?: continue
            points.add(point)
        }
        return points
    }

    private fun encodePolygons(polygons: List<List<Point>>): JSONArray {
        val array = JSONArray()
        polygons.forEach { polygon ->
            array.put(encodePoints(polygon))
        }
        return array
    }

    private fun decodePolygons(array: JSONArray): List<List<Point>> {
        val polygons = mutableListOf<List<Point>>()
        for (index in 0 until array.length()) {
            val points = decodePoints(array.getJSONArray(index))
            polygons.add(points)
        }
        return polygons
    }

    fun clear(activity: Activity) {
        ConfigMainHelper().writeContinueValues(activity, "")
        ConfigMainHelper().writeContinue(activity, false)
    }
}
