package com.geng.mamba.game

import kotlin.math.pow

class StageConfig {
    private val baseSpeed = 10000
    private val minimumMambaSpeed = 180
    private val minimumSpiderSpeed = 260
    private val firstStageMambaSpeed = 9000
    private val firstStageSpiderSpeed = 7600
    private val incrementsSpider = listOf(35,48,59,67,72,76,78,80,82,84,86,88,89,90,91,92,93,94,95,96,97,97,98,98,99)
    private val incrementsMamba =  listOf(18,32,46,57,65,71,75,78,81,83,85,87,88,89,90,91,92,93,94,95,96,97,97,98,98)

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
        if (stageIndex == 0) {
            return Stage(
                mambaspeed = firstStageMambaSpeed,
                mambaamount = 1,
                spiderspeed = firstStageSpiderSpeed
            )
        }

        return Stage(
            mambaspeed = speedFromIncrement(stageIndex, incrementsMamba, minimumMambaSpeed),
            mambaamount = 1,
            spiderspeed = speedFromIncrement(stageIndex, incrementsSpider, minimumSpiderSpeed)
        )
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

class Stage(val mambaspeed: Int, val mambaamount: Int, val spiderspeed: Int) {

}
