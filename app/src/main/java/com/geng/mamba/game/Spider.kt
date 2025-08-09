package com.geng.mamba.game

import android.annotation.SuppressLint
import android.app.Activity
import android.view.MotionEvent
import android.view.ViewTreeObserver
import android.widget.RelativeLayout
import com.geng.mamba.R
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
    private var polygone = mutableListOf<Point>()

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
    var positionCurrent: Pair<Int, Int> = Pair(0,0)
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
        positionCurrent = Pair(minxSpider, (heightComplete/2))
        positionDirectionChange  = Pair(minxSpider, (heightComplete/2))
        //currentPosition = Pair(spiderpoint.circleX.toInt(), spiderpoint.circleY.toInt())
        spiderpoint.updatePosition(positionCurrent.first.toFloat(), positionCurrent.second.toFloat())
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

        while (true){
            //netz2line()
            var movex = 0
            var movey = 0
            when (currentDirection) {
                MoveDirection.NORTH -> {
                    if (positionCurrent.second > minySpider){
                        movex = 0
                        movey = -distance
                    }
                }
                MoveDirection.SOUTH -> {
                    if (positionCurrent.second < maxySpider){
                        movex = 0
                        movey = distance
                    }
                }
                MoveDirection.EAST -> {
                    if (positionCurrent.first < maxxSpider){
                        movex = distance
                        movey = 0
                    }
                }
                MoveDirection.WEST -> {
                    if (positionCurrent.first > minxSpider){
                        movex = -distance
                        movey = 0
                    }
                }
                MoveDirection.TBD -> TODO()
            }

            if (movex!=0 || movey!=0){
                //draw a line for the last straight movement
                if(previousDirection!=null){
                    val positionCurrentCopy = positionCurrent.copy()
                    val positionDirectionChangeCopy = positionDirectionChange.copy()
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        drawLine(positionDirectionChangeCopy, positionCurrentCopy)
                    })
                    positionDirectionChange = positionCurrent
                    previousDirection = null
                }
                if(previousDirection!=currentDirection && false){
                    // last position is the direction change point
                    positionDirectionChange = positionCurrent

                    // clear netz
                    val netzcopy = netz.map { it }.toMutableList()
                    netz.clear()
                    netz2line(netzcopy)
                }


                // new position
                positionCurrent = Pair(positionCurrent.first+movex, positionCurrent.second+movey)

                activity.runOnUiThread(kotlinx.coroutines.Runnable {
                    val positionCurrentCopy = positionCurrent.copy()
                    val positionDirectionChangeCopy = positionDirectionChange.copy()
                    spiderpoint.updatePosition(positionCurrentCopy.first.toFloat(), positionCurrentCopy.second.toFloat())

                    //addNetz(positionCurrent, R.color.black)
                    drawLine(positionDirectionChangeCopy, positionCurrentCopy)

                    // calbback e.g. check clash of spider and mamba
                    callback.movement(CallbackCaller.Spider)
                })

                kotlinx.coroutines.Runnable {
                    // save the current point for the polygone filling
                    addPoint(positionCurrent)

                    // check if spider is again at the border and then fill the polygone
                    if(polygone.size>1 && spiderpoint.isAtBorder()) {
                        // TODO fill polygone
                        print("polygone")
                    }
                }



            }


            if(!moving){
                return
            }
            Thread.sleep(speed)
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

    private fun netz2line(deepCopyNetz: List<CircleView>) {
        if (previousDirection == MoveDirection.TBD){
            return
        }

        //single values to line with start & endpoint
        //val deepCopyNetz = netz.map { it }.toMutableList()
        if(deepCopyNetz.size>1) {
            var netz1x: Int = deepCopyNetz.first().circleX.toInt()
            var netz1y: Int = deepCopyNetz.first().circleY.toInt()
            var netz2x: Int = deepCopyNetz.last().circleX.toInt()
            var netz2y: Int = deepCopyNetz.last().circleY.toInt()
            //deepCopyNetz.clear()

            // drawline and add to lines list
            activity.runOnUiThread(Runnable {
                var line = Line(activity, R.color.black)
                line.setLineStroke(20f)
                line.updatePosition(netz1x.toFloat(), netz1y.toFloat(), netz2x.toFloat(), netz2y.toFloat())
                getLayout()?.addView(line, layoutParams)
                lines.add(line)
            })
        }

        if(false) {
            // remove dots
            activity.runOnUiThread(kotlinx.coroutines.Runnable {
                if (netz.size > 1) {
                    val lastValue = netz.last()
                    for (netzdot in netz) {
                        getLayout()?.removeView(netzdot)
                    }
                    netz.clear()
                    netz.add(lastValue)
                }
            })
        }




    }

    private fun addNetz(position: Pair<Int,Int>, color: Int) {
        activity.runOnUiThread(Runnable {
            var netzdot = CircleView(activity, null)
            netzdot.setColor(activity, color)
            netzdot.setSize(4f)
            netzdot.updatePosition(position.first.toFloat(), position.second.toFloat())
            getLayout()?.addView(netzdot, layoutParams)
            netz.add(netzdot)
        })
    }

    private fun addPoint(position: Pair<Int,Int>) {
        polygone.add(Point(x=position.first, y=position.second))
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