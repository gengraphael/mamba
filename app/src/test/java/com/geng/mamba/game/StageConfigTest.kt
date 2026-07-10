package com.geng.mamba.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StageConfigTest {

    @Test
    fun earlyStagesAreFasterButKeepMambaPressureReadable() {
        val stages = StageConfig().getStages()
        val stageOne = stages[0]
        val stageTwo = StageConfig().ensureStage(stages, 1)

        assertEquals(9000, stageOne.mambaspeed)
        assertEquals(7600, stageOne.spiderspeed)
        assertEquals(8200, stageTwo.mambaspeed)
        assertEquals(6500, stageTwo.spiderspeed)
        assertTrue(stageOne.mambaspeed > stageOne.spiderspeed)
        assertTrue(stageTwo.mambaspeed > stageTwo.spiderspeed)
    }

    @Test
    fun stageSevenIsAlreadyCloseToTheFastCurve() {
        val config = StageConfig()
        val stages = config.getStages()
        val stageSeven = config.ensureStage(stages, 6)

        assertEquals(2900, stageSeven.mambaspeed)
        assertEquals(2400, stageSeven.spiderspeed)
        assertTrue(stageSeven.mambaspeed > stageSeven.spiderspeed)
    }

    @Test
    fun movementGetsFasterUntilStageSeven() {
        val config = StageConfig()
        val stages = config.getStages()
        val firstSevenStages = (0..6).map { config.ensureStage(stages, it) }

        firstSevenStages.zipWithNext().forEach { (previous, next) ->
            assertTrue(next.mambaspeed < previous.mambaspeed)
            assertTrue(next.spiderspeed < previous.spiderspeed)
        }
    }
}
