package com.geng.mamba.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StageConfigTest {

    @Test
    fun earlyStagesAreFasterButKeepMambaPressureReadable() {
        val config = StageConfig()
        val stages = config.getStages()
        val stageOne = stages[0]
        val stageTwo = config.ensureStage(stages, 1)
        val stageThree = config.ensureStage(stages, 2)

        assertEquals(9200, stageOne.mambaspeed)
        assertEquals(7000, stageOne.spiderspeed)
        assertEquals(8400, stageTwo.mambaspeed)
        assertEquals(6400, stageTwo.spiderspeed)
        assertTrue(stageOne.mambaspeed > stageOne.spiderspeed)
        assertTrue(stageTwo.mambaspeed > stageTwo.spiderspeed)
        assertTrue(stageThree.mambaspeed > stageThree.spiderspeed)
    }

    @Test
    fun mambaBecomesSlightlyFasterFromStageFour() {
        val config = StageConfig()
        val stages = config.getStages()
        val stageFour = config.ensureStage(stages, 3)
        val stageFive = config.ensureStage(stages, 4)

        assertEquals(5200, stageFour.mambaspeed)
        assertEquals(5500, stageFour.spiderspeed)
        assertTrue(stageFour.mambaspeed < stageFour.spiderspeed)
        assertTrue(stageFive.mambaspeed < stageFive.spiderspeed)
    }

    @Test
    fun stageSevenIsAlreadyCloseToTheFastCurve() {
        val config = StageConfig()
        val stages = config.getStages()
        val stageSeven = config.ensureStage(stages, 6)

        assertEquals(3299, stageSeven.mambaspeed)
        assertEquals(3600, stageSeven.spiderspeed)
        assertTrue(stageSeven.mambaspeed < stageSeven.spiderspeed)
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
    @Test
    fun eachStageRampsFromTwoStagesBackToItsTargetInFiveSeconds() {
        val config = StageConfig()
        val stages = config.getStages()
        val stageOne = config.ensureStage(stages, 0)
        val stageTwo = config.ensureStage(stages, 1)
        val stageThree = config.ensureStage(stages, 2)
        val stageFour = config.ensureStage(stages, 3)

        assertEquals(stageOne.mambaspeed, stageTwo.currentMambaSpeed(0L))
        assertEquals(stageOne.spiderspeed, stageTwo.currentSpiderSpeed(0L))
        assertEquals(stageOne.mambaspeed, stageThree.currentMambaSpeed(0L))
        assertEquals(stageOne.spiderspeed, stageThree.currentSpiderSpeed(0L))
        assertEquals(stageTwo.mambaspeed, stageFour.currentMambaSpeed(0L))
        assertEquals(stageTwo.spiderspeed, stageFour.currentSpiderSpeed(0L))

        assertEquals(stageThree.mambaspeed, stageThree.currentMambaSpeed(5_000L))
        assertEquals(stageThree.spiderspeed, stageThree.currentSpiderSpeed(5_000L))
        assertEquals(stageFour.mambaspeed, stageFour.currentMambaSpeed(8_000L))
        assertEquals(stageFour.spiderspeed, stageFour.currentSpiderSpeed(8_000L))

        val halfwayMamba = (stageOne.mambaspeed + stageThree.mambaspeed) / 2
        val halfwaySpider = (stageOne.spiderspeed + stageThree.spiderspeed) / 2
        assertEquals(halfwayMamba, stageThree.currentMambaSpeed(2_500L))
        assertEquals(halfwaySpider, stageThree.currentSpiderSpeed(2_500L))
    }

}
