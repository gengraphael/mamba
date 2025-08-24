package com.geng.mamba.game

import android.annotation.SuppressLint
import android.app.Activity
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import android.widget.RelativeLayout
import com.geng.mamba.R
import com.geng.mamba.helper.Masterdata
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
    private lateinit var dot: CircleView
    private var dots  = mutableListOf<CircleView>()
    var initialized: Boolean = false
    private val minDistance: Int = 60
    private var width:Int = 0
    private var height:Int = 0
    private var minx:Int = 0
    private var maxx:Int = 0
    private var miny:Int = 0
    private var maxy:Int = 0
    private var minxMamba:Int = 0
    private var maxxMamba:Int = 0
    private var minyMamba:Int = 0
    private var maxyMamba:Int = 0

    private var dotsize: Int = 0
    private var moving:Boolean = true
    private var boarderdistance: Double = -1.0


    //var currentLevel = level
    var currentLevel: Level by Delegates.observable(currentLevel) { property, oldValue, newValue ->
        resetMamba()
    }
    private fun getLayout(): RelativeLayout? {
        return activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
    }

    fun resetMamba(){
        val layoutParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.MATCH_PARENT,
            RelativeLayout.LayoutParams.MATCH_PARENT
        )

        dot = CircleView(activity, null)
        dot.setColor(activity, R.color.purple_700)
        dot.setSize(dotsize.toFloat()*1.35f)
        getLayout()?.addView(dot, layoutParams)
        dot.updatePosition((width/2).toFloat(), (height/2).toFloat())
        dot.reDraw()
        dot.elevation = Masterdata.elevation_mamba
        Masterdata.mambaposition = Point(dot.circleX.toInt(), dot.circleY.toInt())

        dots = mutableListOf<CircleView>()
        dots.add(dot)
        if(false){
            for (j in 1 .. dotsize){
                for (i in 1..6){
                    val newdot = CircleView(activity, null)
                    newdot.setColor(activity, R.color.purple_700)
                    newdot.setSize(dotsize.toFloat())
                    //newdot.updatePosition(dots.last().circleX, dots.last().circleY+((j*dotsize)+i))
                    newdot.updatePosition(dots.last().circleX, dots.last().circleY)
                    newdot.reDraw()
                    getLayout()?.addView(newdot, layoutParams)
                    dots.add(newdot)
                }
            }
        }
    }

    fun movedots(moveX: Float, moveY: Float) {
        if(false){
            for (i in dots.size - 1 downTo 0) {
                if (i!=0){
                    dots[i].updatePosition(dots[i-1].circleX, dots[i-1].circleY)
                    dots[i].reDraw()
                }
            }
        }

        dots[0].updatePosition(moveX, moveY)
        dots[0].reDraw()
        dots[0].bringToFront()
        dots[0].invalidate()
        dots[0].requestLayout()
    }

    fun init() {
        activity.runOnUiThread(Runnable {
            val layout = getLayout()
            layout?.viewTreeObserver?.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    layout.viewTreeObserver?.removeOnGlobalLayoutListener(this)

                    width = (layout.width )
                    height = (layout.height )
                    dotsize = (width*dotratio).toInt()
                    minx = (width*boarderratio).toInt()
                    maxx = width-(width*boarderratio).toInt()
                    miny = minx
                    maxy = height-(minx)
                    minxMamba = minx+dotsize
                    maxxMamba = maxx-dotsize
                    minyMamba = minx+dotsize
                    maxyMamba = maxy-dotsize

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
                move(newDirection, togoDistance)
            }



            //reactGestures(dot)
        }
    }

    private fun move(newDirection: Direction, togoDistance: Int) {
        val (speed:Long, distance:Int) = speedCalculation(width, height, currentLevel.mambaspeed)
        var finished = false
        var distanceWalked = 0

        while (!finished){
            when (newDirection) {
                Direction.NORTH -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        movedots(dot.circleX, dot.circleY-distance)
                        //dot.updatePosition(dot.circleX, dot.circleY-distance)
                        Masterdata.mambaposition  = Point(dot.circleX.toInt(), dot.circleY.toInt())
                        callback.movement(CallbackCaller.Mamba)
                        distanceWalked += distance
                    })
                }
                Direction.SOUTH -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        movedots(dot.circleX, dot.circleY+distance)
                        //dot.updatePosition(dot.circleX, dot.circleY+distance)
                        Masterdata.mambaposition  = Point(dot.circleX.toInt(), dot.circleY.toInt())
                        callback.movement(CallbackCaller.Mamba)
                        distanceWalked += distance
                    })
                }
                Direction.EAST -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        movedots(dot.circleX+distance, dot.circleY)
                        //dot.updatePosition(dot.circleX+distance, dot.circleY)
                        Masterdata.mambaposition  = Point(dot.circleX.toInt(), dot.circleY.toInt())
                        callback.movement(CallbackCaller.Mamba)
                        distanceWalked += distance
                    })
                }
                Direction.WEST -> {
                    activity.runOnUiThread(kotlinx.coroutines.Runnable {
                        movedots(dot.circleX-distance, dot.circleY)
                        //dot.updatePosition(dot.circleX-distance, dot.circleY)
                        Masterdata.mambaposition  = Point(dot.circleX.toInt(), dot.circleY.toInt())
                        callback.movement(CallbackCaller.Mamba)
                        distanceWalked += distance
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

            // if the mamba is near to the border or is near to a spider net
            // stop the walk
            val newboarderdistance = calcMambaDistance()
            var boarderdistancechange = boarderdistance - newboarderdistance
            boarderdistance = newboarderdistance
            if (newboarderdistance!=-1.0 && newboarderdistance < 30 && (boarderdistancechange>0.0)){
                return
            }

            Thread.sleep(speed)
        }
    }

    fun getDistance(newDirection: Direction): Int {
        var maxDistance: Int = 0

        when (newDirection) {
            Direction.NORTH -> maxDistance = Masterdata.mambaposition.y - minyMamba
            Direction.SOUTH -> maxDistance = maxyMamba - Masterdata.mambaposition.y
            Direction.EAST -> maxDistance = maxxMamba - Masterdata.mambaposition.y
            Direction.WEST -> maxDistance = Masterdata.mambaposition.x - minxMamba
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