package com.geng.mamba.game

import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * Coordinates cutting and closing the current spider trail without holding a lock
 * for the comparatively expensive polygon calculation. A reserved closure always
 * wins, so an ambiguous collision is resolved in favour of the spider.
 */
class NetInteractionArbiter {
    private val monitor = Any()
    private var closureReserved = false

    fun tryBeginClosure(): Boolean = synchronized(monitor) {
        if (closureReserved) {
            false
        } else {
            closureReserved = true
            true
        }
    }

    fun finishClosure() {
        synchronized(monitor) {
            closureReserved = false
        }
    }

    fun tryCut(action: () -> Unit): Boolean = synchronized(monitor) {
        if (closureReserved) {
            false
        } else {
            action()
            true
        }
    }
}

/** Allows exactly one asynchronous stage transition until its full lifecycle is finished. */
class StageTransitionGate {
    private val active = AtomicBoolean(false)

    fun tryBegin(): Boolean = active.compareAndSet(false, true)
    fun isActive(): Boolean = active.get()
    fun finish() {
        active.set(false)
    }
}

/**
 * Serializes a short state commit with lifecycle shutdown. Closing rejects new commits and
 * waits for an already-running commit to leave the monitor; no lock is held afterwards.
 */
class LifecycleCommitGate {
    private val monitor = Any()
    @Volatile
    private var acceptingCommits = true

    fun <T> runIfOpen(action: () -> T): T? = synchronized(monitor) {
        if (acceptingCommits) action() else null
    }

    fun closeAndAwait() {
        acceptingCommits = false
        synchronized(monitor) {
            acceptingCommits = false
        }
    }

    fun reopen() {
        synchronized(monitor) {
            acceptingCommits = true
        }
    }

    fun isOpen(): Boolean = acceptingCommits
}

/**
 * Serializes complete movement stop/start transitions so commit gates and the running flag
 * cannot be observed in a mixed state. Commit actions must never re-enter these transitions.
 */
class MovementLifecycleTransition {
    private val monitor = Any()

    fun <T> stopAndClose(
        stopMovement: () -> T,
        closeCommits: () -> Unit
    ): T = synchronized(monitor) {
        try {
            stopMovement()
        } finally {
            closeCommits()
        }
    }

    fun openAndStart(
        openCommits: () -> Unit,
        startMovement: () -> Unit
    ) {
        synchronized(monitor) {
            openCommits()
            startMovement()
        }
    }
}
/** Falls back to at least the base reward if optional bonus logic fails or returns bad data. */
fun safeSpiderNetReward(
    basePoints: Int,
    rewardProvider: () -> SpiderNetReward
): SpiderNetReward {
    val safeBasePoints = basePoints.coerceAtLeast(0)
    return try {
        val reward = rewardProvider()
        reward.copy(awardedPoints = reward.awardedPoints.coerceAtLeast(safeBasePoints))
    } catch (_: Exception) {
        SpiderNetReward(safeBasePoints)
    }
}

/** Invalidates UI work that belongs to an older movement or respawn state. */
class LatestMovementGeneration {
    private val generation = AtomicLong(0L)

    fun current(): Long = generation.get()
    fun next(): Long = generation.incrementAndGet()
    fun isCurrent(candidate: Long): Boolean = generation.get() == candidate
}
/** Keeps at most one scheduled consumer while replacing queued values with the newest state. */
class LatestPendingUpdate<T> {
    private val latest = AtomicReference<T?>(null)
    private val scheduled = AtomicBoolean(false)

    fun offer(value: T): Boolean {
        latest.set(value)
        return scheduled.compareAndSet(false, true)
    }

    fun takeLatest(): T? = latest.getAndSet(null)

    fun discardAll() {
        latest.set(null)
        scheduled.set(false)
    }

    fun releaseAndShouldReschedule(): Boolean {
        scheduled.set(false)
        return latest.get() != null && scheduled.compareAndSet(false, true)
    }
}
fun shouldResolveSpiderCatch(
    snapshotHit: Boolean,
    currentHit: Boolean,
    netClosureActive: Boolean,
): Boolean = snapshotHit && currentHit && !netClosureActive