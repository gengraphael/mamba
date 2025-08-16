package com.geng.mamba.helper

import android.app.Activity
import android.view.ViewTreeObserver
import android.widget.RelativeLayout
import com.geng.mamba.R
import com.geng.mamba.game.Point
import com.geng.mamba.game.SpiderLine
import com.geng.mamba.game.boarderratio

object Masterdata {
    var spiderposition: Pair<Int, Int> = Pair(0,0)
    var spidermovement = mutableListOf<Point>()
    var spiderLineActive: Boolean = true
    var spidermovementLine: SpiderLine? = null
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

    fun reset() {
        spiderposition = Pair(0, 0)
        spidermovement.clear()
        spiderLineActive = true
        spidermovementLine = null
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
                    gamerAreaInitialized = true
                }
            })
        })
    }

}