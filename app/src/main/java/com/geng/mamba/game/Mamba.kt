package com.geng.mamba.game

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.PointF
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.RelativeLayout
import com.geng.mamba.R
import com.geng.mamba.helper.Masterdata
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.properties.Delegates
import kotlin.random.Random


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
    private val walkGeneration = AtomicInteger(0)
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
    private var configuredBodyLength: Float = 0f
    private var configuredBodyClearance: Double = 2.0
    @Volatile
    private var initialDirection: Masterdata.MoveDirection = Masterdata.MoveDirection.EAST
    @Volatile
    private var huntModeUntilMillis: Long = 0L
    private var speedMultiplier = 1.0
    private var speedTransitionStartMultiplier = 1.0
    private var speedTargetMultiplier = 1.0
    private var speedPhaseStartedAtMillis = SystemClock.elapsedRealtime()
    private var speedPhaseDurationMillis = randomSpeedHoldDurationMillis()
    private var speedPhase = SpeedPhase.HOLDING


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
        val bounds = PlayfieldBounds(minxMamba, maxxMamba, minyMamba, maxyMamba)
        val minimumTravelDistance = minimumTravelDistancePx()
        val clearances = listOf(
            minimumTravelDistance.toDouble(),
            minimumTravelDistance * 0.70,
            configuredBodyClearance
        ).distinct()
        var spawn: MambaSpawn? = null
        for (clearance in clearances) {
            spawn = findMambaSpawn(
                polygon = Masterdata.playableArea,
                bounds = bounds,
                bodyLength = configuredBodyLength,
                clearance = clearance
            )
            if (spawn != null) {
                break
            }
        }
        val safeSpawn = spawn ?: return
        huntModeUntilMillis = 0L
        val startPosition = safeSpawn.position
        initialDirection = safeSpawn.direction
        boarderdistance = Double.POSITIVE_INFINITY
        Masterdata.mambaPosition = startPosition.deepCopy()
        Masterdata.mambaPositionPrevious = startPosition.deepCopy()
        //Masterdata.mambaPosition = Point(mambapoint.circleX.toInt(), mambapoint.circleY.toInt())

//        mambapoint = CircleView(activity, null)
//        mambapoint.setColor(activity, R.color.purple_700)
//        mambapoint.setSize(dotsize.toFloat()*1.35f)
//        getLayout()?.addView(mambapoint, layoutParams)
//        mambapoint.updatePosition((width/2).toFloat(), (height/2).toFloat())
//        mambapoint.reDraw()
//        mambapoint.elevation = Masterdata.elevation_mamba

        val (directionX, directionY) = safeSpawn.direction.unitVector()
        mambapoint.reset(
            PointF(Masterdata.mambaPosition.x.toFloat(), Masterdata.mambaPosition.y.toFloat()),
            PointF(directionX.toFloat(), directionY.toFloat())
        )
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
            configuredBodyLength = config.totalLength
            configuredBodyClearance = config.bodyWidth / 2.0 + 3.0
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
        val preferredDirections = listOf(initialDirection) +
            Masterdata.MoveDirection.entries.filterNot { it == initialDirection }
        val restoredDirection = preferredDirections.firstOrNull { direction ->
            isMambaSpawnInside(
                head = position,
                direction = direction,
                polygon = Masterdata.playableArea,
                bodyLength = configuredBodyLength,
                clearance = configuredBodyClearance
            )
        }
        val restoredSpawn = restoredDirection?.let { MambaSpawn(position.deepCopy(), it) }
            ?: findMambaSpawn(
                polygon = Masterdata.playableArea,
                bounds = PlayfieldBounds(minxMamba, maxxMamba, minyMamba, maxyMamba),
                bodyLength = configuredBodyLength,
                clearance = configuredBodyClearance
            )
            ?: return
        Masterdata.mambaPositionPrevious = Masterdata.mambaPosition.deepCopy()
        Masterdata.mambaPosition = restoredSpawn.position.deepCopy()
        initialDirection = restoredSpawn.direction
        val (directionX, directionY) = restoredSpawn.direction.unitVector()
        activity.runOnUiThread {
            if (!moving || !this::mambapoint.isInitialized) {
                return@runOnUiThread
            }
            mambapoint.reset(
                PointF(
                    Masterdata.mambaPosition.x.toFloat(),
                    Masterdata.mambaPosition.y.toFloat()
                ),
                PointF(directionX.toFloat(), directionY.toFloat())
            )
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
     * Bewegt die Mamba fortlaufend in natuerlich gewichteten, gueltigen Abschnitten.
     */
    @SuppressLint("ClickableViewAccessibility")
    fun walk() {
        val generation = walkGeneration.incrementAndGet()
        startMamba()
        var currentDirection: Masterdata.MoveDirection? = initialDirection
        while (isActiveWalkGeneration(generation)){
            if (waitWhilePaused(generation)) {
                continue
            }
            val options = Masterdata.MoveDirection.entries.map { direction ->
                MambaDirectionOption(direction, getClearDistance(direction))
            }
            val huntModeActive = isHuntModeActive()
            val newDirection = chooseMambaDirection(
                currentDirection = currentDirection,
                mambaPosition = Masterdata.mambaPosition.deepCopy(),
                spiderPosition = Masterdata.spiderPosition.deepCopy(),
                options = options,
                seekSpider = huntModeActive || Random.nextDouble() < SPIDER_SEARCH_CHANCE,
                randomUnit = Random.nextDouble(),
                minimumUsefulClearDistance = minimumUsefulClearDistancePx()
            )
            if (newDirection == null) {
                Thread.sleep(16)
                continue
            }
            currentDirection = newDirection
            val clearDistance = options.first { it.direction == newDirection }.clearDistance
            val togoDistance = naturalTravelDistance(clearDistance)
            if (togoDistance > 0) {
                move(newDirection, togoDistance, generation)
            }
        }
    }

    /**
     * Fuehrt eine einzelne Bewegungsstrecke aus und meldet Positionsaenderungen an das Gameplay.
     */
    private fun move(newDirection: Masterdata.MoveDirection, togoDistance: Int, generation: Int) {
        if (!isActiveWalkGeneration(generation) || !this::mambapoint.isInitialized) {
            return
        }
        val speed = mambaStepCalculation().first
        var finished = false
        var distanceWalked = 0
        boarderdistance = Double.POSITIVE_INFINITY

        while (!finished && isActiveWalkGeneration(generation)){
            if (waitWhilePaused(generation)) {
                continue
            }
            //if (Masterdata.writelog){
            //    Log.d("Mamba", "gp - Mamba: move ${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"))}")
            //}
            val startTimestamp = System.currentTimeMillis()
            val visualSpeedMultiplier = currentSpeedMultiplier()
            val distance = mambaStepCalculation(visualSpeedMultiplier).second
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
                if (!isActiveWalkGeneration(generation)) {
                    return
                }
                val targetPosition = Point(
                    Masterdata.mambaPosition.x + movex,
                    Masterdata.mambaPosition.y + movey
                )
                val currentDistanceToNet = calcMambaDistance(Masterdata.mambaPosition)
                val distanceToNet = calcMambaDistance(targetPosition)
                if (blocksMambaStep(currentDistanceToNet, distanceToNet)) {
                    return
                }

                val previousPosition = Masterdata.mambaPosition.deepCopy()
                Masterdata.mambaPositionPrevious = previousPosition.deepCopy()
                Masterdata.mambaPosition = targetPosition.deepCopy()
                val visualTargetPosition = targetPosition.deepCopy()


                activity.runOnUiThread(kotlinx.coroutines.Runnable {
                    if (!isActiveWalkGeneration(generation) || !this::mambapoint.isInitialized) {
                        return@Runnable
                    }
                    //movedots(mambapoint.circleX-distance, mambapoint.circleY)
                    mambapoint.setSpeedMultiplier(visualSpeedMultiplier)
                    mambapoint.updatePosition(
                        visualTargetPosition.x.toFloat(),
                        visualTargetPosition.y.toFloat()
                    )
                })

                if (isActiveWalkGeneration(generation) && this::callback.isInitialized) {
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

            if(!isActiveWalkGeneration(generation)){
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
            if (newboarderdistance.isFinite() && newboarderdistance < GameVisualTuning.mambaMovementClearancePx() && (boarderdistancechange>0.0 || !hasPreviousDistance)){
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

        val maxDistance = getMaximumDistance(newDirection)

        val minimumTravelDistance = minimumTravelDistancePx()
        if (maxDistance < minimumTravelDistance){
            return 0
        }

        return getRandomValue(minimumTravelDistance, maxDistance)
    }

    private fun getClearDistance(direction: Masterdata.MoveDirection): Int {
        val maximumDistance = getMaximumDistance(direction)
        if (maximumDistance <= 0) {
            return 0
        }
        val probeStep = mambaStepCalculation().second.coerceAtLeast(1)
        val (directionX, directionY) = direction.unitVector()
        val clearance = GameVisualTuning.mambaMovementClearancePx()
        val startObstacleDistance = calcMambaDistance()
        val escapingFromClearance = startObstacleDistance.isFinite() && startObstacleDistance < clearance
        var previousObstacleDistance = startObstacleDistance
        var clearDistance = 0
        while (clearDistance + probeStep <= maximumDistance) {
            val nextDistance = clearDistance + probeStep
            val candidate = Point(
                Masterdata.mambaPosition.x + directionX * nextDistance,
                Masterdata.mambaPosition.y + directionY * nextDistance
            )
            val obstacleDistance = calcMambaDistance(candidate)
            if (!obstacleDistance.isFinite()) {
                break
            }
            if (escapingFromClearance && obstacleDistance <= clearance) {
                if (!isEscapingObstacleClearance(previousObstacleDistance, obstacleDistance, clearance)) {
                    break
                }
                clearDistance = nextDistance
                previousObstacleDistance = obstacleDistance
                continue
            }
            if (obstacleDistance <= clearance) {
                break
            }
            clearDistance = nextDistance
            previousObstacleDistance = obstacleDistance
        }
        return clearDistance
    }

    /**
     * Blockiert normale Schritte in Netz-/Randnaehe, erlaubt aber eine kontrollierte
     * Befreiungsbewegung, wenn die Mamba durch einen gerade geschlossenen Netzrand bereits
     * innerhalb der Sicherheitsdistanz steht und der naechste Schritt den Abstand vergroessert.
     */
    private fun blocksMambaStep(currentDistanceToNet: Double, targetDistanceToNet: Double): Boolean {
        if (!targetDistanceToNet.isFinite()) {
            return true
        }
        val clearance = GameVisualTuning.mambaMovementClearancePx()
        if (targetDistanceToNet > clearance) {
            return false
        }
        return !isEscapingObstacleClearance(currentDistanceToNet, targetDistanceToNet, clearance)
    }

    private fun isEscapingObstacleClearance(
        currentDistanceToNet: Double,
        targetDistanceToNet: Double,
        clearance: Double = GameVisualTuning.mambaMovementClearancePx()
    ): Boolean {
        return currentDistanceToNet.isFinite() &&
            currentDistanceToNet < clearance &&
            targetDistanceToNet > currentDistanceToNet + ESCAPE_DISTANCE_EPSILON_PX
    }

    private fun naturalTravelDistance(clearDistance: Int): Int {
        if (clearDistance <= 0) {
            return 0
        }
        val shortSide = minOf(
            maxxMamba - minxMamba,
            maxyMamba - minyMamba
        )
        val minimum = minOf(naturalMinimumTravelDistancePx(), clearDistance)
        val preferredMaximum = (shortSide * 0.16f).toInt().coerceAtLeast(minimum)
        val maximum = minOf(clearDistance, preferredMaximum)
        return if (minimum >= maximum) maximum else getRandomValue(minimum, maximum)
    }

    private fun naturalMinimumTravelDistancePx(): Int {
        return maxOf(
            (minimumTravelDistancePx() * 0.55f).roundToInt(),
            (GameVisualTuning.mambaSizePx() * 1.45f).roundToInt(),
            (GameVisualTuning.mambaMovementClearancePx() * 1.8).roundToInt()
        ).coerceAtLeast(28)
    }

    private fun mambaStepCalculation(speedMultiplier: Double = 1.0): Pair<Long, Int> {
        val stageBaseSpeed = currentStage.currentMambaSpeed(Masterdata.currentStageDurationMillis())
        val adjustedTravelDuration = (stageBaseSpeed / speedMultiplier)
            .roundToInt()
            .coerceAtLeast(1)
        return MoveUtil.speedCalculation(
            Masterdata.totalWidth,
            GameVisualTuning.movementSpeedReferencePx(),
            adjustedTravelDuration
        )
    }

    /**
     * Liefert einen weich und linear veraenderten Faktor rund um das Stage-Grundtempo.
     * Jede Zielgeschwindigkeit wird hoechstens drei Sekunden gehalten.
     */
    private fun currentSpeedMultiplier(nowMillis: Long = SystemClock.elapsedRealtime()): Double {
        val phaseElapsed = (nowMillis - speedPhaseStartedAtMillis).coerceAtLeast(0L)
        when (speedPhase) {
            SpeedPhase.HOLDING -> {
                if (phaseElapsed >= speedPhaseDurationMillis) {
                    speedTransitionStartMultiplier = speedMultiplier
                    speedTargetMultiplier = nextSpeedTarget(speedMultiplier)
                    speedPhase = SpeedPhase.TRANSITIONING
                    speedPhaseStartedAtMillis = nowMillis
                    speedPhaseDurationMillis = Random.nextLong(
                        MIN_SPEED_TRANSITION_DURATION_MILLIS,
                        MAX_SPEED_TRANSITION_DURATION_MILLIS + 1L
                    )
                }
            }
            SpeedPhase.TRANSITIONING -> {
                val progress = (phaseElapsed.toDouble() / speedPhaseDurationMillis.toDouble())
                    .coerceIn(0.0, 1.0)
                speedMultiplier = speedTransitionStartMultiplier +
                    (speedTargetMultiplier - speedTransitionStartMultiplier) * progress
                if (progress >= 1.0) {
                    speedMultiplier = speedTargetMultiplier
                    speedPhase = SpeedPhase.HOLDING
                    speedPhaseStartedAtMillis = nowMillis
                    speedPhaseDurationMillis = randomSpeedHoldDurationMillis()
                }
            }
        }
        return speedMultiplier.coerceIn(MIN_SPEED_MULTIPLIER, MAX_SPEED_MULTIPLIER)
    }

    private fun nextSpeedTarget(currentMultiplier: Double): Double {
        repeat(8) {
            val candidate = Random.nextDouble(MIN_SPEED_MULTIPLIER, MAX_SPEED_MULTIPLIER)
            if (abs(candidate - currentMultiplier) >= MIN_SPEED_TARGET_DIFFERENCE) {
                return candidate
            }
        }
        return if (currentMultiplier >= 1.0) MIN_SPEED_MULTIPLIER else MAX_SPEED_MULTIPLIER
    }

    private fun randomSpeedHoldDurationMillis(): Long {
        return Random.nextLong(
            MIN_SPEED_HOLD_DURATION_MILLIS,
            MAX_SPEED_HOLD_DURATION_MILLIS + 1L
        )
    }

    private fun minimumTravelDistancePx(): Int {
        return GameVisualTuning.mambaMinimumTravelPx()
    }

    private fun minimumUsefulClearDistancePx(): Int {
        val movementStep = mambaStepCalculation().second.coerceAtLeast(1)
        return maxOf(
            movementStep * 3,
            (minimumTravelDistancePx() * 0.45f).roundToInt(),
            GameVisualTuning.mambaMovementClearancePx().roundToInt()
        ).coerceAtLeast(3)
    }

    private fun getMaximumDistance(direction: Masterdata.MoveDirection): Int {
        return when (direction) {
            Masterdata.MoveDirection.NORTH -> Masterdata.mambaPosition.y - minyMamba
            Masterdata.MoveDirection.SOUTH -> maxyMamba - Masterdata.mambaPosition.y
            Masterdata.MoveDirection.EAST -> maxxMamba - Masterdata.mambaPosition.x
            Masterdata.MoveDirection.WEST -> Masterdata.mambaPosition.x - minxMamba
        }.coerceAtLeast(0)
    }

    /**
     * Wartet, solange das Spiel pausiert ist, ohne die aktuelle Bewegung zu verlieren.
     */
    private fun waitWhilePaused(generation: Int): Boolean {
        var wasPaused = false
        while (isActiveWalkGeneration(generation) && (pausedByGame || pausedBySpider)) {
            wasPaused = true
            Thread.sleep(16)
        }
        return wasPaused
    }

    private fun isActiveWalkGeneration(generation: Int): Boolean {
        return moving && generation == walkGeneration.get()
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
        walkGeneration.incrementAndGet()
        moving = false
        pausedByGame = false
        pausedBySpider = false
        huntModeUntilMillis = 0L
        setMambaAnimation(false)
    }

    /**
     * Aktiviert kurz eine deutlichere Such-Tendenz zur Spinne.
     */
    fun startHuntMode(durationMillis: Long) {
        if (durationMillis <= 0L) {
            return
        }
        huntModeUntilMillis = maxOf(
            huntModeUntilMillis,
            System.currentTimeMillis() + durationMillis
        )
    }

    private fun isHuntModeActive(): Boolean {
        return System.currentTimeMillis() < huntModeUntilMillis
    }

    /**
     * Gibt die Mamba-Bewegungsschleife wieder frei.
     */
    fun startMamba () {
        moving = true
        pausedByGame = false
        setMambaAnimation(!pausedBySpider)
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

    private enum class SpeedPhase {
        HOLDING,
        TRANSITIONING
    }

    private companion object {
        const val SPIDER_SEARCH_CHANCE = 0.40
        const val ESCAPE_DISTANCE_EPSILON_PX = 0.5
        const val MIN_SPEED_MULTIPLIER = 0.80
        const val MAX_SPEED_MULTIPLIER = 1.20
        const val MIN_SPEED_TARGET_DIFFERENCE = 0.04
        const val MIN_SPEED_HOLD_DURATION_MILLIS = 250L
        const val MAX_SPEED_HOLD_DURATION_MILLIS = 3_000L
        const val MIN_SPEED_TRANSITION_DURATION_MILLIS = 600L
        const val MAX_SPEED_TRANSITION_DURATION_MILLIS = 1_500L
    }
}
