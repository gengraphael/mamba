package com.geng.mamba.helper

import android.app.Activity
import android.view.ViewTreeObserver
import android.widget.RelativeLayout
import com.geng.mamba.R
import com.geng.mamba.game.Point
import com.geng.mamba.game.PolygonLine
import com.geng.mamba.game.boarderratio

object Masterdata {
    var spiderposition: Pair<Int, Int> = Pair(0,0)
    var spidermovement = mutableListOf<Point>()
    var spidermovementLine: PolygonLine? = null
    var mambaposition: Pair<Int, Int> = Pair(0,0)

    // gameArea
    var gamerAreaInitialized: Boolean = false
    var totalWidth: Int = 0
    var totalHeight: Int = 0
    var edgeLeftUpper: Pair<Int, Int> = Pair(0,0)
    var edgeRightUpper: Pair<Int, Int> = Pair(0,0)
    var edgeLeftLower: Pair<Int, Int> = Pair(0,0)
    var edgeRightLower: Pair<Int, Int> = Pair(0,0)
    var minimalX: Int = 0
    var maximalX: Int = 0
    var minimalY: Int = 0
    var maximalY: Int = 0

    fun setGameArea(activity: Activity){
        activity.runOnUiThread(Runnable {
            val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
            layout?.viewTreeObserver?.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {

                    totalWidth = (layout.width ).toInt()
                    totalHeight = (layout.height ).toInt()
                    minimalX = (totalWidth* boarderratio).toInt()
                    maximalX = totalWidth-(totalWidth* boarderratio).toInt()
                    minimalY = minimalX
                    maximalY = totalHeight-(minimalX)

                    edgeLeftUpper = Pair(minimalX, minimalY)
                    edgeRightUpper = Pair(maximalX, minimalY)
                    edgeLeftLower = Pair(minimalX, maximalY)
                    edgeRightLower = Pair(maximalX, maximalY)
                    gamerAreaInitialized = true
                }
            })
        })
    }

}