package com.geng.mamba.game

import kotlin.math.hypot

enum class BonusTargetTheme {
    GREENBOTTLE_FLY,
    GOLD_COIN
}

object BonusTargetRules {
    val defaultTheme: BonusTargetTheme = BonusTargetTheme.GREENBOTTLE_FLY

    fun spiderTouchRadius(spiderSizePx: Float): Float {
        return (spiderSizePx * 0.56f).coerceAtLeast(1f)
    }

    fun mambaTouchRadius(mambaSizePx: Float): Float {
        return (mambaSizePx * 0.52f).coerceAtLeast(1f)
    }

    fun movementTouchesTarget(
        previousPosition: Point,
        currentPosition: Point,
        center: Point,
        targetRadius: Float,
        touchRadius: Float
    ): Boolean {
        if (!targetRadius.isFinite() || !touchRadius.isFinite()) {
            return false
        }
        val combinedRadius = targetRadius.coerceAtLeast(0f) + touchRadius.coerceAtLeast(0f)
        val distance = distancePointToSegment(
            px = center.x.toDouble(),
            py = center.y.toDouble(),
            ax = previousPosition.x.toDouble(),
            ay = previousPosition.y.toDouble(),
            bx = currentPosition.x.toDouble(),
            by = currentPosition.y.toDouble()
        )
        return distance.isFinite() && distance <= combinedRadius.toDouble()
    }

    fun distancePointToSegment(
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
        val denominator = abx * abx + aby * aby
        if (!denominator.isFinite() || denominator <= 0.0) {
            return Double.POSITIVE_INFINITY
        }
        val t = (((px - ax) * abx + (py - ay) * aby) / denominator).coerceIn(0.0, 1.0)
        val closestX = ax + abx * t
        val closestY = ay + aby * t
        return hypot(px - closestX, py - closestY)
    }
}
