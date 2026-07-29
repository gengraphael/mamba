package com.geng.mamba.game

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class ConcurrentGameRulesTest {
    @Test
    fun netClosureWinsAgainstConcurrentCut() {
        val arbiter = NetInteractionArbiter()

        assertTrue(arbiter.tryBeginClosure())
        assertFalse(arbiter.tryCut { error("cut must not run during closure") })
        arbiter.finishClosure()
    }

    @Test
    fun onlyOneClosureCanOwnTheNetTransaction() {
        val arbiter = NetInteractionArbiter()

        assertTrue(arbiter.tryBeginClosure())
        assertFalse(arbiter.tryBeginClosure())
        arbiter.finishClosure()
        assertTrue(arbiter.tryBeginClosure())
    }

    @Test
    fun failedCutDoesNotLeaveArbiterLocked() {
        val arbiter = NetInteractionArbiter()

        try {
            arbiter.tryCut { error("simulated failure") }
        } catch (_: IllegalStateException) {
            // Expected: the arbiter still has to release its short critical section.
        }

        assertTrue(arbiter.tryBeginClosure())
    }

    @Test
    fun staleMovementGenerationCanNeverUpdateTheView() {
        val gate = LatestMovementGeneration()
        val first = gate.current()
        assertTrue(gate.isCurrent(first))

        val second = gate.next()
        assertFalse(gate.isCurrent(first))
        assertTrue(gate.isCurrent(second))
    }
    @Test
    fun pendingUiUpdatesCollapseToTheNewestValue() {
        val updates = LatestPendingUpdate<Int>()

        assertTrue(updates.offer(1))
        assertFalse(updates.offer(2))
        assertFalse(updates.offer(3))
        assertTrue(updates.takeLatest() == 3)
        assertFalse(updates.releaseAndShouldReschedule())
    }

    @Test
    fun updateArrivingDuringReleaseIsRescheduled() {
        val updates = LatestPendingUpdate<Int>()

        assertTrue(updates.offer(1))
        assertTrue(updates.takeLatest() == 1)
        assertFalse(updates.offer(2))
        assertTrue(updates.releaseAndShouldReschedule())
        assertTrue(updates.takeLatest() == 2)
        assertFalse(updates.releaseAndShouldReschedule())
    }
    @Test
    fun confirmedCatchRequiresBothSnapshotsAndNoNetClosure() {
        assertTrue(shouldResolveSpiderCatch(snapshotHit = true, currentHit = true, netClosureActive = false))
        assertFalse(shouldResolveSpiderCatch(snapshotHit = true, currentHit = false, netClosureActive = false))
        assertFalse(shouldResolveSpiderCatch(snapshotHit = false, currentHit = true, netClosureActive = false))
        assertFalse(shouldResolveSpiderCatch(snapshotHit = true, currentHit = true, netClosureActive = true))
    }
    @Test
    fun concurrentCutsCannotPassReservedClosureAndNeverDeadlock() {
        val arbiter = NetInteractionArbiter()
        val cutCount = AtomicInteger(0)
        val finished = CountDownLatch(12)
        assertTrue(arbiter.tryBeginClosure())

        repeat(12) {
            Thread {
                try {
                    arbiter.tryCut { cutCount.incrementAndGet() }
                } finally {
                    finished.countDown()
                }
            }.start()
        }

        assertTrue("cut workers must not hang", finished.await(2, TimeUnit.SECONDS))
        assertTrue("reserved closure must win every conflict", cutCount.get() == 0)
        arbiter.finishClosure()
        assertTrue(arbiter.tryCut { cutCount.incrementAndGet() })
        assertTrue(cutCount.get() == 1)
    }
}