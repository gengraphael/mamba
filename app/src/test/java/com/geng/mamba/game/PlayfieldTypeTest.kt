package com.geng.mamba.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PlayfieldTypeTest {

    @Test
    fun uShape_removesCenteredTwentyByThirtyPercentNotchFromTop() {
        val polygon = createPlayfieldPolygon(PlayfieldType.U_SHAPE, 0, 1000, 0, 1000)

        assertEquals(
            listOf(
                0 to 0,
                400 to 0,
                400 to 300,
                600 to 300,
                600 to 0,
                1000 to 0,
                1000 to 1000,
                0 to 1000
            ),
            polygon.map { it.x to it.y }
        )
        assertFalse(isPointInsidePolygon(Point(500, 100), polygon))
        assertTrue(isPointInsidePolygon(Point(300, 100), polygon))
        assertTrue(isPointInsidePolygon(Point(500, 500), polygon))
        assertEquals(940_000.0, areaOf(polygon), 0.0)
    }

    @Test
    fun hShape_removesMatchingNotchesFromTopAndBottom() {
        val polygon = createPlayfieldPolygon(PlayfieldType.H_SHAPE, 0, 1000, 0, 1000)

        assertFalse(isPointInsidePolygon(Point(500, 100), polygon))
        assertFalse(isPointInsidePolygon(Point(500, 900), polygon))
        assertTrue(isPointInsidePolygon(Point(500, 500), polygon))
        assertTrue(isPointInsidePolygon(Point(200, 900), polygon))
        assertEquals(880_000.0, areaOf(polygon), 0.0)
    }

    @Test
    fun plusShape_keepsOnlyTheCentralHorizontalAndVerticalArms() {
        val polygon = createPlayfieldPolygon(PlayfieldType.PLUS_SHAPE, 0, 1000, 0, 1000)

        assertTrue(isPointInsidePolygon(Point(500, 100), polygon))
        assertTrue(isPointInsidePolygon(Point(100, 500), polygon))
        assertFalse(isPointInsidePolygon(Point(100, 100), polygon))
        assertEquals(510_000.0, areaOf(polygon), 0.0)
    }

    @Test
    fun eShape_opensBothGapsToTheRight() {
        val polygon = createPlayfieldPolygon(PlayfieldType.E_SHAPE, 0, 1000, 0, 1000)

        assertTrue(isPointInsidePolygon(Point(900, 100), polygon))
        assertFalse(isPointInsidePolygon(Point(900, 300), polygon))
        assertTrue(isPointInsidePolygon(Point(700, 500), polygon))
        assertFalse(isPointInsidePolygon(Point(900, 500), polygon))
        assertTrue(isPointInsidePolygon(Point(900, 900), polygon))
        assertEquals(700_000.0, areaOf(polygon), 0.0)
    }

    @Test
    fun zigzagShape_connectsOffsetTopAndBottomBars() {
        val polygon = createPlayfieldPolygon(PlayfieldType.ZIGZAG_SHAPE, 0, 1000, 0, 1000)

        assertTrue(isPointInsidePolygon(Point(100, 100), polygon))
        assertFalse(isPointInsidePolygon(Point(900, 100), polygon))
        assertTrue(isPointInsidePolygon(Point(500, 500), polygon))
        assertFalse(isPointInsidePolygon(Point(100, 900), polygon))
        assertTrue(isPointInsidePolygon(Point(900, 900), polygon))
        assertEquals(707_500.0, areaOf(polygon), 0.0)
    }

    @Test
    fun storedNames_areNormalizedAndUnknownValuesRemainSquare() {
        PlayfieldType.entries.forEach { type ->
            assertEquals(type, PlayfieldType.fromStorageValue(type.storageValue))
        }
        assertEquals(PlayfieldType.U_SHAPE, PlayfieldType.fromStorageValue("U-Shape"))
        assertEquals(PlayfieldType.H_SHAPE, PlayfieldType.fromStorageValue("hshape"))
        assertEquals(PlayfieldType.PLUS_SHAPE, PlayfieldType.fromStorageValue("plus"))
        assertEquals(PlayfieldType.E_SHAPE, PlayfieldType.fromStorageValue("eshape"))
        assertEquals(PlayfieldType.ZIGZAG_SHAPE, PlayfieldType.fromStorageValue("zshape"))
        assertEquals(PlayfieldType.SQUARE, PlayfieldType.fromStorageValue("unknown"))
    }

    private fun areaOf(points: List<Point>): Double {
        var doubledArea = 0L
        points.indices.forEach { index ->
            val next = (index + 1) % points.size
            doubledArea += points[index].x.toLong() * points[next].y
            doubledArea -= points[next].x.toLong() * points[index].y
        }
        return abs(doubledArea) / 2.0
    }
}
