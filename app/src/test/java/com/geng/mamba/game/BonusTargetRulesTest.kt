package com.geng.mamba.game

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BonusTargetRulesTest {
    @Test
    fun bonusTargetKeepsFlyDefaultAndCoinFallback() {
        assertTrue(BonusTargetRules.defaultTheme == BonusTargetTheme.GREENBOTTLE_FLY)
        assertTrue(BonusTargetTheme.entries.contains(BonusTargetTheme.GOLD_COIN))
    }

    @Test
    fun spiderTouchRadiusCoversVisibleBodyOutline() {
        val spiderSizePx = 40f
        val visibleBodyOutlineRadius = spiderSizePx * 0.5f * 1.08f

        assertTrue(BonusTargetRules.spiderTouchRadius(spiderSizePx) >= visibleBodyOutlineRadius)
    }

    @Test
    fun stationarySpiderInsideBonusTargetStillCollectsIt() {
        val spider = Point(100, 100)
        val targetCenter = Point(124, 100)

        assertTrue(
            BonusTargetRules.movementTouchesTarget(
                previousPosition = spider,
                currentPosition = spider,
                center = targetCenter,
                targetRadius = 10f,
                touchRadius = BonusTargetRules.spiderTouchRadius(30f)
            )
        )
    }

    @Test
    fun fastMovementThroughBonusTargetCannotTunnelPastIt() {
        assertTrue(
            BonusTargetRules.movementTouchesTarget(
                previousPosition = Point(0, 100),
                currentPosition = Point(240, 100),
                center = Point(120, 112),
                targetRadius = 10f,
                touchRadius = BonusTargetRules.spiderTouchRadius(30f)
            )
        )
    }

    @Test
    fun farMovementDoesNotCollectBonusTarget() {
        assertFalse(
            BonusTargetRules.movementTouchesTarget(
                previousPosition = Point(0, 100),
                currentPosition = Point(240, 100),
                center = Point(120, 160),
                targetRadius = 10f,
                touchRadius = BonusTargetRules.spiderTouchRadius(30f)
            )
        )
    }

    @Test
    fun invalidRadiiNeverCollect() {
        assertFalse(
            BonusTargetRules.movementTouchesTarget(
                previousPosition = Point(0, 0),
                currentPosition = Point(10, 10),
                center = Point(5, 5),
                targetRadius = Float.NaN,
                touchRadius = BonusTargetRules.spiderTouchRadius(30f)
            )
        )
    }
}
