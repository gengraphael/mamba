package com.geng.mamba.game

import android.annotation.SuppressLint
import android.app.Activity
import android.view.MotionEvent
import android.view.ViewTreeObserver
import android.widget.RelativeLayout
import com.geng.mamba.R
import kotlin.properties.Delegates

enum class MoveDirection {
    NORTH, SOUTH, EAST, WEST
}

class Spider(val activity: Activity, currentLevel: Level) {
    private lateinit var dot: CircleView
    private var width:Int = 0
    private var height:Int = 0
    private var minx:Int = 0
    private var maxx:Int = 0
    private var miny:Int = 0
    private var maxy:Int = 0
    private var moving:Boolean = true
    private var moveDirection: MoveDirection = MoveDirection.WEST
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
        dot.updatePosition(0f, (height/2).toFloat())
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
                    miny = (height*boarderratio).toInt()
                    maxy = height-(height*boarderratio).toInt()

                    dot = CircleView(activity, null)
                    dot.setColor(activity, R.color.teal_200)
                    dot.setSize((width* dotratio).toFloat())
                    val layoutParams = RelativeLayout.LayoutParams(
                        RelativeLayout.LayoutParams.MATCH_PARENT,
                        RelativeLayout.LayoutParams.MATCH_PARENT
                    )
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
            when (moveDirection) {
                MoveDirection.NORTH -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        if (currentPosition.second > 0){
                            dot.updatePosition(dot.circleX, dot.circleY-distance)
                            currentPosition = Pair(dot.circleX.toInt(), dot.circleY.toInt())
                            callback.movement(CallbackCaller.Spider)
                        }
                    })
                }
                MoveDirection.SOUTH -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        if (currentPosition.second < height){
                            dot.updatePosition(dot.circleX, dot.circleY+distance)
                            currentPosition = Pair(dot.circleX.toInt(), dot.circleY.toInt())
                            callback.movement(CallbackCaller.Spider)
                        }
                    })
                }
                MoveDirection.EAST -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        if (currentPosition.first < width){
                            dot.updatePosition(dot.circleX+distance, dot.circleY)
                            currentPosition = Pair(dot.circleX.toInt(), dot.circleY.toInt())
                            callback.movement(CallbackCaller.Spider)
                        }
                    })
                }
                MoveDirection.WEST -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        if (currentPosition.first > 0){
                            dot.updatePosition(dot.circleX-distance, dot.circleY)
                            currentPosition = Pair(dot.circleX.toInt(), dot.circleY.toInt())
                            callback.movement(CallbackCaller.Spider)
                        }
                    })
                }
            }

            if(!moving){
                return
            }

            Thread.sleep(speed)
        }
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
                            moveDirection = MoveDirection.WEST
                        } else {
                            // Right swipe detected
                            moveDirection = MoveDirection.EAST
                        }
                    } else {
                        if (deltaY > 0) {
                            // Up swipe detected
                            moveDirection = MoveDirection.NORTH
                        } else {
                            // Down swipe detected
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