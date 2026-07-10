package com.geng.mamba.game

import com.geng.mamba.helper.Masterdata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class MambaSteeringTest {
    private val allDirections = Masterdata.MoveDirection.entries.map {
        MambaDirectionOption(it, 300)
    }

    @Test
    fun naturalMovementDoesNotReverseWhenAnotherWayIsOpen() {
        repeat(100) { step ->
            val selected = chooseMambaDirection(
                currentDirection = Masterdata.MoveDirection.EAST,
                mambaPosition = Point(500, 500),
                spiderPosition = Point(100, 500),
                options = allDirections,
                seekSpider = false,
                randomUnit = step / 100.0
            )

            assertNotEquals(Masterdata.MoveDirection.WEST, selected)
        }
    }

    @Test
    fun occasionalSearchPrefersTheDominantDirectionTowardSpider() {
        val selected = chooseMambaDirection(
            currentDirection = Masterdata.MoveDirection.NORTH,
            mambaPosition = Point(200, 500),
            spiderPosition = Point(900, 650),
            options = allDirections,
            seekSpider = true,
            randomUnit = 0.5
        )

        assertEquals(Masterdata.MoveDirection.EAST, selected)
    }

    @Test
    fun searchUsesSecondBestDirectionWhenPreferredWayIsBlocked() {
        val selected = chooseMambaDirection(
            currentDirection = Masterdata.MoveDirection.NORTH,
            mambaPosition = Point(200, 500),
            spiderPosition = Point(900, 100),
            options = listOf(
                MambaDirectionOption(Masterdata.MoveDirection.EAST, 0),
                MambaDirectionOption(Masterdata.MoveDirection.NORTH, 250)
            ),
            seekSpider = true,
            randomUnit = 0.5
        )

        assertEquals(Masterdata.MoveDirection.NORTH, selected)
    }

    @Test
    fun tinyClearDistancesUseLongestEscapeInsteadOfRandomJitter() {
        val selected = chooseMambaDirection(
            currentDirection = Masterdata.MoveDirection.EAST,
            mambaPosition = Point(500, 500),
            spiderPosition = Point(100, 500),
            options = listOf(
                MambaDirectionOption(Masterdata.MoveDirection.EAST, 2),
                MambaDirectionOption(Masterdata.MoveDirection.NORTH, 9),
                MambaDirectionOption(Masterdata.MoveDirection.SOUTH, 4),
                MambaDirectionOption(Masterdata.MoveDirection.WEST, 8)
            ),
            seekSpider = false,
            randomUnit = 0.0,
            minimumUsefulClearDistance = 20
        )

        assertEquals(Masterdata.MoveDirection.NORTH, selected)
    }
}
