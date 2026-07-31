package com.geng.mamba.game

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.SparseLongArray
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.RelativeLayout
import android.widget.TextView
import com.geng.mamba.R
import java.text.NumberFormat
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class NetClosureVisualAnchor(
    val center: Point,
    val widthPx: Int,
    val heightPx: Int
)

data class NetClosureCelebration(
    val center: Point,
    val capturedAreaPercent: Double,
    val awardedPoints: Int,
    val comboCount: Int,
    val missionCompleted: Boolean,
    val huntStarted: Boolean,
    val capturedWidthPx: Int = 0,
    val capturedHeightPx: Int = 0,
    val rewardLabel: String? = null,
    val rewardLabelColor: Int = Color.TRANSPARENT
)

/**
 * Owns purely visual feedback. Game state is committed before an event reaches this controller;
 * failures, dropped events, disabled animations, or a detached View can therefore never affect
 * movement, collision handling, points, or net completion.
 */
internal class GameFeelController(
    private val activity: Activity,
    private val isGameActive: () -> Boolean,
    private val isGamePaused: () -> Boolean
) {
    private val areaNumberFormat = NumberFormat.getNumberInstance().apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 1
    }
    private val lifecycleGeneration = AtomicLong(0L)
    private val hudAnimationGenerations = SparseLongArray()
    private var overlay: GameFeelOverlayView? = null
    private var nextEffectId = 1L
    private var stageAnimationGeneration = 0L

    /** Attaches the empty overlay before movement starts, avoiding layout work on first capture. */
    fun prepare() {
        val requestedGeneration = lifecycleGeneration.get()
        activity.runOnUiThread {
            if (requestedGeneration == lifecycleGeneration.get() && isGameActive()) {
                ensureOverlay()
            }
        }
    }

    fun celebrateNetClosure(result: NetClosureCelebration) {
        if (
            result.awardedPoints <= 0 ||
            !result.capturedAreaPercent.isFinite() ||
            result.capturedAreaPercent <= 0.0 ||
            !isGameActive() ||
            isGamePaused()
        ) {
            return
        }
        val occurredAtMillis = SystemClock.elapsedRealtime()
        val snapshot = result.copy(center = result.center.deepCopy())
        val requestedGeneration = lifecycleGeneration.get()
        activity.runOnUiThread {
            if (
                requestedGeneration != lifecycleGeneration.get() ||
                !isGameActive() ||
                isGamePaused()
            ) {
                return@runOnUiThread
            }
            val view = ensureOverlay() ?: return@runOnUiThread
            val kind = if (snapshot.comboCount > 1) EffectKind.COMBO else EffectKind.NET_CLOSED
            val profile = GameFeelRules.profileFor(
                GameFeelEvent(
                    kind = kind,
                    capturedAreaPercent = snapshot.capturedAreaPercent,
                    comboCount = snapshot.comboCount
                ),
                reducedMotion = shouldReduceGameMotion(activity)
            )
            val totalDurationMillis = GameFeelRules.totalDurationFor(
                profile,
                hasRewardLabel = !snapshot.rewardLabel.isNullOrBlank()
            )
            val areaLabel = "+${areaNumberFormat.format(snapshot.capturedAreaPercent)} %"
            val label = if (snapshot.comboCount > 1) {
                "x${snapshot.comboCount}  $areaLabel"
            } else {
                areaLabel
            }
            val accepted = view.enqueue(
                RenderGameFeelEffect(
                    timed = TimedEffect(
                        id = takeNextEffectId(),
                        startedAtMillis = occurredAtMillis,
                        durationMillis = totalDurationMillis,
                        priority = profile.priority
                    ),
                    kind = kind,
                    profile = profile,
                    centerX = snapshot.center.x.toFloat(),
                    centerY = snapshot.center.y.toFloat(),
                    label = label,
                    capturedAreaPercent = snapshot.capturedAreaPercent,
                    capturedWidthPx = snapshot.capturedWidthPx,
                    capturedHeightPx = snapshot.capturedHeightPx,
                    rewardLabel = snapshot.rewardLabel,
                    rewardLabelColor = snapshot.rewardLabelColor
                )
            )
            if (accepted) {
                punchHud(profile, snapshot.missionCompleted)
            }
        }
    }

    /** A global camera punch is safe only after handleOccupied has stopped both actors. */
    fun celebrateStageCompleted() {
        if (!isGameActive()) {
            return
        }
        val occurredAtMillis = SystemClock.elapsedRealtime()
        val requestedGeneration = lifecycleGeneration.get()
        activity.runOnUiThread {
            if (requestedGeneration != lifecycleGeneration.get() || !isGameActive()) {
                return@runOnUiThread
            }
            val view = ensureOverlay() ?: return@runOnUiThread
            val profile = GameFeelRules.profileFor(
                GameFeelEvent(kind = EffectKind.STAGE_COMPLETED),
                reducedMotion = shouldReduceGameMotion(activity)
            )
            view.clear()
            resetHudViews()
            val accepted = view.enqueue(
                RenderGameFeelEffect(
                    timed = TimedEffect(
                        id = takeNextEffectId(),
                        startedAtMillis = occurredAtMillis,
                        durationMillis = profile.durationMillis,
                        priority = profile.priority
                    ),
                    kind = EffectKind.STAGE_COMPLETED,
                    profile = profile,
                    centerX = Float.NaN,
                    centerY = Float.NaN,
                    label = ""
                )
            )
            if (accepted && profile.punchScale > 1f) {
                punchStoppedBoard(profile)
            }
        }
    }

    /** Pause/life reset discards short feedback instead of resuming stale timelines. */
    fun clearTransient() {
        lifecycleGeneration.incrementAndGet()
        activity.runOnUiThread {
            overlay?.clear()
            resetAnimatedViews()
        }
    }

    fun release() {
        lifecycleGeneration.incrementAndGet()
        activity.runOnUiThread {
            overlay?.let { view ->
                (view.parent as? ViewGroup)?.removeView(view)
            }
            overlay = null
            resetAnimatedViews()
        }
    }

    private fun ensureOverlay(): GameFeelOverlayView? {
        overlay?.takeIf { it.parent != null }?.let { return it }
        overlay = null
        val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view) ?: return null
        return GameFeelOverlayView(activity).apply {
            elevation = 70f
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            layout.addView(
                this,
                RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.MATCH_PARENT,
                    RelativeLayout.LayoutParams.MATCH_PARENT
                )
            )
            this@GameFeelController.overlay = this
        }
    }

    private fun punchHud(profile: GameFeelProfile, missionCompleted: Boolean) {
        if (profile.punchScale <= 1f) {
            return
        }
        val hudScale = (1f + (profile.punchScale - 1f) * 3f).coerceAtMost(1.08f)
        punchView(activity.findViewById(R.id.text_occupied_area_percentage), hudScale)
        punchView(activity.findViewById(R.id.text_points), hudScale)
        if (missionCompleted) {
            punchView(
                activity.findViewById(R.id.text_mission),
                (hudScale + 0.02f).coerceAtMost(1.10f)
            )
        }
    }

    private fun punchView(view: TextView?, requestedScale: Float) {
        view ?: return
        val animationGeneration = nextHudGeneration(view.id)
        view.animate().cancel()
        val currentScale = maxOf(view.scaleX, view.scaleY).coerceIn(1f, 1.10f)
        val targetScale = maxOf(currentScale, requestedScale)
        view.animate()
            .scaleX(targetScale)
            .scaleY(targetScale)
            .setDuration(70L)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                if (hudAnimationGenerations.get(view.id) != animationGeneration) {
                    return@withEndAction
                }
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(130L)
                    .setInterpolator(DecelerateInterpolator())
                    .withEndAction {
                        if (hudAnimationGenerations.get(view.id) == animationGeneration) {
                            view.scaleX = 1f
                            view.scaleY = 1f
                        }
                    }
                    .start()
            }
            .start()
    }

    private fun punchStoppedBoard(profile: GameFeelProfile) {
        val board = activity.findViewById<View>(R.id.layout_game_main_view) ?: return
        val animationGeneration = ++stageAnimationGeneration
        board.animate().cancel()
        board.pivotX = board.width * 0.5f
        board.pivotY = board.height * 0.5f
        board.scaleX = 1f
        board.scaleY = 1f
        board.animate()
            .scaleX(profile.punchScale)
            .scaleY(profile.punchScale)
            .setDuration(85L)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                if (animationGeneration != stageAnimationGeneration) {
                    return@withEndAction
                }
                board.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(195L)
                    .setInterpolator(DecelerateInterpolator())
                    .start()
            }
            .start()
    }

    private fun nextHudGeneration(viewId: Int): Long {
        val next = hudAnimationGenerations.get(viewId, 0L) + 1L
        hudAnimationGenerations.put(viewId, next)
        return next
    }

    private fun resetHudViews() {
        intArrayOf(
            R.id.text_occupied_area_percentage,
            R.id.text_points,
            R.id.text_mission
        ).forEach { id ->
            val view = activity.findViewById<View>(id) ?: return@forEach
            nextHudGeneration(id)
            view.animate().cancel()
            view.scaleX = 1f
            view.scaleY = 1f
        }
    }

    private fun resetAnimatedViews() {
        resetHudViews()
        stageAnimationGeneration += 1L
        activity.findViewById<View>(R.id.layout_game_main_view)?.let { board ->
            board.animate().cancel()
            board.scaleX = 1f
            board.scaleY = 1f
        }
    }

    private fun takeNextEffectId(): Long {
        val id = nextEffectId
        nextEffectId = if (nextEffectId == Long.MAX_VALUE) 1L else nextEffectId + 1L
        return id
    }
}

internal fun shouldReduceGameMotion(activity: Activity): Boolean {
    val animatorsEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        ValueAnimator.areAnimatorsEnabled()
    } else {
        try {
            Settings.Global.getFloat(
                activity.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        } catch (_: Exception) {
            true
        }
    }
    val powerManager = activity.getSystemService(Context.POWER_SERVICE) as? PowerManager
    return !animatorsEnabled || powerManager?.isPowerSaveMode == true
}

private data class RenderGameFeelEffect(
    val timed: TimedEffect,
    val kind: EffectKind,
    val profile: GameFeelProfile,
    val centerX: Float,
    val centerY: Float,
    val label: String,
    val capturedAreaPercent: Double = 0.0,
    val capturedWidthPx: Int = 0,
    val capturedHeightPx: Int = 0,
    val rewardLabel: String? = null,
    val rewardLabelColor: Int = Color.TRANSPARENT
)

/**
 * One lightweight Canvas overlay. It schedules frames only while at least one effect is alive,
 * allocates nothing inside onDraw, and caps simultaneous work through BoundedEffectQueue.
 */
private class GameFeelOverlayView(context: Context) : View(context) {
    private val activeEffects = ArrayList<RenderGameFeelEffect>(GameFeelRules.MAX_ACTIVE_EFFECTS)
    private val effectQueue = BoundedEffectQueue()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val fontMetrics = Paint.FontMetrics()
    private val sparkleUnitX = FloatArray(GameFeelRules.MAX_TOTAL_SPARKLES) { index ->
        cos(index * GOLDEN_ANGLE.toDouble()).toFloat()
    }
    private val sparkleUnitY = FloatArray(GameFeelRules.MAX_TOTAL_SPARKLES) { index ->
        sin(index * GOLDEN_ANGLE.toDouble()).toFloat()
    }
    private val density = resources.displayMetrics.density
    private var drewVisibleLabelThisFrame = false

    fun enqueue(effect: RenderGameFeelEffect): Boolean {
        val now = SystemClock.elapsedRealtime()
        prune(now)
        if (effect.timed.isExpiredAt(now) || !effectQueue.offer(effect.timed)) {
            return false
        }
        val acceptedEffects = effectQueue.snapshot()
        var index = activeEffects.lastIndex
        while (index >= 0) {
            val id = activeEffects[index].timed.id
            if (acceptedEffects.none { it.id == id }) {
                activeEffects.removeAt(index)
            }
            index -= 1
        }
        val usedSparkles = activeEffects.sumOf { it.profile.sparkleCount }
        activeEffects.add(
            effect.copy(
                profile = effect.profile.copy(
                    sparkleCount = GameFeelRules.allowedSparkles(
                        activeSparkles = usedSparkles,
                        requestedSparkles = effect.profile.sparkleCount
                    )
                )
            )
        )
        postInvalidateOnAnimation()
        return true
    }

    fun clear() {
        effectQueue.clear()
        activeEffects.clear()
        invalidate()
    }

    override fun onDetachedFromWindow() {
        clear()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (activeEffects.isEmpty() || width <= 0 || height <= 0) {
            return
        }
        val now = SystemClock.elapsedRealtime()
        prune(now)
        if (activeEffects.isEmpty()) {
            return
        }

        drewVisibleLabelThisFrame = false
        var drawIndex = 0
        while (drawIndex < activeEffects.size) {
            drawEffect(canvas, activeEffects[drawIndex], now)
            drawIndex += 1
        }
        scheduleNextFrame()
    }

    private fun prune(now: Long) {
        effectQueue.pruneExpired(now)
        var index = activeEffects.lastIndex
        while (index >= 0) {
            val timed = activeEffects[index].timed
            if (timed.isExpiredAt(now)) {
                activeEffects.removeAt(index)
            }
            index -= 1
        }
    }

    private fun drawEffect(canvas: Canvas, effect: RenderGameFeelEffect, now: Long) {
        val elapsed = (now - effect.timed.startedAtMillis).coerceAtLeast(0L)
        val motionDuration = effect.profile.durationMillis.coerceAtLeast(1L)
        val totalDuration = effect.timed.durationMillis.coerceAtLeast(motionDuration)
        val delay = effect.profile.revealDelayMillis.coerceIn(0L, motionDuration - 1L)
        val centerX = if (effect.centerX.isFinite()) {
            effect.centerX.coerceIn(0f, width.toFloat())
        } else {
            width * 0.5f
        }
        val centerY = if (effect.centerY.isFinite()) {
            effect.centerY.coerceIn(0f, height.toFloat())
        } else {
            height * 0.5f
        }

        if (effect.kind == EffectKind.STAGE_COMPLETED) {
            drawStageEffect(canvas, effect, centerX, centerY, elapsed, totalDuration, delay)
            return
        }

        val smallerSide = min(width, height).toFloat()
        val areaStrength = (effect.capturedAreaPercent / 12.0).coerceIn(0.0, 1.0).toFloat()
        val boundsStrength = (
            maxOf(effect.capturedWidthPx, effect.capturedHeightPx).toFloat() / smallerSide
        ).coerceIn(0f, 1f)
        val localRadius = smallerSide * (0.085f + areaStrength * 0.075f + boundsStrength * 0.04f)
        if (elapsed < delay && delay > 0L) {
            val anticipation = elapsed.toFloat() / delay.toFloat()
            drawAnticipation(canvas, effect, centerX, centerY, localRadius, anticipation)
        } else {
            val motionProgress = (
                (elapsed - delay).toFloat() / (motionDuration - delay).toFloat()
            ).coerceIn(0f, 1f)
            val labelProgress = (
                (elapsed - delay).toFloat() / (totalDuration - delay).toFloat()
            ).coerceIn(0f, 1f)
            drawImpact(
                canvas,
                effect,
                centerX,
                centerY,
                localRadius,
                motionProgress,
                labelProgress
            )
        }
    }

    private fun drawAnticipation(
        canvas: Canvas,
        effect: RenderGameFeelEffect,
        centerX: Float,
        centerY: Float,
        radius: Float,
        progress: Float
    ) {
        val color = colorFor(effect.kind)
        val contractingRadius = radius * (0.58f - progress * 0.16f)
        fillPaint.color = color
        fillPaint.alpha = (22 + progress * 38f).roundToInt()
        canvas.drawCircle(centerX, centerY, contractingRadius, fillPaint)
        strokePaint.color = Color.WHITE
        strokePaint.alpha = (50 + progress * 80f).roundToInt()
        strokePaint.strokeWidth = 2f * density
        canvas.drawCircle(centerX, centerY, contractingRadius * 0.72f, strokePaint)
    }

    private fun drawImpact(
        canvas: Canvas,
        effect: RenderGameFeelEffect,
        centerX: Float,
        centerY: Float,
        radius: Float,
        motionProgress: Float,
        labelProgress: Float
    ) {
        val color = colorFor(effect.kind)
        val eased = easeOutCubic(motionProgress)
        val flash = (1f - motionProgress / 0.24f).coerceIn(0f, 1f)
        if (effect.profile.reducedMotion) {
            fillPaint.color = color
            fillPaint.alpha = (42f * (1f - motionProgress)).roundToInt()
            canvas.drawCircle(centerX, centerY, radius * 0.72f, fillPaint)
            strokePaint.color = color
            strokePaint.alpha = (150f * (1f - motionProgress)).roundToInt()
            strokePaint.strokeWidth = 2.2f * density
            canvas.drawCircle(centerX, centerY, radius * 0.72f, strokePaint)
            drawCelebrationLabels(canvas, effect, centerX, centerY, radius, labelProgress, color)
            return
        }

        fillPaint.color = color
        fillPaint.alpha = (effect.profile.flashAlpha * flash * 0.55f).roundToInt()
        canvas.drawCircle(centerX, centerY, radius * (0.42f + eased * 0.72f), fillPaint)
        fillPaint.color = Color.WHITE
        fillPaint.alpha = (effect.profile.flashAlpha * flash * 0.62f).roundToInt()
        canvas.drawCircle(centerX, centerY, radius * (0.16f + eased * 0.24f), fillPaint)

        drawRings(canvas, effect, centerX, centerY, radius, motionProgress, color)
        drawSparkles(canvas, effect, centerX, centerY, radius, motionProgress, color)
        drawCelebrationLabels(canvas, effect, centerX, centerY, radius, labelProgress, color)
    }

    private fun drawCelebrationLabels(
        canvas: Canvas,
        effect: RenderGameFeelEffect,
        centerX: Float,
        centerY: Float,
        radius: Float,
        progress: Float,
        color: Int
    ) {
        val rewardLabel = effect.rewardLabel?.takeIf { it.isNotBlank() }
        drawAreaLabel(
            canvas,
            effect,
            centerX,
            centerY,
            radius,
            GameFeelRules.primaryLabelProgress(progress, rewardLabel != null),
            color,
            effect.label
        )
        if (rewardLabel != null) {
            drawAreaLabel(
                canvas,
                effect,
                centerX,
                centerY,
                radius,
                GameFeelRules.rewardLabelProgress(progress),
                effect.rewardLabelColor.takeUnless { it == Color.TRANSPARENT } ?: color,
                rewardLabel
            )
        }
    }

    private fun drawStageEffect(
        canvas: Canvas,
        effect: RenderGameFeelEffect,
        centerX: Float,
        centerY: Float,
        elapsed: Long,
        duration: Long,
        delay: Long
    ) {
        if (effect.profile.reducedMotion) {
            val fade = 1f - (elapsed.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            strokePaint.color = Color.rgb(107, 168, 59)
            strokePaint.alpha = (150f * fade).roundToInt()
            strokePaint.strokeWidth = 3f * density
            val inset = min(width, height) * 0.045f
            canvas.drawRoundRect(
                inset,
                inset,
                width - inset,
                height - inset,
                18f * density,
                18f * density,
                strokePaint
            )
            return
        }

        val anticipation = if (delay > 0L) {
            (elapsed.toFloat() / delay.toFloat()).coerceIn(0f, 1f)
        } else {
            1f
        }
        if (elapsed < delay) {
            strokePaint.color = Color.rgb(107, 168, 59)
            strokePaint.alpha = (35 + anticipation * 75f).roundToInt()
            strokePaint.strokeWidth = (3f + anticipation * 3f) * density
            val inset = min(width, height) * (0.08f - anticipation * 0.035f)
            canvas.drawRoundRect(
                inset,
                inset,
                width - inset,
                height - inset,
                18f * density,
                18f * density,
                strokePaint
            )
            return
        }

        val progress = ((elapsed - delay).toFloat() / (duration - delay).toFloat()).coerceIn(0f, 1f)
        val flash = (1f - progress / 0.15f).coerceIn(0f, 1f)
        if (flash > 0f) {
            canvas.drawColor(
                Color.argb(
                    (effect.profile.flashAlpha * flash).roundToInt().coerceIn(0, 150),
                    255,
                    249,
                    216
                )
            )
        }
        val radius = min(width, height) * 0.30f
        drawRings(canvas, effect, centerX, centerY, radius, progress, Color.rgb(107, 168, 59))
        drawSparkles(canvas, effect, centerX, centerY, radius, progress, Color.rgb(255, 214, 92))

        strokePaint.color = Color.rgb(107, 168, 59)
        strokePaint.alpha = (180f * (1f - progress)).roundToInt()
        strokePaint.strokeWidth = (5f * (1f - progress) + 1.5f) * density
        val sweepInset = min(width, height) * 0.035f * easeOutCubic(progress)
        canvas.drawRoundRect(
            sweepInset,
            sweepInset,
            width - sweepInset,
            height - sweepInset,
            18f * density,
            18f * density,
            strokePaint
        )
    }

    private fun drawRings(
        canvas: Canvas,
        effect: RenderGameFeelEffect,
        centerX: Float,
        centerY: Float,
        radius: Float,
        progress: Float,
        color: Int
    ) {
        for (ringIndex in 0 until effect.profile.ringCount) {
            val stagger = ringIndex * 0.075f
            val ringProgress = ((progress - stagger) / (0.72f - stagger)).coerceIn(0f, 1f)
            if (ringProgress <= 0f || ringProgress >= 1f) {
                continue
            }
            val eased = easeOutCubic(ringProgress)
            strokePaint.color = if (ringIndex == 0) Color.WHITE else color
            strokePaint.alpha = (175f * (1f - ringProgress)).roundToInt()
            strokePaint.strokeWidth = (4.2f - ringProgress * 2.4f).coerceAtLeast(1.5f) * density
            canvas.drawCircle(
                centerX,
                centerY,
                radius * (0.28f + eased * (1.18f + ringIndex * 0.18f)),
                strokePaint
            )
        }
    }

    private fun drawSparkles(
        canvas: Canvas,
        effect: RenderGameFeelEffect,
        centerX: Float,
        centerY: Float,
        radius: Float,
        progress: Float,
        color: Int
    ) {
        val count = effect.profile.sparkleCount
        if (count <= 0) {
            return
        }
        val directionOffset = (effect.timed.id and Long.MAX_VALUE)
            .rem(sparkleUnitX.size.toLong())
            .toInt()
        for (index in 0 until count) {
            val stagger = (index % 3) * 0.025f
            val sparkleProgress = ((progress - stagger) / 0.70f).coerceIn(0f, 1f)
            if (sparkleProgress <= 0f || sparkleProgress >= 1f) {
                continue
            }
            val directionIndex = (index + directionOffset) % sparkleUnitX.size
            val distance = radius * (0.38f + easeOutCubic(sparkleProgress) * 1.28f)
            val x = centerX + sparkleUnitX[directionIndex] * distance
            val y = centerY + sparkleUnitY[directionIndex] * distance
            val sparkleRadius = (4.2f * (1f - sparkleProgress) + 1.1f) * density
            fillPaint.color = if (index % 3 == 0) Color.WHITE else color
            fillPaint.alpha = (225f * (1f - sparkleProgress)).roundToInt()
            canvas.drawCircle(x, y, sparkleRadius, fillPaint)
        }
    }

    private fun drawAreaLabel(
        canvas: Canvas,
        effect: RenderGameFeelEffect,
        centerX: Float,
        centerY: Float,
        radius: Float,
        progress: Float,
        color: Int,
        label: String
    ) {
        val textProgress = ((progress - 0.06f) / 0.82f).coerceIn(0f, 1f)
        if (textProgress <= 0f || textProgress >= 1f) {
            return
        }
        drewVisibleLabelThisFrame = true
        val scale = if (effect.profile.reducedMotion) {
            1f
        } else {
            when {
                textProgress < 0.22f -> lerp(0.76f, 1.12f, textProgress / 0.22f)
                textProgress < 0.48f -> lerp(1.12f, 1.0f, (textProgress - 0.22f) / 0.26f)
                else -> 1f
            } * effect.profile.punchScale
        }
        val fade = if (textProgress < 0.58f) {
            1f
        } else {
            1f - (textProgress - 0.58f) / 0.42f
        }
        val requestedY = if (effect.profile.reducedMotion) {
            centerY - radius * 0.42f
        } else {
            centerY - radius * (0.30f + easeOutCubic(textProgress) * 0.24f)
        }

        textPaint.style = Paint.Style.FILL
        textPaint.textSize = (min(width, height) * 0.048f).coerceIn(20f * density, 36f * density)
        val maximumTextWidth = (width - 24f * density).coerceAtLeast(1f)
        val scaledTextWidth = textPaint.measureText(label) * scale
        if (scaledTextWidth > maximumTextWidth) {
            textPaint.textSize *= maximumTextWidth / scaledTextWidth
        }
        textPaint.getFontMetrics(fontMetrics)
        val halfTextWidth = textPaint.measureText(label) * scale * 0.5f + 6f * density
        val horizontalMargin = halfTextWidth.coerceAtMost(width * 0.49f)
        val textX = if (horizontalMargin * 2f < width) {
            centerX.coerceIn(horizontalMargin, width - horizontalMargin)
        } else {
            width * 0.5f
        }
        val halfTextHeight = (fontMetrics.descent - fontMetrics.ascent) * scale * 0.5f
        val verticalMargin = halfTextHeight + 6f * density
        val textY = if (verticalMargin * 2f < height) {
            requestedY.coerceIn(verticalMargin, height - verticalMargin)
        } else {
            height * 0.5f
        }
        val baseline = textY - (fontMetrics.ascent + fontMetrics.descent) * 0.5f

        canvas.save()
        canvas.scale(scale, scale, textX, textY)
        textPaint.style = Paint.Style.STROKE
        textPaint.strokeWidth = 4f * density
        textPaint.color = Color.rgb(32, 32, 32)
        textPaint.alpha = (225f * fade).roundToInt().coerceIn(0, 255)
        canvas.drawText(label, textX, baseline, textPaint)
        textPaint.style = Paint.Style.FILL
        textPaint.color = color
        textPaint.alpha = (255f * fade).roundToInt().coerceIn(0, 255)
        canvas.drawText(label, textX, baseline, textPaint)
        canvas.restore()
    }

    private fun scheduleNextFrame() {
        var hasStageEffect = false
        var left = width
        var top = height
        var right = 0
        var bottom = 0
        val margin = (min(width, height) * 0.46f).roundToInt()
        var effectIndex = 0
        while (effectIndex < activeEffects.size) {
            val effect = activeEffects[effectIndex]
            if (effect.kind == EffectKind.STAGE_COMPLETED) {
                hasStageEffect = true
                break
            }
            val x = effect.centerX.roundToInt()
            val y = effect.centerY.roundToInt()
            left = minOf(left, x - margin)
            top = minOf(top, y - margin)
            right = maxOf(right, x + margin)
            bottom = maxOf(bottom, y + margin)
            effectIndex += 1
        }
        if (drewVisibleLabelThisFrame && right > left && bottom > top) {
            left = 0
            right = width
        }
        if (hasStageEffect || right <= left || bottom <= top) {
            postInvalidateOnAnimation()
        } else {
            postInvalidateOnAnimation(
                left.coerceAtLeast(0),
                top.coerceAtLeast(0),
                right.coerceAtMost(width),
                bottom.coerceAtMost(height)
            )
        }
    }

    private fun colorFor(kind: EffectKind): Int {
        return when (kind) {
            EffectKind.NET_CLOSED -> Color.rgb(107, 168, 59)
            EffectKind.COMBO -> Color.rgb(205, 139, 0)
            EffectKind.STAGE_COMPLETED -> Color.rgb(255, 214, 92)
        }
    }

    private fun easeOutCubic(value: Float): Float {
        val inverse = 1f - value.coerceIn(0f, 1f)
        return 1f - inverse * inverse * inverse
    }

    private fun lerp(start: Float, end: Float, progress: Float): Float {
        return start + (end - start) * progress.coerceIn(0f, 1f)
    }

    private companion object {
        const val GOLDEN_ANGLE = (PI * (3.0 - 2.23606797749979)).toFloat()
    }
}
