package com.geng.mamba.game

/**
 * Merkt sich fuer Rand-zu-Rand-Missionen, von welchem echten Stage-Randsegment
 * die Spinne losgelaufen ist und an welchem echten Stage-Randsegment sie wieder
 * angekommen ist. Dadurch zaehlen auch Innenkanten und Aussparungen der
 * verschiedenen Spielfeldformen, nicht nur die vier rechteckigen Aussenkanten.
 */
internal class StageBoundaryRouteTracker {
    private var routeStartSegmentIndex: Int? = null
    private var routeEndSegmentIndex: Int? = null
    private var routeLeftBoundary = false

    fun track(
        previousPosition: Point,
        currentPosition: Point,
        boundarySegments: List<Pair<Point, Point>>,
        tolerance: Double
    ) {
        if (boundarySegments.isEmpty()) {
            reset()
            return
        }

        val previousBoundary = boundarySegmentIndexOf(previousPosition, boundarySegments, tolerance)
        val currentBoundary = boundarySegmentIndexOf(currentPosition, boundarySegments, tolerance)
        val previousOnBoundary = previousBoundary != null
        val currentOnBoundary = currentBoundary != null

        if (previousOnBoundary && !currentOnBoundary) {
            routeStartSegmentIndex = previousBoundary
            routeEndSegmentIndex = null
            routeLeftBoundary = true
            return
        }

        if (routeStartSegmentIndex != null && !currentOnBoundary) {
            routeLeftBoundary = true
        }

        if (routeStartSegmentIndex != null && routeLeftBoundary && currentOnBoundary) {
            routeEndSegmentIndex = currentBoundary
        }
    }

    fun isBoundaryToBoundary(): Boolean {
        val start = routeStartSegmentIndex ?: return false
        val end = routeEndSegmentIndex ?: return false
        return start != end
    }

    fun reset() {
        routeStartSegmentIndex = null
        routeEndSegmentIndex = null
        routeLeftBoundary = false
    }

    private fun boundarySegmentIndexOf(
        point: Point,
        boundarySegments: List<Pair<Point, Point>>,
        tolerance: Double
    ): Int? {
        val nearest = boundarySegments
            .mapIndexed { index, segment -> index to point.distanceToSegment(segment.first, segment.second) }
            .minByOrNull { it.second }
            ?: return null

        return if (nearest.second <= tolerance) nearest.first else null
    }
}
