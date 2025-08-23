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
    lateinit var playfield: IntArray
    var spiderposition: Pair<Int, Int> = Pair(0,0)
    var spidermovement = mutableListOf<Point>()
    var spiderLineActive: Boolean = true
    var spidermovementLine: GameLine? = null
    var spiderNetsPolygon = mutableListOf<MutableList<Point>>()
    var gamefieldPolygon = mutableListOf<Point>()
    var mambaposition: Point = Point(0,0)

    // gameArea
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

    fun reset() {
        spiderposition = Pair(0, 0)
        spidermovement.clear()
        spiderLineActive = true
        spidermovementLine = null
        spiderNetsPolygon = mutableListOf<MutableList<Point>>()
        gamefieldPolygon.clear()
        mambaposition = Point(0, 0)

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
                    gamefieldPolygon.clear()
                    gamefieldPolygon.add(edgeLeftUpper)
                    gamefieldPolygon.add(edgeRightUpper)
                    gamefieldPolygon.add(edgeRightLower)
                    gamefieldPolygon.add(edgeLeftLower)

                    // innerer spielfeldbereich
                    drawInnerBackground(activity)

                    gamerAreaInitialized = true


                }
            })
        })
    }

}