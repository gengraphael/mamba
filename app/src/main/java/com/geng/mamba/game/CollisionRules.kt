package com.geng.mamba.game

/**
 * Der Rand ist der sichere Ausgangs- und Zielbereich der Spinne. Dazu gehoeren sowohl die
 * Aussenkante der Stage als auch bereits geschlossene Netzgrenzen.
 */
fun isSpiderProtectedByBoundary(
    spiderPosition: Point,
    boundarySegments: List<Pair<Point, Point>>,
    tolerance: Double = 3.0
): Boolean {
    return boundarySegments.any { (start, end) ->
        spiderPosition.distanceToSegment(start, end) <= tolerance
    }
}
