package com.geng.mamba.game

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import android.widget.RelativeLayout
import com.geng.mamba.R
import com.geng.mamba.helper.Globals
import com.geng.mamba.helper.Masterdata
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class TrapType {
    STICKY,
    CUTTER,
    RESET
}

data class GameTrap(
    val id: Long,
    val type: TrapType,
    val center: Point,
    val radius: Float,
    val warningStartedAtMillis: Long,
    val appearedAtMillis: Long,
    val expiresAtMillis: Long
) {
    fun isWarning(nowMillis: Long): Boolean = nowMillis in warningStartedAtMillis until appearedAtMillis
    fun isActive(nowMillis: Long): Boolean = nowMillis in appearedAtMillis..expiresAtMillis
    fun isVisible(nowMillis: Long): Boolean = nowMillis in warningStartedAtMillis..expiresAtMillis
    fun isExpired(nowMillis: Long): Boolean = nowMillis > expiresAtMillis
}

/**
 * Verwaltet die zufaellig erscheinenden Fallen im Spielfeld und loest ihre Effekte aus.
 */
class TrapController(
    private val activity: Activity,
    private val mamba: Mamba,
    private val spider: Spider,
    private val isGameActive: () -> Boolean,
    private val isGamePaused: () -> Boolean
) {
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val random = Random(System.currentTimeMillis())
    private val trapLock = Any()
    private val traps = mutableListOf<GameTrap>()
    private var overlay: TrapOverlayView? = null
    private var nextTrapId: Long = 1L
    private var started = false
    private var lastTrapCenter: Point? = null

    private val warningMillis = 1_200L
    private val activeMillis = 10_000L
    private val firstSpawnDelayMillis = 2_800L
    private val nextTrapDelayMinMillis = 3_000L
    private val nextTrapDelayMaxExclusiveMillis = 7_001L

    private val hideExpiredRunnable = object : Runnable {
        override fun run() {
            if (!started) {
                return
            }
            removeExpiredTraps()
        }
    }

    private val spawnRunnable = object : Runnable {
        override fun run() {
            if (!started) {
                return
            }
            removeExpiredTraps()
            if (!Globals.trapsEnabled) {
                clearTraps()
                return
            }
            if (isGameActive() && !isGamePaused()) {
                val spawned = maybeSpawnTrap()
                scheduleNextSpawn(if (spawned) warningMillis + activeMillis + randomNextTrapDelay() else 500L)
            } else {
                scheduleNextSpawn(500L)
            }
        }
    }

    fun start() {
        if (!Globals.trapsEnabled) {
            stop()
            return
        }
        if (started) {
            return
        }
        started = true
        ensureOverlay()
        handler.postDelayed(spawnRunnable, firstSpawnDelayMillis)
    }

    fun stop() {
        started = false
        handler.removeCallbacks(spawnRunnable)
        handler.removeCallbacks(hideExpiredRunnable)
        synchronized(trapLock) {
            traps.clear()
        }
        activity.runOnUiThread {
            overlay?.let { view ->
                (view.parent as? RelativeLayout)?.removeView(view)
            }
            overlay = null
        }
    }

    fun clearTraps() {
        synchronized(trapLock) {
            traps.clear()
        }
        invalidateOverlay()
    }

    /**
     * Gibt true zurueck, wenn die Spinne durch eine Falle versetzt wurde und weitere Checks warten sollen.
     */
    fun handleSpiderMovement(previousPosition: Point, currentPosition: Point): Boolean {
        if (!Globals.trapsEnabled) {
            clearTraps()
            return false
        }
        if (!started || !isGameActive() || isGamePaused()) {
            return false
        }
        val now = System.currentTimeMillis()
        val hitTrap = synchronized(trapLock) {
            val trap = traps.firstOrNull { trap ->
                trap.isActive(now) && movementTouchesTrap(previousPosition, currentPosition, trap)
            }
            if (trap != null) {
                traps.removeAll { it.id == trap.id }
            }
            trap
        } ?: return false

        invalidateOverlay()
        handler.removeCallbacks(hideExpiredRunnable)
        handler.removeCallbacks(spawnRunnable)
        scheduleNextSpawn(randomNextTrapDelay())
        return applyTrap(hitTrap.type)
    }

    fun handleMambaMovement(previousPosition: Point, currentPosition: Point) {
        if (!Globals.trapsEnabled) {
            clearTraps()
            return
        }
        if (!started || !isGameActive() || isGamePaused()) {
            return
        }
        val now = System.currentTimeMillis()
        val hitTrap = synchronized(trapLock) {
            val trap = traps.firstOrNull { trap ->
                trap.isActive(now) && movementTouchesTrap(
                    previousPosition,
                    currentPosition,
                    trap,
                    GameVisualTuning.mambaSizePx() * 0.52f
                )
            }
            if (trap != null) {
                traps.removeAll { it.id == trap.id }
            }
            trap
        } ?: return

        invalidateOverlay()
        handler.removeCallbacks(hideExpiredRunnable)
        handler.removeCallbacks(spawnRunnable)
        scheduleNextSpawn(randomNextTrapDelay())
    }

    fun isPointNearVisibleTrap(point: Point, padding: Float): Boolean {
        val now = System.currentTimeMillis()
        synchronized(trapLock) {
            return traps.any { trap ->
                trap.isVisible(now) && point.distanceTo(trap.center) <= (trap.radius + padding).toDouble()
            }
        }
    }

    private fun maybeSpawnTrap(): Boolean {
        if (!Globals.trapsEnabled) {
            clearTraps()
            return false
        }
        val now = System.currentTimeMillis()
        synchronized(trapLock) {
            traps.removeAll { it.isExpired(now) }
            if (traps.any { it.isVisible(now) }) {
                invalidateOverlay()
                return false
            }
        }

        val trap = createTrap() ?: run {
            invalidateOverlay()
            return false
        }
        synchronized(trapLock) {
            traps.clear()
            traps.add(trap)
            lastTrapCenter = trap.center.deepCopy()
        }
        ensureOverlay()
        invalidateOverlay()
        handler.removeCallbacks(hideExpiredRunnable)
        handler.postDelayed(hideExpiredRunnable, warningMillis + activeMillis)
        return true
    }

    private fun createTrap(): GameTrap? {
        val radius = trapRadiusPx()
        val minX = Masterdata.minimalX + radius.roundToInt()
        val maxX = Masterdata.maximalX - radius.roundToInt()
        val minY = Masterdata.minimalY + radius.roundToInt()
        val maxY = Masterdata.maximalY - radius.roundToInt()
        if (minX >= maxX || minY >= maxY) {
            return null
        }

        repeat(80) {
            val candidate = Point(
                random.nextInt(minX, maxX + 1),
                random.nextInt(minY, maxY + 1)
            )
            if (!isGoodTrapPosition(candidate, radius)) {
                return@repeat
            }
            val now = System.currentTimeMillis()
            return GameTrap(
                id = nextTrapId++,
                type = randomTrapType(),
                center = candidate,
                radius = radius,
                warningStartedAtMillis = now,
                appearedAtMillis = now + warningMillis,
                expiresAtMillis = now + warningMillis + activeMillis
            )
        }
        return null
    }

    private fun isGoodTrapPosition(candidate: Point, radius: Float): Boolean {
        if (!Masterdata.isPointInsidePlayableArea(candidate)) {
            return false
        }
        if (Masterdata.isPointInsideSpiderOccupiedRegion(candidate)) {
            return false
        }
        if (isTrapTooCloseToSpiderLines(candidate, radius)) {
            return false
        }
        if (Masterdata.isPointOnPlayableBoundary(candidate, radius.toDouble() * 1.15)) {
            return false
        }
        if (candidate.distanceTo(Masterdata.spiderPosition) < radius * 4.3) {
            return false
        }
        if (mamba.distanceToBody(candidate) < radius * 4.0) {
            return false
        }
        if (lastTrapCenter?.let { candidate.distanceTo(it) < radius * 3.1 } == true) {
            return false
        }
        val overlapsExistingTrap = synchronized(trapLock) {
            traps.any { trap -> candidate.distanceTo(trap.center) < radius * 2.8 }
        }
        return !overlapsExistingTrap
    }

    private fun isTrapTooCloseToSpiderLines(candidate: Point, radius: Float): Boolean {
        val linePadding = radius * 1.15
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

    private fun randomTrapType(): TrapType {
        val types = listOf(TrapType.STICKY, TrapType.CUTTER, TrapType.RESET)
        return types[random.nextInt(types.size)]
    }

    private fun randomNextTrapDelay(): Long {
        return random.nextLong(nextTrapDelayMinMillis, nextTrapDelayMaxExclusiveMillis)
    }

    private fun scheduleNextSpawn(delayMillis: Long) {
        if (!started || !Globals.trapsEnabled) {
            return
        }
        handler.postDelayed(spawnRunnable, delayMillis)
    }

    private fun removeExpiredTraps() {
        val now = System.currentTimeMillis()
        var changed = false
        synchronized(trapLock) {
            changed = traps.removeAll { it.isExpired(now) }
        }
        if (changed) {
            invalidateOverlay()
        }
    }

    private fun applyTrap(type: TrapType): Boolean {
        return when (type) {
            TrapType.STICKY -> {
                showHitFeedback(activity, R.string.feedback_trap_sticky, R.color.mamba_yellow)
                spider.applyStickyTrap(2_600L)
                false
            }
            TrapType.CUTTER -> {
                showHitFeedback(activity, R.string.feedback_trap_cutter, R.color.mamba_pink)
                cutCurrentSpiderLine()
                false
            }
            TrapType.RESET -> {
                showHitFeedback(activity, R.string.feedback_trap_reset, R.color.mamba_blue)
                cutCurrentSpiderLine()
                spider.respawnOnRandomBorder()
                true
            }
        }
    }

    private fun cutCurrentSpiderLine() {
        Masterdata.cutSpiderWayLine()
        activity.runOnUiThread {
            Masterdata.spiderWayLine?.setPoints(emptyList())
            Masterdata.spiderWayLine?.invalidate()
        }
    }

    private fun movementTouchesTrap(
        previousPosition: Point,
        currentPosition: Point,
        trap: GameTrap,
        touchRadius: Float = GameVisualTuning.spiderSizePx() * 0.38f
    ): Boolean {
        val distance = distancePointToSegment(
            trap.center.x.toDouble(),
            trap.center.y.toDouble(),
            previousPosition.x.toDouble(),
            previousPosition.y.toDouble(),
            currentPosition.x.toDouble(),
            currentPosition.y.toDouble()
        )
        return distance <= trap.radius + touchRadius
    }

    private fun distancePointToSegment(
        px: Double,
        py: Double,
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double
    ): Double {
        val abx = bx - ax
        val aby = by - ay
        if (abx == 0.0 && aby == 0.0) {
            return hypot(px - ax, py - ay)
        }
        val t = (((px - ax) * abx + (py - ay) * aby) / (abx * abx + aby * aby)).coerceIn(0.0, 1.0)
        val closestX = ax + abx * t
        val closestY = ay + aby * t
        return hypot(px - closestX, py - closestY)
    }

    private fun trapRadiusPx(): Float {
        val shortSide = min(
            (Masterdata.maximalX - Masterdata.minimalX).toFloat(),
            (Masterdata.maximalY - Masterdata.minimalY).toFloat()
        ).coerceAtLeast(1f)
        return (shortSide * 0.052f).coerceIn(
            GameVisualTuning.spiderSizePx() * 1.65f,
            GameVisualTuning.spiderSizePx() * 3.2f
        )
    }

    private fun ensureOverlay() {
        activity.runOnUiThread {
            if (overlay != null) {
                return@runOnUiThread
            }
            val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view) ?: return@runOnUiThread
            overlay = TrapOverlayView(activity) { trapsSnapshot() }.apply {
                elevation = 62f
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

    private fun trapsSnapshot(): List<GameTrap> {
        synchronized(trapLock) {
            return traps.toList()
        }
    }
}

class TrapOverlayView(
    context: Context,
    private val trapsProvider: () -> List<GameTrap>
) : View(context) {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(32, 32, 32)
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }

    private val ink = Color.rgb(32, 32, 32)
    private val sticky = Color.rgb(255, 214, 92)
    private val cutter = Color.rgb(243, 94, 156)
    private val reset = Color.rgb(86, 177, 245)
    private val warning = Color.rgb(255, 178, 59)
    private val iconFill = Color.rgb(255, 255, 246)
    private val snailShell = Color.rgb(255, 238, 166)
    private val snailCheek = Color.rgb(255, 187, 199)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = System.currentTimeMillis()
        var hasAnimatedTrap = false
        trapsProvider().forEach { trap ->
            if (trap.isWarning(now)) {
                drawWarning(canvas, trap, now)
                hasAnimatedTrap = true
            } else if (trap.isActive(now)) {
                when (trap.type) {
                    TrapType.STICKY -> drawSticky(canvas, trap)
                    TrapType.CUTTER -> drawCutter(canvas, trap)
                    TrapType.RESET -> {
                        drawReset(canvas, trap, now)
                        hasAnimatedTrap = true
                    }
                }
            }
        }
        if (hasAnimatedTrap) {
            postInvalidateOnAnimation()
        }
    }

    private fun drawWarning(canvas: Canvas, trap: GameTrap, now: Long) {
        val cx = trap.center.x.toFloat()
        val cy = trap.center.y.toFloat()
        val phase = ((now - trap.warningStartedAtMillis).coerceAtLeast(0L) % 620L).toFloat() / 620f
        val pulseRadius = trap.radius * (0.70f + phase * 0.28f)

        fillPaint.color = warning
        fillPaint.alpha = 62
        canvas.drawCircle(cx, cy, trap.radius * 1.25f, fillPaint)
        strokePaint.pathEffect = null
        strokePaint.color = warning
        strokePaint.alpha = 230
        strokePaint.strokeWidth = (trap.radius * 0.10f).coerceAtLeast(4f)
        canvas.drawCircle(cx, cy, pulseRadius, strokePaint)

        fillPaint.color = iconFill
        fillPaint.alpha = 220
        canvas.drawCircle(cx, cy, trap.radius * 0.48f, fillPaint)
        strokePaint.color = ink
        strokePaint.alpha = 230
        strokePaint.strokeWidth = (trap.radius * 0.07f).coerceAtLeast(3f)
        canvas.drawCircle(cx, cy, trap.radius * 0.48f, strokePaint)
        drawText(canvas, "!", cx, cy, trap.radius * 0.78f, ink)
    }

    private fun drawTrapBase(canvas: Canvas, trap: GameTrap, color: Int, alpha: Int = 178) {
        val cx = trap.center.x.toFloat()
        val cy = trap.center.y.toFloat()
        fillPaint.color = color
        fillPaint.alpha = alpha
        canvas.drawCircle(cx, cy, trap.radius * 0.90f, fillPaint)
        strokePaint.pathEffect = null
        strokePaint.color = ink
        strokePaint.alpha = 235
        strokePaint.strokeWidth = (trap.radius * 0.09f).coerceAtLeast(3f)
        canvas.drawCircle(cx, cy, trap.radius * 0.90f, strokePaint)
    }

    private fun drawSticky(canvas: Canvas, trap: GameTrap) {
        val cx = trap.center.x.toFloat()
        val cy = trap.center.y.toFloat()
        drawTrapBase(canvas, trap, sticky, 190)
        drawSnailIcon(canvas, cx, cy, trap.radius)
    }

    private fun drawSnailIcon(canvas: Canvas, centerX: Float, centerY: Float, radius: Float) {
        strokePaint.pathEffect = null
        strokePaint.color = ink
        strokePaint.alpha = 245
        strokePaint.strokeWidth = (radius * 0.075f).coerceAtLeast(3f)
        fillPaint.color = iconFill
        fillPaint.alpha = 245

        val body = Path().apply {
            moveTo(centerX - radius * 0.62f, centerY + radius * 0.34f)
            cubicTo(centerX - radius * 0.42f, centerY + radius * 0.10f, centerX - radius * 0.04f, centerY + radius * 0.16f, centerX + radius * 0.15f, centerY + radius * 0.34f)
            cubicTo(centerX + radius * 0.34f, centerY + radius * 0.52f, centerX + radius * 0.67f, centerY + radius * 0.45f, centerX + radius * 0.72f, centerY + radius * 0.24f)
            cubicTo(centerX + radius * 0.48f, centerY + radius * 0.33f, centerX + radius * 0.20f, centerY + radius * 0.33f, centerX - radius * 0.50f, centerY + radius * 0.50f)
            close()
        }
        canvas.drawPath(body, fillPaint)
        canvas.drawPath(body, strokePaint)

        canvas.drawLine(centerX + radius * 0.47f, centerY + radius * 0.11f, centerX + radius * 0.61f, centerY - radius * 0.16f, strokePaint)
        canvas.drawLine(centerX + radius * 0.59f, centerY + radius * 0.14f, centerX + radius * 0.80f, centerY - radius * 0.06f, strokePaint)
        canvas.drawCircle(centerX + radius * 0.63f, centerY - radius * 0.18f, radius * 0.045f, fillPaint)
        canvas.drawCircle(centerX + radius * 0.82f, centerY - radius * 0.08f, radius * 0.045f, fillPaint)
        canvas.drawCircle(centerX + radius * 0.63f, centerY - radius * 0.18f, radius * 0.045f, strokePaint)
        canvas.drawCircle(centerX + radius * 0.82f, centerY - radius * 0.08f, radius * 0.045f, strokePaint)
        fillPaint.color = ink
        fillPaint.alpha = 245
        canvas.drawCircle(centerX + radius * 0.64f, centerY - radius * 0.18f, radius * 0.016f, fillPaint)
        canvas.drawCircle(centerX + radius * 0.83f, centerY - radius * 0.08f, radius * 0.016f, fillPaint)
        fillPaint.color = snailCheek
        fillPaint.alpha = 210
        canvas.drawCircle(centerX + radius * 0.51f, centerY + radius * 0.14f, radius * 0.055f, fillPaint)

        fillPaint.color = snailShell
        fillPaint.alpha = 250
        canvas.drawCircle(centerX - radius * 0.18f, centerY - radius * 0.08f, radius * 0.42f, fillPaint)
        canvas.drawCircle(centerX - radius * 0.18f, centerY - radius * 0.08f, radius * 0.42f, strokePaint)
        fillPaint.color = Color.WHITE
        fillPaint.alpha = 95
        canvas.drawCircle(centerX - radius * 0.30f, centerY - radius * 0.23f, radius * 0.13f, fillPaint)
        val spiral = Path().apply {
            for (index in 0..38) {
                val t = index / 38f
                val angle = t.toDouble() * 4.6 * PI
                val spiralRadius = radius * (0.05f + 0.29f * t)
                val x = centerX - radius * 0.18f + cos(angle).toFloat() * spiralRadius
                val y = centerY - radius * 0.08f + sin(angle).toFloat() * spiralRadius
                if (index == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        canvas.drawPath(spiral, strokePaint)
    }

    private fun drawCutter(canvas: Canvas, trap: GameTrap) {
        val cx = trap.center.x.toFloat()
        val cy = trap.center.y.toFloat()
        drawTrapBase(canvas, trap, cutter, 180)
        drawScissorsIcon(canvas, cx, cy, trap.radius)
    }

    private fun drawScissorsIcon(canvas: Canvas, centerX: Float, centerY: Float, radius: Float) {
        strokePaint.pathEffect = null
        strokePaint.color = ink
        strokePaint.alpha = 245
        strokePaint.strokeWidth = (radius * 0.085f).coerceAtLeast(3f)
        fillPaint.color = iconFill
        fillPaint.alpha = 245

        val leftHandleX = centerX - radius * 0.32f
        val rightHandleX = centerX + radius * 0.32f
        val handleY = centerY + radius * 0.35f
        val handleRadius = radius * 0.16f
        canvas.drawCircle(leftHandleX, handleY, handleRadius, fillPaint)
        canvas.drawCircle(rightHandleX, handleY, handleRadius, fillPaint)
        canvas.drawCircle(leftHandleX, handleY, handleRadius, strokePaint)
        canvas.drawCircle(rightHandleX, handleY, handleRadius, strokePaint)
        fillPaint.color = cutter
        fillPaint.alpha = 245
        canvas.drawCircle(leftHandleX, handleY, handleRadius * 0.56f, fillPaint)
        canvas.drawCircle(rightHandleX, handleY, handleRadius * 0.56f, fillPaint)
        fillPaint.color = iconFill
        fillPaint.alpha = 245

        canvas.drawLine(leftHandleX + handleRadius * 0.45f, handleY - handleRadius * 0.45f, centerX, centerY + radius * 0.04f, strokePaint)
        canvas.drawLine(rightHandleX - handleRadius * 0.45f, handleY - handleRadius * 0.45f, centerX, centerY + radius * 0.04f, strokePaint)
        canvas.drawLine(centerX, centerY + radius * 0.04f, centerX - radius * 0.44f, centerY - radius * 0.44f, strokePaint)
        canvas.drawLine(centerX, centerY + radius * 0.04f, centerX + radius * 0.44f, centerY - radius * 0.44f, strokePaint)
        canvas.drawCircle(centerX, centerY + radius * 0.04f, radius * 0.07f, fillPaint)
        canvas.drawCircle(centerX, centerY + radius * 0.04f, radius * 0.07f, strokePaint)
    }

    private fun drawReset(canvas: Canvas, trap: GameTrap, now: Long) {
        val cx = trap.center.x.toFloat()
        val cy = trap.center.y.toFloat()
        drawTrapBase(canvas, trap, reset, 170)

        val phase = (now % 1_000L).toFloat() / 1_000f
        val spiral = Path()
        val turns = 1.65f
        for (index in 0..48) {
            val t = index / 48f
            val angle = (turns * 2.0 * PI * t.toDouble()) + phase.toDouble() * 2.0 * PI
            val radius = trap.radius * 0.16f + trap.radius * 0.52f * t
            val x = cx + cos(angle).toFloat() * radius
            val y = cy + sin(angle).toFloat() * radius
            if (index == 0) spiral.moveTo(x, y) else spiral.lineTo(x, y)
        }
        strokePaint.color = iconFill
        strokePaint.alpha = 165
        strokePaint.strokeWidth = (trap.radius * 0.10f).coerceAtLeast(4f)
        canvas.drawPath(spiral, strokePaint)

        drawText(canvas, "?", cx, cy, trap.radius * 0.88f, ink)
    }

    private fun drawText(canvas: Canvas, text: String, centerX: Float, centerY: Float, textSize: Float, color: Int) {
        textPaint.color = color
        textPaint.alpha = 235
        textPaint.textSize = textSize
        val baseline = centerY - (textPaint.fontMetrics.ascent + textPaint.fontMetrics.descent) / 2f
        canvas.drawText(text, centerX, baseline, textPaint)
    }
}
