package com.geng.mamba.game

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.annotation.StringRes
import com.geng.mamba.R
import com.geng.mamba.helper.Masterdata
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class GoldZone(
    val id: Long,
    val center: Point,
    val radius: Float,
    val appearedAtMillis: Long,
    val expiresAtMillis: Long
) {
    fun isActive(nowMillis: Long): Boolean = nowMillis in appearedAtMillis..expiresAtMillis
    fun isExpired(nowMillis: Long): Boolean = nowMillis > expiresAtMillis
}

private data class CatchTarget(
    val center: Point,
    val radius: Float,
    val appearedAtMillis: Long
)

private data class BonusNote(
    val text: String,
    val center: Point,
    val color: Int,
    val reducedMotion: Boolean,
    val createdAtMillis: Long,
    val expiresAtMillis: Long
) {
    fun isActive(nowMillis: Long): Boolean = nowMillis <= expiresAtMillis
}

private data class GameplayExtrasSnapshot(
    val goldZone: GoldZone?,
    val catchTarget: CatchTarget?,
    val note: BonusNote?
)

private enum class MissionType(@param:StringRes val titleRes: Int) {
    GOLD(R.string.game_mission_fly),
    CATCH(R.string.game_mission_catch),
    COMBO(R.string.game_mission_combo),
    BIG_CAPTURE(R.string.game_mission_capture),
    MINI_CAPTURE(R.string.game_mission_mini_capture),
    EDGE_TO_EDGE(R.string.game_mission_edge_to_edge)
}

private enum class MissionEvent {
    GOLD_COLLECTED,
    CATCH_TARGET_COLLECTED,
    NET_CLOSED
}

/**
 * Buendelt optionale Risiko-/Belohnungs-Elemente einer Stage: Goldzonen, Combo, Missionen und
 * kurze Mamba-Jagdphasen. Die Klasse veraendert nur Punkte/Overlays und bleibt unabhaengig vom
 * eigentlichen Flaechenfuellalgorithmus.
 */
class GameplayExtrasController(
    private val activity: Activity,
    private val mamba: Mamba,
    private val isGameActive: () -> Boolean,
    private val isGamePaused: () -> Boolean,
    private val stageNumberProvider: () -> Int,
    private val isBlockedByTrap: (Point, Float) -> Boolean
) {
    private val handler = Handler(Looper.getMainLooper())
    private val random = Random(SystemClock.elapsedRealtime() + 97L)
    private val lock = Any()
    private var overlay: GameplayExtrasOverlayView? = null
    private var started = false
    private var nextGoldId = 1L
    private var activeGoldZone: GoldZone? = null
    private var lastGoldCenter: Point? = null
    private var activeCatchTarget: CatchTarget? = null
    private var lastCatchCenter: Point? = null
    private var activeNote: BonusNote? = null
    private var currentMission: MissionType = MissionType.BIG_CAPTURE
    private var comboCount = 0
    private var lastNetClosureAtMillis = 0L
    private var huntCooldownUntilMillis = 0L
    private val routeTracker = StageBoundaryRouteTracker()
    private val bonusTargetTheme = BonusTargetRules.defaultTheme

    private val goldActiveMillis = 9_500L
    private val firstGoldDelayMillis = 4_200L
    private val nextGoldDelayMinMillis = 12_000L
    private val nextGoldDelayMaxExclusiveMillis = 20_001L
    private val comboWindowMillis = 7_000L
    private val noteVisibleMillis = 1_150L
    private val huntModeDurationMillis = 2_400L
    private val huntModeCooldownMillis = 12_000L
    private val catchPositionDurationMillis = 2_000L
    private val CATCH_MISSION_BONUS_POINTS = 10_000

    private val moveCatchTargetRunnable = object : Runnable {
        override fun run() {
            if (!started || currentMission != MissionType.CATCH) {
                return
            }
            if (isGameActive() && !isGamePaused()) {
                val target = createCatchTarget()
                synchronized(lock) {
                    activeCatchTarget = target
                    target?.let { lastCatchCenter = it.center.deepCopy() }
                }
                ensureOverlay()
                invalidateOverlay()
                handler.postDelayed(this, catchPositionDurationMillis)
            } else {
                handler.postDelayed(this, 250L)
            }
        }
    }

    private val spawnGoldRunnable = object : Runnable {
        override fun run() {
            if (!started) {
                return
            }
            removeExpiredGoldZone()
            if (isGameActive() && !isGamePaused()) {
                val spawned = maybeSpawnGoldZone()
                scheduleNextGoldSpawn(
                    if (spawned) goldActiveMillis + randomNextGoldDelay() else 700L
                )
            } else {
                scheduleNextGoldSpawn(500L)
            }
        }
    }

    fun start() {
        if (started) {
            return
        }
        started = true
        comboCount = 0
        lastNetClosureAtMillis = 0L
        huntCooldownUntilMillis = 0L
        resetRouteTracking()
        chooseNextMission(excluding = null)
        updateMissionText()
        ensureOverlay()
        scheduleNextGoldSpawn(firstGoldDelayMillis)
    }

    fun stop() {
        started = false
        handler.removeCallbacks(spawnGoldRunnable)
        handler.removeCallbacks(moveCatchTargetRunnable)
        synchronized(lock) {
            activeGoldZone = null
            activeCatchTarget = null
            activeNote = null
        }
        activity.runOnUiThread {
            overlay?.let { view ->
                (view.parent as? RelativeLayout)?.removeView(view)
            }
            overlay = null
        }
    }

    fun resetAfterLifeLoss() {
        comboCount = 0
        lastNetClosureAtMillis = 0L
        huntCooldownUntilMillis = 0L
        resetRouteTracking()
        synchronized(lock) {
            activeGoldZone = null
            activeCatchTarget = null
            activeNote = null
        }
        invalidateOverlay()
        handler.removeCallbacks(spawnGoldRunnable)
        handler.removeCallbacks(moveCatchTargetRunnable)
        if (started) {
            scheduleNextGoldSpawn(randomNextGoldDelay())
            if (currentMission == MissionType.CATCH) {
                handler.post(moveCatchTargetRunnable)
            }
        }
    }

    fun handleSpiderMovement(previousPosition: Point, currentPosition: Point) {
        if (!started || !isGameActive() || isGamePaused()) {
            return
        }
        trackSpiderRoute(previousPosition, currentPosition)
        val now = SystemClock.elapsedRealtime()
        val caughtTarget = synchronized(lock) {
            val target = activeCatchTarget
            if (target != null && movementTouchesTarget(previousPosition, currentPosition, target.center, target.radius)) {
                activeCatchTarget = null
                target
            } else {
                null
            }
        }
        if (caughtTarget != null) {
            val missionBonus = completeMissionIfNeeded(MissionEvent.CATCH_TARGET_COLLECTED, 0.0, now)
            addPoints(missionBonus)
            showNote(
                activity.getString(R.string.game_note_mission_bonus, missionBonus),
                caughtTarget.center,
                Color.rgb(151, 71, 190)
            )
            invalidateOverlay()
        }
        val collectedZone = synchronized(lock) {
            val zone = activeGoldZone
            if (zone != null && zone.isActive(now) && movementTouchesGold(previousPosition, currentPosition, zone)) {
                activeGoldZone = null
                lastGoldCenter = zone.center.deepCopy()
                zone
            } else {
                null
            }
        } ?: return

        val goldPoints = goldBonusPoints()
        val missionBonus = completeMissionIfNeeded(MissionEvent.GOLD_COLLECTED, 0.0, now)
        val totalBonus = goldPoints + missionBonus
        addPoints(totalBonus)
        val noteText = if (missionBonus > 0) {
            activity.getString(R.string.game_note_mission_bonus, missionBonus)
        } else {
            activity.getString(bonusNoteTextRes(), goldPoints)
        }
        showNote(noteText, collectedZone.center, bonusNoteColor())
        handler.removeCallbacks(spawnGoldRunnable)
        scheduleNextGoldSpawn(randomNextGoldDelay())
    }

    fun handleMambaMovement(previousPosition: Point, currentPosition: Point) {
        if (!started || !isGameActive() || isGamePaused()) {
            return
        }
        val now = SystemClock.elapsedRealtime()
        val touchedZone = synchronized(lock) {
            val zone = activeGoldZone
            if (
                zone != null &&
                zone.isActive(now) &&
                movementTouchesGold(
                    previousPosition,
                    currentPosition,
                    zone,
                    BonusTargetRules.mambaTouchRadius(GameVisualTuning.mambaSizePx())
                )
            ) {
                activeGoldZone = null
                lastGoldCenter = zone.center.deepCopy()
                zone
            } else {
                null
            }
        } ?: return

        invalidateOverlay()
        handler.removeCallbacks(spawnGoldRunnable)
        scheduleNextGoldSpawn(randomNextGoldDelay())
    }

    fun onSpiderNetClosed(deltaOccupiedArea: Double, basePoints: Int): SpiderNetReward {
        if (!started || basePoints <= 0 || !isGameActive()) {
            return SpiderNetReward(basePoints)
        }
        val now = SystemClock.elapsedRealtime()
        comboCount = if (
            lastNetClosureAtMillis > 0L &&
            now - lastNetClosureAtMillis <= comboWindowMillis
        ) {
            (comboCount + 1).coerceAtMost(5)
        } else {
            1
        }
        lastNetClosureAtMillis = now

        val comboBonus = if (comboCount > 1) {
            (basePoints * 0.17 * (comboCount - 1)).roundToInt()
        } else {
            0
        }
        val missionBonus = completeMissionIfNeeded(MissionEvent.NET_CLOSED, deltaOccupiedArea, now)
        resetRouteTracking()

        val huntStarted = comboCount >= 3 && now >= huntCooldownUntilMillis
        if (huntStarted) {
            mamba.startHuntMode(huntModeDurationMillis)
            huntCooldownUntilMillis = now + huntModeCooldownMillis
        }
        val rewardLabel = when {
            huntStarted -> activity.getString(R.string.game_note_hunt_mode)
            missionBonus > 0 -> activity.getString(R.string.game_note_mission_bonus, missionBonus)
            comboBonus > 0 -> activity.getString(
                R.string.game_note_combo_bonus,
                comboCount,
                comboBonus
            )
            else -> null
        }
        val rewardLabelColor = if (comboBonus > 0 && missionBonus <= 0 && !huntStarted) {
            Color.rgb(205, 139, 0)
        } else {
            Color.rgb(64, 135, 57)
        }
        val clearedPreviousNote = synchronized(lock) {
            val hadNote = activeNote != null
            activeNote = null
            hadNote
        }
        if (clearedPreviousNote) {
            invalidateOverlay()
        }

        val totalPoints = (
            basePoints.toLong() + comboBonus.toLong() + missionBonus.toLong()
        ).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        return SpiderNetReward(
            awardedPoints = totalPoints,
            celebration = NetClosureCelebration(
                center = Masterdata.spiderPosition.deepCopy(),
                capturedAreaPercent = deltaOccupiedArea,
                awardedPoints = totalPoints,
                comboCount = comboCount,
                missionCompleted = missionBonus > 0,
                huntStarted = huntStarted,
                capturedWidthPx = 0,
                capturedHeightPx = 0,
                rewardLabel = rewardLabel,
                rewardLabelColor = rewardLabelColor
            )
        )
    }

    private fun completeMissionIfNeeded(
        event: MissionEvent,
        deltaOccupiedArea: Double,
        now: Long
    ): Int {
        val completed = when (currentMission) {
            MissionType.GOLD -> event == MissionEvent.GOLD_COLLECTED
            MissionType.CATCH -> event == MissionEvent.CATCH_TARGET_COLLECTED
            MissionType.COMBO -> event == MissionEvent.NET_CLOSED && comboCount >= 3
            MissionType.BIG_CAPTURE -> event == MissionEvent.NET_CLOSED && deltaOccupiedArea >= 7.5
            MissionType.MINI_CAPTURE -> event == MissionEvent.NET_CLOSED && deltaOccupiedArea > 0.0 && deltaOccupiedArea <= 3.5
            MissionType.EDGE_TO_EDGE -> event == MissionEvent.NET_CLOSED && isCurrentRouteEdgeToEdge()
        }
        if (!completed) {
            return 0
        }
        val previousMission = currentMission
        chooseNextMission(excluding = previousMission)
        updateMissionText()
        invalidateOverlay()
        return if (previousMission == MissionType.CATCH) {
            CATCH_MISSION_BONUS_POINTS
        } else {
            missionBonusPoints()
        }
    }

    private fun maybeSpawnGoldZone(): Boolean {
        val now = SystemClock.elapsedRealtime()
        synchronized(lock) {
            if (activeGoldZone?.isExpired(now) == true) {
                activeGoldZone = null
            }
            if (activeGoldZone?.isActive(now) == true) {
                invalidateOverlay()
                return false
            }
        }
        val zone = createGoldZone() ?: run {
            invalidateOverlay()
            return false
        }
        synchronized(lock) {
            activeGoldZone = zone
            lastGoldCenter = zone.center.deepCopy()
        }
        ensureOverlay()
        invalidateOverlay()
        return true
    }

    private fun createGoldZone(): GoldZone? {
        val radius = goldRadiusPx()
        val minX = Masterdata.minimalX + radius.roundToInt()
        val maxX = Masterdata.maximalX - radius.roundToInt()
        val minY = Masterdata.minimalY + radius.roundToInt()
        val maxY = Masterdata.maximalY - radius.roundToInt()
        if (minX >= maxX || minY >= maxY) {
            return null
        }
        repeat(90) {
            val candidate = Point(
                random.nextInt(minX, maxX + 1),
                random.nextInt(minY, maxY + 1)
            )
            if (!isGoodGoldPosition(candidate, radius)) {
                return@repeat
            }
            val now = SystemClock.elapsedRealtime()
            return GoldZone(
                id = nextGoldId++,
                center = candidate,
                radius = radius,
                appearedAtMillis = now,
                expiresAtMillis = now + goldActiveMillis
            )
        }
        return null
    }

    private fun isGoodGoldPosition(candidate: Point, radius: Float): Boolean {
        if (!Masterdata.isPointInsidePlayableArea(candidate)) {
            return false
        }
        if (Masterdata.isPointInsideSpiderOccupiedRegion(candidate)) {
            return false
        }
        if (Masterdata.isPointOnPlayableBoundary(candidate, radius.toDouble() * 1.25)) {
            return false
        }
        if (candidate.distanceTo(Masterdata.spiderPosition) < radius * 4.0) {
            return false
        }
        if (mamba.distanceToBody(candidate) < radius * 4.0) {
            return false
        }
        if (lastGoldCenter?.let { candidate.distanceTo(it) < radius * 3.5 } == true) {
            return false
        }
        if (isBlockedByTrap(candidate, radius * 2.2f)) {
            return false
        }
        return !isGoldTooCloseToSpiderLines(candidate, radius)
    }

    private fun isGoldTooCloseToSpiderLines(candidate: Point, radius: Float): Boolean {
        val linePadding = radius * 1.25
        val lineSegments = Masterdata.drawableSpiderWaySegmentsSnapshot() + Masterdata.spiderNetSegmentsSnapshot()
        return lineSegments.any { points ->
            points.size >= 2 && points.windowed(2).any { (start, end) ->
                distancePointToSegment(
                    candidate.x.toDouble(),
                    candidate.y.toDouble(),
                    start.x.toDouble(),
                    start.y.toDouble(),
                    end.x.toDouble(),
                    end.y.toDouble()
                ) <= linePadding
            }
        }
    }

    private fun goldRadiusPx(): Float {
        val shortSide = min(
            (Masterdata.maximalX - Masterdata.minimalX).toFloat(),
            (Masterdata.maximalY - Masterdata.minimalY).toFloat()
        ).coerceAtLeast(1f)
        return (shortSide * 0.045f).coerceIn(
            GameVisualTuning.spiderSizePx() * 1.45f,
            GameVisualTuning.spiderSizePx() * 2.8f
        )
    }

    private fun createCatchTarget(): CatchTarget? {
        val radius = goldRadiusPx() * 0.70f
        val minX = Masterdata.minimalX + radius.roundToInt()
        val maxX = Masterdata.maximalX - radius.roundToInt()
        val minY = Masterdata.minimalY + radius.roundToInt()
        val maxY = Masterdata.maximalY - radius.roundToInt()
        if (minX >= maxX || minY >= maxY) {
            return null
        }
        repeat(90) {
            val candidate = Point(random.nextInt(minX, maxX + 1), random.nextInt(minY, maxY + 1))
            val previous = lastCatchCenter
            val movedFarEnough = previous == null || candidate.distanceTo(previous) >= radius * 4.0
            if (movedFarEnough && isGoodGoldPosition(candidate, radius)) {
                return CatchTarget(candidate, radius, SystemClock.elapsedRealtime())
            }
        }
        return null
    }

    private fun goldBonusPoints(): Int {
        return ((260 + stageNumberProvider().coerceAtLeast(1) * 38) * Masterdata.currentStagePointMultiplier())
            .roundToInt()
            .coerceAtLeast(1)
    }

    private fun missionBonusPoints(): Int {
        val speedBoost = if (Masterdata.currentStageDurationMillis() < 60_000L) 1.15 else 1.0
        return ((360 + stageNumberProvider().coerceAtLeast(1) * 42) * speedBoost)
            .roundToInt()
            .coerceAtLeast(1)
    }

    private fun addPoints(points: Int) {
        if (points <= 0) {
            return
        }
        Masterdata.totalPoints += points
        Masterdata.updatePointsText(activity, Masterdata.totalPoints)
    }

    private fun chooseNextMission(excluding: MissionType?) {
        val pool = MissionType.entries.filterNot { it == excluding }.ifEmpty { MissionType.entries }
        currentMission = pool[random.nextInt(pool.size)]
        handler.removeCallbacks(moveCatchTargetRunnable)
        synchronized(lock) {
            activeCatchTarget = null
        }
        if (started && currentMission == MissionType.CATCH) {
            handler.post(moveCatchTargetRunnable)
        }
    }

    private fun trackSpiderRoute(previousPosition: Point, currentPosition: Point) {
        if (!Masterdata.isSpiderWayLineUnbiten()) {
            resetRouteTracking()
            return
        }

        routeTracker.track(
            previousPosition = previousPosition,
            currentPosition = currentPosition,
            boundarySegments = Masterdata.playableBoundarySegmentsSnapshot(),
            tolerance = routeBoundaryTolerancePx()
        )
    }

    private fun isCurrentRouteEdgeToEdge(): Boolean {
        return routeTracker.isBoundaryToBoundary()
    }

    private fun resetRouteTracking() {
        routeTracker.reset()
    }

    private fun routeBoundaryTolerancePx(): Double {
        return maxOf(4.0, GameVisualTuning.spiderSizePx().toDouble() * 0.48)
    }

    private fun updateMissionText() {
        val titleRes = if (currentMission == MissionType.GOLD) {
            bonusMissionTitleRes()
        } else {
            currentMission.titleRes
        }
        val mission = activity.getString(titleRes)
        activity.runOnUiThread {
            activity.findViewById<TextView>(R.id.text_mission)?.text = mission
        }
    }

    private fun randomNextGoldDelay(): Long {
        return random.nextLong(nextGoldDelayMinMillis, nextGoldDelayMaxExclusiveMillis)
    }

    private fun scheduleNextGoldSpawn(delayMillis: Long) {
        if (!started) {
            return
        }
        handler.removeCallbacks(spawnGoldRunnable)
        handler.postDelayed(spawnGoldRunnable, delayMillis)
    }

    private fun removeExpiredGoldZone() {
        val now = SystemClock.elapsedRealtime()
        var changed = false
        synchronized(lock) {
            if (activeGoldZone?.isExpired(now) == true) {
                activeGoldZone = null
                changed = true
            }
            if (activeNote?.isActive(now) == false) {
                activeNote = null
                changed = true
            }
        }
        if (changed) {
            invalidateOverlay()
        }
    }

    private fun showNote(text: String, center: Point, color: Int) {
        val now = SystemClock.elapsedRealtime()
        synchronized(lock) {
            activeNote = BonusNote(
                text = text,
                center = center.deepCopy(),
                color = color,
                reducedMotion = shouldReduceGameMotion(activity),
                createdAtMillis = now,
                expiresAtMillis = now + noteVisibleMillis
            )
        }
        invalidateOverlay()
    }

    private fun movementTouchesGold(
        previousPosition: Point,
        currentPosition: Point,
        zone: GoldZone,
        touchRadius: Float = BonusTargetRules.spiderTouchRadius(GameVisualTuning.spiderSizePx())
    ): Boolean = movementTouchesTarget(previousPosition, currentPosition, zone.center, zone.radius, touchRadius)

    private fun movementTouchesTarget(
        previousPosition: Point,
        currentPosition: Point,
        center: Point,
        radius: Float,
        touchRadius: Float = BonusTargetRules.spiderTouchRadius(GameVisualTuning.spiderSizePx())
    ): Boolean {
        return BonusTargetRules.movementTouchesTarget(
            previousPosition = previousPosition,
            currentPosition = currentPosition,
            center = center,
            targetRadius = radius,
            touchRadius = touchRadius
        )
    }

    private fun bonusMissionTitleRes(): Int {
        return when (bonusTargetTheme) {
            BonusTargetTheme.GREENBOTTLE_FLY -> R.string.game_mission_fly
            BonusTargetTheme.GOLD_COIN -> R.string.game_mission_gold
        }
    }

    private fun bonusNoteTextRes(): Int {
        return when (bonusTargetTheme) {
            BonusTargetTheme.GREENBOTTLE_FLY -> R.string.game_note_fly_bonus
            BonusTargetTheme.GOLD_COIN -> R.string.game_note_gold_bonus
        }
    }

    private fun bonusNoteColor(): Int {
        return when (bonusTargetTheme) {
            BonusTargetTheme.GREENBOTTLE_FLY -> Color.rgb(38, 143, 72)
            BonusTargetTheme.GOLD_COIN -> Color.rgb(205, 139, 0)
        }
    }

    private fun distancePointToSegment(
        px: Double,
        py: Double,
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double
    ): Double {
        return BonusTargetRules.distancePointToSegment(px, py, ax, ay, bx, by)
    }

    private fun ensureOverlay() {
        activity.runOnUiThread {
            if (overlay != null) {
                return@runOnUiThread
            }
            val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view) ?: return@runOnUiThread
            overlay = GameplayExtrasOverlayView(activity) { extrasSnapshot() }.apply {
                elevation = 61f
                isClickable = false
            }
            layout.addView(
                overlay,
                RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.MATCH_PARENT,
                    RelativeLayout.LayoutParams.MATCH_PARENT
                )
            )
        }
    }

    private fun invalidateOverlay() {
        activity.runOnUiThread {
            overlay?.invalidate()
        }
    }

    private fun extrasSnapshot(): GameplayExtrasSnapshot {
        val now = SystemClock.elapsedRealtime()
        synchronized(lock) {
            return GameplayExtrasSnapshot(
                goldZone = activeGoldZone?.takeIf { it.isActive(now) },
                catchTarget = activeCatchTarget,
                note = activeNote?.takeIf { it.isActive(now) }
            )
        }
    }
}

private class GameplayExtrasOverlayView(
    context: Context,
    private val snapshotProvider: () -> GameplayExtrasSnapshot
) : View(context) {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val outlineTextPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val noteFontMetrics = Paint.FontMetrics()
    private val starPath = Path()
    private val wingRect = RectF()
    private val bodyRect = RectF()
    private val density = resources.displayMetrics.density
    private var noteDirtyLeft = 0
    private var noteDirtyTop = 0
    private var noteDirtyRight = 0
    private var noteDirtyBottom = 0

    private val ink = Color.rgb(32, 32, 32)
    private val gold = Color.rgb(255, 206, 65)
    private val goldDark = Color.rgb(210, 139, 0)
    private val flyGreen = Color.rgb(42, 176, 82)
    private val flyGreenDark = Color.rgb(18, 94, 42)
    private val flyBlueGreen = Color.rgb(69, 213, 158)
    private val flyWing = Color.rgb(207, 244, 238)
    private val white = Color.rgb(255, 255, 246)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val snapshot = snapshotProvider()
        snapshot.goldZone?.let { drawBonusTarget(canvas, it) }
        val animatesCatchTarget = snapshot.catchTarget?.let {
            drawCatchTarget(canvas, it)
            true
        } ?: false
        val note = snapshot.note
        if (note != null) {
            drawNote(canvas, note)
        }
        when {
            animatesCatchTarget -> postInvalidateOnAnimation()
            note != null && noteDirtyRight > noteDirtyLeft && noteDirtyBottom > noteDirtyTop -> {
                postInvalidateOnAnimation(
                    noteDirtyLeft,
                    noteDirtyTop,
                    noteDirtyRight,
                    noteDirtyBottom
                )
            }
        }
    }

    private fun drawCatchTarget(canvas: Canvas, target: CatchTarget) {
        val elapsed = (SystemClock.elapsedRealtime() - target.appearedAtMillis).coerceAtLeast(0L)
        val pulse = ((sin(elapsed / 170.0) + 1.0) * 0.5).toFloat()
        val radius = target.radius * (0.88f + pulse * 0.18f)
        val cx = target.center.x.toFloat()
        val cy = target.center.y.toFloat()
        fillPaint.color = Color.rgb(178, 104, 214)
        fillPaint.alpha = (55 + pulse * 55).roundToInt()
        canvas.drawCircle(cx, cy, radius * 1.55f, fillPaint)
        fillPaint.color = Color.rgb(151, 71, 190)
        fillPaint.alpha = 235
        canvas.drawCircle(cx, cy, radius, fillPaint)
        fillPaint.color = white
        fillPaint.alpha = 175
        canvas.drawCircle(cx - radius * 0.22f, cy - radius * 0.25f, radius * 0.25f, fillPaint)
        strokePaint.color = ink
        strokePaint.alpha = 225
        strokePaint.strokeWidth = (radius * 0.09f).coerceAtLeast(2f)
        canvas.drawCircle(cx, cy, radius, strokePaint)
    }

    private fun drawBonusTarget(canvas: Canvas, zone: GoldZone) {
        when (BonusTargetRules.defaultTheme) {
            BonusTargetTheme.GREENBOTTLE_FLY -> drawGreenbottleFly(canvas, zone)
            BonusTargetTheme.GOLD_COIN -> drawGoldZone(canvas, zone)
        }
    }

    private fun drawGreenbottleFly(canvas: Canvas, zone: GoldZone) {
        val cx = zone.center.x.toFloat()
        val cy = zone.center.y.toFloat()
        val radius = zone.radius
        strokePaint.color = ink
        strokePaint.alpha = 150
        strokePaint.strokeWidth = (radius * 0.055f).coerceAtLeast(2f)

        fillPaint.color = flyWing
        fillPaint.alpha = 150
        wingRect.set(cx - radius * 1.04f, cy - radius * 0.78f, cx - radius * 0.10f, cy + radius * 0.20f)
        canvas.drawOval(wingRect, fillPaint)
        canvas.drawOval(wingRect, strokePaint)
        wingRect.set(cx + radius * 0.10f, cy - radius * 0.78f, cx + radius * 1.04f, cy + radius * 0.20f)
        canvas.drawOval(wingRect, fillPaint)
        canvas.drawOval(wingRect, strokePaint)

        bodyRect.set(cx - radius * 0.45f, cy - radius * 0.76f, cx + radius * 0.45f, cy + radius * 0.72f)
        fillPaint.color = flyGreenDark
        fillPaint.alpha = 240
        canvas.drawOval(bodyRect, fillPaint)
        fillPaint.color = flyGreen
        fillPaint.alpha = 235
        bodyRect.inset(radius * 0.08f, radius * 0.08f)
        canvas.drawOval(bodyRect, fillPaint)
        fillPaint.color = flyBlueGreen
        fillPaint.alpha = 145
        canvas.drawOval(cx - radius * 0.20f, cy - radius * 0.58f, cx + radius * 0.28f, cy + radius * 0.48f, fillPaint)
        strokePaint.color = ink
        strokePaint.alpha = 235
        strokePaint.strokeWidth = (radius * 0.08f).coerceAtLeast(3f)
        bodyRect.set(cx - radius * 0.45f, cy - radius * 0.76f, cx + radius * 0.45f, cy + radius * 0.72f)
        canvas.drawOval(bodyRect, strokePaint)

        fillPaint.color = flyGreenDark
        fillPaint.alpha = 245
        canvas.drawCircle(cx, cy - radius * 0.78f, radius * 0.39f, fillPaint)
        fillPaint.color = Color.rgb(174, 42, 67)
        fillPaint.alpha = 235
        canvas.drawCircle(cx - radius * 0.16f, cy - radius * 0.83f, radius * 0.14f, fillPaint)
        canvas.drawCircle(cx + radius * 0.16f, cy - radius * 0.83f, radius * 0.14f, fillPaint)
        fillPaint.color = white
        fillPaint.alpha = 175
        canvas.drawCircle(cx - radius * 0.10f, cy - radius * 0.88f, radius * 0.045f, fillPaint)
        canvas.drawCircle(cx + radius * 0.22f, cy - radius * 0.88f, radius * 0.045f, fillPaint)
    }

    private fun drawGoldZone(canvas: Canvas, zone: GoldZone) {
        val cx = zone.center.x.toFloat()
        val cy = zone.center.y.toFloat()
        fillPaint.color = gold
        fillPaint.alpha = 95
        canvas.drawCircle(cx, cy, zone.radius * 1.38f, fillPaint)
        fillPaint.alpha = 215
        canvas.drawCircle(cx, cy, zone.radius, fillPaint)
        fillPaint.color = white
        fillPaint.alpha = 185
        canvas.drawCircle(cx - zone.radius * 0.22f, cy - zone.radius * 0.25f, zone.radius * 0.28f, fillPaint)
        strokePaint.color = ink
        strokePaint.alpha = 238
        strokePaint.strokeWidth = (zone.radius * 0.08f).coerceAtLeast(3f)
        canvas.drawCircle(cx, cy, zone.radius, strokePaint)
        drawStar(canvas, cx, cy, zone.radius * 0.53f)
    }

    private fun drawStar(canvas: Canvas, centerX: Float, centerY: Float, radius: Float) {
        starPath.reset()
        for (index in 0 until 10) {
            val angle = -PI / 2.0 + index * PI / 5.0
            val r = if (index % 2 == 0) radius else radius * 0.45f
            val x = centerX + cos(angle).toFloat() * r
            val y = centerY + sin(angle).toFloat() * r
            if (index == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
        }
        starPath.close()
        fillPaint.color = Color.rgb(255, 244, 158)
        fillPaint.alpha = 245
        canvas.drawPath(starPath, fillPaint)
        strokePaint.color = goldDark
        strokePaint.alpha = 235
        strokePaint.strokeWidth = (radius * 0.09f).coerceAtLeast(2f)
        canvas.drawPath(starPath, strokePaint)
    }

    private fun drawNote(canvas: Canvas, note: BonusNote) {
        val now = SystemClock.elapsedRealtime()
        val duration = (note.expiresAtMillis - note.createdAtMillis).coerceAtLeast(1L)
        val progress = ((now - note.createdAtMillis).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        val alpha = (255 * (1f - progress)).roundToInt().coerceIn(0, 255)
        val maximumLift = if (note.reducedMotion) 0f else min(width, height) * 0.055f
        val lift = maximumLift * progress
        textPaint.color = note.color
        textPaint.alpha = alpha
        textPaint.textSize = (min(width, height) * 0.055f).coerceIn(20f, 42f)
        val maximumTextWidth = (width - 24f * density).coerceAtLeast(1f)
        var measuredTextWidth = textPaint.measureText(note.text)
        if (measuredTextWidth > maximumTextWidth) {
            textPaint.textSize *= maximumTextWidth / measuredTextWidth
            measuredTextWidth = textPaint.measureText(note.text)
        }
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = (textPaint.textSize * 0.12f).coerceAtLeast(3f)
        strokePaint.color = white
        strokePaint.alpha = (alpha * 0.82f).roundToInt().coerceIn(0, 255)
        textPaint.getFontMetrics(noteFontMetrics)
        val halfTextWidth = measuredTextWidth * 0.5f + strokePaint.strokeWidth
        val horizontalMargin = halfTextWidth.coerceAtMost(width * 0.49f)
        val x = if (horizontalMargin * 2f < width) {
            note.center.x.toFloat().coerceIn(horizontalMargin, width - horizontalMargin)
        } else {
            width * 0.5f
        }
        val halfTextHeight = (noteFontMetrics.descent - noteFontMetrics.ascent) * 0.5f
        val verticalMargin = halfTextHeight + strokePaint.strokeWidth
        val requestedY = note.center.y.toFloat() - lift
        val y = if (verticalMargin * 2f < height) {
            requestedY.coerceIn(verticalMargin, height - verticalMargin)
        } else {
            height * 0.5f
        }
        val baseline = y - (noteFontMetrics.ascent + noteFontMetrics.descent) * 0.5f
        outlineTextPaint.set(textPaint)
        outlineTextPaint.style = Paint.Style.STROKE
        outlineTextPaint.strokeWidth = strokePaint.strokeWidth
        outlineTextPaint.color = white
        outlineTextPaint.alpha = strokePaint.alpha
        canvas.drawText(note.text, x, baseline, outlineTextPaint)
        canvas.drawText(note.text, x, baseline, textPaint)
        textPaint.alpha = 255

        val finalY = if (verticalMargin * 2f < height) {
            (note.center.y.toFloat() - maximumLift).coerceIn(verticalMargin, height - verticalMargin)
        } else {
            height * 0.5f
        }
        val dirtyPadding = 4f * density
        noteDirtyLeft = (x - halfTextWidth - dirtyPadding).roundToInt().coerceAtLeast(0)
        noteDirtyTop = (
            minOf(y, finalY) - halfTextHeight - strokePaint.strokeWidth - dirtyPadding
        ).roundToInt().coerceAtLeast(0)
        noteDirtyRight = (x + halfTextWidth + dirtyPadding).roundToInt().coerceAtMost(width)
        noteDirtyBottom = (
            maxOf(y, finalY) + halfTextHeight + strokePaint.strokeWidth + dirtyPadding
        ).roundToInt().coerceAtMost(height)
    }
}
