package com.geng.mamba.game

private const val MAX_DISTANCE_RATIO = 200
private const val MILLISECONDS_PER_SECOND = 1000.0

/**
 * Calculates the delay and movement distance based on the available width and a speed percentage.
 *
 * The returned pair contains the delay in milliseconds between steps and the step size in pixels
 * that should be applied each iteration. If the calculated distance exceeds a threshold, the step
 * size is increased and the delay adjusted accordingly.
 *
 * @param width the width of the playing field in pixels
 * @param speed the desired speed as a percentage value from 0 to 100
 * @return a pair of delay in milliseconds and step size in pixels
 */
fun calculateSpeed(width: Int, speed: Int): Pair<Long, Int> {
    val speedFraction = speed / 100.0
    var distanceRatio = width * speedFraction

    var stepSize = 1
    if (distanceRatio > MAX_DISTANCE_RATIO) {
        stepSize = 3
        distanceRatio /= stepSize
    }

    val delay = (MILLISECONDS_PER_SECOND / distanceRatio).toLong()
    return delay to stepSize
}