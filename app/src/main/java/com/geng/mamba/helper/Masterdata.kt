package com.geng.mamba.helper

import android.app.Activity
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Region
import android.graphics.RegionIterator
import android.view.ViewTreeObserver
import android.widget.RelativeLayout
import android.widget.TextView
import com.geng.mamba.R
import com.geng.mamba.game.Point
import com.geng.mamba.game.GameLine
import com.geng.mamba.game.GameNet
import com.geng.mamba.game.boarderratio
import java.util.Locale


object Masterdata {
    // ads
    var isFullScreenAfterGameover = false

    // statics
    enum class MoveDirection {
        NORTH, SOUTH, EAST, WEST
    }

    // spider
    var spiderPosition: Point= Point(0,0)
    var spiderWayPoints = mutableListOf<Point>()
    var spiderWayLine: GameLine? = null
    var spiderWayLineUnbiten: Boolean = true
    var spiderNetsList = mutableListOf<MutableList<Point>>()
    var occupiedAreaPercentage: Double = 0.0
    var occupiedAreaPercentageLast: Double = 0.0
    var occupiedAreaGoal: Double = 0.0
    var totalPoints: Int =0

    // mamba
    var mambaPosition: Point = Point(0,0)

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

    fun defaults(activity: Activity){
        spiderWayPoints.clear()
        spiderWayLineUnbiten = true
        spiderNetsList.clear()
        occupiedAreaPercentage = 0.0
        spiderOccupiedRegion = null
    }

    fun addSpiderNetPolygon(polygon: MutableList<Point>, activity: Activity? = null) {
        spiderNetsList.add(polygon)
        createRegionFromPolygon(polygon)?.let { region ->
            if (spiderOccupiedRegion == null) {
                spiderOccupiedRegion = Region(region)
            } else {
                spiderOccupiedRegion?.op(region, Region.Op.UNION)
            }
        }
        updateOccupiedAreaPercentage(activity)
    }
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

    private fun polygonArea(points: List<Point>): Double {
        if (points.size < 3) return 0.0
        var area = 0.0
        for (i in points.indices) {
            val j = (i + 1) % points.size
            area += points[i].x * points[j].y - points[j].x * points[i].y
        }
        return kotlin.math.abs(area) / 2.0
    }

    private fun playableAreaSize(): Double {
        return polygonArea(playableArea)
    }

    fun updateOccupiedAreaPercentage(activity: Activity? = null) {
        if(totalArea==0.0){
            totalArea = playableAreaSize()
            if (totalArea == 0.0) {
                occupiedAreaPercentage = 0.0
                activity?.let { updateOccupiedAreaText(it) }
                return
            }
        }


        if (spiderNetsList.isEmpty()) {
            occupiedAreaPercentage = 0.0
            activity?.let { updateOccupiedAreaText(it) }
            return
        }

        val unionRegion = spiderOccupiedRegion ?: run {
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

        if (unionRegion == null) {
            occupiedAreaPercentage = 0.0
            activity?.let { updateOccupiedAreaText(it) }
            return
        }

        val occupiedArea = calculateRegionArea(unionRegion).toDouble()
        occupiedAreaPercentage = (occupiedArea / totalArea) * 100
        activity?.let { updateOccupiedAreaText(it) }
    }

    private fun calculateRegionArea(region: Region): Int {
        var area = 0
        val iterator = RegionIterator(region)
        val rect = Rect()
        while (iterator.next(rect)) {
            area += rect.width() * rect.height()
        }
        return area
    }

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

    fun updateOccupiedAreaText(activity: Activity) {
        val percentageString = String.format(Locale.getDefault(), "%.1f", occupiedAreaPercentage)
        val displayText = activity.getString(R.string.text_occupied_area_percentage, percentageString)

        activity.runOnUiThread {
            val percentageView = activity.findViewById<TextView>(R.id.text_occupied_area_percentage)
            percentageView?.text = displayText
        }
    }

    fun updateLevelAreaText(activity: Activity, newLevel: String) {
        val displayText = activity.getString(R.string.text_level)

        activity.runOnUiThread {
            val levelView = activity.findViewById<TextView>(R.id.text_level)
            levelView?.text = displayText + newLevel
        }
    }

    public fun updatePointsText(activity: Activity, points: Int) {
        val pointsString = points.toString()
        val pointsText = activity.getString(R.string.text_points)

        activity.runOnUiThread {
            val pointsView = activity.findViewById<TextView>(R.id.text_points)
            pointsView?.text = pointsText + pointsString
        }
    }

    fun drawInnerBackground(activity: Activity){
        activity.runOnUiThread {
            var layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.MATCH_PARENT
            )
            val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)

            // äußere begrenzungslinie des spielfeldes
            var innerGamefieldPoints = mutableListOf<Point>()
            innerGamefieldPoints.add(edgeLeftUpper)
            innerGamefieldPoints.add(edgeRightUpper)
            innerGamefieldPoints.add(edgeRightLower)
            innerGamefieldPoints.add(edgeLeftLower)
            innerGamefield = GameNet(activity, innerGamefieldPoints, R.color.game_blue_bright)
            outerGameLine!!.elevation = elevation_background
            layout.addView(innerGamefield, layoutParams)
        }
    }

    fun drawBoarder(activity: Activity){
        activity.runOnUiThread {
            var layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.MATCH_PARENT
            )
            val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)

            // äußere begrenzungslinie des spielfeldes
            outerGameLine = GameLine(activity)
            outerGameLine!!.setColor(R.color.black)
            outerGameLine!!.setStrokeWidth(6f)
            outerGameLine!!.elevation = elevation_border
            var outerGameLinePoints = mutableListOf<Point>()
            outerGameLinePoints.add(edgeLeftUpper)
            outerGameLinePoints.add(edgeRightUpper)
            outerGameLinePoints.add(edgeRightLower)
            outerGameLinePoints.add(edgeLeftLower)
            outerGameLinePoints.add(edgeLeftUpper)
            outerGameLinePoints.add(edgeRightUpper)
            outerGameLine!!.setPoints(outerGameLinePoints)
            layout.addView(outerGameLine, layoutParams)
        }
    }
    fun setGameArea2(activity: Activity){
        val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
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
    fun setGameArea(activity: Activity){
        activity.runOnUiThread(Runnable {
            val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
            layout?.viewTreeObserver?.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {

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

                    // innerer spielfeldbereich
                    drawInnerBackground(activity)

                    gamerAreaInitialized = true

                    updateOccupiedAreaPercentage(activity)


                }
            })
        })
    }

}
