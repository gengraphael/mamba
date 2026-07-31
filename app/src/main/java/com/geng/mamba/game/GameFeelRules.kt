package com.geng.mamba.game

import kotlin.math.roundToInt

enum class EffectKind {
    NET_CLOSED,
    COMBO,
    STAGE_COMPLETED
}

data class GameFeelEvent(
    val kind: EffectKind,
    val capturedAreaPercent: Double = 0.0,
    val comboCount: Int = 1
)

data class GameFeelProfile(
    val durationMillis: Long,
    val revealDelayMillis: Long,
    val flashAlpha: Int,
    val punchScale: Float,
    val ringCount: Int,
    val sparkleCount: Int,
    val priority: Int,
    val reducedMotion: Boolean = false
)

/**
 * Pure, deterministic effect tuning. Keeping the limits here makes it impossible for a large
 * capture, a corrupt save value, or a long combo to create unbounded render work.
 */
object GameFeelRules {
    const val MAX_ACTIVE_EFFECTS = 4
    const val MAX_TOTAL_SPARKLES = 48
    private const val RESULT_LABEL_SPLIT = 0.58f
    private const val REWARD_TIMELINE_DURATION_MILLIS = 780L
    private const val MAX_EFFECT_DURATION_MILLIS = 800L

    fun profileFor(event: GameFeelEvent, reducedMotion: Boolean): GameFeelProfile {
        val safeArea = event.capturedAreaPercent
            .takeIf { it.isFinite() }
            ?.coerceIn(0.0, 20.0)
            ?: 0.0
        val safeCombo = event.comboCount.coerceIn(1, 5)
        val areaStrength = (safeArea / 12.0).coerceIn(0.0, 1.0)
        val comboStrength = ((safeCombo - 1) / 4.0).coerceIn(0.0, 1.0)
        val strength = (areaStrength * 0.68 + comboStrength * 0.32).coerceIn(0.0, 1.0)

        val regular = when (event.kind) {
            EffectKind.NET_CLOSED -> GameFeelProfile(
                durationMillis = 350L + (strength * 170.0).roundToInt(),
                revealDelayMillis = 36L + (strength * 24.0).roundToInt(),
                flashAlpha = 48 + (strength * 62.0).roundToInt(),
                punchScale = 1.008f + strength.toFloat() * 0.016f,
                ringCount = 1 + (strength * 2.0).roundToInt(),
                sparkleCount = 4 + (strength * 6.0).roundToInt(),
                priority = 1 + if (safeArea >= 7.5 || safeCombo >= 3) 1 else 0
            )

            EffectKind.COMBO -> GameFeelProfile(
                durationMillis = 420L + (strength * 130.0).roundToInt(),
                revealDelayMillis = 45L + (strength * 20.0).roundToInt(),
                flashAlpha = 68 + (strength * 62.0).roundToInt(),
                punchScale = 1.014f + strength.toFloat() * 0.018f,
                ringCount = 2 + (strength * 1.0).roundToInt(),
                sparkleCount = 7 + (strength * 5.0).roundToInt(),
                priority = 3
            )

            EffectKind.STAGE_COMPLETED -> GameFeelProfile(
                durationMillis = 780L,
                revealDelayMillis = 75L,
                flashAlpha = 30,
                punchScale = 1.035f,
                ringCount = 3,
                sparkleCount = 12,
                priority = 10
            )
        }

        if (!reducedMotion) {
            return regular
        }
        return regular.copy(
            durationMillis = (regular.durationMillis / 2L).coerceIn(120L, 300L),
            revealDelayMillis = 0L,
            flashAlpha = 0,
            punchScale = 1.0f,
            ringCount = regular.ringCount.coerceAtMost(1),
            sparkleCount = 0,
            reducedMotion = true
        )
    }

    fun totalDurationFor(profile: GameFeelProfile, hasRewardLabel: Boolean): Long {
        val motionDuration = profile.durationMillis.coerceIn(1L, MAX_EFFECT_DURATION_MILLIS)
        return if (hasRewardLabel) {
            maxOf(motionDuration, REWARD_TIMELINE_DURATION_MILLIS)
        } else {
            motionDuration
        }
    }

    fun primaryLabelProgress(effectProgress: Float, hasRewardLabel: Boolean): Float {
        val progress = effectProgress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        return if (hasRewardLabel) {
            (progress / RESULT_LABEL_SPLIT).coerceIn(0f, 1f)
        } else {
            progress
        }
    }

    fun rewardLabelProgress(effectProgress: Float): Float {
        val progress = effectProgress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        return ((progress - RESULT_LABEL_SPLIT) / (1f - RESULT_LABEL_SPLIT)).coerceIn(0f, 1f)
    }

    fun allowedSparkles(activeSparkles: Int, requestedSparkles: Int): Int {
        val used = activeSparkles.coerceIn(0, MAX_TOTAL_SPARKLES)
        val requested = requestedSparkles.coerceAtLeast(0)
        return requested.coerceAtMost(MAX_TOTAL_SPARKLES - used)
    }
}

data class TimedEffect(
    val id: Long,
    val startedAtMillis: Long,
    val durationMillis: Long,
    val priority: Int
) {
    fun isExpiredAt(nowMillis: Long): Boolean {
        if (nowMillis < startedAtMillis) {
            return false
        }
        val elapsed = nowMillis - startedAtMillis
        return elapsed < 0L || elapsed >= durationMillis.coerceAtLeast(0L)
    }
}

/**
 * Small priority queue for transient effects. It never blocks and deliberately drops visual work
 * when saturated; gameplay events themselves have already been committed at that point.
 */
class BoundedEffectQueue(
    capacity: Int = GameFeelRules.MAX_ACTIVE_EFFECTS
) {
    private val capacity = capacity.coerceIn(0, GameFeelRules.MAX_ACTIVE_EFFECTS)
    private val effects = ArrayList<TimedEffect>(this.capacity)

    val size: Int
        get() = effects.size

    fun offer(effect: TimedEffect): Boolean {
        if (capacity <= 0) {
            return false
        }
        if (effects.size < capacity) {
            effects.add(effect)
            return true
        }

        var candidateIndex = -1
        var candidatePriority = Int.MAX_VALUE
        var candidateStartedAt = Long.MAX_VALUE
        effects.forEachIndexed { index, current ->
            if (
                candidateIndex < 0 ||
                current.priority < candidatePriority ||
                (current.priority == candidatePriority && current.startedAtMillis < candidateStartedAt)
            ) {
                candidateIndex = index
                candidatePriority = current.priority
                candidateStartedAt = current.startedAtMillis
            }
        }
        if (candidateIndex < 0 || effect.priority < candidatePriority) {
            return false
        }
        effects[candidateIndex] = effect
        return true
    }

    fun pruneExpired(nowMillis: Long) {
        var index = effects.lastIndex
        while (index >= 0) {
            if (effects[index].isExpiredAt(nowMillis)) {
                effects.removeAt(index)
            }
            index -= 1
        }
    }

    fun snapshot(): List<TimedEffect> = effects.toList()

    fun clear() {
        effects.clear()
    }
}
