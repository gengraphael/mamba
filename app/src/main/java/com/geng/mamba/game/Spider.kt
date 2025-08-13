package com.geng.mamba.game

import android.annotation.SuppressLint
import android.app.Activity
import android.view.MotionEvent
import android.view.ViewTreeObserver
import android.widget.RelativeLayout
import com.geng.mamba.R
import com.geng.mamba.helper.Masterdata
import com.geng.mamba.SystemApplication as SysApp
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

    private var widthComplete:Int = 0
    private var heightComplete:Int = 0
    private var minx:Int = 0
    private var maxx:Int = 0
    private var miny:Int = 0
    private var maxy:Int = 0
    private var minxSpider:Int = 0
    private var maxxSpider:Int = 0
    private var minySpider:Int = 0
    private var maxySpider:Int = 0

    private var moving:Boolean = true
    private var currentDirection: MoveDirection = MoveDirection.WEST
    private var previousDirection: MoveDirection? = MoveDirection.TBD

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
        Masterdata.spiderposition = Pair(minxSpider, (heightComplete/2))
        positionDirectionChange  = Pair(minxSpider, (heightComplete/2))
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

                    widthComplete = (layout.width ).toInt()
                    heightComplete = (layout.height ).toInt()
                    minx = (widthComplete*boarderratio).toInt()
                    maxx = widthComplete-(widthComplete*boarderratio).toInt()
                    miny = minx
                    maxy = heightComplete-(minx)
                    minxSpider = minx
                    maxxSpider = maxx
                    minySpider = miny
                    maxySpider = maxy

                    spiderpoint = CircleView(activity, null)
                    spiderpoint.setLimits(minxSpider.toFloat(), maxxSpider.toFloat(),minySpider.toFloat(),maxySpider.toFloat())
                    spiderpoint.setColor(activity, R.color.teal_200)
                    spiderpoint.setSize((widthComplete*dotratio).toFloat())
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
        val (speed:Long, distance:Int) = speedCalculation(widthComplete, heightComplete, currentLevel.spiderspeed)

        var isBoarder = false
        var isBoarderPrevious = false

        while (true){
            var movex = 0
            var movey = 0
            when (currentDirection) {
                MoveDirection.NORTH -> {
                    if (Masterdata.spiderposition.second > minySpider){
                        movex = 0
                        movey = -distance
                    }
                }
                MoveDirection.SOUTH -> {
                    if (Masterdata.spiderposition.second < maxySpider){
                        movex = 0
                        movey = distance
                    }
                }
                MoveDirection.EAST -> {
                    if (Masterdata.spiderposition.first < maxxSpider){
                        movex = distance
                        movey = 0
                    }
                }
                MoveDirection.WEST -> {
                    if (Masterdata.spiderposition.first > minxSpider){
                        movex = -distance
                        movey = 0
                    }
                }
                MoveDirection.TBD -> TODO()
            }

            if (movex!=0 || movey!=0){
                //draw a line for the last straight movement
                if(previousDirection!=null){
                    val positionCurrentCopy = Masterdata.spiderposition.copy()
                    val positionDirectionChangeCopy = positionDirectionChange.copy()
                    //activity.runOnUiThread(kotlinx.coroutines.Runnable {
                    //    drawLine(positionDirectionChangeCopy, positionCurrentCopy)
                    //})
                    positionDirectionChange = Masterdata.spiderposition
                    previousDirection = null
                }

                isBoarderPrevious = spiderpoint.isAtBorder()
                // new position
                Masterdata.spiderposition = Pair(Masterdata.spiderposition.first+movex, Masterdata.spiderposition.second+movey)
                spiderpoint.updatePosition(Masterdata.spiderposition.first.toFloat(), Masterdata.spiderposition.second.toFloat())
                isBoarder = spiderpoint.isAtBorder()

                activity.runOnUiThread(kotlinx.coroutines.Runnable {
                    val positionCurrentCopy = Masterdata.spiderposition.copy()
                    val positionDirectionChangeCopy = positionDirectionChange.copy()

                    // redraw spider
                    spiderpoint.reDraw()


                    //addNetz(Masterdata.spiderposition, R.color.black)
                    //drawLine(positionDirectionChangeCopy, positionCurrentCopy)
                    drawSpiderMovementLine()

                    // calbback e.g. check clash of spider and mamba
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
                        fillNet()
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
            point.x <= minx -> BorderSide.LEFT
            point.x >= maxx -> BorderSide.RIGHT
            point.y <= miny -> BorderSide.TOP
            point.y >= maxy -> BorderSide.BOTTOM
            else -> BorderSide.NONE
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
                        polygonCopy.add(Point(minx, miny))
                    }

                    (firstSide == BorderSide.RIGHT && lastSide == BorderSide.TOP) ||
                            (firstSide == BorderSide.TOP && lastSide == BorderSide.RIGHT) -> {
                        polygonCopy.add(Point(maxx, miny))
                    }

                    (firstSide == BorderSide.LEFT && lastSide == BorderSide.BOTTOM) ||
                            (firstSide == BorderSide.BOTTOM && lastSide == BorderSide.LEFT) -> {
                        polygonCopy.add(Point(minx, maxy))
                    }

                    (firstSide == BorderSide.RIGHT && lastSide == BorderSide.BOTTOM) ||
                            (firstSide == BorderSide.BOTTOM && lastSide == BorderSide.RIGHT) -> {
                        polygonCopy.add(Point(maxx, maxy))
                    }

                    (firstSide == BorderSide.LEFT && lastSide == BorderSide.RIGHT) ||
                            (firstSide == BorderSide.RIGHT && lastSide == BorderSide.LEFT) -> {
                        if (first.y < last.y) {
                            polygonCopy.add(Point(maxx, miny))
                            polygonCopy.add(Point(minx, miny))
                        } else {
                            polygonCopy.add(Point(maxx, maxy))
                            polygonCopy.add(Point(minx, maxy))
                        }
                    }

                    (firstSide == BorderSide.TOP && lastSide == BorderSide.BOTTOM) ||
                            (firstSide == BorderSide.BOTTOM && lastSide == BorderSide.TOP) -> {
                        if (first.x < last.x) {
                            polygonCopy.add(Point(maxx, maxy))
                            polygonCopy.add(Point(maxx, miny))
                        } else {
                            polygonCopy.add(Point(minx, maxy))
                            polygonCopy.add(Point(minx, miny))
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

    private fun drawLine(
        startPoint: Pair<Int, Int>,
        endPoint: Pair<Int, Int>,
        color: Int=R.color.black
    ) {
        activity.runOnUiThread(Runnable {
            var line = Line(activity, color)
            line.setLineStroke(20f)
            line.updatePosition(startPoint.first.toFloat(), startPoint.second.toFloat(), endPoint.first.toFloat(), endPoint.second.toFloat())
            getLayout()?.addView(line, layoutParams)
            //lines.add(line)
        })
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
                            previousDirection = currentDirection
                            currentDirection = MoveDirection.WEST
                        } else {
                            // Right swipe detected
                            previousDirection = currentDirection
                            currentDirection = MoveDirection.EAST
                        }
                    } else {
                        if (deltaY > 0) {
                            // Up swipe detected
                            previousDirection = currentDirection
                            currentDirection = MoveDirection.NORTH
                        } else {
                            // Down swipe detected
                            previousDirection = currentDirection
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