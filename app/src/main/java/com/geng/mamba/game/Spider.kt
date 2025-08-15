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
                        print("at border")
                        addPoint(Masterdata.spiderposition)
                        fillNet2()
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

    private fun fillNet2() {
        var polygonCopy = Masterdata.spidermovement.map { it.deepCopy() }.toMutableList()
        val polygonCopyAlternative = Masterdata.spidermovement.map { it.deepCopy() }.toMutableList()

        val first = polygonCopy.first()
        val last = polygonCopy.last()
        val avgX = ((first.x+last.x)/2).toInt()
        val avgY = ((first.y+last.y)/2).toInt()
        val firstSide = getBorderSide(polygonCopy.first())
        val lastSide = getBorderSide(polygonCopy.last())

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
                polygonCopy.addAll(listOf(Masterdata.edgeLeftUpper))
                polygonCopyAlternative.addAll(listOf(Masterdata.edgeRightUpper, Masterdata.edgeRightLower, Masterdata.edgeLeftLower))

                if (isPointInsidePolygon(Masterdata.mambaposition, polygonCopy)){
                    polygonCopy = polygonCopyAlternative
                }
            }

            if(firstSide==BorderSide.LEFT && lastSide==BorderSide.RIGHT){
                polygonCopy.addAll(listOf(Masterdata.edgeRightUpper, Masterdata.edgeLeftUpper))
                polygonCopyAlternative.addAll(listOf(Masterdata.edgeRightLower,Masterdata.edgeLeftLower))

                if (isPointInsidePolygon(Masterdata.mambaposition, polygonCopy)){
                    polygonCopy = polygonCopyAlternative
                }
            }

            if(firstSide==BorderSide.LEFT && lastSide==BorderSide.BOTTOM){
                polygonCopy.add(Masterdata.edgeLeftLower)
                polygonCopyAlternative.addAll(listOf(Masterdata.edgeRightLower,Masterdata.edgeRightUpper,Masterdata.edgeLeftUpper))

                if (isPointInsidePolygon(Masterdata.mambaposition, polygonCopy)){
                    polygonCopy = polygonCopyAlternative
                }
            }
            // ---- TOP -----
            if(firstSide==BorderSide.TOP && lastSide==BorderSide.RIGHT){
                polygonCopy.addAll(listOf(Masterdata.edgeRightUpper))
                polygonCopyAlternative.addAll(listOf(Masterdata.edgeRightLower, Masterdata.edgeLeftLower, Masterdata.edgeLeftUpper))

                if (isPointInsidePolygon(Masterdata.mambaposition, polygonCopy)){
                    polygonCopy = polygonCopyAlternative
                }
            }

            if(firstSide==BorderSide.TOP && lastSide==BorderSide.BOTTOM){
                polygonCopy.addAll(listOf(Masterdata.edgeRightLower, Masterdata.edgeRightUpper))
                polygonCopyAlternative.addAll(listOf(Masterdata.edgeLeftLower,Masterdata.edgeLeftUpper))

                if (isPointInsidePolygon(Masterdata.mambaposition, polygonCopy)){
                    polygonCopy = polygonCopyAlternative
                }
            }

            if(firstSide==BorderSide.TOP && lastSide==BorderSide.LEFT){
                polygonCopy.add(Masterdata.edgeLeftUpper)
                polygonCopyAlternative.addAll(listOf(Masterdata.edgeLeftLower,Masterdata.edgeRightLower,Masterdata.edgeRightUpper))

                if (isPointInsidePolygon(Masterdata.mambaposition, polygonCopy)){
                    polygonCopy = polygonCopyAlternative
                }
            }
            // ---- RIGHT -----
            if(firstSide==BorderSide.RIGHT && lastSide==BorderSide.BOTTOM){
                polygonCopy.addAll(listOf(Masterdata.edgeRightLower))
                polygonCopyAlternative.addAll(listOf(Masterdata.edgeLeftLower, Masterdata.edgeLeftUpper, Masterdata.edgeRightUpper))

                if (isPointInsidePolygon(Masterdata.mambaposition, polygonCopy)){
                    polygonCopy = polygonCopyAlternative
                }
            }

            if(firstSide==BorderSide.RIGHT && lastSide==BorderSide.LEFT){
                polygonCopy.addAll(listOf(Masterdata.edgeLeftLower, Masterdata.edgeRightLower))
                polygonCopyAlternative.addAll(listOf(Masterdata.edgeLeftUpper,Masterdata.edgeRightUpper))

                if (isPointInsidePolygon(Masterdata.mambaposition, polygonCopy)){
                    polygonCopy = polygonCopyAlternative
                }
            }

            if(firstSide==BorderSide.RIGHT && lastSide==BorderSide.TOP){
                polygonCopy.add(Masterdata.edgeRightUpper)
                polygonCopyAlternative.addAll(listOf(Masterdata.edgeLeftUpper,Masterdata.edgeLeftLower,Masterdata.edgeRightLower))

                if (isPointInsidePolygon(Masterdata.mambaposition, polygonCopy)){
                    polygonCopy = polygonCopyAlternative
                }
            }
            // ---- BOTTOM; -----
            if(firstSide==BorderSide.BOTTOM && lastSide==BorderSide.LEFT){
                polygonCopy.addAll(listOf(Masterdata.edgeLeftLower))
                polygonCopyAlternative.addAll(listOf(Masterdata.edgeLeftUpper, Masterdata.edgeRightUpper, Masterdata.edgeRightLower))

                if (isPointInsidePolygon(Masterdata.mambaposition, polygonCopy)){
                    polygonCopy = polygonCopyAlternative
                }
            }

            if(firstSide==BorderSide.BOTTOM && lastSide==BorderSide.TOP){
                polygonCopy.addAll(listOf(Masterdata.edgeLeftUpper, Masterdata.edgeLeftLower))
                polygonCopyAlternative.addAll(listOf(Masterdata.edgeRightUpper,Masterdata.edgeRightLower))

                if (isPointInsidePolygon(Masterdata.mambaposition, polygonCopy)){
                    polygonCopy = polygonCopyAlternative
                }
            }

            if(firstSide==BorderSide.BOTTOM && lastSide==BorderSide.RIGHT){
                polygonCopy.add(Masterdata.edgeRightLower)
                polygonCopyAlternative.addAll(listOf(Masterdata.edgeRightUpper,Masterdata.edgeLeftUpper,Masterdata.edgeLeftLower))

                if (isPointInsidePolygon(Masterdata.mambaposition, polygonCopy)){
                    polygonCopy = polygonCopyAlternative
                }
            }
        }

        Masterdata.spidermovement = mutableListOf<Point>()
        activity.runOnUiThread {
            val polygonView = PolygonView(activity, polygonCopy, R.color.gray)
            getLayout()?.addView(polygonView, layoutParams)
        }
    }

    private fun fillNet(){
        val polygonCopy = Masterdata.spidermovement.map { it.deepCopy() }.toMutableList()
        if (polygonCopy.size > 1) {
            val first = polygonCopy.first()
            val last = polygonCopy.last()
            val firstSide = getBorderSide(first)
            val lastSide = getBorderSide(last)

            if (firstSide != lastSide) {
                when {
                    (firstSide == BorderSide.LEFT && lastSide == BorderSide.TOP) ||
                            (firstSide == BorderSide.TOP && lastSide == BorderSide.LEFT) -> {
                        polygonCopy.add(Point(Masterdata.minimalX, Masterdata.minimalY))
                    }

                    (firstSide == BorderSide.RIGHT && lastSide == BorderSide.TOP) ||
                            (firstSide == BorderSide.TOP && lastSide == BorderSide.RIGHT) -> {
                        polygonCopy.add(Point(Masterdata.maximalX, Masterdata.minimalY))
                    }

                    (firstSide == BorderSide.LEFT && lastSide == BorderSide.BOTTOM) ||
                            (firstSide == BorderSide.BOTTOM && lastSide == BorderSide.LEFT) -> {
                        polygonCopy.add(Point(Masterdata.minimalX, Masterdata.maximalY))
                    }

                    (firstSide == BorderSide.RIGHT && lastSide == BorderSide.BOTTOM) ||
                            (firstSide == BorderSide.BOTTOM && lastSide == BorderSide.RIGHT) -> {
                        polygonCopy.add(Point(Masterdata.maximalX, Masterdata.maximalY))
                    }

                    (firstSide == BorderSide.LEFT && lastSide == BorderSide.RIGHT) ||
                            (firstSide == BorderSide.RIGHT && lastSide == BorderSide.LEFT) -> {
                        if (first.y < last.y) {
                            polygonCopy.add(Point(Masterdata.maximalX, Masterdata.minimalY))
                            polygonCopy.add(Point(Masterdata.minimalX, Masterdata.minimalY))
                        } else {
                            polygonCopy.add(Point(Masterdata.maximalX, Masterdata.maximalY))
                            polygonCopy.add(Point(Masterdata.minimalX, Masterdata.maximalY))
                        }
                    }

                    (firstSide == BorderSide.TOP && lastSide == BorderSide.BOTTOM) ||
                            (firstSide == BorderSide.BOTTOM && lastSide == BorderSide.TOP) -> {
                        if (first.x < last.x) {
                            polygonCopy.add(Point(Masterdata.maximalX, Masterdata.maximalY))
                            polygonCopy.add(Point(Masterdata.maximalX, Masterdata.minimalY))
                        } else {
                            polygonCopy.add(Point(Masterdata.minimalX, Masterdata.maximalY))
                            polygonCopy.add(Point(Masterdata.minimalX, Masterdata.minimalY))
                        }
                    }
                }
            }
        }

        Masterdata.spidermovement = mutableListOf<Point>()

        activity.runOnUiThread {
            val polygonView = PolygonView(activity, polygonCopy, R.color.gray)
            getLayout()?.addView(polygonView, layoutParams)
        }
    }

    private fun drawSpiderMovementLine(){
        if(Masterdata.spidermovementLine == null){
            Masterdata.spidermovementLine = PolygonLine(activity)
            getLayout()?.addView(Masterdata.spidermovementLine, layoutParams)
        }
        Masterdata.spidermovementLine!!.setPoints(Masterdata.spidermovement)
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