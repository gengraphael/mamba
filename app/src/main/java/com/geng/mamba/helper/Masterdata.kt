package com.geng.mamba.helper

import android.app.Activity
import android.view.ViewTreeObserver
import android.widget.RelativeLayout
import com.geng.mamba.R
import com.geng.mamba.game.Point
import com.geng.mamba.game.GameLine
import com.geng.mamba.game.GameNet
import com.geng.mamba.game.boarderratio


object Masterdata {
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

    // mamba
    var mambaPosition: Point = Point(0,0)

    // gameArea
    var playableArea = mutableListOf<Point>()
    var gamerAreaInitialized: Boolean = false
    var totalWidth: Int = 0
    var totalHeight: Int = 0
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

    fun reset() {
        spiderPosition =  Point(0,0)
        spiderWayPoints.clear()
        spiderWayLineUnbiten = true
        spiderWayLine = null
        spiderNetsList = mutableListOf<MutableList<Point>>()
        playableArea.clear()
        mambaPosition = Point(0, 0)

        gamerAreaInitialized = false
        totalWidth = 0
        totalHeight = 0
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


                }
            })
        })
    }

}