package com.geng.mamba.helper

import android.app.Activity
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Region
import android.graphics.RegionIterator
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.TextView
import com.geng.mamba.R
import com.geng.mamba.game.Point
import com.geng.mamba.game.GameLine
import com.geng.mamba.game.GameNet
import com.geng.mamba.game.boarderratio
import kotlin.math.roundToInt


object Masterdata {
    // ads
    var isFullScreenAfterGameover = false

    // statics
    enum class MoveDirection {
        NORTH, SOUTH, EAST, WEST
    }

    // spider
    var spiderPosition: Point= Point(0,0)
    private val spiderStateLock = Any()
    private val spiderWayPoints = mutableListOf<Point>()
    var spiderWayLine: GameLine? = null
    @Volatile
    private var spiderWayLineUnbiten: Boolean = true
    private val spiderNetsList = mutableListOf<MutableList<Point>>()
    var occupiedAreaPercentage: Double = 0.0
    var occupiedAreaPercentageLast: Double = 0.0
    var occupiedAreaGoal: Double = 0.0
    var totalPoints: Int =0

    // mamba
    var mambaPosition: Point = Point(0,0)
    var mambaPositionPrevious: Point = Point(0,0)

    // gameArea
    var playableArea = mutableListOf<Point>()
    var gamerAreaInitialized: Boolean = false
    var totalWidth: Int = 0
    var totalHeight: Int = 0
    var totalArea: Double = 0.0
    var edgeLeftUpper: Point = Point(0,0)
    var edgeRightUpper: Point = Point(0,0)
    var edgeLeftLower: Point = Point(0,0)
    var edgeRightLower: Point = Point(0,0)
    var minimalX: Int = 0
    var maximalX: Int = 0
    var middleX: Int = 0
    var minimalY: Int = 0
    var maximalY: Int = 0
    var middleY: Int = 0

    var innerGamefield: GameNet? = null
    private var spiderOccupiedRegion: Region? = null
    var outerGameLine: GameLine? = null
    val elevation_spider = 70f
    val elevation_mamba = 80f
    val elevation_border = 50f
    val elevation_spider_line = 45f
    val elevation_spider_net = 40f
    val elevation_background = 30f
    val minimalDistanceMambaNet = 30.toDouble()

    // --- time
    //val writelog = true
    //var randomdirectioncounter = 0
    //var ts: Instant? = null
    //var mills: Long = 0
    //fun randomdirectioncounterINC(){
    //    initTS()
    //    randomdirectioncounter += 1
    //    if(randomdirectioncounter%100==0){
    //        countTS()
    //        print("randomdirectioncounter:$randomdirectioncounter in mills:$mills")
    //    }
    //}
    //fun initTS(){
    //    if(ts==null){
    //        ts = Instant.now()
    //    }
    //}
    //fun countTS(){
    //    val now = Instant.now()
    //    mills = Duration.between(ts, now).toMillis()
    //}
    // --- time

    /**
     * Setzt alle laufenden Netz- und Flaechenwerte fuer ein neues Level zurueck.
     */
    fun defaults(activity: Activity){
        synchronized(spiderStateLock) {
            spiderWayPoints.clear()
            spiderWayLineUnbiten = true
            spiderNetsList.clear()
            spiderOccupiedRegion = null
        }
        occupiedAreaPercentage = 0.0
    }

    /**
     * Entfernt alle Wegpunkte der aktuellen Spinnenlinie.
     */
    fun clearSpiderWayPoints() {
        synchronized(spiderStateLock) {
            spiderWayPoints.clear()
        }
    }

    /**
     * Liefert den aktuellen Status der Spinnenlinie.
     */
    fun isSpiderWayLineUnbiten(): Boolean {
        return synchronized(spiderStateLock) {
            spiderWayLineUnbiten
        }
    }

    /**
     * Setzt den Status der Spinnenlinie thread-sicher.
     */
    fun setSpiderWayLineUnbiten(isUnbiten: Boolean) {
        synchronized(spiderStateLock) {
            spiderWayLineUnbiten = isUnbiten
        }
    }

    /**
     * Fuegt eine Kopie eines Wegpunktes thread-sicher zur aktuellen Spinnenlinie hinzu.
     */
    fun addSpiderWayPoint(position: Point) {
        synchronized(spiderStateLock) {
            spiderWayPoints.add(position.deepCopy())
        }
    }

    /**
     * Ersetzt die aktuelle Spinnenlinie durch eine Kopie der uebergebenen Punkte.
     */
    fun replaceSpiderWayPoints(points: List<Point>) {
        synchronized(spiderStateLock) {
            spiderWayPoints.clear()
            spiderWayPoints.addAll(points.map { it.deepCopy() })
        }
    }

    /**
     * Liefert eine schnelle Momentaufnahme der aktuellen Spinnenlinie.
     */
    fun spiderWayPointsSnapshot(): List<Point> {
        return synchronized(spiderStateLock) {
            spiderWayPoints.toList()
        }
    }

    /**
     * Liefert eine schnelle Momentaufnahme der sichtbaren Spinnenlinie, wenn sie ungebissen ist.
     */
    fun drawableSpiderWayPointsSnapshot(): List<Point> {
        return synchronized(spiderStateLock) {
            if (!spiderWayLineUnbiten) {
                emptyList()
            } else {
                spiderWayPoints.toList()
            }
        }
    }

    /**
     * Prueft thread-sicher, ob Spinnen-Wegpunkte vorhanden sind.
     */
    fun hasSpiderWayPoints(): Boolean {
        return synchronized(spiderStateLock) {
            spiderWayPoints.isNotEmpty()
        }
    }

    /**
     * Liefert die Anzahl aktueller Spinnen-Wegpunkte.
     */
    fun spiderWayPointCount(): Int {
        return synchronized(spiderStateLock) {
            spiderWayPoints.size
        }
    }

    /**
     * Konsumiert die aktuelle Spinnenlinie fuer ein Netzpolygon und behaelt den letzten Punkt.
     */
    fun consumeSpiderWayPointsForNet(): List<Point>? {
        return synchronized(spiderStateLock) {
            if (spiderWayPoints.size < 2) {
                null
            } else {
                val snapshot = spiderWayPoints.toList()
                val lastSpiderPoint = snapshot.last().deepCopy()
                spiderWayPoints.clear()
                spiderWayPoints.add(lastSpiderPoint)
                snapshot
            }
        }
    }

    /**
     * Markiert die aktuelle Spinnenlinie als geschnitten und leert ihre Punkte.
     */
    fun cutSpiderWayLine() {
        synchronized(spiderStateLock) {
            spiderWayLineUnbiten = false
            spiderWayPoints.clear()
        }
    }

    /**
     * Prueft thread-sicher, ob gespeicherte Netzpolygone existieren.
     */
    fun hasSpiderNets(): Boolean {
        return synchronized(spiderStateLock) {
            spiderNetsList.isNotEmpty()
        }
    }

    /**
     * Liefert eine schnelle Momentaufnahme aller gespeicherten Netzpolygone.
     */
    fun spiderNetsSnapshot(): List<List<Point>> {
        return synchronized(spiderStateLock) {
            spiderNetsList.map { polygon -> polygon.toList() }
        }
    }

    /**
     * Fuegt ein neues Netzpolygon hinzu und aktualisiert die besetzte Flaeche.
     */
    fun addSpiderNetPolygon(polygon: MutableList<Point>, activity: Activity? = null) {
        val polygonCopy = polygon.map { it.deepCopy() }.toMutableList()
        synchronized(spiderStateLock) {
            spiderNetsList.add(polygonCopy)
            createRegionFromPolygon(polygonCopy)?.let { region ->
                if (spiderOccupiedRegion == null) {
                    spiderOccupiedRegion = Region(region)
                } else {
                    spiderOccupiedRegion?.op(region, Region.Op.UNION)
                }
            }
        }
        updateOccupiedAreaPercentage(activity)
    }
    /**
     * Setzt den gesamten Spielzustand inklusive Punkte, Positionen und Spielfeldgrenzen zurueck.
     */
    fun reset(activity: Activity) {
        defaults(activity)
        occupiedAreaPercentageLast = 0.0
        totalPoints = 0
        spiderPosition =  Point(0,0)
        mambaPosition = Point(0, 0)

        gamerAreaInitialized = false
        totalWidth = 0
        totalHeight = 0
        totalArea = 0.0
        edgeLeftUpper = Point(0, 0)
        edgeRightUpper = Point(0, 0)
        edgeLeftLower = Point(0, 0)
        edgeRightLower = Point(0, 0)
        minimalX = 0
        maximalX = 0
        middleX = 0
        minimalY = 0
        maximalY = 0
        middleY = 0
    }

    /**
     * Berechnet die Flaeche eines Polygons mit der Shoelace-Formel.
     */
    private fun polygonArea(points: List<Point>): Double {
        if (points.size < 3) return 0.0
        var area = 0.0
        for (i in points.indices) {
            val j = (i + 1) % points.size
            area += points[i].x * points[j].y - points[j].x * points[i].y
        }
        return kotlin.math.abs(area) / 2.0
    }

    /**
     * Berechnet die Flaeche des aktuell spielbaren Bereichs.
     */
    private fun playableAreaSize(): Double {
        return polygonArea(playableArea)
    }

    /**
     * Aktualisiert den prozentual besetzten Flaechenanteil aus allen Netzpolygonen.
     */
    fun updateOccupiedAreaPercentage(activity: Activity? = null) {
        if(totalArea==0.0){
            totalArea = playableAreaSize()
            if (totalArea == 0.0) {
                occupiedAreaPercentage = 0.0
                activity?.let { updateOccupiedAreaText(it) }
                return
            }
        }


        val unionRegion = synchronized(spiderStateLock) {
            if (spiderNetsList.isEmpty()) {
                null
            } else {
                val union = spiderOccupiedRegion ?: run {
                    val newRegion = Region()
                    var hasRegion = false
                    spiderNetsList.forEach { polygon ->
                        val region = createRegionFromPolygon(polygon)
                        if (region != null) {
                            if (!hasRegion) {
                                newRegion.set(region)
                                hasRegion = true
                            } else {
                                newRegion.op(region, Region.Op.UNION)
                            }
                        }
                    }
                    if (hasRegion) {
                        spiderOccupiedRegion = Region(newRegion)
                        newRegion
                    } else {
                        null
                    }
                }
                union?.let { Region(it) }
            }
        }

        if (unionRegion == null) {
            occupiedAreaPercentage = 0.0
            activity?.let { updateOccupiedAreaText(it) }
            return
        }

        val occupiedArea = calculateRegionArea(unionRegion).toDouble()
        occupiedAreaPercentage = (occupiedArea / totalArea) * 100
        activity?.let { updateOccupiedAreaText(it) }
    }

    /**
     * Summiert die Pixel-Flaeche einer Android-Region ueber ihre Rechteck-Segmente.
     */
    private fun calculateRegionArea(region: Region): Int {
        var area = 0
        val iterator = RegionIterator(region)
        val rect = Rect()
        while (iterator.next(rect)) {
            area += rect.width() * rect.height()
        }
        return area
    }

    /**
     * Wandelt ein Polygon in eine Android-Region fuer Flaechenoperationen um.
     */
    private fun createRegionFromPolygon(points: List<Point>): Region? {
        if (points.size < 3) return null

        val path = Path()
        path.moveTo(points[0].x.toFloat(), points[0].y.toFloat())
        for (i in 1 until points.size) {
            val point = points[i]
            path.lineTo(point.x.toFloat(), point.y.toFloat())
        }
        path.close()

        val bounds = RectF()
        path.computeBounds(bounds, true)
        if (bounds.isEmpty) return null

        val region = Region()
        val clip = Region(
            bounds.left.toInt(),
            bounds.top.toInt(),
            kotlin.math.ceil(bounds.right).toInt(),
            kotlin.math.ceil(bounds.bottom).toInt()
        )

        region.setPath(path, clip)
        return region
    }

    /**
     * Aktualisiert die Fortschrittsanzeige fuer besetzte Flaeche.
     */
    fun updateOccupiedAreaText(activity: Activity) {
        val progressValue = (occupiedAreaPercentage.coerceIn(0.0, 100.0)).roundToInt()

        activity.runOnUiThread {
            val percentageView = activity.findViewById<ProgressBar>(R.id.text_occupied_area_percentage)
            percentageView?.progress = progressValue
        }
    }

    /**
     * Aktualisiert die Levelanzeige im Spielkopf.
     */
    fun updateLevelAreaText(activity: Activity, newLevel: String) {
        val displayText = activity.getString(R.string.text_level)

        activity.runOnUiThread {
            val levelView = activity.findViewById<TextView>(R.id.text_level)
            levelView?.text = displayText + newLevel
        }
    }

    /**
     * Aktualisiert die Punkteanzeige im Spielkopf.
     */
    fun updatePointsText(activity: Activity, points: Int) {
        val pointsString = points.toString()
        val pointsText = activity.getString(R.string.text_points)

        activity.runOnUiThread {
            val pointsView = activity.findViewById<TextView>(R.id.text_points)
            pointsView?.text = pointsText + pointsString
        }
    }

    /**
     * Zeichnet den inneren Spielfeldhintergrund als gefuelltes Polygon.
     */
    fun drawInnerBackground(activity: Activity){
        activity.runOnUiThread {
            var layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.MATCH_PARENT
            )
            val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
                ?: return@runOnUiThread

            // äußere begrenzungslinie des spielfeldes
            var innerGamefieldPoints = mutableListOf<Point>()
            innerGamefieldPoints.add(edgeLeftUpper)
            innerGamefieldPoints.add(edgeRightUpper)
            innerGamefieldPoints.add(edgeRightLower)
            innerGamefieldPoints.add(edgeLeftLower)
            innerGamefield = GameNet(activity, innerGamefieldPoints, R.color.game_blue_bright)
            innerGamefield?.elevation = elevation_background
            layout.addView(innerGamefield, layoutParams)
        }
    }

    /**
     * Zeichnet die aeussere Begrenzungslinie des Spielfeldes.
     */
    fun drawBoarder(activity: Activity){
        activity.runOnUiThread {
            var layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.MATCH_PARENT
            )
            val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)

            // äußere begrenzungslinie des spielfeldes
            if (layout == null) {
                return@runOnUiThread
            }
            outerGameLine = GameLine(activity)
            val line = outerGameLine ?: return@runOnUiThread
            line.setColor(R.color.black)
            line.setStrokeWidth(6f)
            line.elevation = elevation_border
            var outerGameLinePoints = mutableListOf<Point>()
            outerGameLinePoints.add(edgeLeftUpper)
            outerGameLinePoints.add(edgeRightUpper)
            outerGameLinePoints.add(edgeRightLower)
            outerGameLinePoints.add(edgeLeftLower)
            outerGameLinePoints.add(edgeLeftUpper)
            outerGameLinePoints.add(edgeRightUpper)
            line.setPoints(outerGameLinePoints)
            layout.addView(line, layoutParams)
        }
    }
    /**
     * Ermittelt Spielfeldgroesse und Randpunkte aus dem Layout und baut die Spielflaeche auf.
     */
    fun setGameArea(activity: Activity){
        val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view) ?: run {
            gamerAreaInitialized = true
            return
        }
        totalWidth = (layout.width ).toInt()
        totalHeight = (layout.height ).toInt()
        minimalX = (totalWidth* boarderratio).toInt()
        maximalX = totalWidth-(totalWidth* boarderratio).toInt()
        middleX = ((maximalX-minimalX)/2).toInt()

        minimalY = minimalX
        maximalY = totalHeight-(minimalX)
        middleY = ((maximalY-minimalY)/2).toInt()

        edgeLeftUpper = Point(minimalX, minimalY)
        edgeRightUpper = Point(maximalX, minimalY)
        edgeLeftLower = Point(minimalX, maximalY)
        edgeRightLower = Point(maximalX, maximalY)

        // spielfeld
        var layoutParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.MATCH_PARENT,
            RelativeLayout.LayoutParams.MATCH_PARENT
        )
        //gamearea = GameQuadrat(activity, R.color.game_blue_bright, R.color.black)
        //gamearea.updatePosition(_left = minx.toFloat(), _right = maxx.toFloat(), _top = miny.toFloat(), _bottom = maxy.toFloat())
        //val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
        //layout.addView(gamearea, layoutParams)

        // äußere begrenzungslinie des spielfeldes
        drawBoarder(activity)

        // polygon of borders
        playableArea.clear()
        playableArea.add(edgeLeftUpper)
        playableArea.add(edgeRightUpper)
        playableArea.add(edgeRightLower)
        playableArea.add(edgeLeftLower)

        updateOccupiedAreaPercentage(activity)

        // innerer spielfeldbereich
        drawInnerBackground(activity)

        gamerAreaInitialized = true
    }


}
