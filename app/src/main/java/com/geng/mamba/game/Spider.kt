package com.geng.mamba.game

import android.annotation.SuppressLint
import android.app.Activity
import android.view.MotionEvent
import android.view.ViewTreeObserver
import android.widget.RelativeLayout
import com.geng.mamba.R
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlin.properties.Delegates

enum class MoveDirection {
    NORTH, SOUTH, EAST, WEST, TBD
}

class Spider(val activity: Activity, currentLevel: Level) {
    private val layoutParams = RelativeLayout.LayoutParams(
        RelativeLayout.LayoutParams.MATCH_PARENT,
        RelativeLayout.LayoutParams.MATCH_PARENT
    )

    private lateinit var dot: CircleView
    private var netz = mutableListOf<CircleView>()
    private var lines = mutableListOf<Line>()

    private var width:Int = 0
    private var height:Int = 0
    private var minx:Int = 0
    private var maxx:Int = 0
    private var miny:Int = 0
    private var maxy:Int = 0
    private var minxSpider:Int = 0
    private var maxxSpider:Int = 0
    private var minySpider:Int = 0
    private var maxySpider:Int = 0

    private var moving:Boolean = true
    private var moveDirection: MoveDirection = MoveDirection.WEST
    private var previousDirection: MoveDirection? = MoveDirection.TBD
    var currentPosition: Pair<Int, Int> = Pair(0,0)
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
        dot.updatePosition(minxSpider.toFloat(), (height/2).toFloat())
        currentPosition = Pair(dot.circleX.toInt(), dot.circleY.toInt())
    }

    fun init() {
        activity.runOnUiThread(Runnable {
            val layout = getLayout()
            layout?.viewTreeObserver?.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    layout.viewTreeObserver?.removeOnGlobalLayoutListener(this)

                    width = (layout.width ).toInt()
                    height = (layout.height ).toInt()
                    minx = (width*boarderratio).toInt()
                    maxx = width-(width*boarderratio).toInt()
                    miny = minx
                    maxy = height-(minx)
                    minxSpider = minx
                    maxxSpider = maxx
                    minySpider = miny
                    maxySpider = maxy

                    dot = CircleView(activity, null)
                    dot.setColor(activity, R.color.teal_200)
                    dot.setSize((width*dotratio).toFloat())
                    getLayout()?.addView(dot, layoutParams)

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
        val (speed:Long, distance:Int) = speedCalculation(width, height, currentLevel.spiderspeed)

        while (true){
            netz2line()
            when (moveDirection) {
                MoveDirection.NORTH -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        if (currentPosition.second > minySpider){
                            dot.updatePosition(dot.circleX, dot.circleY-distance)
                            currentPosition = Pair(dot.circleX.toInt(), dot.circleY.toInt())
                            addNetz(currentPosition, R.color.black)
                            callback.movement(CallbackCaller.Spider)
                        }
                    })
                }
                MoveDirection.SOUTH -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        if (currentPosition.second < maxySpider){
                            dot.updatePosition(dot.circleX, dot.circleY+distance)
                            currentPosition = Pair(dot.circleX.toInt(), dot.circleY.toInt())
                            addNetz(currentPosition, R.color.black)
                            callback.movement(CallbackCaller.Spider)
                        }
                    })
                }
                MoveDirection.EAST -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        if (currentPosition.first < maxxSpider){
                            dot.updatePosition(dot.circleX+distance, dot.circleY)
                            currentPosition = Pair(dot.circleX.toInt(), dot.circleY.toInt())
                            addNetz(currentPosition, R.color.black)
                            callback.movement(CallbackCaller.Spider)
                        }
                    })
                }
                MoveDirection.WEST -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        if (currentPosition.first > minxSpider){
                            dot.updatePosition(dot.circleX-distance, dot.circleY)
                            currentPosition = Pair(dot.circleX.toInt(), dot.circleY.toInt())
                            addNetz(currentPosition, R.color.black)
                            callback.movement(CallbackCaller.Spider)
                        }
                    })
                }

                MoveDirection.TBD -> TODO()
            }

            if(!moving){
                return
            }
            Thread.sleep(speed)
        }
    }

    private fun netz2line() {
        if (previousDirection == MoveDirection.TBD){
            return
        }
        previousDirection = MoveDirection.TBD

        //single values to line with start & endpoint
        val deepCopyNetz = netz.map { it }.toMutableList()
        if(deepCopyNetz.size>1) {
            var netz1x: Int = deepCopyNetz.first().circleX.toInt()
            var netz1y: Int = deepCopyNetz.first().circleY.toInt()
            var netz2x: Int = deepCopyNetz.last().circleX.toInt()
            var netz2y: Int = deepCopyNetz.last().circleY.toInt()
            deepCopyNetz.clear()

            // drawline and add to lines list
            activity.runOnUiThread(Runnable {
                var line = Line(activity, R.color.black)
                line.setLineStroke(20f)
                line.updatePosition(netz1x.toFloat(), netz1y.toFloat(), netz2x.toFloat(), netz2y.toFloat())
                getLayout()?.addView(line, layoutParams)
                lines.add(line)
            })
        }

        // remove dots
        activity.runOnUiThread(kotlinx.coroutines.Runnable {
            if(netz.size>1) {
                val lastValue = netz.last()
                for (netzdot in netz) {
                    getLayout()?.removeView(netzdot)
                }
                netz.clear()
                netz.add(lastValue)
            }
        })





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
                            previousDirection = moveDirection
                            moveDirection = MoveDirection.WEST
                        } else {
                            // Right swipe detected
                            previousDirection = moveDirection
                            moveDirection = MoveDirection.EAST
                        }
                    } else {
                        if (deltaY > 0) {
                            // Up swipe detected
                            previousDirection = moveDirection
                            moveDirection = MoveDirection.NORTH
                        } else {
                            // Down swipe detected
                            previousDirection = moveDirection
                            moveDirection = MoveDirection.SOUTH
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