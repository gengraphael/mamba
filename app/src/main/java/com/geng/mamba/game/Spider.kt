package com.geng.mamba.game

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import android.widget.RelativeLayout
import com.geng.mamba.R
import kotlin.properties.Delegates

enum class MoveDirection {
    NORTH, SOUTH, EAST, WEST
}

class Spider(val activity: Activity, currentLevel: Level) {
    private lateinit var dot: View
    private var width:Int = 0
    private var height:Int = 0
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
        // startpoint
        currentPosition = Pair(0, (height/2).toInt())
        val params = dot.layoutParams as RelativeLayout.LayoutParams
        params.leftMargin = currentPosition.first
        params.topMargin = currentPosition.second
        dot.layoutParams = params
    }

    fun init() {
        activity.runOnUiThread(Runnable {
            val layout = getLayout()
            layout?.viewTreeObserver?.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    layout.viewTreeObserver?.removeOnGlobalLayoutListener(this)

                    width = (layout.width ).toInt()
                    height = (layout.height ).toInt()

                    dot = View(activity).apply {
                        layoutParams = RelativeLayout.LayoutParams(50, 50).apply {
                            leftMargin = 0  // X coordinate
                            topMargin = 0   // Y coordinate
                        }
                        setBackgroundColor(Color.GREEN)
                    }
                    getLayout()?.addView(dot)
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
        while (true){
            move()
        }
    }

    private fun move() {
        val distance_per_second = 400
        val speed = (1000/distance_per_second).toLong() //higher = slower
        var finished = false

        while (!finished){
            when (moveDirection) {
                MoveDirection.NORTH -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        val params = dot.layoutParams as RelativeLayout.LayoutParams
                        if (params.topMargin != 0){
                            params.topMargin -= 1
                            dot.layoutParams = params
                            currentPosition = Pair(params.leftMargin, params.topMargin)
                            callback.movement(CallbackCaller.Spider)
                        }
                    })
                }
                MoveDirection.SOUTH -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        val params = dot.layoutParams as RelativeLayout.LayoutParams
                        if (params.topMargin != height){
                            params.topMargin += 1
                            dot.layoutParams = params
                            currentPosition = Pair(params.leftMargin, params.topMargin)
                            callback.movement(CallbackCaller.Spider)
                        }
                    })
                }
                MoveDirection.EAST -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        val params = dot.layoutParams as RelativeLayout.LayoutParams
                        if (params.leftMargin != width){
                            params.leftMargin += 1
                            dot.layoutParams = params
                            currentPosition = Pair(params.leftMargin, params.topMargin)
                            callback.movement(CallbackCaller.Spider)
                        }
                    })
                }
                MoveDirection.WEST -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        val params = dot.layoutParams as RelativeLayout.LayoutParams
                        if (params.leftMargin != 0){
                            params.leftMargin -= 1
                            dot.layoutParams = params
                            currentPosition = Pair(params.leftMargin, params.topMargin)
                            callback.movement(CallbackCaller.Spider)
                        }
                    })
                }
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
}