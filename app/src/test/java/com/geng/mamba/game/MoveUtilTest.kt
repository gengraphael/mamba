package com.geng.mamba.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveUtilTest {
    @Test
    fun speedCalculationUsesSmoothFrameInterval() {
        val (frameTimeMs, distancePerFrame) = MoveUtil.speedCalculation(
            width = 1080,
            height = 1920,
            speed = 960
        )

        assertEquals(17L, frameTimeMs)
        assertEquals(34, distancePerFrame)
    }

    @Test
    fun speedCalculationKeepsApproximateTravelDuration() {
        val height = 1920
        val requestedDurationMs = 1250
        val (frameTimeMs, distancePerFrame) = MoveUtil.speedCalculation(
            width = 1080,
            height = height,
            speed = requestedDurationMs
        )

        val calculatedDurationMs = height.toDouble() / distancePerFrame * frameTimeMs
        val relativeError = kotlin.math.abs(calculatedDurationMs - requestedDurationMs) / requestedDurationMs
        assertTrue(relativeError < 0.03)
    }
}
