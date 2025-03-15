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
import kotlin.random.Random

enum class Direction {
    NORTH, SOUTH, EAST, WEST
}

fun getRandomDirection(oldDirection: Direction?): Direction {
    var forbidden: Direction? = null
    if (oldDirection != null){
        when (oldDirection) {
            Direction.NORTH -> forbidden = Direction.SOUTH
            Direction.SOUTH -> forbidden = Direction.NORTH
            Direction.EAST -> forbidden = Direction.WEST
            Direction.WEST -> forbidden = Direction.EAST
        }
    }
    val directions = Direction.entries.toTypedArray()
    val newDirection = directions[Random.nextInt(directions.size)]

    if (forbidden == null){
        return newDirection
    } else {
        if (forbidden == newDirection){
            return getRandomDirection(oldDirection)
        }
        return newDirection
    }
}

fun getRandomValue(min: Int, max: Int): Int {
    return Random.nextInt(min, max + 1)
}

class Mamba(val activity: Activity, currentLevel: Level) {
    lateinit var callback: MovementCallback
    private lateinit var dot: View
    var initialized: Boolean = false
    private val minDistance: Int = 60
    private var width:Int = 0
    private var height:Int = 0
    private var moving:Boolean = true
    var currentPosition: Pair<Int, Int> = Pair(0,0)

    //var currentLevel = level
    var currentLevel: Level by Delegates.observable(currentLevel) { property, oldValue, newValue ->
        resetMamba()
    }


    private fun getLayout(): RelativeLayout? {
        return activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
    }

    fun resetMamba(){
        // startpoint
        currentPosition = Pair((width/2).toInt(), (height/2).toInt())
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
                        setBackgroundColor(Color.RED)
                    }
                    getLayout()?.addView(dot)
                    resetMamba()
                    initialized = true
                }
            })
        })


    }




    @SuppressLint("ClickableViewAccessibility")
    fun walk() {
        var newDirection = getRandomDirection(null)
        while (moving){
            // decide direction
            newDirection = getRandomDirection(newDirection)

            // decide distance
            val togoDistance = getDistance(newDirection)

            // go & check after each step if nothing in the way
            if(togoDistance>0){
                move(newDirection, togoDistance, dot)
            }

            //reactGestures(dot)
        }
    }

    private fun move(newDirection: Direction, togoDistance: Int, dot: View) {
        val (speed:Long, distance:Int) = speedCalculation(width, height, currentLevel.mambaspeed)
        var finished = false
        var distanceWalked = 0

        while (!finished){
            when (newDirection) {
                Direction.NORTH -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        val params = dot.layoutParams as RelativeLayout.LayoutParams
                        params.topMargin -= 1
                        dot.layoutParams = params
                        distanceWalked += distance
                        currentPosition = Pair(params.leftMargin, params.topMargin)
                        callback.movement(CallbackCaller.Mamba)
                    })
                }
                Direction.SOUTH -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        val params = dot.layoutParams as RelativeLayout.LayoutParams
                        params.topMargin += 1
                        dot.layoutParams = params
                        distanceWalked += distance
                        currentPosition = Pair(params.leftMargin, params.topMargin)
                        callback.movement(CallbackCaller.Mamba)
                    })
                }
                Direction.EAST -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        val params = dot.layoutParams as RelativeLayout.LayoutParams
                        params.leftMargin += 1
                        dot.layoutParams = params
                        distanceWalked += distance
                        currentPosition = Pair(params.leftMargin, params.topMargin)
                        callback.movement(CallbackCaller.Mamba)
                    })
                }
                Direction.WEST -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        val params = dot.layoutParams as RelativeLayout.LayoutParams
                        params.leftMargin -= 1
                        dot.layoutParams = params
                        distanceWalked += distance
                        currentPosition = Pair(params.leftMargin, params.topMargin)
                        callback.movement(CallbackCaller.Mamba)
                    })
                }
            }

            // check finish
            if (distanceWalked >= togoDistance){
                finished = true
            }

            if(!moving){
                return
            }

            Thread.sleep(speed)
        }
    }

    fun getDistance(newDirection: Direction): Int {
        var maxDistance: Int = 0

        when (newDirection) {
            Direction.NORTH -> maxDistance = currentPosition.second
            Direction.SOUTH -> maxDistance = height - currentPosition.second
            Direction.EAST -> maxDistance = width - currentPosition.first
            Direction.WEST -> maxDistance = currentPosition.first
        }

        if (maxDistance < minDistance){
            return 0
        }

        return getRandomValue(minDistance, maxDistance)
    }

    @SuppressLint("ClickableViewAccessibility")
    fun reactGestures(dot: View) {
        // Set an OnTouchListener on the RelativeLayout
        getLayout()?.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    // Handle touch down event
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    // Handle touch move event
                    true
                }
                MotionEvent.ACTION_UP -> {
                    // Handle touch up event
                    val params = dot.layoutParams as RelativeLayout.LayoutParams
                    params.topMargin -= 60
                    dot.layoutParams = params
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