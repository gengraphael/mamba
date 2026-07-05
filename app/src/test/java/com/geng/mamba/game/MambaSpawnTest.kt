package com.geng.mamba.game

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MambaSpawnTest {
    @Test
    fun completeMambaStartsInsideEveryStageShape() {
        val bounds = PlayfieldBounds(0, 1000, 0, 1600)

        PlayfieldType.entries.forEachIndexed { index, type ->
            val polygon = type.createPolygon(bounds)
            val spawn = findMambaSpawn(
                polygon = polygon,
                bounds = bounds,
                bodyLength = 340f,
                clearance = 60.0,
                random = Random(index)
            )

            assertNotNull("No safe spawn for ${type.storageValue}", spawn)
            assertTrue(
                isMambaSpawnInside(
                    spawn!!.position,
                    spawn.direction,
                    polygon,
                    bodyLength = 340f,
                    clearance = 60.0
                )
            )
        }
    }
}
