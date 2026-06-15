package com.geng.mamba.game

import android.annotation.SuppressLint
import android.app.Activity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.RelativeLayout
import com.geng.mamba.R
import com.geng.mamba.helper.Masterdata
import kotlin.random.Random
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.properties.Delegates


enum class BorderSide { LEFT, RIGHT, TOP, BOTTOM, NONE }

class Spider(val activity: Activity, currentLevel: Level) {
    private val layoutParams = RelativeLayout.LayoutParams(
        RelativeLayout.LayoutParams.MATCH_PARENT,
        RelativeLayout.LayoutParams.MATCH_PARENT
    )

    private lateinit var spiderView: SpiderView

    private var minimalXSpider:Int = 0
    private var maximalXSpider:Int = 0
    private var minimalYSpider:Int = 0
    private var maximalYSpider:Int = 0

    @Volatile
    private var moving:Boolean = true
    @Volatile
    private var pausedByDoubleTap: Boolean = false
    @Volatile
    private var pausedByGame: Boolean = false
    private var spiderMovementDirection: Masterdata.MoveDirection = Masterdata.MoveDirection.WEST
    private var spiderNetsView: SpiderNetsView? = null

    @Volatile
    var isSpiderInitialized: Boolean = false
    @Volatile
    var isTouchInitialized: Boolean = false
    lateinit var callback: MovementCallback
    var pauseGameCallback: (() -> Unit)? = null

    var currentLevel: Level by Delegates.observable(currentLevel) { property, oldValue, newValue ->
        Masterdata.occupiedAreaPercentageLast=0.0
        resetSpider()
    }

    private fun getLayout(): RelativeLayout? {
        return activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
    }

    /**
     * Setzt Spinne, Netzlinie und Startbewegung fuer ein neues Level zurueck.
     */
    fun resetSpider(){
        resetSpiderNets()
        resetSpiderWayLine()
        val side = BorderSide.entries[Random.nextInt(BorderSide.entries.size)]
        Masterdata.spiderPosition = when (side) {
            BorderSide.LEFT -> Point(minimalXSpider, getRandomValue(minimalYSpider, maximalYSpider))
            BorderSide.RIGHT -> Point(maximalXSpider, getRandomValue(minimalYSpider, maximalYSpider))
            BorderSide.TOP -> Point(getRandomValue(minimalXSpider, maximalXSpider), minimalYSpider)
            BorderSide.BOTTOM -> Point(getRandomValue(minimalXSpider, maximalXSpider), maximalYSpider)
            BorderSide.NONE -> Point(minimalXSpider, getRandomValue(minimalYSpider, maximalYSpider))
        }
        spiderMovementDirection = when (side) {
            BorderSide.LEFT -> Masterdata.MoveDirection.WEST
            BorderSide.RIGHT -> Masterdata.MoveDirection.EAST
            BorderSide.TOP -> Masterdata.MoveDirection.NORTH
            BorderSide.BOTTOM -> Masterdata.MoveDirection.SOUTH
            BorderSide.NONE -> Masterdata.MoveDirection.WEST
        }
        //currentPosition = Pair(spiderpoint.circleX.toInt(), spiderpoint.circleY.toInt())
        Masterdata.clearSpiderWayPoints()
        addPoint2SpiderWay(Masterdata.spiderPosition)
        spiderView.setMovementVector(0f, 0f)
        spiderView.updatePosition(Masterdata.spiderPosition.x.toFloat(), Masterdata.spiderPosition.y.toFloat())
        spiderView.reDraw()
        //drawSpiderWayLine()
        startSpider()
    }

    /**
     * Entfernt die gefuellte Netz-View aus dem Layout und leert die Referenz.
     */
    private fun resetSpiderNets() {
        activity.runOnUiThread {
            spiderNetsView?.let { netView ->
                getLayout()?.removeView(netView)
            }
            spiderNetsView = null
        }
    }

    /**
     * Stellt sicher, dass die View fuer gefuellte Spinnennetze existiert und neu zeichnet.
     */
    fun ensureSpiderNetsView() {
        if (!Masterdata.hasSpiderNets()) {
            return
        }
        activity.runOnUiThread {
            if (spiderNetsView == null) {
                val layoutParams = createMatchParentLayoutParams()
                spiderNetsView = SpiderNetsView(activity, { Masterdata.spiderNetsSnapshot() }, R.color.gray).apply {
                    elevation = Masterdata.elevation_spider_net
                }
                getLayout()?.addView(spiderNetsView, layoutParams)
            }
            spiderNetsView?.invalidate()
        }
    }

    /**
     * Stellt sicher, dass die aktuelle Spinnen-Weglinie im Layout sichtbar ist.
     */
    fun ensureSpiderWayLine() {
        val wayPoints = Masterdata.drawableSpiderWayPointsSnapshot()
        if (wayPoints.isEmpty()) {
            return
        }
        activity.runOnUiThread {
            if (Masterdata.spiderWayLine == null) {
                Masterdata.spiderWayLine = GameLine(activity).apply {
                    elevation = Masterdata.elevation_spider_line
                }
                getLayout()?.addView(Masterdata.spiderWayLine, createMatchParentLayoutParams())
            }
            Masterdata.spiderWayLine?.setPoints(wayPoints)
            Masterdata.spiderWayLine?.bringToFront()
            Masterdata.spiderWayLine?.invalidate()
        }
    }

    /**
     * Erstellt Layout-Parameter fuer Vollflaechen-Overlays im Spielfeld.
     */
    private fun createMatchParentLayoutParams(): RelativeLayout.LayoutParams {
        return RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.MATCH_PARENT,
            RelativeLayout.LayoutParams.MATCH_PARENT
        )
    }

    /**
     * Entfernt die aktuelle Spinnen-Weglinie aus dem Spielfeld.
     */
    fun resetSpiderWayLine(){
        activity.runOnUiThread {
            getLayout()?.removeView(Masterdata.spiderWayLine)
            Masterdata.spiderWayLine = null
        }
    }

    /**
     * Erstellt die Spinnen-View und initialisiert Grenzen, Groesse und Startposition.
     */
    fun initSpider() {
        updatePoints()
        activity.runOnUiThread(Runnable {
            minimalXSpider = Masterdata.minimalX
            maximalXSpider = Masterdata.maximalX
            minimalYSpider = Masterdata.minimalY
            maximalYSpider = Masterdata.maximalY

            spiderView = SpiderView(activity, null)
            spiderView.setLimits(minimalXSpider.toFloat(), maximalXSpider.toFloat(), minimalYSpider.toFloat(), maximalYSpider.toFloat())
            spiderView.setSize((Masterdata.totalWidth * dotratio).toFloat())
            spiderView.elevation = Masterdata.elevation_spider
            getLayout()?.addView(spiderView, layoutParams)

            resetSpider()
            isSpiderInitialized = true
        })
    }

    /**
     * Uebernimmt eine gespeicherte Spinnenposition und aktualisiert die View.
     */
    fun setPosition(position: Point) {
        if (!this::spiderView.isInitialized) {
            return
        }
        Masterdata.spiderPosition = position.deepCopy()
        activity.runOnUiThread {
            if (!moving || !this::spiderView.isInitialized) {
                return@runOnUiThread
            }
            spiderView.setMovementVector(0f, 0f)
            spiderView.updatePosition(
                Masterdata.spiderPosition.x.toFloat(),
                Masterdata.spiderPosition.y.toFloat()
            )
            spiderView.reDraw()
            spiderView.bringToFront()
        }
    }

    /**
     * Startet die Bewegungssteuerung und bewegt die Spinne fortlaufend.
     */
    @SuppressLint("ClickableViewAccessibility")
    fun walk() {
        touchMovementGeastureListener()

        // move until wall
        while (moving){
            moveSpider()
        }
    }

    /**
     * Fuehrt die naechsten Spinnen-Schritte aus und aktualisiert Netzlinie, Punkte und Kollisionen.
     */
    private fun moveSpider() {
        if (!moving || !this::spiderView.isInitialized) {
            return
        }
        val (speed:Long, distance:Int) = MoveUtil.speedCalculation(Masterdata.totalWidth, Masterdata.totalHeight, currentLevel.spiderspeed)

        var isBoarder = false
        var isBoarderPrevious = false

        while (true){
            if (!moving) {
                return
            }
            if (pausedByDoubleTap || pausedByGame) {
                Thread.sleep(16)
                continue
            }
            var startTimestamp = System.currentTimeMillis()
            var movex = 0
            var movey = 0
            when (spiderMovementDirection) {
                Masterdata.MoveDirection.NORTH -> {
                    if (Masterdata.spiderPosition.y > minimalYSpider){
                        movex = 0
                        movey = -distance
                    }
                    if (Masterdata.spiderPosition.x==maximalXSpider || Masterdata.spiderPosition.x==minimalXSpider){
                        Masterdata.clearSpiderWayPoints()
                    }
                }
                Masterdata.MoveDirection.SOUTH -> {
                    if (Masterdata.spiderPosition.y < maximalYSpider){
                        movex = 0
                        movey = distance
                    }
                    if (Masterdata.spiderPosition.x==maximalXSpider || Masterdata.spiderPosition.x==minimalXSpider){
                        Masterdata.clearSpiderWayPoints()
                    }
                }
                Masterdata.MoveDirection.EAST -> {
                    if (Masterdata.spiderPosition.x < maximalXSpider){
                        movex = distance
                        movey = 0
                    }
                    if (Masterdata.spiderPosition.y==minimalYSpider || Masterdata.spiderPosition.y==maximalYSpider){
                        Masterdata.clearSpiderWayPoints()
                    }
                }
                Masterdata.MoveDirection.WEST -> {
                    if (Masterdata.spiderPosition.x > minimalXSpider){
                        movex = -distance
                        movey = 0
                    }
                    if (Masterdata.spiderPosition.y==minimalYSpider || Masterdata.spiderPosition.y==maximalYSpider){
                        Masterdata.clearSpiderWayPoints()
                    }
                }
            }


            if (movex!=0 || movey!=0){
                if (!moving || !this::spiderView.isInitialized) {
                    return
                }

                isBoarderPrevious = isAtBorder(Masterdata.spiderPosition)
                // new position
                Masterdata.spiderPosition.x += movex
                Masterdata.spiderPosition.y += movey

                // check if mamba is not outside of limits
                if(Masterdata.spiderPosition.x>maximalXSpider){
                    Masterdata.spiderPosition.x=maximalXSpider
                }
                if(Masterdata.spiderPosition.x<minimalXSpider){
                    Masterdata.spiderPosition.x=minimalXSpider
                }
                if(Masterdata.spiderPosition.y>maximalYSpider){
                    Masterdata.spiderPosition.y=maximalYSpider
                }
                if(Masterdata.spiderPosition.y<minimalYSpider){
                    Masterdata.spiderPosition.y=minimalYSpider
                }

                val moveX = movex.toFloat()
                val moveY = movey.toFloat()
                isBoarder = isAtBorder(Masterdata.spiderPosition)
                val currentSpiderPosition = Masterdata.spiderPosition.deepCopy()

                // callback e.g. check clash of spider and mamba
                if (moving && this::callback.isInitialized) {
                    callback.movement(CallbackCaller.Spider)
                }
                // save the current point for the polygone filling
                addPoint2SpiderWay(currentSpiderPosition)

                activity.runOnUiThread(kotlinx.coroutines.Runnable {
                    if (!moving || !this::spiderView.isInitialized) {
                        return@Runnable
                    }
                    // redraw spider and its current trail in the same UI turn
                    spiderView.setMovementVector(moveX, moveY)
                    spiderView.updatePosition(
                        currentSpiderPosition.x.toFloat(),
                        currentSpiderPosition.y.toFloat()
                    )
                    spiderView.reDraw()
                    drawSpiderWayLine()
                })


                // check if spider is again at the border and then fill the polygone
                if (Masterdata.spiderWayPointCount() > 1 && isBoarder && !isBoarderPrevious) {
                    addPoint2SpiderWay(Masterdata.spiderPosition)
                    fillSpiderNet()
                    updatePoints()
                    Masterdata.setSpiderWayLineUnbiten(true)
                    Masterdata.drawBoarder(activity)
                }
            }


            if(!moving){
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
     * Berechnet neue Punkte aus dem zuletzt gewonnenen Flaechenfortschritt.
     */
    private fun updatePoints() {
        val currentOccupiedAreaPercentage = Masterdata.occupiedAreaPercentage
        val deltaOccupiedArea = (currentOccupiedAreaPercentage - Masterdata.occupiedAreaPercentageLast).coerceAtLeast(0.0)
        val levelMultiplier = 1.0 + (ln(currentLevel.spiderspeed.toDouble() + 1.0) / 5.0)
        val progressMultiplier = 1.0 + (currentOccupiedAreaPercentage / 100.0)
        val stepMultiplier = 1.0 + (deltaOccupiedArea / 10.0)

        val earnedPoints = if (deltaOccupiedArea > 0.0) {
            (deltaOccupiedArea * 10.0 * levelMultiplier * progressMultiplier * stepMultiplier)
        } else {
            0.0
        }

        Masterdata.totalPoints += earnedPoints.roundToInt()
        Masterdata.occupiedAreaPercentageLast = currentOccupiedAreaPercentage
        Masterdata.updatePointsText(activity, Masterdata.totalPoints)
    }

    /**
     * Prueft, ob ein Punkt auf einem Spielfeldrand liegt.
     */
    private fun isAtBorder(position: Point): Boolean {
        return position.x <= minimalXSpider ||
            position.x >= maximalXSpider ||
            position.y <= minimalYSpider ||
            position.y >= maximalYSpider
    }


    /**
     * Ordnet einen Punkt der passenden Spielfeldseite zu.
     */
    private fun getBorderSideOfPoint(point: Point): BorderSide {
        return when {
            point.x <= Masterdata.minimalX -> BorderSide.LEFT
            point.x >= Masterdata.maximalX -> BorderSide.RIGHT
            point.y <= Masterdata.minimalY -> BorderSide.TOP
            point.y >= Masterdata.maximalY -> BorderSide.BOTTOM
            else -> BorderSide.NONE
        }
    }

    /**
     * Schliesst den gelaufenen Spinnenpfad zu einem Netzpolygon und speichert es.
     */
    private fun fillSpiderNet() {
        val spiderWayPoints = Masterdata.consumeSpiderWayPointsForNet() ?: return
        var spiderNetsPolygon = spiderWayPoints.map { it.deepCopy() }.toMutableList()
        val spiderNetsPolygonAlternative = spiderWayPoints.map { it.deepCopy() }.toMutableList()

        val firstSide = getBorderSideOfPoint(spiderNetsPolygon.first())
        val lastSide = getBorderSideOfPoint(spiderNetsPolygon.last())

        if(firstSide != lastSide){
            // ---- LEFT -----
            if(firstSide==BorderSide.LEFT && lastSide==BorderSide.TOP){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeLeftUpper))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeRightUpper, Masterdata.edgeRightLower, Masterdata.edgeLeftLower))

                if (isPointInsidePolygon(Masterdata.mambaPosition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            else if(firstSide==BorderSide.LEFT && lastSide==BorderSide.RIGHT){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeRightUpper, Masterdata.edgeLeftUpper))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeRightLower,Masterdata.edgeLeftLower))

                if (isPointInsidePolygon(Masterdata.mambaPosition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            else if(firstSide==BorderSide.LEFT && lastSide==BorderSide.BOTTOM){
                spiderNetsPolygon.add(Masterdata.edgeLeftLower)
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeRightLower,Masterdata.edgeRightUpper,Masterdata.edgeLeftUpper))

                if (isPointInsidePolygon(Masterdata.mambaPosition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }
            // ---- TOP -----
            else if(firstSide==BorderSide.TOP && lastSide==BorderSide.RIGHT){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeRightUpper))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeRightLower, Masterdata.edgeLeftLower, Masterdata.edgeLeftUpper))

                if (isPointInsidePolygon(Masterdata.mambaPosition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            else if(firstSide==BorderSide.TOP && lastSide==BorderSide.BOTTOM){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeRightLower, Masterdata.edgeRightUpper))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeLeftLower,Masterdata.edgeLeftUpper))

                if (isPointInsidePolygon(Masterdata.mambaPosition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            else if(firstSide==BorderSide.TOP && lastSide==BorderSide.LEFT){
                spiderNetsPolygon.add(Masterdata.edgeLeftUpper)
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeLeftLower,Masterdata.edgeRightLower,Masterdata.edgeRightUpper))

                if (isPointInsidePolygon(Masterdata.mambaPosition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }
            // ---- RIGHT -----
            else if(firstSide==BorderSide.RIGHT && lastSide==BorderSide.BOTTOM){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeRightLower))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeLeftLower, Masterdata.edgeLeftUpper, Masterdata.edgeRightUpper))

                if (isPointInsidePolygon(Masterdata.mambaPosition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            else if(firstSide==BorderSide.RIGHT && lastSide==BorderSide.LEFT){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeLeftLower, Masterdata.edgeRightLower))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeLeftUpper,Masterdata.edgeRightUpper))

                if (isPointInsidePolygon(Masterdata.mambaPosition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            else if(firstSide==BorderSide.RIGHT && lastSide==BorderSide.TOP){
                spiderNetsPolygon.add(Masterdata.edgeRightUpper)
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeLeftUpper,Masterdata.edgeLeftLower,Masterdata.edgeRightLower))

                if (isPointInsidePolygon(Masterdata.mambaPosition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }
            // ---- BOTTOM; -----
            else if(firstSide==BorderSide.BOTTOM && lastSide==BorderSide.LEFT){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeLeftLower))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeLeftUpper, Masterdata.edgeRightUpper, Masterdata.edgeRightLower))

                if (isPointInsidePolygon(Masterdata.mambaPosition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            else if(firstSide==BorderSide.BOTTOM && lastSide==BorderSide.TOP){
                spiderNetsPolygon.addAll(listOf(Masterdata.edgeLeftUpper, Masterdata.edgeLeftLower))
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeRightUpper,Masterdata.edgeRightLower))

                if (isPointInsidePolygon(Masterdata.mambaPosition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }

            else if(firstSide==BorderSide.BOTTOM && lastSide==BorderSide.RIGHT){
                spiderNetsPolygon.add(Masterdata.edgeRightLower)
                spiderNetsPolygonAlternative.addAll(listOf(Masterdata.edgeRightUpper,Masterdata.edgeLeftUpper,Masterdata.edgeLeftLower))

                if (isPointInsidePolygon(Masterdata.mambaPosition, spiderNetsPolygon)){
                    spiderNetsPolygon = spiderNetsPolygonAlternative
                }
            }
            else {
                print("problem")
            }
        }

        Masterdata.addSpiderNetPolygon(simplifyPoints(spiderNetsPolygon), activity)
        if(Masterdata.isSpiderWayLineUnbiten()){
            activity.runOnUiThread {
                if (spiderNetsView == null) {
                    spiderNetsView = SpiderNetsView(activity, { Masterdata.spiderNetsSnapshot() }, R.color.gray).apply {
                        elevation = Masterdata.elevation_spider_net
                    }
                    getLayout()?.addView(spiderNetsView, layoutParams)
                }
                spiderNetsView?.invalidate()
            }
        }
    }


    // draws the line behind the spider
    /**
     * Zeichnet die aktuelle Linie hinter der Spinne anhand der gespeicherten Wegpunkte.
     */
    private fun drawSpiderWayLine(){
        if (!moving) {
            return
        }
        val line = Masterdata.spiderWayLine ?: GameLine(activity).also {
            it.elevation = Masterdata.elevation_spider_line
            Masterdata.spiderWayLine = it
            getLayout()?.addView(it, layoutParams)
        }
        line.setPoints(Masterdata.drawableSpiderWayPointsSnapshot())
        line.bringToFront()
        line.invalidate()
        line.requestLayout()

    }


    /**
     * Fuegt die aktuelle Position als Wegpunkt fuer Linie und spaeteres Netzpolygon hinzu.
     */
    private fun addPoint2SpiderWay(position: Point) {
        Masterdata.addSpiderWayPoint(position)
    }


    private var downX: Float = 0f
    private var downY: Float = 0f
    private var lastTapUpTime: Long = 0L
    private var lastTapX: Float = 0f
    private var lastTapY: Float = 0f
    private var twoFingerTapStarted: Boolean = false
    private var twoFingerTapStartTime: Long = 0L
    private var twoFingerTapStartX: Float = 0f
    private var twoFingerTapStartY: Float = 0f
    private var ignoreNextSingleFingerUp: Boolean = false
    /**
     * Registriert die Swipe-Steuerung fuer die Spinnenbewegung genau einmal.
     */
    @SuppressLint("ClickableViewAccessibility")
    fun touchMovementGeastureListener() {
        // Set an OnTouchListener on the RelativeLayout
        if (isTouchInitialized) {
            return
        }
        activity.runOnUiThread {
            if (isTouchInitialized) {
                return@runOnUiThread
            }
            val viewConfiguration = ViewConfiguration.get(activity)
            val touchSlop = viewConfiguration.scaledTouchSlop.toFloat()
            val touchSlopSquared = touchSlop * touchSlop
            val doubleTapSlop = viewConfiguration.scaledDoubleTapSlop.toFloat()
            val doubleTapSlopSquared = doubleTapSlop * doubleTapSlop
            val doubleTapTimeout = ViewConfiguration.getDoubleTapTimeout().toLong()
            getLayout()?.setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.x
                        downY = event.y
                        twoFingerTapStarted = false
                        true
                    }

                    MotionEvent.ACTION_POINTER_DOWN -> {
                        if (event.pointerCount == 2) {
                            val center = getPointerCenter(event)
                            twoFingerTapStarted = true
                            twoFingerTapStartTime = event.eventTime
                            twoFingerTapStartX = center.first
                            twoFingerTapStartY = center.second
                            ignoreNextSingleFingerUp = true
                            lastTapUpTime = 0L
                        }
                        true
                    }

                    MotionEvent.ACTION_POINTER_UP -> {
                        if (twoFingerTapStarted && event.pointerCount == 2) {
                            val center = getPointerCenter(event)
                            val deltaX = twoFingerTapStartX - center.first
                            val deltaY = twoFingerTapStartY - center.second
                            val tapDuration = event.eventTime - twoFingerTapStartTime
                            if (
                                tapDuration in 0L..doubleTapTimeout &&
                                isTapGesture(deltaX, deltaY, touchSlopSquared)
                            ) {
                                pauseGameCallback?.invoke()
                            }
                        }
                        twoFingerTapStarted = false
                        true
                    }

                    MotionEvent.ACTION_UP -> {
                        if (ignoreNextSingleFingerUp) {
                            ignoreNextSingleFingerUp = false
                        } else {
                            val upX = event.x
                            val upY = event.y
                            val deltaX = downX - upX
                            val deltaY = downY - upY

                            if (isTapGesture(deltaX, deltaY, touchSlopSquared)) {
                                if (isDoubleTapGesture(upX, upY, event.eventTime, doubleTapSlopSquared, doubleTapTimeout)) {
                                    lastTapUpTime = 0L
                                    pauseSpiderAtCurrentPoint()
                                } else {
                                    lastTapUpTime = event.eventTime
                                    lastTapX = upX
                                    lastTapY = upY
                                }
                            } else if (Math.abs(deltaX) > Math.abs(deltaY)) {
                                lastTapUpTime = 0L
                                if (deltaX > 0) {
                                    // Left swipe detected
                                    spiderMovementDirection = Masterdata.MoveDirection.WEST
                                } else {
                                    // Right swipe detected
                                    spiderMovementDirection = Masterdata.MoveDirection.EAST
                                }
                                resumeSpiderAfterSwipe()
                            } else {
                                lastTapUpTime = 0L
                                if (deltaY > 0) {
                                    // Up swipe detected
                                    spiderMovementDirection = Masterdata.MoveDirection.NORTH
                                } else {
                                    // Down swipe detected
                                    spiderMovementDirection = Masterdata.MoveDirection.SOUTH
                                }
                                resumeSpiderAfterSwipe()
                            }
                        }
                        true
                    }

                    MotionEvent.ACTION_CANCEL -> {
                        lastTapUpTime = 0L
                        twoFingerTapStarted = false
                        ignoreNextSingleFingerUp = false
                        true
                    }

                    else -> false
                }
            }
            isTouchInitialized=true
        }
    }

    /**
     * Unterscheidet einen Tap von einem Swipe, damit kurze Beruehrungen keine Richtung setzen.
     */
    private fun isTapGesture(deltaX: Float, deltaY: Float, touchSlopSquared: Float): Boolean {
        return deltaX * deltaX + deltaY * deltaY <= touchSlopSquared
    }

    /**
     * Erkennt einen zweiten Tap in kurzer Zeit und nahe genug am ersten Tap.
     */
    private fun isDoubleTapGesture(
        upX: Float,
        upY: Float,
        eventTime: Long,
        doubleTapSlopSquared: Float,
        doubleTapTimeout: Long
    ): Boolean {
        if (lastTapUpTime <= 0L) {
            return false
        }
        val timeSinceLastTap = eventTime - lastTapUpTime
        if (timeSinceLastTap !in 0L..doubleTapTimeout) {
            return false
        }
        val tapDistanceX = upX - lastTapX
        val tapDistanceY = upY - lastTapY
        return tapDistanceX * tapDistanceX + tapDistanceY * tapDistanceY <= doubleTapSlopSquared
    }

    /**
     * Liefert den Mittelpunkt der aktuell aktiven Pointer.
     */
    private fun getPointerCenter(event: MotionEvent): Pair<Float, Float> {
        var sumX = 0f
        var sumY = 0f
        for (index in 0 until event.pointerCount) {
            sumX += event.getX(index)
            sumY += event.getY(index)
        }
        return Pair(sumX / event.pointerCount, sumY / event.pointerCount)
    }

    /**
     * Friert die Spinne ein, ohne den Spielstopp fuer Gameover oder Navigation zu verwenden.
     */
    private fun pauseSpiderAtCurrentPoint() {
        if (!moving) {
            return
        }
        pausedByDoubleTap = true
        if (this::spiderView.isInitialized) {
            activity.runOnUiThread {
                if (this::spiderView.isInitialized) {
                    spiderView.setMovementVector(0f, 0f)
                    spiderView.setMoving(false)
                    spiderView.reDraw()
                }
            }
        }
    }

    /**
     * Setzt eine per Doppeltipp pausierte Spinne beim naechsten Swipe fort.
     */
    private fun resumeSpiderAfterSwipe() {
        if (!pausedByDoubleTap || pausedByGame || !moving) {
            return
        }
        pausedByDoubleTap = false
        if (this::spiderView.isInitialized) {
            activity.runOnUiThread {
                if (this::spiderView.isInitialized) {
                    spiderView.setMoving(true)
                    spiderView.reDraw()
                }
            }
        }
    }

    /**
     * Stoppt die Spinnenbewegung und deaktiviert die Bewegungsanimation.
     */
    fun stopSpider() {
        moving = false
        pausedByDoubleTap = false
        pausedByGame = false
        if (this::spiderView.isInitialized) {
            activity.runOnUiThread {
                if (this::spiderView.isInitialized) {
                    spiderView.setMoving(false)
                }
            }
        }
    }

    /**
     * Gibt die Spinnenbewegung frei und aktiviert die Bewegungsanimation.
     */
    fun startSpider() {
        moving = true
        pausedByDoubleTap = false
        pausedByGame = false
        if (this::spiderView.isInitialized) {
            activity.runOnUiThread {
                if (this::spiderView.isInitialized) {
                    spiderView.setMoving(true)
                }
            }
        }
    }

    /**
     * Pausiert die Spinne fuer die globale Spielpause.
     */
    fun pauseForGame() {
        if (!moving) {
            return
        }
        pausedByGame = true
        if (this::spiderView.isInitialized) {
            activity.runOnUiThread {
                if (this::spiderView.isInitialized) {
                    spiderView.setMovementVector(0f, 0f)
                    spiderView.setMoving(false)
                    spiderView.reDraw()
                }
            }
        }
    }

    /**
     * Setzt die Spinne nach der globalen Spielpause fort.
     */
    fun resumeAfterGamePause() {
        if (!moving) {
            return
        }
        pausedByGame = false
        if (!pausedByDoubleTap && this::spiderView.isInitialized) {
            activity.runOnUiThread {
                if (this::spiderView.isInitialized) {
                    spiderView.setMoving(true)
                    spiderView.reDraw()
                }
            }
        }
    }
}
