package com.geng.mamba.game

import android.annotation.SuppressLint
import android.app.Activity
import android.view.MotionEvent
import android.view.ViewTreeObserver
import android.widget.RelativeLayout
import com.geng.mamba.R
import com.geng.mamba.helper.Masterdata
import kotlin.properties.Delegates

enum class MoveDirection {
    NORTH, SOUTH, EAST, WEST, TBD
}

class Spider(val activity: Activity, currentLevel: Level) {
    private val layoutParams = RelativeLayout.LayoutParams(
        RelativeLayout.LayoutParams.MATCH_PARENT,
        RelativeLayout.LayoutParams.MATCH_PARENT
    )

    private lateinit var spiderpoint: CircleView
    private var netz = mutableListOf<CircleView>()
    private var lines = mutableListOf<Line>()

    private var minimalXSpider:Int = 0
    private var maximalXSpider:Int = 0
    private var minimalYSpider:Int = 0
    private var maximalYSpider:Int = 0

    private var moving:Boolean = true
    private var currentDirection: MoveDirection = MoveDirection.WEST

    var positionDirectionChange: Pair<Int, Int> = Pair(0,0)
    var initialized: Boolean = false
    lateinit var callback: MovementCallback

    //var currentLevel = level
    var currentLevel: Level by Delegates.observable(currentLevel) { property, oldValue, newValue ->
        resetSpider()
    }

    private fun getLayout(): RelativeLayout? {
        return activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
    }

    fun resetSpider(){
        Masterdata.spiderposition = Pair(minimalXSpider, (Masterdata.totalHeight/2))
        positionDirectionChange  = Pair(minimalXSpider, (Masterdata.totalHeight/2))
        //currentPosition = Pair(spiderpoint.circleX.toInt(), spiderpoint.circleY.toInt())
        addPoint(Masterdata.spiderposition)
        spiderpoint.updatePosition(Masterdata.spiderposition.first.toFloat(), Masterdata.spiderposition.second.toFloat())
        spiderpoint.reDraw()
    }

    fun init() {
        activity.runOnUiThread(Runnable {
            val layout = getLayout()
            layout?.viewTreeObserver?.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    layout.viewTreeObserver?.removeOnGlobalLayoutListener(this)

                    minimalXSpider = Masterdata.minimalX
                    maximalXSpider = Masterdata.maximalX
                    minimalYSpider = Masterdata.minimalY
                    maximalYSpider = Masterdata.maximalY

                    spiderpoint = CircleView(activity, null)
                    spiderpoint.setLimits(minimalXSpider.toFloat(), maximalXSpider.toFloat(),minimalYSpider.toFloat(),maximalYSpider.toFloat())
                    spiderpoint.setColor(activity, R.color.teal_200)
                    spiderpoint.setSize((Masterdata.totalWidth*dotratio).toFloat())
                    spiderpoint.elevation = Masterdata.elevation_spider
                    getLayout()?.addView(spiderpoint, layoutParams)

                    resetSpider()
                    initialized = true
                }
            })
        })
    }

    @SuppressLint("ClickableViewAccessibility")
    fun walk() {
        geastureListener()

        // move until wall
        while (moving){
            move()
        }
    }

    private fun move() {
        val (speed:Long, distance:Int) = speedCalculation(Masterdata.totalWidth, Masterdata.totalHeight, currentLevel.spiderspeed)

        var isBoarder = false
        var isBoarderPrevious = false

        while (true){
            var movex = 0
            var movey = 0
            when (currentDirection) {
                MoveDirection.NORTH -> {
                    if (Masterdata.spiderposition.second > minimalYSpider){
                        movex = 0
                        movey = -distance
                    }
                }
                MoveDirection.SOUTH -> {
                    if (Masterdata.spiderposition.second < maximalYSpider){
                        movex = 0
                        movey = distance
                    }
                }
                MoveDirection.EAST -> {
                    if (Masterdata.spiderposition.first < maximalXSpider){
                        movex = distance
                        movey = 0
                    }
                }
                MoveDirection.WEST -> {
                    if (Masterdata.spiderposition.first > minimalXSpider){
                        movex = -distance
                        movey = 0
                    }
                }
                MoveDirection.TBD -> TODO()
            }

            if (movex!=0 || movey!=0){

                isBoarderPrevious = spiderpoint.isAtBorder()
                // new position
                Masterdata.spiderposition = Pair(Masterdata.spiderposition.first+movex, Masterdata.spiderposition.second+movey)
                spiderpoint.updatePosition(Masterdata.spiderposition.first.toFloat(), Masterdata.spiderposition.second.toFloat())
                isBoarder = spiderpoint.isAtBorder()

                activity.runOnUiThread(kotlinx.coroutines.Runnable {
                    // redraw spider
                    spiderpoint.reDraw()

                    //addNetzLine
                    drawSpiderMovementLine()

                    // callback e.g. check clash of spider and mamba
                    callback.movement(CallbackCaller.Spider)
                })

                //kotlinx.coroutines.Runnable {
                Thread {
                    // save the current point for the polygone filling
                    addPoint(Masterdata.spiderposition)

                    // check if spider is again at the border and then fill the polygone
                    if (Masterdata.spidermovement.size > 1 && isBoarder && !isBoarderPrevious) {
                        addPoint(Masterdata.spiderposition)
                        fillNet()
                        Masterdata.spiderLineActive = true
                    }

                }.start()
            }


            if(!moving){
                return
            }
            Thread.sleep(speed)
        }
    }

    private enum class BorderSide { LEFT, RIGHT, TOP, BOTTOM, NONE }

    private fun getBorderSide(point: Point): BorderSide {
        return when {
            point.x <= Masterdata.minimalX -> BorderSide.LEFT
            point.x >= Masterdata.maximalX -> BorderSide.RIGHT
            point.y <= Masterdata.minimalY -> BorderSide.TOP
            point.y >= Masterdata.maximalY -> BorderSide.BOTTOM
            else -> BorderSide.NONE
        }
    }

    private fun fillNet() {
        var spiderNetsPolygon = Masterdata.spidermovement.map { it.deepCopy() }.toMutableList()
        val spiderNetsPolygonAlternative = Masterdata.spidermovement.map { it.deepCopy() }.toMutableList()

        val first = spiderNetsPolygon.first()
        val last = spiderNetsPolygon.last()
        val avgX = ((first.x+last.x)/2).toInt()
        val avgY = ((first.y+last.y)/2).toInt()
        val firstSide = getBorderSide(spiderNetsPolygon.first())
        val lastSide = getBorderSide(spiderNetsPolygon.last())

        // check if mamba is upper or lower
        var isMambaLeft = true
        if (Masterdata.mambaposition.x>Masterdata.middleX){
            isMambaLeft = false
        }
        var isMambaTop = true
        if (Masterdata.mambaposition.y>Masterdata.middleY){
            isMambaTop = false
        }

        if(firstSide != lastSide){
            // ---- LEFT -----
            if(firstSide==BorderSide.LEFT && lastSide==BorderSide.TOP){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeLeftUpper))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeRightUpper, Masterdata.edgeRightLower, Masterdata.edgeLeftLower))

                if (isPointInsidePolygon(Masterdata.mambaposition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            if(firstSide==BorderSide.LEFT && lastSide==BorderSide.RIGHT){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeRightUpper, Masterdata.edgeLeftUpper))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeRightLower,Masterdata.edgeLeftLower))

                if (isPointInsidePolygon(Masterdata.mambaposition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            if(firstSide==BorderSide.LEFT && lastSide==BorderSide.BOTTOM){
                spiderNetsPolygon.add(Masterdata.edgeLeftLower)
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeRightLower,Masterdata.edgeRightUpper,Masterdata.edgeLeftUpper))

                if (isPointInsidePolygon(Masterdata.mambaposition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }
            // ---- TOP -----
            if(firstSide==BorderSide.TOP && lastSide==BorderSide.RIGHT){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeRightUpper))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeRightLower, Masterdata.edgeLeftLower, Masterdata.edgeLeftUpper))

                if (isPointInsidePolygon(Masterdata.mambaposition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            if(firstSide==BorderSide.TOP && lastSide==BorderSide.BOTTOM){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeRightLower, Masterdata.edgeRightUpper))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeLeftLower,Masterdata.edgeLeftUpper))

                if (isPointInsidePolygon(Masterdata.mambaposition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            if(firstSide==BorderSide.TOP && lastSide==BorderSide.LEFT){
                spiderNetsPolygon.add(Masterdata.edgeLeftUpper)
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeLeftLower,Masterdata.edgeRightLower,Masterdata.edgeRightUpper))

                if (isPointInsidePolygon(Masterdata.mambaposition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }
            // ---- RIGHT -----
            if(firstSide==BorderSide.RIGHT && lastSide==BorderSide.BOTTOM){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeRightLower))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeLeftLower, Masterdata.edgeLeftUpper, Masterdata.edgeRightUpper))

                if (isPointInsidePolygon(Masterdata.mambaposition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            if(firstSide==BorderSide.RIGHT && lastSide==BorderSide.LEFT){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeLeftLower, Masterdata.edgeRightLower))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeLeftUpper,Masterdata.edgeRightUpper))

                if (isPointInsidePolygon(Masterdata.mambaposition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            if(firstSide==BorderSide.RIGHT && lastSide==BorderSide.TOP){
                spiderNetsPolygon.add(Masterdata.edgeRightUpper)
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeLeftUpper,Masterdata.edgeLeftLower,Masterdata.edgeRightLower))

                if (isPointInsidePolygon(Masterdata.mambaposition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }
            // ---- BOTTOM; -----
            if(firstSide==BorderSide.BOTTOM && lastSide==BorderSide.LEFT){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeLeftLower))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeLeftUpper, Masterdata.edgeRightUpper, Masterdata.edgeRightLower))

                if (isPointInsidePolygon(Masterdata.mambaposition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            if(firstSide==BorderSide.BOTTOM && lastSide==BorderSide.TOP){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeLeftUpper, Masterdata.edgeLeftLower))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeRightUpper,Masterdata.edgeRightLower))

                if (isPointInsidePolygon(Masterdata.mambaposition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            if(firstSide==BorderSide.BOTTOM && lastSide==BorderSide.RIGHT){
                spiderNetsPolygon.add(Masterdata.edgeRightLower)
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeRightUpper,Masterdata.edgeLeftUpper,Masterdata.edgeLeftLower))

                if (isPointInsidePolygon(Masterdata.mambaposition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }
        }

        Masterdata.spidermovement.clear()

        Masterdata.spiderNetsPolygon.add(simplifyPoints(spiderNetsPolygon))
        if(Masterdata.spiderLineActive){
            activity.runOnUiThread {
                val spiderNet = GameNet(activity, simplifyPoints(spiderNetsPolygon), R.color.gray)
                spiderNet.elevation = Masterdata.elevation_spider_net
                getLayout()?.addView(spiderNet, layoutParams)
            }
        }
    }



    private fun drawSpiderMovementLine(){
        if(Masterdata.spidermovementLine == null){
            Masterdata.spidermovementLine = GameLine(activity)
            Masterdata.spidermovementLine!!.elevation = Masterdata.elevation_spider_line
            getLayout()?.addView(Masterdata.spidermovementLine, layoutParams)
        }
        Masterdata.spidermovementLine!!.setPoints(Masterdata.spidermovement)
        Masterdata.spidermovementLine!!.bringToFront()
        Masterdata.spidermovementLine!!.invalidate()
        Masterdata.spidermovementLine!!.requestLayout()

        Masterdata.drawBoarder(activity)

    }

    private fun addPoint(position: Pair<Int,Int>) {
        Masterdata.spidermovement.add(Point(x=position.first, y=position.second))
    }


    private var downX: Float = 0f
    private var downY: Float = 0f
    @SuppressLint("ClickableViewAccessibility")
    fun geastureListener() {
        // Set an OnTouchListener on the RelativeLayout
        getLayout()?.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val upX = event.x
                    val upY = event.y
                    val deltaX = downX - upX
                    val deltaY = downY - upY

                    if (Math.abs(deltaX) > Math.abs(deltaY)) {
                        if (deltaX > 0) {
                            // Left swipe detected
                            currentDirection = MoveDirection.WEST
                        } else {
                            // Right swipe detected
                            currentDirection = MoveDirection.EAST
                        }
                    } else {
                        if (deltaY > 0) {
                            // Up swipe detected
                            currentDirection = MoveDirection.NORTH
                        } else {
                            // Down swipe detected
                            currentDirection = MoveDirection.SOUTH
                        }
                    }
                    true
                }
                else -> false
            }
        }
    }

    fun stop() {
        moving = false
    }
}