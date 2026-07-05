package com.geng.mamba.game

import kotlin.math.roundToInt
import kotlin.math.roundToLong

object MoveUtil {
    private const val targetFps = 60

    /**
     * Berechnet Wartezeit und Schrittweite fuer eine gleichmaessige Bewegung.
     */
    fun speedCalculation(width: Int, height: Int, speed: Int): Pair<Long, Int> {
        val waitPerStepMS = (1000.0 / targetFps).roundToLong()
        val distancePerMS = height.toDouble() / speed.toDouble()
        val distancePerStep = distancePerMS * waitPerStepMS
        return Pair(waitPerStepMS, distancePerStep.roundToInt().coerceAtLeast(1))
    }
}

/**
 * Delegiert die Bewegungsberechnung an MoveUtil.
 */
fun speedCalculation(width: Int, height: Int, speed: Int): Pair<Long, Int> {
    return MoveUtil.speedCalculation(width, height, speed)
}
