package com.geng.mamba.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MambaSpeedControllerTest {
    @Test
    fun speedMovesSmoothlyFromNeutralToFastTarget() {
        val controller = deterministicController(target = 1.20)

        assertEquals(1.0, controller.sample(0L), 0.0001)
        assertEquals(1.0, controller.sample(250L), 0.0001)
        assertEquals(1.05, controller.sample(500L), 0.0001)
        assertEquals(1.1, controller.sample(750L), 0.0001)
        assertEquals(1.15, controller.sample(1_000L), 0.0001)
        assertEquals(1.2, controller.sample(1_250L), 0.0001)
    }

    @Test
    fun longPauseFreezesTransitionInsteadOfJumping() {
        val controller = deterministicController(target = 1.20)

        controller.sample(0L)
        controller.sample(250L)
        controller.sample(500L)
        val beforePause = controller.sample(750L)
        val afterPause = controller.sample(10_000L)

        assertEquals(1.1, beforePause, 0.0001)
        assertEquals(beforePause, afterPause, 0.0001)
        assertEquals(1.15, controller.sample(10_250L), 0.0001)
    }

    @Test
    fun multipliersRemainBoundedForInvalidTargetsAndExtremeTimes() {
        val controller = MambaSpeedController(
            targetProvider = { Double.POSITIVE_INFINITY },
            holdDurationProvider = { Long.MIN_VALUE },
            transitionDurationProvider = { Long.MAX_VALUE }
        )

        val samples = listOf(
            controller.sample(Long.MIN_VALUE),
            controller.sample(Long.MIN_VALUE + 250L),
            controller.sample(Long.MAX_VALUE),
            controller.sample(Long.MAX_VALUE)
        )

        assertTrue(samples.all { it.isFinite() })
        assertTrue(samples.all { it in 0.80..1.20 })
    }

    @Test
    fun speedRulesDriveTravelTimeAndRedEyeIntensityTogether() {
        val slowDuration = MambaSpeedRules.adjustedTravelDuration(1_200, 0.80)
        val normalDuration = MambaSpeedRules.adjustedTravelDuration(1_200, 1.00)
        val fastDuration = MambaSpeedRules.adjustedTravelDuration(1_200, 1.20)

        assertEquals(1_500, slowDuration)
        assertEquals(1_200, normalDuration)
        assertEquals(1_000, fastDuration)
        assertEquals(0f, MambaSpeedRules.fastEyeIntensity(0.80), 0.0001f)
        assertEquals(0f, MambaSpeedRules.fastEyeIntensity(1.00), 0.0001f)
        assertEquals(0.5f, MambaSpeedRules.fastEyeIntensity(1.10), 0.0001f)
        assertEquals(1f, MambaSpeedRules.fastEyeIntensity(1.20), 0.0001f)
    }

    @Test
    fun perFrameChangeStaysSmallDuringTransition() {
        val controller = deterministicController(target = 1.20)
        var previous = controller.sample(0L)
        controller.sample(250L)

        var now = 267L
        while (now <= 1_250L) {
            val current = controller.sample(now)
            assertTrue(kotlin.math.abs(current - previous) <= 0.004)
            previous = current
            now += 17L
        }
    }

    private fun deterministicController(target: Double): MambaSpeedController {
        return MambaSpeedController(
            targetProvider = { target },
            holdDurationProvider = { 250L },
            transitionDurationProvider = { 1_000L }
        )
    }
}
