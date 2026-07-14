package com.geng.mamba.game

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StageBoundaryRouteTrackerTest {
    @Test
    fun routeCanStartAtNotchBoundaryAndEndAtOuterBoundary() {
        val tracker = StageBoundaryRouteTracker()
        val segments = uShapeBoundarySegments()

        tracker.track(
            previousPosition = Point(50, 30),
            currentPosition = Point(50, 36),
            boundarySegments = segments,
            tolerance = 2.0
        )
        tracker.track(
            previousPosition = Point(50, 96),
            currentPosition = Point(50, 100),
            boundarySegments = segments,
            tolerance = 2.0
        )

        assertTrue(tracker.isBoundaryToBoundary())
    }

    @Test
    fun routeReturningToSameBoundarySegmentDoesNotCompleteMission() {
        val tracker = StageBoundaryRouteTracker()
        val segments = uShapeBoundarySegments()

        tracker.track(
            previousPosition = Point(50, 30),
            currentPosition = Point(50, 36),
            boundarySegments = segments,
            tolerance = 2.0
        )
        tracker.track(
            previousPosition = Point(52, 36),
            currentPosition = Point(52, 30),
            boundarySegments = segments,
            tolerance = 2.0
        )

        assertFalse(tracker.isBoundaryToBoundary())
    }

    @Test
    fun routeCanUseSeparateTopSegmentsCreatedByShapeNotch() {
        val tracker = StageBoundaryRouteTracker()
        val segments = uShapeBoundarySegments()

        tracker.track(
            previousPosition = Point(20, 0),
            currentPosition = Point(20, 6),
            boundarySegments = segments,
            tolerance = 2.0
        )
        tracker.track(
            previousPosition = Point(80, 6),
            currentPosition = Point(80, 0),
            boundarySegments = segments,
            tolerance = 2.0
        )

        assertTrue(tracker.isBoundaryToBoundary())
    }

    private fun uShapeBoundarySegments(): List<Pair<Point, Point>> {
        val polygon = createPlayfieldPolygon(
            type = PlayfieldType.U_SHAPE,
            minX = 0,
            maxX = 100,
            minY = 0,
            maxY = 100
        )
        return polygon.indices.map { index ->
            polygon[index] to polygon[(index + 1) % polygon.size]
        }
    }
}
