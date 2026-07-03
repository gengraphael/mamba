package com.geng.mamba.game

import kotlin.math.pow

class StageConfig {
    private val baseSpeed = 10000
    private val minimumMambaSpeed = 180
    private val minimumSpiderSpeed = 260
    private val incrementsSpider = listOf(7,12,17,22,27,29,31,33,36,40,45,51,58,60,62,64,66,68,70,72,74,76,77,78,79)
    private val incrementsMamba =  listOf(5,11,17,23,29,31,34,37,41,46,52,58,65,67,69,71,73,75,77,79,81,83,84,85,86)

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
            return Stage(mambaspeed = baseSpeed, mambaamount = 1, spiderspeed = baseSpeed + 300)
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
