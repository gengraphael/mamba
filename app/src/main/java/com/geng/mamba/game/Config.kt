package com.geng.mamba.game

import kotlin.math.pow

class StageConfig {
    private val baseSpeed = 10000
    private val minimumMambaSpeed = 180
    private val minimumSpiderSpeed = 260
    private val firstStageMambaSpeed = 9200
    private val firstStageSpiderSpeed = 7000
    private val incrementsSpider = listOf(36,44,45,52,55,58,61,64,67,70,73,76,79,82,84,86,88,90,91,92,93,94,95,96,97)
    private val incrementsMamba =  listOf(16,35,48,55,58,61,64,67,70,73,76,79,82,84,86,88,90,91,92,93,94,95,96,97,98)

    /**
     * Erstellt die initiale Stage-Liste mit der Startstage.
     */
    fun getStages(): MutableList<Stage> {
        return mutableListOf(createStage(0))
    }

    /**
     * Stellt sicher, dass eine Stage fuer den gewuenschten Index existiert.
     */
    fun ensureStage(stages: MutableList<Stage>, stageIndex: Int): Stage {
        require(stageIndex >= 0) { "Stage index must not be negative." }
        while (stages.size <= stageIndex) {
            stages.add(createStage(stages.size))
        }
        return stages[stageIndex]
    }

    /**
     * Baut die Geschwindigkeitskonfiguration fuer eine einzelne Stage.
     */
    private fun createStage(stageIndex: Int): Stage {
        val rampStartStageIndex = (stageIndex - 2).coerceAtLeast(0)
        return Stage(
            mambaspeed = mambaSpeedForStage(stageIndex),
            mambaamount = 1,
            spiderspeed = spiderSpeedForStage(stageIndex),
            rampStartMambaSpeed = mambaSpeedForStage(rampStartStageIndex),
            rampStartSpiderSpeed = spiderSpeedForStage(rampStartStageIndex)
        )
    }

    private fun mambaSpeedForStage(stageIndex: Int): Int {
        return if (stageIndex == 0) firstStageMambaSpeed else
            speedFromIncrement(stageIndex, incrementsMamba, minimumMambaSpeed)
    }

    private fun spiderSpeedForStage(stageIndex: Int): Int {
        return if (stageIndex == 0) firstStageSpiderSpeed else
            speedFromIncrement(stageIndex, incrementsSpider, minimumSpiderSpeed)
    }

    /**
     * Berechnet aus einem prozentualen Fortschritt die Bewegungszeit pro Stage.
     */
    private fun speedFromIncrement(stageIndex: Int, increments: List<Int>, minimumSpeed: Int): Int {
        val increment = if (stageIndex <= increments.size) {
            increments[stageIndex - 1].toDouble()
        } else {
            val extraStages = stageIndex - increments.size
            100.0 - ((100.0 - increments.last()) * 0.90.pow(extraStages.toDouble()))
        }

        return ((1.0 - (increment / 100.0)) * baseSpeed).toInt().coerceAtLeast(minimumSpeed)
    }
}

class Stage(
    val mambaspeed: Int,
    val mambaamount: Int,
    val spiderspeed: Int,
    val rampStartMambaSpeed: Int = mambaspeed,
    val rampStartSpiderSpeed: Int = spiderspeed
) {
    fun currentMambaSpeed(stageElapsedMillis: Long): Int {
        return rampedSpeed(rampStartMambaSpeed, mambaspeed, stageElapsedMillis)
    }

    fun currentSpiderSpeed(stageElapsedMillis: Long): Int {
        return rampedSpeed(rampStartSpiderSpeed, spiderspeed, stageElapsedMillis)
    }

    private fun rampedSpeed(startSpeed: Int, targetSpeed: Int, elapsedMillis: Long): Int {
        val progress = (elapsedMillis.toDouble() / SPEED_RAMP_DURATION_MILLIS.toDouble())
            .coerceIn(0.0, 1.0)
        return (startSpeed + (targetSpeed - startSpeed) * progress)
            .toInt()
            .coerceAtLeast(1)
    }

    private companion object {
        const val SPEED_RAMP_DURATION_MILLIS = 5_000L
    }
}
