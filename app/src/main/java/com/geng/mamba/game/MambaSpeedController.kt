package com.geng.mamba.game

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

internal object MambaSpeedRules {
    const val MIN_MULTIPLIER = 0.80
    const val MAX_MULTIPLIER = 1.20
    private const val FAST_RANGE = MAX_MULTIPLIER - 1.0

    fun sanitizeMultiplier(multiplier: Double): Double {
        return multiplier.takeIf { it.isFinite() }
            ?.coerceIn(MIN_MULTIPLIER, MAX_MULTIPLIER)
            ?: 1.0
    }

    fun adjustedTravelDuration(baseDurationMillis: Int, multiplier: Double): Int {
        val safeBase = baseDurationMillis.coerceAtLeast(1)
        return (safeBase / sanitizeMultiplier(multiplier))
            .roundToInt()
            .coerceAtLeast(1)
    }

    fun fastEyeIntensity(multiplier: Double): Float {
        val safeMultiplier = sanitizeMultiplier(multiplier)
        return ((safeMultiplier - 1.0) / FAST_RANGE).coerceIn(0.0, 1.0).toFloat()
    }
}

/**
 * Thread-safe speed cycle driven only by active, monotonic samples. A long sampling gap freezes
 * the current phase, so a pause, lifecycle stop, or overloaded frame can never create a jump.
 */
internal class MambaSpeedController(
    targetProvider: ((Double) -> Double)? = null,
    private val holdDurationProvider: () -> Long = {
        Random.nextLong(MIN_HOLD_DURATION_MILLIS, MAX_HOLD_DURATION_MILLIS + 1L)
    },
    private val transitionDurationProvider: () -> Long = {
        Random.nextLong(MIN_TRANSITION_DURATION_MILLIS, MAX_TRANSITION_DURATION_MILLIS + 1L)
    }
) {
    private val monitor = Any()
    private val targetProvider = targetProvider ?: ::randomOppositeTarget
    private var multiplier = 1.0
    private var transitionStartMultiplier = 1.0
    private var targetMultiplier = 1.0
    private var phase = SpeedPhase.HOLDING
    private var phaseElapsedMillis = 0L
    private var phaseDurationMillis = safeHoldDuration()
    private var lastSampleAtMillis: Long? = null

    fun sample(nowMillis: Long): Double = synchronized(monitor) {
        val previousSample = lastSampleAtMillis
        lastSampleAtMillis = nowMillis
        if (previousSample == null) {
            return@synchronized multiplier
        }
        val elapsedMillis = safeElapsed(previousSample, nowMillis)
        if (elapsedMillis > MAX_CONTIGUOUS_SAMPLE_GAP_MILLIS) {
            return@synchronized multiplier
        }
        advance(elapsedMillis)
        multiplier
    }

    fun reset() {
        synchronized(monitor) {
            multiplier = 1.0
            transitionStartMultiplier = 1.0
            targetMultiplier = 1.0
            phase = SpeedPhase.HOLDING
            phaseElapsedMillis = 0L
            phaseDurationMillis = safeHoldDuration()
            lastSampleAtMillis = null
        }
    }

    private fun advance(elapsedMillis: Long) {
        var remainingMillis = elapsedMillis.coerceAtLeast(0L)
        var completedPhases = 0
        while (remainingMillis > 0L && completedPhases < MAX_PHASES_PER_SAMPLE) {
            val phaseRemaining = (phaseDurationMillis - phaseElapsedMillis).coerceAtLeast(0L)
            val consumed = minOf(remainingMillis, phaseRemaining)
            phaseElapsedMillis += consumed
            remainingMillis -= consumed

            if (phase == SpeedPhase.TRANSITIONING) {
                val progress = (
                    phaseElapsedMillis.toDouble() / phaseDurationMillis.toDouble()
                ).coerceIn(0.0, 1.0)
                multiplier = transitionStartMultiplier +
                    (targetMultiplier - transitionStartMultiplier) * progress
            }

            if (phaseElapsedMillis < phaseDurationMillis) {
                break
            }
            completePhase()
            completedPhases += 1
        }
        multiplier = MambaSpeedRules.sanitizeMultiplier(multiplier)
    }

    private fun completePhase() {
        when (phase) {
            SpeedPhase.HOLDING -> {
                transitionStartMultiplier = multiplier
                targetMultiplier = safeTarget(targetProvider(multiplier), multiplier)
                phase = SpeedPhase.TRANSITIONING
                phaseElapsedMillis = 0L
                phaseDurationMillis = safeTransitionDuration()
            }

            SpeedPhase.TRANSITIONING -> {
                multiplier = targetMultiplier
                phase = SpeedPhase.HOLDING
                phaseElapsedMillis = 0L
                phaseDurationMillis = safeHoldDuration()
            }
        }
    }

    private fun safeTarget(candidate: Double, current: Double): Double {
        val normalized = MambaSpeedRules.sanitizeMultiplier(candidate)
        if (abs(normalized - current) >= MIN_TARGET_DIFFERENCE) {
            return normalized
        }
        return if (current >= 1.0) {
            MambaSpeedRules.MIN_MULTIPLIER
        } else {
            MambaSpeedRules.MAX_MULTIPLIER
        }
    }

    private fun randomOppositeTarget(current: Double): Double {
        return when {
            current > 1.0 -> Random.nextDouble(MambaSpeedRules.MIN_MULTIPLIER, SLOW_TARGET_MAX)
            current < 1.0 -> Random.nextDouble(FAST_TARGET_MIN, MambaSpeedRules.MAX_MULTIPLIER)
            Random.nextBoolean() -> Random.nextDouble(FAST_TARGET_MIN, MambaSpeedRules.MAX_MULTIPLIER)
            else -> Random.nextDouble(MambaSpeedRules.MIN_MULTIPLIER, SLOW_TARGET_MAX)
        }
    }

    private fun safeHoldDuration(): Long = holdDurationProvider()
        .coerceIn(MIN_HOLD_DURATION_MILLIS, MAX_HOLD_DURATION_MILLIS)

    private fun safeTransitionDuration(): Long = transitionDurationProvider()
        .coerceIn(MIN_TRANSITION_DURATION_MILLIS, MAX_TRANSITION_DURATION_MILLIS)

    private fun safeElapsed(previousMillis: Long, nowMillis: Long): Long {
        if (nowMillis < previousMillis) {
            return 0L
        }
        val elapsed = nowMillis - previousMillis
        return if (elapsed < 0L) Long.MAX_VALUE else elapsed
    }

    private enum class SpeedPhase {
        HOLDING,
        TRANSITIONING
    }

    private companion object {
        const val MIN_TARGET_DIFFERENCE = 0.04
        const val SLOW_TARGET_MAX = 0.96
        const val FAST_TARGET_MIN = 1.04
        const val MIN_HOLD_DURATION_MILLIS = 250L
        const val MAX_HOLD_DURATION_MILLIS = 3_000L
        const val MIN_TRANSITION_DURATION_MILLIS = 600L
        const val MAX_TRANSITION_DURATION_MILLIS = 1_500L
        const val MAX_CONTIGUOUS_SAMPLE_GAP_MILLIS = 250L
        const val MAX_PHASES_PER_SAMPLE = 4
    }
}
