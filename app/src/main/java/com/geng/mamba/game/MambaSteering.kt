package com.geng.mamba.game

import com.geng.mamba.helper.Masterdata
import kotlin.math.abs

data class MambaDirectionOption(
    val direction: Masterdata.MoveDirection,
    val clearDistance: Int
)

/**
 * Waehlt natuerlich gewichtete Richtungen: Die Mamba bleibt gern in Bewegung,
 * klebt aber nicht zu lange an geraden Linien. Richtung Spinne bekommt sichtbar
 * mehr Gewicht, ohne dass die Bewegung wie ein starres Zielsuchsystem wirkt.
 * Eine Kehrtwende bleibt Sackgassen vorbehalten.
 */
fun chooseMambaDirection(
    currentDirection: Masterdata.MoveDirection?,
    mambaPosition: Point,
    spiderPosition: Point,
    options: List<MambaDirectionOption>,
    seekSpider: Boolean,
    randomUnit: Double,
    minimumUsefulClearDistance: Int = 1
): Masterdata.MoveDirection? {
    val usefulMinimum = minimumUsefulClearDistance.coerceAtLeast(1)
    val available = options.filter { it.clearDistance >= usefulMinimum }
    if (available.isEmpty()) {
        return longestEscapeDirection(options, currentDirection)
    }

    return chooseWeightedDirection(
        currentDirection = currentDirection,
        mambaPosition = mambaPosition,
        spiderPosition = spiderPosition,
        options = available,
        seekSpider = seekSpider,
        randomUnit = randomUnit
    )
}

private fun chooseWeightedDirection(
    currentDirection: Masterdata.MoveDirection?,
    mambaPosition: Point,
    spiderPosition: Point,
    options: List<MambaDirectionOption>,
    seekSpider: Boolean,
    randomUnit: Double
): Masterdata.MoveDirection? {
    val available = options.filter { it.clearDistance > 0 }
    if (available.isEmpty()) {
        return null
    }

    val opposite = currentDirection?.opposite()
    val naturalOptions = available.filterNot { it.direction == opposite }.ifEmpty { available }

    val preferredSpiderDirections = preferredDirectionsToward(mambaPosition, spiderPosition)

    val weighted = naturalOptions.map { option ->
        val turnWeight = when {
            option.direction == currentDirection -> STRAIGHT_WEIGHT
            option.direction == opposite -> REVERSE_WEIGHT
            else -> TURN_WEIGHT
        }
        val spaceWeight = (option.clearDistance / 220.0).coerceIn(0.75, 1.65)
        val spiderWeight = spiderAttractionWeight(
            direction = option.direction,
            preferredSpiderDirections = preferredSpiderDirections,
            seekSpider = seekSpider
        )
        option to turnWeight * spaceWeight * spiderWeight
    }
    val totalWeight = weighted.sumOf { it.second }
    var cursor = randomUnit.coerceIn(0.0, 0.999999) * totalWeight
    weighted.forEach { (option, weight) ->
        cursor -= weight
        if (cursor < 0.0) {
            return option.direction
        }
    }
    return weighted.last().first.direction
}

private fun spiderAttractionWeight(
    direction: Masterdata.MoveDirection,
    preferredSpiderDirections: List<Masterdata.MoveDirection>,
    seekSpider: Boolean
): Double {
    return when (preferredSpiderDirections.indexOf(direction)) {
        0 -> if (seekSpider) SPIDER_PRIMARY_SEEK_WEIGHT else SPIDER_PRIMARY_WEIGHT
        1 -> if (seekSpider) SPIDER_SECONDARY_SEEK_WEIGHT else SPIDER_SECONDARY_WEIGHT
        else -> 1.0
    }
}

private fun longestEscapeDirection(
    options: List<MambaDirectionOption>,
    currentDirection: Masterdata.MoveDirection?
): Masterdata.MoveDirection? {
    val positiveOptions = options.filter { it.clearDistance > 0 }
    if (positiveOptions.isEmpty()) {
        return null
    }
    val opposite = currentDirection?.opposite()
    return positiveOptions
        .filterNot { it.direction == opposite }
        .ifEmpty { positiveOptions }
        .maxWithOrNull(
            compareBy<MambaDirectionOption> { it.clearDistance }
                .thenBy { if (it.direction == currentDirection) 1 else 0 }
        )
        ?.direction
}

private fun preferredDirectionsToward(from: Point, target: Point): List<Masterdata.MoveDirection> {
    val horizontal = when {
        target.x > from.x -> Masterdata.MoveDirection.EAST
        target.x < from.x -> Masterdata.MoveDirection.WEST
        else -> null
    }
    val vertical = when {
        target.y > from.y -> Masterdata.MoveDirection.SOUTH
        target.y < from.y -> Masterdata.MoveDirection.NORTH
        else -> null
    }
    return if (abs(target.x - from.x) >= abs(target.y - from.y)) {
        listOfNotNull(horizontal, vertical)
    } else {
        listOfNotNull(vertical, horizontal)
    }
}

private fun Masterdata.MoveDirection.opposite(): Masterdata.MoveDirection {
    return when (this) {
        Masterdata.MoveDirection.NORTH -> Masterdata.MoveDirection.SOUTH
        Masterdata.MoveDirection.SOUTH -> Masterdata.MoveDirection.NORTH
        Masterdata.MoveDirection.EAST -> Masterdata.MoveDirection.WEST
        Masterdata.MoveDirection.WEST -> Masterdata.MoveDirection.EAST
    }
}

private const val STRAIGHT_WEIGHT = 3.25
private const val TURN_WEIGHT = 1.55
private const val REVERSE_WEIGHT = 0.18
private const val SPIDER_PRIMARY_WEIGHT = 1.65
private const val SPIDER_SECONDARY_WEIGHT = 1.28
private const val SPIDER_PRIMARY_SEEK_WEIGHT = 3.30
private const val SPIDER_SECONDARY_SEEK_WEIGHT = 2.05
