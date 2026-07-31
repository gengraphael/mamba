package com.geng.mamba.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameFeelRulesTest {
    @Test
    fun everyProfileStaysInsideTheRenderingBudget() {
        val adversarialAreas = listOf(
            Double.NEGATIVE_INFINITY,
            -100.0,
            0.0,
            2.5,
            100.0,
            Double.POSITIVE_INFINITY,
            Double.NaN
        )
        val adversarialCombos = listOf(Int.MIN_VALUE, -1, 0, 1, 5, 100, Int.MAX_VALUE)

        EffectKind.entries.forEach { kind ->
            adversarialAreas.forEach { area ->
                adversarialCombos.forEach { combo ->
                    val profile = GameFeelRules.profileFor(
                        event = GameFeelEvent(
                            kind = kind,
                            capturedAreaPercent = area,
                            comboCount = combo
                        ),
                        reducedMotion = false
                    )

                    assertTrue(profile.durationMillis in 1L..800L)
                    assertTrue(profile.revealDelayMillis in 0L..80L)
                    assertTrue(profile.flashAlpha in 0..150)
                    assertTrue(profile.punchScale in 1.0f..1.035f)
                    assertTrue(profile.ringCount in 0..3)
                    assertTrue(profile.sparkleCount in 0..12)
                    assertTrue(profile.priority >= 0)
                }
            }
        }
    }

    @Test
    fun captureAndComboIncreaseEmphasisMonotonicallyButRemainBounded() {
        val profiles = listOf(
            GameFeelEvent(EffectKind.NET_CLOSED, capturedAreaPercent = 0.1, comboCount = 1),
            GameFeelEvent(EffectKind.NET_CLOSED, capturedAreaPercent = 3.5, comboCount = 2),
            GameFeelEvent(EffectKind.NET_CLOSED, capturedAreaPercent = 7.5, comboCount = 3),
            GameFeelEvent(EffectKind.NET_CLOSED, capturedAreaPercent = 100.0, comboCount = 99)
        ).map { GameFeelRules.profileFor(it, reducedMotion = false) }

        profiles.zipWithNext().forEach { (weaker, stronger) ->
            assertTrue(stronger.flashAlpha >= weaker.flashAlpha)
            assertTrue(stronger.punchScale >= weaker.punchScale)
            assertTrue(stronger.ringCount >= weaker.ringCount)
            assertTrue(stronger.sparkleCount >= weaker.sparkleCount)
            assertTrue(stronger.priority >= weaker.priority)
        }

        assertTrue(profiles.last().flashAlpha <= 150)
        assertTrue(profiles.last().punchScale <= 1.035f)
        assertTrue(profiles.last().ringCount <= 3)
        assertTrue(profiles.last().sparkleCount <= 12)
    }

    @Test
    fun comboCountAloneEscalatesFeedbackAtTheSameCapturedArea() {
        val comboTwo = GameFeelRules.profileFor(
            GameFeelEvent(
                kind = EffectKind.COMBO,
                capturedAreaPercent = 5.0,
                comboCount = 2
            ),
            reducedMotion = false
        )
        val comboFive = GameFeelRules.profileFor(
            GameFeelEvent(
                kind = EffectKind.COMBO,
                capturedAreaPercent = 5.0,
                comboCount = 5
            ),
            reducedMotion = false
        )

        assertTrue(comboFive.flashAlpha > comboTwo.flashAlpha)
        assertTrue(comboFive.punchScale > comboTwo.punchScale)
        assertTrue(comboFive.ringCount >= comboTwo.ringCount)
        assertTrue(comboFive.sparkleCount > comboTwo.sparkleCount)
    }

    @Test
    fun areaAndRewardLabelsUseSeparateBoundedPhases() {
        for (step in 0..1_000) {
            val effectProgress = step / 1_000f
            val primary = GameFeelRules.primaryLabelProgress(effectProgress, hasRewardLabel = true)
            val reward = GameFeelRules.rewardLabelProgress(effectProgress)
            val primaryVisible = primary > 0f && primary < 1f
            val rewardVisible = reward > 0f && reward < 1f

            assertFalse(primaryVisible && rewardVisible)
            assertTrue(primary in 0f..1f)
            assertTrue(reward in 0f..1f)
        }

        assertEquals(0.5f, GameFeelRules.primaryLabelProgress(0.5f, false), 0.0f)
        assertEquals(0.0f, GameFeelRules.rewardLabelProgress(Float.NaN), 0.0f)
        assertEquals(0.0f, GameFeelRules.primaryLabelProgress(Float.POSITIVE_INFINITY, true), 0.0f)
    }

    @Test
    fun rewardTimelinePreservesShortMotionAndReadableText() {
        listOf(false, true).forEach { reducedMotion ->
            val profile = GameFeelRules.profileFor(
                GameFeelEvent(
                    kind = EffectKind.COMBO,
                    capturedAreaPercent = 5.0,
                    comboCount = 3
                ),
                reducedMotion = reducedMotion
            )
            val totalDuration = GameFeelRules.totalDurationFor(profile, hasRewardLabel = true)
            val impactDuration = totalDuration - profile.revealDelayMillis
            var readableMillis = 0L
            for (elapsed in 0L until impactDuration) {
                val effectProgress = elapsed.toFloat() / impactDuration.toFloat()
                val rewardProgress = GameFeelRules.rewardLabelProgress(effectProgress)
                val textProgress = ((rewardProgress - 0.06f) / 0.82f).coerceIn(0f, 1f)
                if (textProgress > 0f && textProgress < 1f) {
                    readableMillis += 1L
                }
            }

            assertEquals(780L, totalDuration)
            assertTrue("reward text needs a readable hold", readableMillis >= 220L)
            assertTrue("motion profile remains independently short", profile.durationMillis <= 550L)
        }

        val profileWithoutReward = GameFeelRules.profileFor(
            GameFeelEvent(kind = EffectKind.NET_CLOSED, capturedAreaPercent = 1.0),
            reducedMotion = false
        )
        assertEquals(
            profileWithoutReward.durationMillis,
            GameFeelRules.totalDurationFor(profileWithoutReward, hasRewardLabel = false)
        )
    }

    @Test
    fun reducedMotionRemovesPunchParticlesAndArtificialDelay() {
        EffectKind.entries.forEach { kind ->
            val profile = GameFeelRules.profileFor(
                GameFeelEvent(
                    kind = kind,
                    capturedAreaPercent = 100.0,
                    comboCount = Int.MAX_VALUE
                ),
                reducedMotion = true
            )

            assertEquals(1.0f, profile.punchScale, 0.0f)
            assertEquals(0, profile.sparkleCount)
            assertEquals(0, profile.flashAlpha)
            assertTrue(profile.reducedMotion)
            assertEquals(0L, profile.revealDelayMillis)
            assertTrue(profile.durationMillis in 1L..300L)
            assertTrue(profile.flashAlpha in 0..150)
            assertTrue(profile.ringCount in 0..3)
        }
    }

    @Test
    fun stageCompletionHasTheHighestPriority() {
        val net = GameFeelRules.profileFor(
            GameFeelEvent(
                kind = EffectKind.NET_CLOSED,
                capturedAreaPercent = 100.0,
                comboCount = Int.MAX_VALUE
            ),
            reducedMotion = false
        )
        val combo = GameFeelRules.profileFor(
            GameFeelEvent(
                kind = EffectKind.COMBO,
                capturedAreaPercent = 100.0,
                comboCount = Int.MAX_VALUE
            ),
            reducedMotion = false
        )
        val stage = GameFeelRules.profileFor(
            GameFeelEvent(kind = EffectKind.STAGE_COMPLETED),
            reducedMotion = false
        )

        assertTrue(stage.priority > net.priority)
        assertTrue(stage.priority > combo.priority)
    }

    @Test
    fun queueNeverExceedsFourAndEvictsTheOldestAtEqualPriority() {
        val queue = BoundedEffectQueue()
        repeat(GameFeelRules.MAX_ACTIVE_EFFECTS) { id ->
            assertTrue(
                queue.offer(
                    TimedEffect(
                        id = id.toLong(),
                        startedAtMillis = id.toLong(),
                        durationMillis = 1_000L,
                        priority = 1
                    )
                )
            )
        }

        assertTrue(
            queue.offer(
                TimedEffect(
                    id = 99L,
                    startedAtMillis = 99L,
                    durationMillis = 1_000L,
                    priority = 1
                )
            )
        )

        assertEquals(4, GameFeelRules.MAX_ACTIVE_EFFECTS)
        assertEquals(GameFeelRules.MAX_ACTIVE_EFFECTS, queue.size)
        assertFalse(queue.snapshot().any { it.id == 0L })
        assertTrue(queue.snapshot().any { it.id == 99L })
    }

    @Test
    fun higherPriorityEffectDisplacesLowerPriorityEffect() {
        val queue = BoundedEffectQueue()
        repeat(GameFeelRules.MAX_ACTIVE_EFFECTS) { id ->
            queue.offer(
                TimedEffect(
                    id = id.toLong(),
                    startedAtMillis = id.toLong(),
                    durationMillis = 1_000L,
                    priority = 1
                )
            )
        }

        assertTrue(
            queue.offer(
                TimedEffect(
                    id = 100L,
                    startedAtMillis = 100L,
                    durationMillis = 1_000L,
                    priority = 10
                )
            )
        )

        assertEquals(GameFeelRules.MAX_ACTIVE_EFFECTS, queue.size)
        assertFalse(queue.snapshot().any { it.id == 0L })
        assertTrue(queue.snapshot().any { it.id == 100L })
    }

    @Test
    fun lowerPriorityEffectCannotDisplaceHigherPriorityEffects() {
        val queue = BoundedEffectQueue()
        repeat(GameFeelRules.MAX_ACTIVE_EFFECTS) { id ->
            queue.offer(
                TimedEffect(
                    id = id.toLong(),
                    startedAtMillis = id.toLong(),
                    durationMillis = 1_000L,
                    priority = 10
                )
            )
        }

        assertFalse(
            queue.offer(
                TimedEffect(
                    id = 100L,
                    startedAtMillis = 100L,
                    durationMillis = 1_000L,
                    priority = 1
                )
            )
        )

        assertEquals(GameFeelRules.MAX_ACTIVE_EFFECTS, queue.size)
        assertFalse(queue.snapshot().any { it.id == 100L })
    }

    @Test
    fun pruningAndClearAreBoundarySafeAndIdempotent() {
        val queue = BoundedEffectQueue()
        queue.offer(TimedEffect(1L, 100L, 50L, priority = 1))
        queue.offer(TimedEffect(2L, 100L, 51L, priority = 1))

        queue.pruneExpired(nowMillis = 150L)

        assertFalse(queue.snapshot().any { it.id == 1L })
        assertTrue(queue.snapshot().any { it.id == 2L })
        assertEquals(1, queue.size)

        queue.clear()
        queue.clear()

        assertEquals(0, queue.size)
        assertTrue(queue.snapshot().isEmpty())
    }

    @Test
    fun expiryCheckDoesNotOverflowNearLongMaxValue() {
        val queue = BoundedEffectQueue()
        queue.offer(
            TimedEffect(
                id = 1L,
                startedAtMillis = Long.MAX_VALUE - 25L,
                durationMillis = 100L,
                priority = 1
            )
        )

        queue.pruneExpired(nowMillis = Long.MAX_VALUE)

        assertEquals(1, queue.size)
        assertTrue(queue.snapshot().any { it.id == 1L })
    }

    @Test
    fun totalSparkleBudgetCannotBeExceededOrUnderflow() {
        assertEquals(12, GameFeelRules.allowedSparkles(activeSparkles = 0, requestedSparkles = 12))
        assertEquals(1, GameFeelRules.allowedSparkles(activeSparkles = 47, requestedSparkles = 12))
        assertEquals(0, GameFeelRules.allowedSparkles(activeSparkles = 48, requestedSparkles = 12))
        assertEquals(0, GameFeelRules.allowedSparkles(activeSparkles = Int.MAX_VALUE, requestedSparkles = 12))
        assertEquals(0, GameFeelRules.allowedSparkles(activeSparkles = -10, requestedSparkles = -5))
    }

    @Test
    fun customQueueCapacityIsStillClampedToTheGlobalLimit() {
        val queue = BoundedEffectQueue(capacity = Int.MAX_VALUE)
        repeat(20) { id ->
            queue.offer(TimedEffect(id.toLong(), id.toLong(), 1_000L, priority = 1))
        }

        assertEquals(GameFeelRules.MAX_ACTIVE_EFFECTS, queue.size)
    }

    @Test
    fun zeroAndNegativeQueueCapacityRejectEffectsSafely() {
        listOf(0, -1, Int.MIN_VALUE).forEach { capacity ->
            val queue = BoundedEffectQueue(capacity)

            assertFalse(queue.offer(TimedEffect(1L, 0L, 1_000L, priority = 1)))
            assertEquals(0, queue.size)
            assertTrue(queue.snapshot().isEmpty())
        }
    }

    @Test
    fun snapshotCannotMutateQueueOwnership() {
        val queue = BoundedEffectQueue(capacity = 2)
        queue.offer(TimedEffect(1L, 0L, 1_000L, priority = 1))
        queue.offer(TimedEffect(2L, 0L, 1_000L, priority = 1))

        val detachedSnapshot = queue.snapshot() as MutableList<TimedEffect>
        detachedSnapshot.clear()

        assertEquals(2, queue.size)
        assertEquals(listOf(1L, 2L), queue.snapshot().map { it.id })
    }

    @Test
    fun equalMaxValueEffectsStillEvictByInsertionOrder() {
        val queue = BoundedEffectQueue(capacity = 1)
        assertTrue(
            queue.offer(
                TimedEffect(
                    id = 1L,
                    startedAtMillis = Long.MAX_VALUE,
                    durationMillis = Long.MAX_VALUE,
                    priority = Int.MAX_VALUE
                )
            )
        )

        assertTrue(
            queue.offer(
                TimedEffect(
                    id = 2L,
                    startedAtMillis = Long.MAX_VALUE,
                    durationMillis = Long.MAX_VALUE,
                    priority = Int.MAX_VALUE
                )
            )
        )

        assertEquals(listOf(2L), queue.snapshot().map { it.id })
    }

    @Test
    fun expiryCheckDoesNotOverflowAcrossTheWholeLongRange() {
        val queue = BoundedEffectQueue(capacity = 1)
        queue.offer(
            TimedEffect(
                id = 1L,
                startedAtMillis = Long.MIN_VALUE,
                durationMillis = 1L,
                priority = 1
            )
        )

        queue.pruneExpired(nowMillis = Long.MAX_VALUE)

        assertEquals(0, queue.size)
    }}
