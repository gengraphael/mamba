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