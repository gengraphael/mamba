package com.geng.mamba.game

import android.annotation.SuppressLint
import android.app.Activity
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.RelativeLayout
import com.geng.mamba.R
import com.geng.mamba.helper.Masterdata
import java.util.concurrent.atomic.AtomicReference
import kotlin.random.Random
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.roundToLong


enum class BorderSide { LEFT, RIGHT, TOP, BOTTOM, NONE }

class Spider(
    val activity: Activity,
    currentStage: Stage,
    private val mamba: Mamba
) {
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
    private var linkedPauseActive: Boolean = false
    @Volatile
    private var pausedByGame: Boolean = false
    @Volatile
    private var pendingPauseLikeDoubleTap: Boolean = false
    @Volatile
    private var waitingForSwipeToStart: Boolean = false
    @Volatile
    private var stickyTrapUntilMillis: Long = 0L
    @Volatile
    private var spiderMovementDirection: Masterdata.MoveDirection = Masterdata.MoveDirection.WEST
    private var spiderNetsView: SpiderNetsView? = null
    private val visualGeneration = LatestMovementGeneration()
    private val pendingVisualUpdate = LatestPendingUpdate<SpiderVisualUpdate>()
    private val walkGeneration = LatestMovementGeneration()
    private val walkStartLock = Any()
    private val activeWalkThread = AtomicReference<Thread?>(null)
    private val worldStateCommitGate = LifecycleCommitGate()
    private val pointsCommitGate = LifecycleCommitGate()
    private val movementLifecycleTransition = MovementLifecycleTransition()

    private data class SpiderVisualUpdate(
        val generation: Long,
        val position: Point,
        val moveX: Float,
        val moveY: Float,
    )

    @Volatile
    var isSpiderInitialized: Boolean = false
    @Volatile
    var isTouchInitialized: Boolean = false
    lateinit var callback: MovementCallback
    var linkedMambaPauseCallback: ((Boolean) -> Unit)? = null

    @Volatile
    private var stageState: Stage = currentStage
    var currentStage: Stage
        get() = stageState
        set(value) {
            stageState = value
            Masterdata.occupiedAreaPercentageLast = 0.0
            resetSpider()
        }

    private fun getLayout(): RelativeLayout? {
        return activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
    }

    private data class BoundarySpawnCandidate(
        val position: Point,
        val outwardDirection: Masterdata.MoveDirection,
        val distanceToMamba: Double
    )

    /**
     * Waehlt nur Randpunkte, die ausreichend weit vom gesamten Mamba-Koerper entfernt sind.
     */
    private fun safeRandomBoundarySpawn(): Pair<Point, Masterdata.MoveDirection> {
        val segments = Masterdata.playableBoundarySegmentsSnapshot()
        if (segments.isEmpty()) {
            return Point(minimalXSpider, minimalYSpider) to Masterdata.MoveDirection.NORTH
        }

        val candidates = mutableListOf<BoundarySpawnCandidate>()
        val sampleSpacing = (GameVisualTuning.spiderSizePx() / 2f)
            .roundToInt()
            .coerceAtLeast(1)
        segments.forEach { (start, end) ->
            val segmentLength = hypot(
                (end.x - start.x).toDouble(),
                (end.y - start.y).toDouble()
            )
            val sampleCount = ceil(segmentLength / sampleSpacing).toInt().coerceAtLeast(1)
            val outwardDirection = boundaryOutwardDirection(start, end)
            for (sampleIndex in 0..sampleCount) {
                val fraction = sampleIndex.toDouble() / sampleCount.toDouble()
                val position = Point(
                    (start.x + ((end.x - start.x) * fraction)).roundToInt(),
                    (start.y + ((end.y - start.y) * fraction)).roundToInt()
                )
                candidates.add(
                    BoundarySpawnCandidate(
                        position = position,
                        outwardDirection = outwardDirection,
                        distanceToMamba = mamba.distanceToBody(position)
                    )
                )
            }
        }

        val minimumSafeDistance = GameVisualTuning.spawnSafetyDistancePx().toDouble()
        val safeCandidates = candidates.filter { candidate ->
            candidate.distanceToMamba >= minimumSafeDistance
        }
        val candidatePool = if (safeCandidates.isNotEmpty()) {
            safeCandidates
        } else {
            val maximumDistance = candidates.maxOf { it.distanceToMamba }
            candidates.filter { it.distanceToMamba >= maximumDistance - 0.5 }
        }
        val selected = candidatePool[Random.nextInt(candidatePool.size)]
        return selected.position.deepCopy() to selected.outwardDirection
    }

    private fun boundaryOutwardDirection(
        start: Point,
        end: Point
    ): Masterdata.MoveDirection {
        val deltaX = end.x - start.x
        val deltaY = end.y - start.y
        return if (abs(deltaX) >= abs(deltaY)) {
            if (deltaX >= 0) Masterdata.MoveDirection.NORTH else Masterdata.MoveDirection.SOUTH
        } else {
            if (deltaY >= 0) Masterdata.MoveDirection.EAST else Masterdata.MoveDirection.WEST
        }
    }

    /**
     * Setzt Spinne, Netzlinie und Startbewegung fuer eine neue Stage zurueck.
     */
    fun resetSpider(){
        visualGeneration.next()
        clearTrapEffects()
        resetSpiderNets()
        resetSpiderWayLine()
        val (spawnPosition, outwardDirection) = safeRandomBoundarySpawn()
        Masterdata.spiderPosition = spawnPosition
        spiderMovementDirection = outwardDirection
        //currentPosition = Pair(spiderpoint.circleX.toInt(), spiderpoint.circleY.toInt())
        Masterdata.clearSpiderWayPoints()
        addPoint2SpiderWay(Masterdata.spiderPosition)
        waitForNextSwipe()
        spiderView.setMovementVector(0f, 0f)
        spiderView.updatePosition(Masterdata.spiderPosition.x.toFloat(), Masterdata.spiderPosition.y.toFloat())
        //drawSpiderWayLine()
        startSpider()
    }

    fun respawnOnRandomBorder() {
        val (respawnPosition, respawnGeneration) = worldStateCommitGate.runIfOpen {
            val generation = visualGeneration.next()
            clearTrapEffects()
            resetSpiderWayLine()
            Masterdata.clearSpiderWayPoints()
            Masterdata.setSpiderWayLineUnbiten(true)
            val (spawnPosition, outwardDirection) = safeRandomBoundarySpawn()
            Masterdata.spiderPosition = spawnPosition
            spiderMovementDirection = outwardDirection
            waitForNextSwipe()
            addPoint2SpiderWay(Masterdata.spiderPosition)
            spawnPosition.deepCopy() to generation
        } ?: return

        activity.runOnUiThread {
            if (
                !visualGeneration.isCurrent(respawnGeneration) ||
                !moving ||
                !this::spiderView.isInitialized
            ) {
                return@runOnUiThread
            }
            spiderView.setMovementVector(0f, 0f)
            spiderView.updatePosition(
                respawnPosition.x.toFloat(),
                respawnPosition.y.toFloat()
            )
            ensureSpiderNetsView()
        }
    }

    /**
     * Verschiebt einen zu nah gespeicherten Continue-Spawn auf einen sicheren Randpunkt.
     */
    fun ensureSafeDistanceFromMamba() {
        if (mamba.distanceToBody(Masterdata.spiderPosition) < GameVisualTuning.spawnSafetyDistancePx()) {
            respawnOnRandomBorder()
        }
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
                spiderNetsView = SpiderNetsView(
                    activity,
                    { Masterdata.spiderNetsSnapshot() },
                    { Masterdata.spiderOccupiedRegionSnapshot() },
                    { Masterdata.spiderClosedNetRegionsSnapshot() },
                    { Masterdata.spiderNetSegmentsSnapshot() },
                    { Masterdata.spiderNetRenderRevision() },
                    R.color.mamba_green
                ).apply {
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
        val waySegments = Masterdata.drawableSpiderWaySegmentsSnapshot()
        if (waySegments.isEmpty()) {
            activity.runOnUiThread {
                Masterdata.spiderWayLine?.setPointSegments(emptyList())
            }
            return
        }
        activity.runOnUiThread {
            if (Masterdata.spiderWayLine == null) {
                Masterdata.spiderWayLine = GameLine(activity).apply {
                    elevation = Masterdata.elevation_spider_line
                }
                getLayout()?.addView(Masterdata.spiderWayLine, createMatchParentLayoutParams())
            }
            Masterdata.spiderWayLine?.setPointSegments(waySegments)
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
            spiderView.setSize(GameVisualTuning.spiderSizePx())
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
        visualGeneration.next()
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
        }
    }

    /**
     * Startet genau eine aktuelle Bewegungssteuerung. Ein neuer Starter macht den alten
     * generationsbasiert ungueltig, bevor einer der beiden World-State schreiben darf.
     */
    @SuppressLint("ClickableViewAccessibility")
    fun walk() {
        val currentThread = Thread.currentThread()
        val expectedGeneration = synchronized(walkStartLock) {
            val generation = walkGeneration.next()
            activeWalkThread.getAndSet(currentThread)
                ?.takeIf { it !== currentThread }
                ?.interrupt()
            generation
        }
        try {
            touchMovementGeastureListener()
            while (
                moving &&
                walkGeneration.isCurrent(expectedGeneration) &&
                !currentThread.isInterrupted
            ) {
                if (pausedByDoubleTap || pausedByGame || waitingForSwipeToStart) {
                    Thread.sleep(16L)
                    continue
                }
                val remainingSleep = moveSpiderStep(expectedGeneration)
                if (remainingSleep > 0L) {
                    Thread.sleep(remainingSleep)
                }
            }
        } catch (_: InterruptedException) {
            currentThread.interrupt()
        } finally {
            activeWalkThread.compareAndSet(currentThread, null)
        }
    }

    /** Fuehrt hoechstens einen begrenzten, atomaren World-State-Schritt aus. */
    private fun moveSpiderStep(expectedGeneration: Long): Long {
        if (
            !moving ||
            !walkGeneration.isCurrent(expectedGeneration) ||
            !this::spiderView.isInitialized
        ) {
            return 0L
        }
        val startedAtMillis = SystemClock.elapsedRealtime()
        val baseSpeedMillis = MoveUtil.speedCalculation(
            Masterdata.totalWidth,
            Masterdata.totalHeight,
            currentStage.spiderspeed
        ).first

        return worldStateCommitGate.runIfOpen {
            if (
                !moving ||
                !walkGeneration.isCurrent(expectedGeneration) ||
                pausedByDoubleTap ||
                pausedByGame ||
                waitingForSwipeToStart ||
                !this::spiderView.isInitialized
            ) {
                return@runIfOpen 0L
            }

            val currentSpiderSpeed = currentStage.currentSpiderSpeed(
                Masterdata.currentStageDurationMillis()
            )
            val distance = MoveUtil.speedCalculation(
                Masterdata.totalWidth,
                Masterdata.totalHeight,
                currentSpiderSpeed
            ).second
            var moveX = 0
            var moveY = 0
            when (spiderMovementDirection) {
                Masterdata.MoveDirection.NORTH -> {
                    if (Masterdata.spiderPosition.y > minimalYSpider) {
                        moveY = -distance
                    }
                    if (
                        Masterdata.spiderPosition.x == maximalXSpider ||
                        Masterdata.spiderPosition.x == minimalXSpider
                    ) {
                        Masterdata.clearSpiderWayPoints()
                    }
                }

                Masterdata.MoveDirection.SOUTH -> {
                    if (Masterdata.spiderPosition.y < maximalYSpider) {
                        moveY = distance
                    }
                    if (
                        Masterdata.spiderPosition.x == maximalXSpider ||
                        Masterdata.spiderPosition.x == minimalXSpider
                    ) {
                        Masterdata.clearSpiderWayPoints()
                    }
                }

                Masterdata.MoveDirection.EAST -> {
                    if (Masterdata.spiderPosition.x < maximalXSpider) {
                        moveX = distance
                    }
                    if (
                        Masterdata.spiderPosition.y == minimalYSpider ||
                        Masterdata.spiderPosition.y == maximalYSpider
                    ) {
                        Masterdata.clearSpiderWayPoints()
                    }
                }

                Masterdata.MoveDirection.WEST -> {
                    if (Masterdata.spiderPosition.x > minimalXSpider) {
                        moveX = -distance
                    }
                    if (
                        Masterdata.spiderPosition.y == minimalYSpider ||
                        Masterdata.spiderPosition.y == maximalYSpider
                    ) {
                        Masterdata.clearSpiderWayPoints()
                    }
                }
            }

            if (moveX != 0 || moveY != 0) {
                if (!moving || !walkGeneration.isCurrent(expectedGeneration)) {
                    return@runIfOpen 0L
                }
                val previousSpiderPosition = Masterdata.spiderPosition.deepCopy()
                val boundarySegments = Masterdata.closureBoundarySegmentsSnapshot()
                val wasOnBoundary = isClosureBoundaryPoint(
                    previousSpiderPosition,
                    boundarySegments
                )
                if (wasOnBoundary && !Masterdata.hasSpiderWayPoints()) {
                    addPoint2SpiderWay(previousSpiderPosition)
                }
                val targetPosition = Point(
                    Masterdata.spiderPosition.x + moveX,
                    Masterdata.spiderPosition.y + moveY
                )
                targetPosition.x = targetPosition.x.coerceIn(minimalXSpider, maximalXSpider)
                targetPosition.y = targetPosition.y.coerceIn(minimalYSpider, maximalYSpider)

                if (!wasOnBoundary) {
                    findFirstClosureIntersection(
                        previousSpiderPosition,
                        targetPosition,
                        boundarySegments
                    )?.let { intersection ->
                        targetPosition.x = intersection.x
                        targetPosition.y = intersection.y
                    }
                }
                if (!moving || !walkGeneration.isCurrent(expectedGeneration)) {
                    return@runIfOpen 0L
                }

                Masterdata.spiderPosition = targetPosition.deepCopy()
                val actualMoveX = (targetPosition.x - previousSpiderPosition.x).toFloat()
                val actualMoveY = (targetPosition.y - previousSpiderPosition.y).toFloat()
                val isOnBoundary = isClosureBoundaryPoint(targetPosition, boundarySegments)
                val currentSpiderPosition = targetPosition.deepCopy()
                val isInsidePlayableArea = Masterdata.isPointInsidePlayableArea(
                    currentSpiderPosition
                )
                val isInsideOccupiedArea = Masterdata.isPointInsideSpiderOccupiedRegion(
                    currentSpiderPosition
                )
                if (wasOnBoundary && isOnBoundary) {
                    Masterdata.clearSpiderWayPoints()
                }

                val mayCloseNet = Masterdata.isSpiderWayLineUnbiten() &&
                    Masterdata.hasSpiderWayPoints() &&
                    isOnBoundary &&
                    !wasOnBoundary
                val reservesNetClosure = mayCloseNet &&
                    moving &&
                    walkGeneration.isCurrent(expectedGeneration) &&
                    this::callback.isInitialized &&
                    try {
                        callback.tryReserveSpiderNetClosure(
                            previousSpiderPosition,
                            currentSpiderPosition
                        )
                    } catch (_: Exception) {
                        // If reservation state is ambiguous, resolve the step in favour of the spider.
                        true
                    }
                val canTryCloseNet = mayCloseNet &&
                    (!this::callback.isInitialized || reservesNetClosure)

                if (
                    moving &&
                    walkGeneration.isCurrent(expectedGeneration) &&
                    this::callback.isInitialized &&
                    !reservesNetClosure
                ) {
                    val shouldContinueMove = try {
                        callback.movement(
                            CallbackCaller.Spider,
                            previousSpiderPosition,
                            currentSpiderPosition
                        )
                    } catch (_: Exception) {
                        true
                    }
                    if (!shouldContinueMove) {
                        return@runIfOpen remainingSpiderStepDelay(
                            baseSpeedMillis,
                            startedAtMillis
                        )
                    }
                }

                val lineIsUnbiten = Masterdata.isSpiderWayLineUnbiten()
                if (!lineIsUnbiten) {
                    Masterdata.clearSpiderWayPoints()
                    if (isOnBoundary) {
                        Masterdata.setSpiderWayLineUnbiten(true)
                        addPoint2SpiderWay(currentSpiderPosition)
                    }
                } else if (isInsidePlayableArea && !isInsideOccupiedArea) {
                    addPoint2SpiderWay(currentSpiderPosition)
                } else {
                    Masterdata.clearSpiderWayPoints()
                }

                enqueueSpiderVisualUpdate(
                    SpiderVisualUpdate(
                        generation = visualGeneration.current(),
                        position = currentSpiderPosition.deepCopy(),
                        moveX = actualMoveX,
                        moveY = actualMoveY,
                    )
                )

                if (canTryCloseNet) {
                    var closedNet = false
                    try {
                        if (
                            Masterdata.spiderWayPointCount() > 1 &&
                            moving &&
                            walkGeneration.isCurrent(expectedGeneration) &&
                            Masterdata.isSpiderWayLineUnbiten() &&
                            fillSpiderNet()
                        ) {
                            closedNet = true
                            // A persisted region and its reward form one transaction. Lifecycle stop
                            // already waits for this world-state step before closing the points gate.
                            updatePoints()
                            Masterdata.setSpiderWayLineUnbiten(true)
                            try {
                                Masterdata.drawBoarder(activity)
                            } catch (_: Exception) {
                                // Board rendering is optional after the committed region and points.
                            }
                        }
                    } finally {
                        if (reservesNetClosure && this::callback.isInitialized) {
                            try {
                                callback.completeSpiderNetClosure(closedNet)
                            } catch (_: Exception) {
                                // The next closure attempt can recover; never strand the walk thread.
                            }
                        }
                    }
                    if (
                        reservesNetClosure &&
                        moving &&
                        walkGeneration.isCurrent(expectedGeneration) &&
                        this::callback.isInitialized
                    ) {
                        try {
                            callback.movement(
                                CallbackCaller.Spider,
                                previousSpiderPosition,
                                currentSpiderPosition
                            )
                        } catch (_: Exception) {
                            // Collision/UI checks are optional after a successfully committed step.
                        }
                    }
                }
            }

            remainingSpiderStepDelay(baseSpeedMillis, startedAtMillis)
        } ?: 0L
    }

    private fun remainingSpiderStepDelay(baseSpeedMillis: Long, startedAtMillis: Long): Long {
        val elapsedMillis = (SystemClock.elapsedRealtime() - startedAtMillis).coerceAtLeast(0L)
        val targetDelayMillis = (
            baseSpeedMillis * currentStickyDelayMultiplier()
        ).roundToLong().coerceAtLeast(0L)
        return (targetDelayMillis - elapsedMillis).coerceAtLeast(0L)
    }
    private fun enqueueSpiderVisualUpdate(update: SpiderVisualUpdate) {
        if (!pendingVisualUpdate.offer(update)) {
            return
        }
        postSpiderVisualDrain()
    }

    private fun postSpiderVisualDrain() {
        val layout = getLayout()
        if (layout == null) {
            pendingVisualUpdate.discardAll()
            return
        }
        layout.post { drainSpiderVisualUpdate() }
    }

    private fun drainSpiderVisualUpdate() {
        val update = pendingVisualUpdate.takeLatest()
        if (
            update != null && moving && visualGeneration.isCurrent(update.generation) &&
            this::spiderView.isInitialized
        ) {
            spiderView.setMovementVector(update.moveX, update.moveY)
            spiderView.updatePosition(update.position.x.toFloat(), update.position.y.toFloat())
            drawSpiderWayLine()
        }
        if (pendingVisualUpdate.releaseAndShouldReschedule()) {
            postSpiderVisualDrain()
        }
    }
    /**
     * Berechnet neue Punkte aus dem zuletzt gewonnenen Flaechenfortschritt.
     */
    private data class CommittedNetReward(
        val reward: SpiderNetReward,
        val totalPoints: Int
    )

    private fun updatePoints(expectedWalkGeneration: Long? = null) {
        val committed = pointsCommitGate.runIfOpen {
            if (
                expectedWalkGeneration != null &&
                (!moving || !walkGeneration.isCurrent(expectedWalkGeneration))
            ) {
                return@runIfOpen null
            }
            val currentOccupiedAreaPercentage = Masterdata.occupiedAreaPercentage
            val deltaOccupiedArea = (
                currentOccupiedAreaPercentage - Masterdata.occupiedAreaPercentageLast
            ).coerceAtLeast(0.0)
            val stageMultiplier = 1.0 + (ln(currentStage.spiderspeed.toDouble() + 1.0) / 5.0)
            val progressMultiplier = 1.0 + (currentOccupiedAreaPercentage / 100.0)
            val stepMultiplier = 1.0 + (deltaOccupiedArea / 10.0)

            val earnedPoints = if (deltaOccupiedArea > 0.0) {
                (
                    deltaOccupiedArea *
                        10.0 *
                        stageMultiplier *
                        progressMultiplier *
                        stepMultiplier *
                        Masterdata.currentStagePointMultiplier()
                    )
            } else {
                0.0
            }
            val basePoints = earnedPoints
                .takeIf { it.isFinite() && it > 0.0 }
                ?.coerceAtMost(Int.MAX_VALUE.toDouble())
                ?.roundToInt()
                ?: 0
            val reward = if (this::callback.isInitialized) {
                safeSpiderNetReward(basePoints) {
                    callback.onSpiderNetClosed(deltaOccupiedArea, basePoints)
                }
            } else {
                SpiderNetReward(basePoints)
            }
            val awardedPoints = reward.awardedPoints.coerceAtLeast(basePoints)
            val committedTotalPoints = (
                Masterdata.totalPoints.coerceAtLeast(0).toLong() + awardedPoints.toLong()
            ).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            Masterdata.totalPoints = committedTotalPoints
            Masterdata.occupiedAreaPercentageLast = currentOccupiedAreaPercentage
            CommittedNetReward(
                reward = reward.copy(awardedPoints = awardedPoints),
                totalPoints = committedTotalPoints
            )
        } ?: return

        try {
            Masterdata.updatePointsText(activity, committed.totalPoints)
        } catch (_: Exception) {
            // A stale or detached HUD must never roll back an already committed net reward.
        }
        if (this::callback.isInitialized) {
            try {
                callback.onSpiderNetRewardCommitted(committed.reward)
            } catch (_: Exception) {
                // Visual anchoring and feedback are optional after the state commit.
            }
        }
    }

    /**
     * Verlangsamt die Spinne kurzzeitig, ohne die Schrittweite zu veraendern.
     */
    fun applyStickyTrap(durationMillis: Long) {
        val untilMillis = SystemClock.elapsedRealtime() + durationMillis.coerceAtLeast(0L)
        stickyTrapUntilMillis = maxOf(stickyTrapUntilMillis, untilMillis)
    }

    private fun clearTrapEffects() {
        stickyTrapUntilMillis = 0L
    }

    private fun currentStickyDelayMultiplier(): Double {
        return if (SystemClock.elapsedRealtime() < stickyTrapUntilMillis) {
            1.85
        } else {
            1.0
        }
    }

    /**
     * Prueft, ob ein Punkt auf einem Spielfeldrand liegt.
     */
    private fun isAtBorder(position: Point): Boolean {
        return Masterdata.isPointOnPlayableBoundary(position, 3.0)
    }

    /**
     * Prueft, ob ein Punkt an Spielfeldrand oder einem bestehenden Netzsegment liegt.
     */
    private fun isClosureBoundaryPoint(
        position: Point,
        boundarySegments: List<Pair<Point, Point>> = Masterdata.closureBoundarySegmentsSnapshot()
    ): Boolean {
        if (isAtBorder(position)) {
            return true
        }
        return boundarySegments.any { (start, end) ->
            isPointInSegmentBounds(position, start, end, 3) &&
                position.distanceToSegment(start, end) <= 3.0
        }
    }

    /**
     * Findet den ersten Schnittpunkt der aktuellen Bewegung mit einem bestehenden Netzsegment.
     */
    private fun findFirstClosureIntersection(
        start: Point,
        end: Point,
        boundarySegments: List<Pair<Point, Point>> = Masterdata.closureBoundarySegmentsSnapshot()
    ): Point? {
        var bestIntersection: Point? = null
        var bestDistance = Double.POSITIVE_INFINITY
        boundarySegments.forEach { (boundaryStart, boundaryEnd) ->
            if (!segmentBoundsOverlap(start, end, boundaryStart, boundaryEnd)) {
                return@forEach
            }
            val intersection = segmentIntersection(start, end, boundaryStart, boundaryEnd)
                ?: return@forEach
            val distance = start.distanceTo(intersection)
            if (distance <= 3.0 || distance >= bestDistance) {
                return@forEach
            }
            bestDistance = distance
            bestIntersection = intersection
        }
        return bestIntersection
    }

    /**
     * Prueft guenstig, ob ein Punkt ueberhaupt nahe an der Bounding-Box einer Strecke liegt.
     */
    private fun isPointInSegmentBounds(point: Point, start: Point, end: Point, tolerance: Int): Boolean {
        return point.x in (minOf(start.x, end.x) - tolerance)..(maxOf(start.x, end.x) + tolerance) &&
            point.y in (minOf(start.y, end.y) - tolerance)..(maxOf(start.y, end.y) + tolerance)
    }

    /**
     * Prueft guenstig, ob zwei Strecken-Bounding-Boxes sich ueberlappen koennen.
     */
    private fun segmentBoundsOverlap(a: Point, b: Point, c: Point, d: Point): Boolean {
        return maxOf(a.x, b.x) >= minOf(c.x, d.x) &&
            maxOf(c.x, d.x) >= minOf(a.x, b.x) &&
            maxOf(a.y, b.y) >= minOf(c.y, d.y) &&
            maxOf(c.y, d.y) >= minOf(a.y, b.y)
    }

    /**
     * Berechnet den Schnittpunkt zweier Strecken, inklusive kollinearer Ueberlappung.
     */
    private fun segmentIntersection(a: Point, b: Point, c: Point, d: Point): Point? {
        val ax = a.x.toDouble()
        val ay = a.y.toDouble()
        val bx = b.x.toDouble()
        val by = b.y.toDouble()
        val cx = c.x.toDouble()
        val cy = c.y.toDouble()
        val dx = d.x.toDouble()
        val dy = d.y.toDouble()
        val denominator = (ax - bx) * (cy - dy) - (ay - by) * (cx - dx)

        if (abs(denominator) < 1e-9) {
            val candidates = listOf(c, d, b).filter { point ->
                isPointOnSegment(point, a, b) && isPointOnSegment(point, c, d)
            }
            return candidates.minByOrNull { a.distanceTo(it) }?.deepCopy()
        }

        val t = ((ax - cx) * (cy - dy) - (ay - cy) * (cx - dx)) / denominator
        val u = -((ax - bx) * (ay - cy) - (ay - by) * (ax - cx)) / denominator
        if (t !in 0.0..1.0 || u !in 0.0..1.0) {
            return null
        }
        return Point(
            (ax + t * (bx - ax)).roundToInt(),
            (ay + t * (by - ay)).roundToInt()
        )
    }

    /**
     * Prueft, ob ein Punkt auf einer Strecke liegt.
     */
    private fun isPointOnSegment(point: Point, start: Point, end: Point): Boolean {
        val crossProduct = (point.y - start.y) * (end.x - start.x) -
            (point.x - start.x) * (end.y - start.y)
        if (abs(crossProduct) > 0) {
            return false
        }
        return point.x in minOf(start.x, end.x)..maxOf(start.x, end.x) &&
            point.y in minOf(start.y, end.y)..maxOf(start.y, end.y)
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
    private fun fillSpiderNet(): Boolean {
        val spiderWayPoints = Masterdata.consumeSpiderWayPointsForNet() ?: return false
        val addedNewNet = Masterdata.addSpiderNetSegment(
            simplifyPoints(spiderWayPoints.map { it.deepCopy() }.toMutableList()),
            activity
        )
        if (!addedNewNet) {
            activity.runOnUiThread {
                Masterdata.spiderWayLine?.setPointSegments(Masterdata.drawableSpiderWaySegmentsSnapshot())
                Masterdata.spiderWayLine?.invalidate()
            }
            return false
        }
        if(Masterdata.isSpiderWayLineUnbiten()){
            activity.runOnUiThread {
                if (spiderNetsView == null) {
                    spiderNetsView = SpiderNetsView(
                        activity,
                        { Masterdata.spiderNetsSnapshot() },
                        { Masterdata.spiderOccupiedRegionSnapshot() },
                        { Masterdata.spiderClosedNetRegionsSnapshot() },
                        { Masterdata.spiderNetSegmentsSnapshot() },
                        { Masterdata.spiderNetRenderRevision() },
                        R.color.mamba_green
                    ).apply {
                        elevation = Masterdata.elevation_spider_net
                    }
                    getLayout()?.addView(spiderNetsView, layoutParams)
                }
                spiderNetsView?.invalidate()
            }
        }
        return true
    }


    // draws the line behind the spider
    /**
     * Zeichnet die aktuelle Linie hinter der Spinne anhand der gespeicherten Wegpunkte.
     */
    private fun drawSpiderWayLine(){
        if (!moving) {
            return
        }
        val waySegments = Masterdata.drawableSpiderWaySegmentsSnapshot()
        val line = Masterdata.spiderWayLine ?: GameLine(activity).also {
            it.elevation = Masterdata.elevation_spider_line
            Masterdata.spiderWayLine = it
            getLayout()?.addView(it, layoutParams)
        }
        line.setPointSegments(waySegments)
        line.bringToFront()
        line.invalidate()

    }


    /**
     * Fuegt die aktuelle Position als Wegpunkt fuer Linie und spaeteres Netzpolygon hinzu.
     */
    private fun addPoint2SpiderWay(position: Point) {
        Masterdata.addSpiderWayPoint(position)
    }


    private var downX: Float = 0f
    private var downY: Float = 0f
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
            getLayout()?.setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.x
                        downY = event.y
                        true
                    }

                    MotionEvent.ACTION_POINTER_DOWN -> {
                        ignoreNextSingleFingerUp = true
                        true
                    }

                    MotionEvent.ACTION_POINTER_UP -> {
                        ignoreNextSingleFingerUp = true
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
                                if (pausedByDoubleTap || waitingForSwipeToStart) {
                                    resumeSpiderAfterSwipe()
                                } else {
                                    pauseSpiderAtCurrentPoint()
                                }
                            } else if (Math.abs(deltaX) > Math.abs(deltaY)) {
                                if (deltaX > 0) {
                                    // Left swipe detected
                                    spiderMovementDirection = Masterdata.MoveDirection.WEST
                                } else {
                                    // Right swipe detected
                                    spiderMovementDirection = Masterdata.MoveDirection.EAST
                                }
                                resumeSpiderAfterSwipe()
                            } else {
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
     * Friert die Spinne ein, ohne den Spielstopp fuer Gameover oder Navigation zu verwenden.
     */
    fun pauseLikeDoubleTap() {
        if (pausedByGame) {
            return
        }
        if (pausedByDoubleTap) {
            if (!linkedPauseActive) {
                linkedPauseActive = true
                linkedMambaPauseCallback?.invoke(true)
            }
            return
        }
        if (!moving) {
            pendingPauseLikeDoubleTap = true
            return
        }
        pauseSpiderAtCurrentPoint(linkMamba = true)
    }

    private fun pauseSpiderAtCurrentPoint(linkMamba: Boolean = false) {
        if (!moving || pausedByDoubleTap || pausedByGame) {
            return
        }
        pendingPauseLikeDoubleTap = false
        pausedByDoubleTap = true
        linkedPauseActive = linkMamba
        if (linkMamba) {
            linkedMambaPauseCallback?.invoke(true)
        }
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
        if (pausedByGame || !moving) {
            return
        }
        val wasPausedByDoubleTap = pausedByDoubleTap
        val wasWaitingForSwipe = waitingForSwipeToStart
        if (!wasPausedByDoubleTap && !wasWaitingForSwipe) {
            return
        }
        pendingPauseLikeDoubleTap = false
        waitingForSwipeToStart = false
        if (wasPausedByDoubleTap) {
            pausedByDoubleTap = false
            if (linkedPauseActive) {
                linkedMambaPauseCallback?.invoke(false)
            }
            linkedPauseActive = false
        }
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
        movementLifecycleTransition.stopAndClose(
            stopMovement = {
                val lifecycleGeneration = visualGeneration.next()
                synchronized(walkStartLock) {
                    moving = false
                    walkGeneration.next()
                    activeWalkThread.getAndSet(null)?.interrupt()
                }
                val wasPausedByDoubleTap = pausedByDoubleTap
                pendingPauseLikeDoubleTap = false
                pausedByDoubleTap = false
                pausedByGame = false
                if (wasPausedByDoubleTap && linkedPauseActive) {
                    linkedMambaPauseCallback?.invoke(false)
                }
                linkedPauseActive = false
                if (this::spiderView.isInitialized) {
                    activity.runOnUiThread {
                        if (
                            visualGeneration.isCurrent(lifecycleGeneration) &&
                            !moving &&
                            this::spiderView.isInitialized
                        ) {
                            spiderView.setMoving(false)
                        }
                    }
                }
            },
            closeCommits = {
                worldStateCommitGate.closeAndAwait()
                pointsCommitGate.closeAndAwait()
            }
        )
    }

    /**
     * Gibt die Spinnenbewegung frei und aktiviert die Bewegungsanimation.
     */
    fun startSpider() {
        movementLifecycleTransition.openAndStart(
            openCommits = {
                worldStateCommitGate.reopen()
                pointsCommitGate.reopen()
            },
            startMovement = {
                val lifecycleGeneration = visualGeneration.next()
                val applyPendingPause = pendingPauseLikeDoubleTap
                pendingPauseLikeDoubleTap = false
                synchronized(walkStartLock) {
                    moving = true
                }
                pausedByDoubleTap = applyPendingPause
                pausedByGame = false
                if (applyPendingPause) {
                    linkedPauseActive = true
                    linkedMambaPauseCallback?.invoke(true)
                }
                if (this::spiderView.isInitialized) {
                    activity.runOnUiThread {
                        if (
                            visualGeneration.isCurrent(lifecycleGeneration) &&
                            moving &&
                            this::spiderView.isInitialized
                        ) {
                            spiderView.setMoving(!waitingForSwipeToStart && !pausedByDoubleTap)
                            if (waitingForSwipeToStart || pausedByDoubleTap) {
                                spiderView.setMovementVector(0f, 0f)
                            }
                        }
                    }
                }
            }
        )
    }

    /**
     * Laesst die Spinne sichtbar stehen, bis der Spieler die naechste Richtung wischt.
     */
    private fun waitForNextSwipe() {
        waitingForSwipeToStart = true
        pausedByDoubleTap = false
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
        if (!pausedByDoubleTap && !waitingForSwipeToStart && this::spiderView.isInitialized) {
            activity.runOnUiThread {
                if (this::spiderView.isInitialized) {
                    spiderView.setMoving(true)
                    spiderView.reDraw()
                }
            }
        }
    }
}
