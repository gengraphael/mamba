package com.geng.mamba.game

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CollisionRulesTest {
    private val boundaries = listOf(
        Point(0, 0) to Point(1000, 0),
        Point(1000, 0) to Point(1000, 1000),
        Point(1000, 1000) to Point(0, 1000),
        Point(0, 1000) to Point(0, 0),
        Point(200, 400) to Point(800, 400)
    )

    @Test
    fun everyOuterEdgeProtectsTheSpider() {
        assertTrue(isSpiderProtectedByBoundary(Point(500, 0), boundaries))
        assertTrue(isSpiderProtectedByBoundary(Point(1000, 500), boundaries))
        assertTrue(isSpiderProtectedByBoundary(Point(500, 1000), boundaries))
        assertTrue(isSpiderProtectedByBoundary(Point(0, 500), boundaries))
    }

    @Test
    fun closedNetBoundaryAlsoProtectsTheSpider() {
        assertTrue(isSpiderProtectedByBoundary(Point(550, 402), boundaries))
        assertFalse(isSpiderProtectedByBoundary(Point(550, 410), boundaries))
    }
}
