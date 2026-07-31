package com.geng.mamba.game

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.ViewGroup
import android.widget.FrameLayout
import com.geng.mamba.R
import com.geng.mamba.helper.ConfigMainHelper
import com.geng.mamba.helper.HighscoreEntry
import com.geng.mamba.helper.Masterdata
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

val boarderratio = 0.025

enum class CallbackCaller{
    Mamba, Spider
}
data class SpiderNetReward(
    val awardedPoints: Int,
    val celebration: NetClosureCelebration? = null
)

interface MovementCallback{
    /**
     * Wird von bewegten Spielfiguren aufgerufen, nachdem sich ihre Position geaendert hat.
     */
    fun movement(caller: CallbackCaller, previousPosition: Point, currentPosition: Point): Boolean

    /**
     * Reserviert einen Netzabschluss als exklusives Spielereignis fuer diesen Bewegungsschritt.
     */
    fun tryReserveSpiderNetClosure(previousPosition: Point, currentPosition: Point): Boolean = true

    /**
     * Gibt die exklusive Netzabschluss-Phase wieder frei.
     */
    fun completeSpiderNetClosure(closed: Boolean) {}

    /**
     * Erlaubt Zusatzsystemen, die Punkte eines geschlossenen Netzes zu ergaenzen.
     */
    fun onSpiderNetClosed(deltaOccupiedArea: Double, basePoints: Int): SpiderNetReward =
        SpiderNetReward(basePoints)

    /** Wird erst nach dem atomaren Punkte-Commit fuer rein visuelles Feedback aufgerufen. */
    fun onSpiderNetRewardCommitted(reward: SpiderNetReward) {}
}

class Gameplay(
    val activity: Activity,
    val mamba: Mamba,
    val spider: Spider,
    stages: MutableList<Stage>
) {
    var allStages = stages
    var currentStageIndex: Int = 0
    @Volatile
    var active: Boolean = true
        private set
    @Volatile
    var paused: Boolean = false
        private set
    @Volatile
    private var resumeCountdownRunning: Boolean = false
    private var pauseOverlayView: PauseOverlayView? = null
    private val stageConfig = StageConfig()
    private var isHighscoreRecorded: Boolean = false
    private var lastHighscoreTimestamp: Long? = null
    private var isAmountGamesPlayedRecorded: Boolean = false
    private val finishGameStarted = AtomicBoolean(false)
    private val isCutCheckInProgress = AtomicBoolean(false)
    private val isOccupiedCheckInProgress = AtomicBoolean(false)
    private val stageTransition = StageTransitionGate()
    private val stageStateCommitGate = LifecycleCommitGate()
    private val stageTransitionThread = AtomicReference<Thread?>(null)
    private val isCatchedCheckInProgress = AtomicBoolean(false)
    private val pendingMovementCheck = LatestPendingUpdate<MovementCheck>()
    private data class MovementCheck(val mambaPosition: Point, val spiderPosition: Point)
    private val spiderNetClosureInProgress = AtomicBoolean(false)
    private val netInteractionArbiter = NetInteractionArbiter()
    private val mambaCollisionResolving = AtomicBoolean(false)
    private val movementExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "mamba-gameplay-checks").apply {
            isDaemon = true
        }
    }
    private val mainHandler = Handler(Looper.getMainLooper())
    private val durationTicker = object : Runnable {
        override fun run() {
            if (!active) {
                return
            }
            Masterdata.updateDurationText(activity)
            mainHandler.postDelayed(this, 1_000L)
        }
    }
    private val trapController = TrapController(
        activity = activity,
        mamba = mamba,
        spider = spider,
        isGameActive = { active },
        isGamePaused = { paused || resumeCountdownRunning }
    )
    private val gameFeelController = GameFeelController(
        activity = activity,
        isGameActive = { active },
        isGamePaused = { paused || resumeCountdownRunning }
    )
    private val extrasController = GameplayExtrasController(
        activity = activity,
        mamba = mamba,
        isGameActive = { active },
        isGamePaused = { paused || resumeCountdownRunning },
        stageNumberProvider = { currentStageIndex + 1 },
        isBlockedByTrap = { point, padding -> trapController.isPointNearVisibleTrap(point, padding) }
    )

    init {
        Masterdata.startGameTimer(activity)
        mainHandler.post(durationTicker)
    }

    val movementCallback = object : MovementCallback {
        /**
         * Prueft nach einer Bewegung Kollisionen, Netzschnitte und Stage-Abschluss.
         */
        override fun movement(
            caller: CallbackCaller,
            previousPosition: Point,
            currentPosition: Point
        ): Boolean {
            if (!active || paused || stageTransition.isActive() || mambaCollisionResolving.get()) {
                return false
            }
            if (caller == CallbackCaller.Mamba) {
                trapController.handleMambaMovement(previousPosition, currentPosition)
                extrasController.handleMambaMovement(previousPosition, currentPosition)
            } else {
                val spiderWasReset = trapController.handleSpiderMovement(previousPosition, currentPosition)
                if (spiderWasReset) {
                    return false
                }
                extrasController.handleSpiderMovement(previousPosition, currentPosition)
            }
            val mambaPositionForChecks = if (caller == CallbackCaller.Mamba) {
                currentPosition.deepCopy()
            } else {
                Masterdata.mambaPosition.deepCopy()
            }
            val spiderPositionForChecks = if (caller == CallbackCaller.Spider) {
                currentPosition.deepCopy()
            } else {
                Masterdata.spiderPosition.deepCopy()
            }
            if (caller == CallbackCaller.Mamba) {
                val movementStart = previousPosition.deepCopy()
                val movementEnd = currentPosition.deepCopy()
                try {
                    movementExecutor.execute {
                        if (!active || paused || stageTransition.isActive() || mambaCollisionResolving.get()) {
                            return@execute
                        }
                        netInteractionArbiter.tryCut {
                            if (!active || paused || stageTransition.isActive() || mambaCollisionResolving.get()) {
                                return@tryCut
                            }
                            if (isCutCheckInProgress.compareAndSet(false, true)) {
                                try {
                                    cutSpiderLineByMamba(movementStart, movementEnd)
                                } finally {
                                    isCutCheckInProgress.set(false)
                                }
                            }
                        }
                }
            } catch (e: RejectedExecutionException) {
                    return true
                }
            }
            val movementCheck = MovementCheck(mambaPositionForChecks, spiderPositionForChecks)
            if (pendingMovementCheck.offer(movementCheck)) {
                submitLatestMovementCheck()
            }
            return true
        }

        override fun tryReserveSpiderNetClosure(
            previousPosition: Point,
            currentPosition: Point
        ): Boolean {
            if (!active || paused || resumeCountdownRunning || stageTransition.isActive() || mambaCollisionResolving.get()) {
                return false
            }
            if (!netInteractionArbiter.tryBeginClosure()) {
                return false
            }
            if (!spiderNetClosureInProgress.compareAndSet(false, true)) {
                netInteractionArbiter.finishClosure()
                return false
            }
            if (!active || paused || resumeCountdownRunning || stageTransition.isActive() || mambaCollisionResolving.get()) {
                spiderNetClosureInProgress.set(false)
                netInteractionArbiter.finishClosure()
                return false
            }
            return true
        }

        override fun completeSpiderNetClosure(closed: Boolean) {
            spiderNetClosureInProgress.set(false)
            netInteractionArbiter.finishClosure()
            if (closed) {
                pendingMovementCheck.discardAll()
            }
        }

        override fun onSpiderNetClosed(
            deltaOccupiedArea: Double,
            basePoints: Int
        ): SpiderNetReward {
            return extrasController.onSpiderNetClosed(deltaOccupiedArea, basePoints)
        }

        override fun onSpiderNetRewardCommitted(reward: SpiderNetReward) {
            val celebration = reward.celebration ?: return
            val anchoredCelebration = try {
                Masterdata.latestSpiderClosedNetVisualAnchorSnapshot()?.let { anchor ->
                    celebration.copy(
                        center = anchor.center.deepCopy(),
                        capturedWidthPx = anchor.widthPx,
                        capturedHeightPx = anchor.heightPx
                    )
                } ?: celebration
            } catch (_: Exception) {
                celebration
            }
            gameFeelController.celebrateNetClosure(anchoredCelebration)
        }
    }

    private fun submitLatestMovementCheck() {
        try {
            movementExecutor.execute {
                val check = pendingMovementCheck.takeLatest()
                try {
                    if (
                        check == null || !active || paused || stageTransition.isActive() ||
                        mambaCollisionResolving.get() || spiderNetClosureInProgress.get()
                    ) {
                        return@execute
                    }
                    if (isCatchedCheckInProgress.compareAndSet(false, true)) {
                        try {
                            val snapshotHit = checkCatched(check.mambaPosition, check.spiderPosition)
                            val currentMambaPosition = Masterdata.mambaPosition.deepCopy()
                            val currentSpiderPosition = Masterdata.spiderPosition.deepCopy()
                            val currentHit = checkCatched(currentMambaPosition, currentSpiderPosition)
                            if (
                                shouldResolveSpiderCatch(
                                    snapshotHit = snapshotHit,
                                    currentHit = currentHit,
                                    netClosureActive = spiderNetClosureInProgress.get(),
                                )
                            ) {
                                handleMambaSpiderCollision()
                            }
                        } finally {
                            isCatchedCheckInProgress.set(false)
                        }
                    }
                    if (active && !paused && isOccupiedCheckInProgress.compareAndSet(false, true)) {
                        try {
                            Masterdata.grantLastLifeBonusIfEligible(activity)
                            if (checkOccupied()) {
                                handleOccupied()
                            }
                        } finally {
                            isOccupiedCheckInProgress.set(false)
                        }
                    }
                } catch (_: Exception) {
                    // A failed check must never terminate movement or leave an atomic guard set.
                } finally {
                    if (pendingMovementCheck.releaseAndShouldReschedule()) {
                        submitLatestMovementCheck()
                    }
                }
            }
        } catch (_: RejectedExecutionException) {
            pendingMovementCheck.discardAll()
        }
    }
    /**
     * Pausiert das Spiel und zeigt das Pause-Overlay.
     */
    fun pauseGame() {
        if (!active || paused || resumeCountdownRunning || stageTransition.isActive()) {
            return
        }
        paused = true
        gameFeelController.clearTransient()
        Masterdata.pauseGameTimer(activity)
        mamba.pauseForGame()
        spider.pauseForGame()
        showPauseOverlay()
    }

    /** Entfernt kurzlebige Effekte, wenn die Activity in den Hintergrund wechselt. */
    fun clearEffectsForBackground() {
        gameFeelController.clearTransient()
    }

    /**
     * Zeigt den mittigen Pause-Kreis und nimmt den naechsten Tap zum Fortsetzen an.
     */
    private fun showPauseOverlay() {
        activity.runOnUiThread {
            if (!active || !paused || pauseOverlayView != null) {
                return@runOnUiThread
            }
            val rootView = activity.findViewById<ViewGroup>(android.R.id.content)
                ?: return@runOnUiThread
            val overlay = PauseOverlayView(activity).apply {
                elevation = Masterdata.elevation_mamba + 100f
                isClickable = true
                setOnClickListener {
                    resumeGameWithCountdown()
                }
            }
            pauseOverlayView = overlay
            val params = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            rootView.addView(overlay, params)
        }
    }

    /**
     * Entfernt das Pause-Overlay wieder vom Root-Layout.
     */
    private fun hidePauseOverlay() {
        activity.runOnUiThread {
            val overlay = pauseOverlayView ?: return@runOnUiThread
            (overlay.parent as? ViewGroup)?.removeView(overlay)
            pauseOverlayView = null
        }
    }

    /**
     * Setzt das Spiel nach einem Tap mit dem bekannten Countdown fort.
     */
    private fun resumeGameWithCountdown() {
        if (!active || !paused || resumeCountdownRunning) {
            return
        }
        resumeCountdownRunning = true
        hidePauseOverlay()
        Thread {
            wordart(activity, arrayOf("3", "2", "1"), 300, 50, R.color.mamba_green_dark) {
                active && paused
            }
            if (active) {
                paused = false
                Masterdata.resumeGameTimer(activity)
                mamba.resumeAfterGamePause()
                spider.resumeAfterGamePause()
            }
            resumeCountdownRunning = false
        }.start()
    }

    private fun handleMambaSpiderCollision() {
        if (!active || paused || resumeCountdownRunning || spiderNetClosureInProgress.get()) {
            return
        }
        if (!mambaCollisionResolving.compareAndSet(false, true)) {
            return
        }
        if (!active || paused || resumeCountdownRunning || spiderNetClosureInProgress.get()) {
            mambaCollisionResolving.set(false)
            return
        }
        if (!Masterdata.spendLife(activity)) {
            showHitFeedback(activity, R.string.feedback_mamba_hit_game_over, R.color.mamba_pink)
            finishGame(R.string.feedback_reason_mamba_hit)
            return
        }

        showHitFeedback(activity, R.string.feedback_mamba_hit_life_lost, R.color.mamba_pink)

        paused = true
        resumeCountdownRunning = true
        gameFeelController.clearTransient()
        Masterdata.pauseGameTimer(activity)
        mamba.pauseForGame()
        spider.pauseForGame()
        trapController.clearTraps()
        extrasController.resetAfterLifeLoss()
        spider.respawnOnRandomBorder()

        Thread {
            try {
                wordart(activity, arrayOf("3", "2", "1"), 300, 50, R.color.mamba_green_dark) {
                    active && paused
                }
                if (active) {
                    paused = false
                    Masterdata.resumeGameTimer(activity)
                    mamba.resumeAfterGamePause()
                    spider.resumeAfterGamePause()
                }
            } finally {
                resumeCountdownRunning = false
                mambaCollisionResolving.set(false)
            }
        }.start()
    }

    private fun deactivateGameplay() {
        active = false
        stageTransitionThread.getAndSet(null)?.interrupt()
        stageTransition.finish()
        stageStateCommitGate.closeAndAwait()
    }

    private fun finishGame(deathReasonResId: Int? = null) {
        if (!finishGameStarted.compareAndSet(false, true)) {
            return
        }
        deactivateGameplay()
        stopStageSystems()
        mamba.stopMamba()
        spider.stopSpider()
        gameFeelController.release()
        Masterdata.stopGameTimer(activity)
        recordHighscore()
        recordAmountGamesPlayed()
        val points = Masterdata.totalPoints
        val stage = currentStageIndex + 1
        val highscorePlace = getHighscorePlace(points, lastHighscoreTimestamp)
            .coerceAtLeast(1)
        gameover(activity, points, stage, highscorePlace, deathReasonResId)
    }

    /**
     * Schneidet die aktuelle Spinnenlinie, wenn der letzte Mamba-Schritt sie beruehrt.
     */
    private fun cutSpiderLineByMamba(previousMambaPosition: Point, mambaPosition: Point) {
        val line = Masterdata.spiderWayLine ?: run {
            return
        }
        val spiderWaySegments = Masterdata.drawableSpiderWaySegmentsSnapshot()
        if (spiderWaySegments.isEmpty()) {
            return
        }

        val ax = previousMambaPosition.x.toDouble()
        val ay = previousMambaPosition.y.toDouble()
        val bx = mambaPosition.x.toDouble()
        val by = mambaPosition.y.toDouble()
        val mambaRadius = (GameVisualTuning.mambaSizePx() / 2.0) + 2.0
        val radiusSquared = mambaRadius * mambaRadius
        val hit = spiderWaySegments.any { spiderWayPoints ->
            val pointCount = spiderWayPoints.size
            (0 until pointCount - 1).any segmentHit@{ index ->
                val start = spiderWayPoints[index]
                val end = spiderWayPoints[index + 1]
                val cx = start.x.toDouble()
                val cy = start.y.toDouble()
                val dx = end.x.toDouble()
                val dy = end.y.toDouble()

                if (!segmentsBoundsOverlap(ax, ay, bx, by, cx, cy, dx, dy, mambaRadius)) {
                    return@segmentHit false
                }

                if (segmentsIntersect(ax, ay, bx, by, cx, cy, dx, dy)) {
                    return@segmentHit true
                }

                val d1 = distanceSquaredPointToSegment(ax, ay, cx, cy, dx, dy)
                val d2 = distanceSquaredPointToSegment(bx, by, cx, cy, dx, dy)
                val d3 = distanceSquaredPointToSegment(cx, cy, ax, ay, bx, by)
                val d4 = distanceSquaredPointToSegment(dx, dy, ax, ay, bx, by)
                minOf(d1, d2, d3, d4) <= radiusSquared
            }
        }

        if (hit) {
            //# clear everything
            Masterdata.cutSpiderWayLine()
            activity.runOnUiThread {
                if (!active) {
                    return@runOnUiThread
                }
                showHitFeedback(activity, R.string.feedback_net_eaten, R.color.mamba_orange)
                line.setPoints(emptyList())
            }
        }
    }

    /**
     * Berechnet die quadrierte Distanz eines Punktes zur naechsten Stelle auf einer Strecke.
     */
    private fun distanceSquaredPointToSegment(
        px: Double,
        py: Double,
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double,
    ): Double {
        val abx = bx - ax
        val aby = by - ay
        if (abx == 0.0 && aby == 0.0) {
            val dx = px - ax
            val dy = py - ay
            return dx * dx + dy * dy
        }
        val apx = px - ax
        val apy = py - ay
        val abLenSquared = abx * abx + aby * aby
        val t = (apx * abx + apy * aby) / abLenSquared
        val clampedT = t.coerceIn(0.0, 1.0)
        val closestX = ax + abx * clampedT
        val closestY = ay + aby * clampedT
        val dx = px - closestX
        val dy = py - closestY
        return dx * dx + dy * dy
    }

    /**
     * Prueft mit Padding, ob zwei Strecken-Bounding-Boxes ueberhaupt kollidieren koennen.
     */
    private fun segmentsBoundsOverlap(
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double,
        cx: Double,
        cy: Double,
        dx: Double,
        dy: Double,
        padding: Double,
    ): Boolean {
        val minAx = minOf(ax, bx) - padding
        val maxAx = maxOf(ax, bx) + padding
        val minAy = minOf(ay, by) - padding
        val maxAy = maxOf(ay, by) + padding
        val minCx = minOf(cx, dx)
        val maxCx = maxOf(cx, dx)
        val minCy = minOf(cy, dy)
        val maxCy = maxOf(cy, dy)

        return !(maxAx < minCx || maxCx < minAx || maxAy < minCy || maxCy < minAy)
    }

    /**
     * Erkennt, ob sich zwei Strecken schneiden oder kollinear ueberlappen.
     */
    private fun segmentsIntersect(
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double,
        cx: Double,
        cy: Double,
        dx: Double,
        dy: Double,
    ): Boolean {
        val o1 = orientation(ax, ay, bx, by, cx, cy)
        val o2 = orientation(ax, ay, bx, by, dx, dy)
        val o3 = orientation(cx, cy, dx, dy, ax, ay)
        val o4 = orientation(cx, cy, dx, dy, bx, by)
        val eps = 1e-9

        if (kotlin.math.abs(o1) < eps && onSegment(ax, ay, bx, by, cx, cy)) return true
        if (kotlin.math.abs(o2) < eps && onSegment(ax, ay, bx, by, dx, dy)) return true
        if (kotlin.math.abs(o3) < eps && onSegment(cx, cy, dx, dy, ax, ay)) return true
        if (kotlin.math.abs(o4) < eps && onSegment(cx, cy, dx, dy, bx, by)) return true

        return (o1 > 0) != (o2 > 0) && (o3 > 0) != (o4 > 0)
    }

    /**
     * Liefert die Orientierung von drei Punkten als Kreuzprodukt.
     */
    private fun orientation(
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double,
        cx: Double,
        cy: Double,
    ): Double {
        return (bx - ax) * (cy - ay) - (by - ay) * (cx - ax)
    }

    /**
     * Prueft, ob ein Punkt innerhalb der Bounding-Box einer Strecke liegt.
     */
    private fun onSegment(
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double,
        px: Double,
        py: Double,
    ): Boolean {
        return px in minOf(ax, bx)..maxOf(ax, bx) && py in minOf(ay, by)..maxOf(ay, by)
    }

    /**
     * Stoppt die aktuelle Stage, laedt die naechste Stage und startet den Countdown.
     */
    private fun handleOccupied() {
        if (!active || !stageTransition.tryBegin()) {
            return
        }
        pendingMovementCheck.discardAll()

        var transitionThread: Thread? = null
        try {
            stopStageSystems()
            mamba.stopMamba()
            spider.stopSpider()
            gameFeelController.celebrateStageCompleted()

            transitionThread = Thread(::runStageTransition, "mamba-stage-transition")
            if (!stageTransitionThread.compareAndSet(null, transitionThread)) {
                stageTransition.finish()
                return
            }
            if (!active) {
                stageTransitionThread.compareAndSet(transitionThread, null)
                stageTransition.finish()
                return
            }
            transitionThread.start()
        } catch (_: Exception) {
            transitionThread?.let { thread ->
                stageTransitionThread.compareAndSet(thread, null)
                thread.interrupt()
            }
            stageTransition.finish()
            if (active) {
                finishGame()
            }
        }
    }

    private fun runStageTransition() {
        val currentThread = Thread.currentThread()
        try {
            if (!isCurrentStageTransition(currentThread) || !waitForStageImpact(130L)) {
                return
            }
            wordart(
                activity,
                arrayOf(activity.getString(R.string.wordart_stage_passed)),
                420,
                220,
                R.color.mamba_green_dark,
            ) { isCurrentStageTransition(currentThread) }
            if (!isCurrentStageTransition(currentThread)) {
                return
            }

            val stageSetup = stageStateCommitGate.runIfOpen {
                if (!isCurrentStageTransition(currentThread)) {
                    null
                } else {
                    if (ConfigMainHelper().readPlayfieldType(activity) == PlayfieldType.MIXED) {
                        Masterdata.playfieldType = PlayfieldType.randomConcrete(
                            excluding = Masterdata.playfieldType
                        )
                    }
                    Masterdata.defaults(activity)
                    Masterdata.setGameArea(activity)
                    currentStageIndex += 1
                    val currentStageText = (currentStageIndex + 1).toString()
                    val nextStage = stageConfig.ensureStage(allStages, currentStageIndex)
                    currentStageText to nextStage
                }
            } ?: return
            val currentStageText = stageSetup.first
            val nextStage = stageSetup.second
            activity.runOnUiThread(Runnable {
                if (!active) {
                    return@Runnable
                }
                // init happens in the currentStage listeners of mamba and spider
                mamba.currentStage = nextStage
                spider.currentStage = nextStage
            })
            if (!isCurrentStageTransition(currentThread)) {
                return
            }
            Masterdata.updateStageAreaText(activity, currentStageText)
            Masterdata.updateOccupiedAreaText(activity)

            wordart(
                activity,
                arrayOf(
                    activity.getString(R.string.wordart_stage, currentStageText),
                    activity.getString(R.string.wordart_in),
                    "3",
                    "2",
                    "1",
                ),
                700,
                300,
                R.color.mamba_green_dark,
            ) { isCurrentStageTransition(currentThread) }
            if (!isCurrentStageTransition(currentThread)) {
                return
            }

            stageStateCommitGate.runIfOpen {
                if (!isCurrentStageTransition(currentThread)) {
                    false
                } else {
                    Masterdata.startStageTimer()
                    startStageSystems()
                    Thread { if (active) mamba.walk() }.start()
                    Thread { if (active) spider.walk() }.start()
                    true
                }
            }
        } catch (_: Exception) {
            if (active) {
                finishGame()
            }
        } finally {
            stageTransitionThread.compareAndSet(currentThread, null)
            stageTransition.finish()
        }
    }

    private fun isCurrentStageTransition(thread: Thread): Boolean {
        return active && !thread.isInterrupted && stageTransitionThread.get() === thread
    }

    /**
     * Prueft, ob der besetzte Flaechenanteil das Stage-Ziel erreicht hat.
     */
    private fun waitForStageImpact(durationMillis: Long): Boolean {
        val startedAtMillis = SystemClock.elapsedRealtime()
        val safeDurationMillis = durationMillis.coerceAtLeast(0L)
        while (active && !Thread.currentThread().isInterrupted) {
            val remainingMillis =
                safeDurationMillis - (SystemClock.elapsedRealtime() - startedAtMillis)
            if (remainingMillis <= 0L) {
                return true
            }
            try {
                Thread.sleep(minOf(remainingMillis, 25L))
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                return false
            }
        }
        return false
    }

    private fun checkOccupied(): Boolean {
        return Masterdata.occupiedAreaPercentage > Masterdata.occupiedAreaGoal
    }

    /**
     * Speichert den Highscore genau einmal fuer eine beendete Runde.
     */
    private fun recordHighscore() {
        if (isHighscoreRecorded) {
            return
        }
        if (Masterdata.totalPoints <= 0) {
            return
        }
        isHighscoreRecorded = true
        val timestamp = System.currentTimeMillis()
        lastHighscoreTimestamp = timestamp
        val config = ConfigMainHelper()
        config.addHighscore(
            activity,
            Masterdata.totalPoints,
            timestamp,
            config.readDifficulty(activity),
            config.readPlayfieldType(activity).storageValue
        )
    }

    /**
     * Erhoeht den Zaehler gespielter Runden genau einmal pro Gameover.
     */
    private fun recordAmountGamesPlayed() {
        if (isAmountGamesPlayedRecorded) {
            return
        }
        isAmountGamesPlayedRecorded = true
        ConfigMainHelper().incrementGamesPlayed(activity)
    }

    /**
     * Prueft, ob Mamba und Spinne nah genug fuer ein Gameover sind.
     */
    private fun checkCatched(positionMamba: Point, positionSpider: Point): Boolean {
        val size = GameVisualTuning.collisionBoxPx().toInt()

        if (
            isSpiderProtectedByBoundary(
                positionSpider,
                Masterdata.closureBoundarySegmentsSnapshot()
            )
        ) {
            return false
        }

        if (mamba.isTailHitBy(positionSpider)) {
            return true
        }

        val dx = positionSpider.x - positionMamba.x
        val dy = positionSpider.y - positionMamba.y
        if (dx.toLong() * dx + dy.toLong() * dy <= size.toLong() * size) {
            return true
        }
        return false
    }

    /**
     * Ermittelt die Highscore-Position anhand von Punkten und optionalem Speicherzeitpunkt.
     */
    private fun getHighscorePlace(points: Int, timestamp: Long?): Int {
        val config = ConfigMainHelper()
        val difficulty = config.normalizeDifficulty(config.readDifficulty(activity))
        val playfieldType = config.readPlayfieldType(activity).storageValue
        val highscores = config.readHighscores(activity)
            .filter {
                config.normalizeDifficulty(it.difficulty) == difficulty &&
                    config.normalizePlayfieldType(it.playfieldType) == playfieldType
            }
            .sortedWith(
            compareByDescending<HighscoreEntry> { it.points }.thenByDescending { it.timestamp }
        )
        if (highscores.isEmpty()) {
            return 1
        }
        if (timestamp == null) {
            val fallbackIndex = highscores.indexOfFirst { it.points == points }
            return if (fallbackIndex >= 0) fallbackIndex + 1 else highscores.size
        }
        val index = highscores.indexOfFirst { it.points == points && it.timestamp == timestamp }
        return if (index >= 0) index + 1 else highscores.size
    }

    /**
     * Beendet das Gameplay und stoppt beide Spielfiguren.
     */
    fun stop() {
        deactivateGameplay()
        paused = false
        resumeCountdownRunning = false
        stopStageSystems()
        mainHandler.removeCallbacks(durationTicker)
        movementExecutor.shutdownNow()
        pendingMovementCheck.discardAll()
        spiderNetClosureInProgress.set(false)
        netInteractionArbiter.finishClosure()
        mamba.stopMamba()
        spider.stopSpider()
        Masterdata.stopGameTimer(activity)
        gameFeelController.release()
        hidePauseOverlay()
    }

    /**
     * Startet dynamische Stage-Systeme erst nach Countdown/Resume, damit sie nicht waehrend Wordart laufen.
     */
    fun startStageSystems() {
        if (!active) {
            return
        }
        gameFeelController.prepare()
        trapController.start()
        extrasController.start()
    }

    private fun stopStageSystems() {
        trapController.stop()
        extrasController.stop()
    }
}
