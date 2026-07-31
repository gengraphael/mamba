package com.geng.mamba.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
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
    @Test
    fun stageTransitionHasOneOwnerUntilExplicitFinish() {
        val gate = StageTransitionGate()

        assertTrue(gate.tryBegin())
        assertTrue(gate.isActive())
        assertFalse(gate.tryBegin())
        gate.finish()
        assertFalse(gate.isActive())
        assertTrue(gate.tryBegin())
    }

    @Test
    fun concurrentStageTransitionAttemptsProduceExactlyOneWinner() {
        val gate = StageTransitionGate()
        val winners = AtomicInteger(0)
        val finished = CountDownLatch(16)

        repeat(16) {
            Thread {
                if (gate.tryBegin()) {
                    winners.incrementAndGet()
                }
                finished.countDown()
            }.start()
        }

        assertTrue("stage contenders must not hang", finished.await(2, TimeUnit.SECONDS))
        assertTrue(winners.get() == 1)
        gate.finish()
        assertTrue(gate.tryBegin())
    }
    @Test
    fun lifecycleCloseWaitsForCommitAndRejectsConcurrentWork() {
        val gate = LifecycleCommitGate()
        val commitEntered = CountDownLatch(1)
        val releaseCommit = CountDownLatch(1)
        val commitFinished = CountDownLatch(1)
        val closeStarted = CountDownLatch(1)
        val closeFinished = CountDownLatch(1)
        val competingFinished = CountDownLatch(1)
        val committed = AtomicInteger(0)
        val competingCommits = AtomicInteger(0)

        Thread {
            gate.runIfOpen {
                commitEntered.countDown()
                releaseCommit.await(2, TimeUnit.SECONDS)
                committed.incrementAndGet()
            }
            commitFinished.countDown()
        }.start()
        assertTrue(commitEntered.await(1, TimeUnit.SECONDS))

        Thread {
            closeStarted.countDown()
            gate.closeAndAwait()
            closeFinished.countDown()
        }.start()
        assertTrue(closeStarted.await(1, TimeUnit.SECONDS))
        val closeDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(1)
        while (gate.isOpen() && System.nanoTime() < closeDeadline) {
            Thread.yield()
        }
        assertFalse("close must reject new work before waiting", gate.isOpen())
        assertTrue("close must still wait for the held monitor", closeFinished.count == 1L)

        Thread {
            gate.runIfOpen { competingCommits.incrementAndGet() }
            competingFinished.countDown()
        }.start()
        releaseCommit.countDown()

        assertTrue(commitFinished.await(1, TimeUnit.SECONDS))
        assertTrue(closeFinished.await(1, TimeUnit.SECONDS))
        assertTrue(competingFinished.await(1, TimeUnit.SECONDS))
        assertEquals(1, committed.get())
        assertEquals(0, competingCommits.get())
        assertNull(gate.runIfOpen { 2 })

        gate.reopen()
        assertEquals(3, gate.runIfOpen { 3 })
    }

    @Test
    fun throwingCommitReleasesMonitorAndParallelCloseIsIdempotent() {
        val gate = LifecycleCommitGate()
        var threw = false
        try {
            gate.runIfOpen { throw IllegalStateException("simulated commit failure") }
        } catch (_: IllegalStateException) {
            threw = true
        }
        assertTrue(threw)

        val closesFinished = CountDownLatch(8)
        repeat(8) {
            Thread {
                gate.closeAndAwait()
                closesFinished.countDown()
            }.start()
        }
        assertTrue("parallel close calls must never hang", closesFinished.await(2, TimeUnit.SECONDS))
        assertFalse(gate.isOpen())
        assertNull(gate.runIfOpen { 1 })
    }

    @Test
    fun rewardFallbackIsBoundedPreservesMetadataAndCallsProviderOnce() {
        val celebration = NetClosureCelebration(
            center = Point(5, 7),
            capturedAreaPercent = 2.0,
            awardedPoints = 175,
            comboCount = 2,
            missionCompleted = false,
            huntStarted = false
        )
        val calls = AtomicInteger(0)
        val bonus = safeSpiderNetReward(120) {
            calls.incrementAndGet()
            SpiderNetReward(175, celebration)
        }
        val failed = safeSpiderNetReward(120) {
            throw IllegalStateException("simulated bonus failure")
        }
        val invalid = safeSpiderNetReward(120) { SpiderNetReward(Int.MIN_VALUE) }
        val negativeBase = safeSpiderNetReward(Int.MIN_VALUE) { SpiderNetReward(Int.MIN_VALUE) }
        val maximum = safeSpiderNetReward(Int.MAX_VALUE) { SpiderNetReward(Int.MAX_VALUE) }

        assertEquals(1, calls.get())
        assertEquals(175, bonus.awardedPoints)
        assertTrue(bonus.celebration === celebration)
        assertEquals(120, failed.awardedPoints)
        assertEquals(120, invalid.awardedPoints)
        assertEquals(0, negativeBase.awardedPoints)
        assertEquals(Int.MAX_VALUE, maximum.awardedPoints)
    }

    @Test
    fun startCannotPassStopBeforeBothCommitGatesAreClosed() {
        val transition = MovementLifecycleTransition()
        val moving = AtomicBoolean(true)
        val worldOpen = AtomicBoolean(true)
        val pointsOpen = AtomicBoolean(true)
        val closeEntered = CountDownLatch(1)
        val releaseClose = CountDownLatch(1)
        val stopFinished = CountDownLatch(1)
        val startCalling = CountDownLatch(1)
        val startFinished = CountDownLatch(1)

        Thread {
            transition.stopAndClose(
                stopMovement = { moving.set(false) },
                closeCommits = {
                    closeEntered.countDown()
                    releaseClose.await(1, TimeUnit.SECONDS)
                    worldOpen.set(false)
                    pointsOpen.set(false)
                }
            )
            stopFinished.countDown()
        }.start()
        assertTrue(closeEntered.await(1, TimeUnit.SECONDS))

        val starter = Thread {
            startCalling.countDown()
            transition.openAndStart(
                openCommits = {
                    worldOpen.set(true)
                    pointsOpen.set(true)
                },
                startMovement = { moving.set(true) }
            )
            startFinished.countDown()
        }
        starter.start()
        assertTrue(startCalling.await(1, TimeUnit.SECONDS))
        assertTrue("starter must contend on the lifecycle monitor", awaitBlocked(starter))
        assertFalse(moving.get())
        assertEquals(1L, startFinished.count)

        releaseClose.countDown()
        assertTrue(stopFinished.await(1, TimeUnit.SECONDS))
        assertTrue(startFinished.await(1, TimeUnit.SECONDS))
        assertTrue(moving.get())
        assertTrue(worldOpen.get())
        assertTrue(pointsOpen.get())
    }

    private fun awaitBlocked(thread: Thread): Boolean {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(1)
        while (System.nanoTime() < deadline) {
            if (thread.state == Thread.State.BLOCKED) {
                return true
            }
            if (!thread.isAlive) {
                return false
            }
            Thread.yield()
        }
        return false
    }
}