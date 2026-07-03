package com.geng.mamba.game

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.PointF
import android.view.MotionEvent
import android.view.View
import android.widget.RelativeLayout
import com.geng.mamba.R
import com.geng.mamba.helper.Masterdata
import kotlin.properties.Delegates
import kotlin.random.Random


/**
 * Waehlt eine zufaellige Richtung und vermeidet direkte Umkehrbewegungen.
 */
fun getRandomDirection(oldDirection: Masterdata.MoveDirection?): Masterdata.MoveDirection {
    //if (Masterdata.writelog){
    //    Log.d("Mamba", "gp - Mamba: getRandomDirection ${java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"))}")
    //}
    var forbidden: Masterdata.MoveDirection? = null
    if (oldDirection != null){
        when (oldDirection) {
            Masterdata.MoveDirection.NORTH -> forbidden = Masterdata.MoveDirection.SOUTH
            Masterdata.MoveDirection.SOUTH -> forbidden = Masterdata.MoveDirection.NORTH
            Masterdata.MoveDirection.EAST -> forbidden = Masterdata.MoveDirection.WEST
            Masterdata.MoveDirection.WEST -> forbidden = Masterdata.MoveDirection.EAST
        }
    }
    val directions = Masterdata.MoveDirection.entries.toTypedArray()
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

/**
 * Liefert einen zufaelligen ganzzahligen Wert innerhalb der angegebenen Grenzen.
 */
fun getRandomValue(min: Int, max: Int): Int {
    return Random.nextInt(min, max + 1)
}

class Mamba(val activity: Activity, currentStage: Stage) {

    private val layoutParams = RelativeLayout.LayoutParams(
        RelativeLayout.LayoutParams.MATCH_PARENT,
        RelativeLayout.LayoutParams.MATCH_PARENT
    )

    lateinit var callback: MovementCallback
    private lateinit var mambapoint: MambaView
    private val mambaConfigRatio = 0.9f
    private val mambaLengthRatio = 0.7f
    private val mambaSizeRatio = 0.85f
    @Volatile
    var initialized: Boolean = false
    private val minDistance: Int = 60
//    private var width:Int = 0
//    private var height:Int = 0
//    private var minx:Int = 0
//    private var maxx:Int = 0
//    private var miny:Int = 0
//    private var maxy:Int = 0
    private var minxMamba:Int = 0
    private var maxxMamba:Int = 0
    private var minyMamba:Int = 0
    private var maxyMamba:Int = 0

//    private var dotsize: Int = 0
    @Volatile
    private var moving:Boolean = true
    @Volatile
    private var pausedByGame: Boolean = false
    @Volatile
    private var pausedBySpider: Boolean = false
    private var boarderdistance: Double = Double.POSITIVE_INFINITY


    var currentStage: Stage by Delegates.observable(currentStage) { _, _, _ ->
        resetMamba()
    }
    private fun getLayout(): RelativeLayout? {
        return activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
    }

    /**
     * Setzt die Mamba auf eine zufaellige Startposition und startet ihre Bewegung wieder.
     */
    fun resetMamba(){
        if (!this::mambapoint.isInitialized) {
            return
        }
        val xRange = maxxMamba - minxMamba
        val yRange = maxyMamba - minyMamba
        val minX = minxMamba + (xRange * 0.25).toInt()
        val maxX = maxxMamba - (xRange * 0.25).toInt()
        val minY = minyMamba + (yRange * 0.25).toInt()
        val maxY = maxyMamba - (yRange * 0.25).toInt()
        var startPosition = Point((minxMamba + maxxMamba) / 2, (minyMamba + maxyMamba) / 2)
        for (attempt in 0 until 100) {
            val candidate = Point(getRandomValue(minX, maxX), getRandomValue(minY, maxY))
            if (
                Masterdata.isPointInsidePlayableArea(candidate) &&
                distanceToPolygonEdges(candidate, Masterdata.playableArea) >= minDistance
            ) {
                startPosition = candidate
                break
            }
        }
        Masterdata.mambaPosition = startPosition
        Masterdata.mambaPositionPrevious = startPosition.deepCopy()
        //Masterdata.mambaPosition = Point(mambapoint.circleX.toInt(), mambapoint.circleY.toInt())

//        mambapoint = CircleView(activity, null)
//        mambapoint.setColor(activity, R.color.purple_700)
//        mambapoint.setSize(dotsize.toFloat()*1.35f)
//        getLayout()?.addView(mambapoint, layoutParams)
//        mambapoint.updatePosition((width/2).toFloat(), (height/2).toFloat())
//        mambapoint.reDraw()
//        mambapoint.elevation = Masterdata.elevation_mamba

        mambapoint.reset(
            PointF(Masterdata.mambaPosition.x.toFloat(), Masterdata.mambaPosition.y.toFloat()),
            PointF(1f, 0f)
        )
        mambapoint.reDraw()
        startMamba()

//        if(false){
//            for (j in 1 .. dotsize){
//                for (i in 1..6){
//                    val newdot = CircleView(activity, null)
//                    newdot.setColor(activity, R.color.purple_700)
//                    newdot.setSize(dotsize.toFloat())
//                    //newdot.updatePosition(dots.last().circleX, dots.last().circleY+((j*dotsize)+i))
//                    newdot.updatePosition(dots.last().circleX, dots.last().circleY)
//                    newdot.reDraw()
//                    getLayout()?.addView(newdot, layoutParams)
//                    dots.add(newdot)
//                }
//            }
//        }
    }

//    fun movedots(moveX: Float, moveY: Float) {
//        Masterdata.mambaPosition = Point(moveX.toInt(), moveY.toInt())
//        mambapoint.updatePosition(Masterdata.mambaPosition.x.toFloat(), Masterdata.mambaPosition.y.toFloat())
//        mambapoint.reDraw()
//        if(false){
//            for (i in dots.size - 1 downTo 0) {
//                if (i!=0){
//                    dots[i].updatePosition(dots[i-1].circleX, dots[i-1].circleY)
//                    dots[i].reDraw()
//                }
//            }
//        }
//
//        dots[0].updatePosition(moveX, moveY)
//        dots[0].reDraw()
//        dots[0].bringToFront()
//        dots[0].invalidate()
//        dots[0].requestLayout()
//    }

    /**
     * Erstellt die Mamba-View im Spielfeld und initialisiert ihre Groessen- und Randwerte.
     */
    fun initMamba() {
        activity.runOnUiThread(Runnable {
            if (!moving) {
                return@Runnable
            }
//            val layout = getLayout()
//            if (layout != null) {
//                width = (layout.width )
//            }
//            if (layout != null) {
//                height = (layout.height )
//            }
//            dotsize = (width*dotratio).toInt()
//            minx = (width*boarderratio).toInt()
//            maxx = width-(width*boarderratio).toInt()
//            miny = minx
//            maxy = height-(minx)
            minxMamba = Masterdata.minimalX
            maxxMamba = Masterdata.maximalX
            minyMamba = Masterdata.minimalY
            maxyMamba = Masterdata.maximalY

            mambapoint = MambaView(activity, null)
            mambapoint.setLimits(minxMamba.toFloat(), maxxMamba.toFloat(),minyMamba.toFloat(),maxyMamba.toFloat())
            val bodyWidth = GameVisualTuning.mambaSizePx() * mambaSizeRatio
            val config = MambaView.Config(
                headLength = bodyWidth * 2f * mambaLengthRatio,
                middleLength = bodyWidth * 1.05f * mambaLengthRatio,
                middleCount = 10,
                tailLength = bodyWidth * 1.4f * mambaLengthRatio,
                bodyWidth = bodyWidth * mambaConfigRatio
            )
            mambapoint.setConfig(config)
            mambapoint.elevation = Masterdata.elevation_mamba
            getLayout()?.addView(mambapoint, layoutParams)

            resetMamba()
            initialized = true
        })
    }

    /**
     * Uebernimmt eine gespeicherte Position und aktualisiert die Mamba-View auf dem UI-Thread.
     */
    fun setPosition(position: Point) {
        if (!this::mambapoint.isInitialized) {
            return
        }
        Masterdata.mambaPositionPrevious = Masterdata.mambaPosition.deepCopy()
        Masterdata.mambaPosition = position.deepCopy()
        activity.runOnUiThread {
            if (!moving || !this::mambapoint.isInitialized) {
                return@runOnUiThread
            }
            mambapoint.updatePosition(
                Masterdata.mambaPosition.x.toFloat(),
                Masterdata.mambaPosition.y.toFloat()
            )
            mambapoint.reDraw()
            mambapoint.bringToFront()
        }
    }

    fun isTailHitBy(position: Point): Boolean {
        if (!this::mambapoint.isInitialized) {
            return false
        }
        val hitRadius = GameVisualTuning.mambaSizePx() * 0.85f
        return mambapoint.isPointNearTail(position, hitRadius)
    }

    /**
     * Berechnet den Abstand eines Punkts zum gesamten sichtbaren Mamba-Koerper.
     */
    fun distanceToBody(position: Point): Double {
        if (!this::mambapoint.isInitialized) {
            return position.distanceTo(Masterdata.mambaPosition)
        }
        return mambapoint.distanceToBody(position)
    }


    /**
     * Bewegt die Mamba fortlaufend in zufaelligen, gueltigen Abschnitten.
     */
    @SuppressLint("ClickableViewAccessibility")
    fun walk() {
        var newDirection = getRandomDirection(null)
        while (moving){
            if (waitWhilePaused()) {
                continue
            }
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

    /**
     * Fuehrt eine einzelne Bewegungsstrecke aus und meldet Positionsaenderungen an das Gameplay.
     */
    private fun move(newDirection: Masterdata.MoveDirection, togoDistance: Int) {
        if (!moving || !this::mambapoint.isInitialized) {
            return
        }
        val (speed:Long, distance:Int) = MoveUtil.speedCalculation(Masterdata.totalWidth, Masterdata.totalHeight, currentStage.mambaspeed)
        var finished = false
        var distanceWalked = 0

        while (!finished){
            if (waitWhilePaused()) {
                continue
            }
            //if (Masterdata.writelog){
            //    Log.d("Mamba", "gp - Mamba: move ${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"))}")
            //}
            var startTimestamp = System.currentTimeMillis()
            var movex = 0
            var movey = 0
            when (newDirection) {
                Masterdata.MoveDirection.NORTH -> {
                        movex = 0
                        movey = -distance
                }
                Masterdata.MoveDirection.SOUTH -> {
                        movex = 0
                        movey = distance
                }
                Masterdata.MoveDirection.EAST -> {
                        movex = distance
                        movey = 0
                }
                Masterdata.MoveDirection.WEST -> {
                        movex = -distance
                        movey = 0
                }
            }

            //if (Masterdata.writelog){
            //    Log.d("Mamba", "gp - Mamba: move1 ${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"))}")
            //}
            if (movex!=0 || movey!=0){
                if (!moving) {
                    return
                }
                val targetPosition = Point(
                    Masterdata.mambaPosition.x + movex,
                    Masterdata.mambaPosition.y + movey
                )
                val distanceToNet = calcMambaDistance(targetPosition)
                if (distanceToNet.isFinite() && distanceToNet <= 10) {

                    return
                }

                val previousPosition = Masterdata.mambaPosition.deepCopy()
                Masterdata.mambaPositionPrevious = previousPosition.deepCopy()
                Masterdata.mambaPosition = targetPosition.deepCopy()


                activity.runOnUiThread(kotlinx.coroutines.Runnable {
                    if (!moving || !this::mambapoint.isInitialized) {
                        return@Runnable
                    }
                    //movedots(mambapoint.circleX-distance, mambapoint.circleY)
                    mambapoint.updatePosition(Masterdata.mambaPosition.x.toFloat(), Masterdata.mambaPosition.y.toFloat())
                    mambapoint.reDraw()
                    mambapoint.bringToFront()
                })

                if (moving && this::callback.isInitialized) {
                    callback.movement(
                        CallbackCaller.Mamba,
                        previousPosition,
                        targetPosition.deepCopy()
                    )
                }

                distanceWalked += distance
            }
            //if (Masterdata.writelog){
            //    Log.d("Mamba", "gp - Mamba: move2 ${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"))}")
            //}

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
            val hasPreviousDistance = boarderdistance.isFinite()
            val boarderdistancechange = if (hasPreviousDistance && newboarderdistance.isFinite()) {
                boarderdistance - newboarderdistance
            } else {
                Double.NaN
            }
            boarderdistance = newboarderdistance
            if (newboarderdistance.isFinite() && newboarderdistance < 30 && (boarderdistancechange>0.0 || !hasPreviousDistance)){
                return
            }

            val diffStartEnd =  System.currentTimeMillis() - startTimestamp
            val remainingSleep = speed-diffStartEnd
            if(remainingSleep>0){
                Thread.sleep(remainingSleep)
            }
        }
    }

    /**
     * Berechnet die maximal moegliche Wegstrecke bis zum Spielfeldrand in einer Richtung.
     */
    fun getDistance(newDirection: Masterdata.MoveDirection): Int {
        //if (Masterdata.writelog){
        //    Log.d("Mamba", "gp - Mamba: getDistance ${java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"))}")
        //}

        var maxDistance: Int = 0

        when (newDirection) {
            Masterdata.MoveDirection.NORTH -> maxDistance = Masterdata.mambaPosition.y - minyMamba
            Masterdata.MoveDirection.SOUTH -> maxDistance = maxyMamba - Masterdata.mambaPosition.y
            Masterdata.MoveDirection.EAST -> maxDistance = maxxMamba - Masterdata.mambaPosition.x
            Masterdata.MoveDirection.WEST -> maxDistance = Masterdata.mambaPosition.x - minxMamba
        }

        if (maxDistance < minDistance){
            return 0
        }

        return getRandomValue(minDistance, maxDistance)
    }

    /**
     * Wartet, solange das Spiel pausiert ist, ohne die aktuelle Bewegung zu verlieren.
     */
    private fun waitWhilePaused(): Boolean {
        var wasPaused = false
        while (moving && (pausedByGame || pausedBySpider)) {
            wasPaused = true
            Thread.sleep(16)
        }
        return wasPaused
    }

    /**
     * Registriert eine einfache Touch-Reaktion fuer ein uebergebenes View-Element.
     */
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

    /**
     * Stoppt die laufende Mamba-Bewegungsschleife.
     */
    fun stopMamba() {
        moving = false
        pausedByGame = false
        pausedBySpider = false
        setMambaAnimation(false)
    }

    /**
     * Gibt die Mamba-Bewegungsschleife wieder frei.
     */
    fun startMamba () {
        moving = true
        pausedByGame = false
        pausedBySpider = false
        setMambaAnimation(true)
    }

    /**
     * Pausiert die Mamba, ohne die laufende Bewegungsschleife zu beenden.
     */
    fun pauseForGame() {
        if (!moving) {
            return
        }
        pausedByGame = true
        setMambaAnimation(false)
    }

    /**
     * Setzt die Mamba nach einer Spielpause fort.
     */
    fun resumeAfterGamePause() {
        if (!moving) {
            return
        }
        pausedByGame = false
        setMambaAnimation(!pausedBySpider)
    }

    /**
     * Pausiert die Mamba zusammen mit einer per Doppeltipp angehaltenen Spinne.
     */
    fun pauseForSpider() {
        if (!moving) {
            return
        }
        pausedBySpider = true
        setMambaAnimation(false)
    }

    /**
     * Setzt die Mamba fort, sobald die per Doppeltipp pausierte Spinne weiterlaeuft.
     */
    fun resumeAfterSpiderPause() {
        if (!moving) {
            return
        }
        pausedBySpider = false
        setMambaAnimation(!pausedByGame)
    }

    private fun setMambaAnimation(isMoving: Boolean) {
        if (!this::mambapoint.isInitialized) {
            return
        }
        activity.runOnUiThread {
            if (this::mambapoint.isInitialized) {
                mambapoint.setMoving(isMoving)
            }
        }
    }
}
