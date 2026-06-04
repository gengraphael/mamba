package com.geng.mamba.game

val fps = 30

object MoveUtil {
    /**
     * Berechnet Wartezeit und Schrittweite fuer eine gleichmaessige Bewegung.
     */
    fun speedCalculation(width: Int, height: Int, speed: Int): Pair<Long, Int> {
        val waitPerStepMS = 1000/fps
        val distancePerMS = height.toDouble() / speed.toDouble()
        val distancePerStep = distancePerMS * waitPerStepMS
        return Pair(waitPerStepMS.toLong(), distancePerStep.toInt())
    }
}

/**
 * Delegiert die Bewegungsberechnung an MoveUtil.
 */
fun speedCalculation(width: Int, height: Int, speed: Int): Pair<Long, Int> {
    return MoveUtil.speedCalculation(width, height, speed)
}
