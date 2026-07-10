package com.geng.mamba.game

import com.geng.mamba.helper.Masterdata
import kotlin.math.abs

data class MambaDirectionOption(
    val direction: Masterdata.MoveDirection,
    val clearDistance: Int
)

/**
 * Waehlt meist eine gerade oder seitlich abbiegende Richtung. Nur in seltenen Suchmomenten wird
 * eine freie Richtung zur Spinne bevorzugt; eine Kehrtwende bleibt Sackgassen vorbehalten.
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

    if (seekSpider) {
        preferredDirectionsToward(mambaPosition, spiderPosition)
            .firstOrNull { preferred -> naturalOptions.any { it.direction == preferred } }
            ?.let { return it }
    }

    val weighted = naturalOptions.map { option ->
        val turnWeight = when {
            option.direction == currentDirection -> 8.0
            option.direction == opposite -> 0.25
            else -> 1.15
        }
        val spaceWeight = (option.clearDistance / 220.0).coerceIn(0.75, 1.65)
        option to turnWeight * spaceWeight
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
