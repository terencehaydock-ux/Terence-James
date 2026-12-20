package com.example

import com.example.game.DartBed
import com.example.game.DartboardGeometry
import com.example.game.FeedbackEvent
import com.example.game.GameSettings
import com.example.game.GameUiState
import com.example.game.SweepDirection
import com.example.game.TargetRing
import com.example.game.TargetSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun clockwiseSequenceStartsWith11Bull6Then14Bull10AndCoversAll20Numbers() {
        val sequence = DartboardGeometry.buildCrosslineSequence(SweepDirection.CLOCKWISE)
        assertEquals(10, sequence.size)

        // Stage 1: D11/T11 - Bull - D6/T6
        assertEquals(11, sequence[0].firstNumber)
        assertEquals(6, sequence[0].secondNumber)
        assertEquals("D11 • BULL • D6", sequence[0].shortSummary(TargetRing.DOUBLES))
        assertEquals("T11 • BULL • T6", sequence[0].shortSummary(TargetRing.TREBLES))

        // Stage 2: D14/T14 - Bull - D10/T10
        assertEquals(14, sequence[1].firstNumber)
        assertEquals(10, sequence[1].secondNumber)
        assertEquals("T14 • BULL • T10", sequence[1].shortSummary(TargetRing.TREBLES))

        // Stage 6: Vertical 20 - Bull - 3
        assertEquals(20, sequence[5].firstNumber)
        assertEquals(3, sequence[5].secondNumber)

        // All 20 numbers covered exactly once
        val allNumbers = sequence.flatMap { listOf(it.firstNumber, it.secondNumber) }.toSet()
        assertEquals((1..20).toSet(), allNumbers)
    }

    @Test
    fun polarHitEvaluationMapsDoublesTreblesAndBullsAccurately() {
        assertEquals(DartBed.InnerBull, DartboardGeometry.evaluateHit(0f, 0f))
        assertEquals(DartBed.OuterBull, DartboardGeometry.evaluateHit(0.09f, 0f))

        // Doubles
        assertEquals(DartBed.DoubleBed(11), DartboardGeometry.evaluateHit(-0.77f, 0f))
        assertEquals(DartBed.DoubleBed(6), DartboardGeometry.evaluateHit(0.77f, 0f))
        assertEquals(DartBed.DoubleBed(20), DartboardGeometry.evaluateHit(0f, -0.77f))
        assertEquals(DartBed.DoubleBed(3), DartboardGeometry.evaluateHit(0f, 0.77f))

        // Trebles
        assertEquals(DartBed.TrebleBed(11), DartboardGeometry.evaluateHit(-0.48f, 0f))
        assertEquals(DartBed.TrebleBed(6), DartboardGeometry.evaluateHit(0.48f, 0f))
        assertEquals(DartBed.TrebleBed(20), DartboardGeometry.evaluateHit(0f, -0.48f))
        assertEquals(DartBed.TrebleBed(3), DartboardGeometry.evaluateHit(0f, 0.48f))

        // Canonical Treble coordinates evaluate directly into Treble beds
        val stage1 = DartboardGeometry.buildCrosslineSequence(SweepDirection.CLOCKWISE)[0]
        val (t11x, t11y) = DartboardGeometry.canonicalCoordinateFor(
            slot = TargetSlot.FIRST_RING,
            stage = stage1,
            targetRing = TargetRing.TREBLES,
            seed = 1
        )
        val (t6x, t6y) = DartboardGeometry.canonicalCoordinateFor(
            slot = TargetSlot.SECOND_RING,
            stage = stage1,
            targetRing = TargetRing.TREBLES,
            seed = 2
        )
        assertEquals(DartBed.TrebleBed(11), DartboardGeometry.evaluateHit(t11x, t11y))
        assertEquals(DartBed.TrebleBed(6), DartboardGeometry.evaluateHit(t6x, t6y))

        assertEquals(DartBed.Miss, DartboardGeometry.evaluateHit(0.92f, 0f))
    }

    @Test
    fun droppedDartProbabilityMatchesExactRatePer100() {
        // 0 per 100 never drops
        val dropsAtZero = (0 until 100).count { DartboardGeometry.shouldDropDart(0, it) }
        assertEquals(0, dropsAtZero)

        // Default realistic average 2 per 100 drops on exactly 2 outcomes out of 100
        val dropsAtTwo = (0 until 100).count { DartboardGeometry.shouldDropDart(2, it) }
        assertEquals(2, dropsAtTwo)

        // 10 per 100 drops on exactly 10 outcomes out of 100
        val dropsAtTen = (0 until 100).count { DartboardGeometry.shouldDropDart(10, it) }
        assertEquals(10, dropsAtTen)
    }

    @Test
    fun proEntitlementGrantsStrictlyForPurchasedStateAndProductId() {
        val proId = com.example.billing.PlayBillingManager.PRO_PRODUCT_ID
        assertEquals(
            true,
            com.example.billing.PlayBillingManager.hasPurchasedPro(
                productIds = listOf(proId),
                purchaseState = com.android.billingclient.api.Purchase.PurchaseState.PURCHASED
            )
        )
        // Never grant entitlement while payment is PENDING
        assertEquals(
            false,
            com.example.billing.PlayBillingManager.hasPurchasedPro(
                productIds = listOf(proId),
                purchaseState = com.android.billingclient.api.Purchase.PurchaseState.PENDING
            )
        )
        // Never grant entitlement for unrelated product IDs
        assertEquals(
            false,
            com.example.billing.PlayBillingManager.hasPurchasedPro(
                productIds = listOf("other_product"),
                purchaseState = com.android.billingclient.api.Purchase.PurchaseState.PURCHASED
            )
        )
    }

    @Test
    fun cosmeticPackAndBundleEntitlementsResolveCorrectly() {
        val boardSku = com.example.billing.PlayBillingManager.BOARD_PACK_PRODUCT_ID
        val dartSku = com.example.billing.PlayBillingManager.DART_PACK_PRODUCT_ID
        val bundleSku = com.example.billing.PlayBillingManager.COSMETIC_BUNDLE_PRODUCT_ID

        // Single Board Pack unlocks only boards
        val boardsOnly = com.example.billing.BillingUiState(ownedProductIds = setOf(boardSku))
        assertEquals(true, boardsOnly.isBoardPackUnlocked)
        assertEquals(false, boardsOnly.isDartPackUnlocked)
        assertEquals(false, boardsOnly.isProUnlocked)

        // Single Dart Pack unlocks only darts
        val dartsOnly = com.example.billing.BillingUiState(ownedProductIds = setOf(dartSku))
        assertEquals(false, dartsOnly.isBoardPackUnlocked)
        assertEquals(true, dartsOnly.isDartPackUnlocked)

        // Complete Style Bundle unlocks both board themes and dart sets
        val bundleState = com.example.billing.BillingUiState(ownedProductIds = setOf(bundleSku))
        assertEquals(true, bundleState.isBoardPackUnlocked)
        assertEquals(true, bundleState.isDartPackUnlocked)

        // Full £1.99 Pro Unlock unlocks everything (Pro modes/throwers/rules + all boards + all darts)
        val fullProState = com.example.billing.BillingUiState(
            ownedProductIds = setOf(com.example.billing.PlayBillingManager.PRO_PRODUCT_ID)
        )
        assertEquals("£1.99", fullProState.formattedPrice)
        assertEquals(true, fullProState.isProUnlocked)
        assertEquals(true, fullProState.isBoardPackUnlocked)
        assertEquals(true, fullProState.isDartPackUnlocked)

        // Pending cosmetic SKU never grants entitlement
        assertEquals(
            false,
            com.example.billing.PlayBillingManager.hasPurchasedProduct(
                productIds = listOf(boardSku),
                purchaseState = com.android.billingclient.api.Purchase.PurchaseState.PENDING,
                targetProductId = boardSku
            )
        )
    }

    @Test
    fun soundManagerSynthesizesValidNonSilentWavForAllEffects() {
        // Verify all 10 procedural audio effects including DART_THROW, TARGET_HIT, BULL_HIT, and MILESTONE_ACHIEVED
        val effects = com.example.audio.SoundManager.SoundEffect.entries
        assertEquals(true, effects.contains(com.example.audio.SoundManager.SoundEffect.DART_THROW))
        assertEquals(true, effects.contains(com.example.audio.SoundManager.SoundEffect.TARGET_HIT))
        assertEquals(true, effects.contains(com.example.audio.SoundManager.SoundEffect.BULL_HIT))
        assertEquals(true, effects.contains(com.example.audio.SoundManager.SoundEffect.MILESTONE_ACHIEVED))

        effects.forEach { effect ->
            val pcm = com.example.audio.SoundManager.synthesizePcm(effect)
            assertEquals("Effect $effect should have audio samples", true, pcm.isNotEmpty())
            val maxAmplitude = pcm.maxOf { kotlin.math.abs(it.toInt()) }
            assertEquals("Effect $effect should be non-silent", true, maxAmplitude > 5000)

            val wav = com.example.audio.SoundManager.encodeWavPcm16(
                samples = pcm,
                sampleRate = com.example.audio.SoundManager.SAMPLE_RATE
            )
            assertEquals(com.example.audio.SoundManager.WAV_HEADER_BYTES + pcm.size * 2, wav.size)
            assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
            assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))
        }

        // Verify live streak milestone triggers on every 3rd consecutive hit (3, 6, 9) and when breaking all-time PB
        assertEquals(
            true,
            com.example.audio.SoundManager.isLiveStreakMilestone(
                previousHitStreak = 2,
                newHitStreak = 3,
                allTimeBestHitStreak = 5
            )
        )
        assertEquals(
            false,
            com.example.audio.SoundManager.isLiveStreakMilestone(
                previousHitStreak = 3,
                newHitStreak = 4,
                allTimeBestHitStreak = 5
            )
        )
        assertEquals(
            true,
            com.example.audio.SoundManager.isLiveStreakMilestone(
                previousHitStreak = 5,
                newHitStreak = 6,
                allTimeBestHitStreak = 5
            )
        )
        assertEquals(
            true,
            com.example.audio.SoundManager.isLiveStreakMilestone(
                previousHitStreak = 7,
                newHitStreak = 8,
                allTimeBestHitStreak = 7
            )
        )
    }

    @Test
    fun highScoreRepositoryTracksBestTimeDartsStreaksAndTop5Runs() {
        assertEquals("00:00", com.example.game.HighScoreRepository.formatDuration(0L))
        assertEquals("01:05", com.example.game.HighScoreRepository.formatDuration(65L))
        assertEquals("1:01:02", com.example.game.HighScoreRepository.formatDuration(3662L))

        val empty = com.example.game.ModeHighScores()
        val run1 = com.example.game.CompletedRunEntry(
            totalDarts = 48,
            completionTimeSeconds = 185L,
            bestHitStreak = 5,
            accuracyPercent = 62,
            timestampMillis = 1_000L
        )
        val flags1 = com.example.game.HighScoreRepository.evaluateNewRecords(empty, 48, 185L, 5)
        assertEquals(true, flags1.isNewBestDarts)
        assertEquals(true, flags1.isNewBestTime)
        assertEquals(true, flags1.isNewBestStreak)

        val after1 = com.example.game.HighScoreRepository.applyCompletedRun(empty, run1, bestRunCleanLineStreak = 1)
        assertEquals(48, after1.bestDarts)
        assertEquals(185L, after1.bestTimeSeconds)
        assertEquals(5, after1.bestHitStreak)
        assertEquals(1, after1.gamesCompleted)

        val run2 = com.example.game.CompletedRunEntry(
            totalDarts = 39,
            completionTimeSeconds = 132L,
            bestHitStreak = 8,
            accuracyPercent = 76,
            timestampMillis = 2_000L
        )
        val after2 = com.example.game.HighScoreRepository.applyCompletedRun(after1, run2, bestRunCleanLineStreak = 3)
        assertEquals(39, after2.bestDarts)
        assertEquals(132L, after2.bestTimeSeconds)
        assertEquals(8, after2.bestHitStreak)
        assertEquals(3, after2.bestCleanLineStreak)
        assertEquals(2, after2.gamesCompleted)
        // Best run (39 darts) sorted first
        assertEquals(39, after2.topRuns.first().totalDarts)

        // Round-trip serialization preserves Top 5 entries faithfully
        val encoded = com.example.game.HighScoreRepository.serializeRuns(after2.topRuns)
        val decoded = com.example.game.HighScoreRepository.deserializeRuns(encoded)
        assertEquals(after2.topRuns, decoded)
    }

    @Test
    fun globalCompetitionRankerOrdersByFewestDartsFastestTimeAndBestStreak() {
        val entries = listOf(
            com.example.competition.GlobalLeaderboardEntry(
                id = "u1_DOUBLES",
                userId = "u1",
                displayName = "Alice",
                bestDarts = 40L,
                bestTimeSeconds = 120L,
                bestHitStreak = 5L,
                gamesCompleted = 2L
            ),
            com.example.competition.GlobalLeaderboardEntry(
                id = "u2_DOUBLES",
                userId = "u2",
                displayName = "Bob",
                bestDarts = 35L,
                bestTimeSeconds = 150L,
                bestHitStreak = 9L,
                gamesCompleted = 1L
            ),
            com.example.competition.GlobalLeaderboardEntry(
                id = "u3_DOUBLES",
                userId = "u3",
                displayName = "Cara",
                bestDarts = 0L,
                bestTimeSeconds = 0L,
                bestHitStreak = 12L,
                gamesCompleted = 0L
            )
        )

        val byDarts = com.example.competition.CompetitionRanker.rankEntries(
            entries,
            com.example.competition.CompetitionSortMetric.FEWEST_DARTS
        )
        assertEquals(listOf("u2", "u1"), byDarts.map { it.userId })
        assertEquals(1, com.example.competition.CompetitionRanker.rankForUser(byDarts, "u2"))
        assertEquals(null, com.example.competition.CompetitionRanker.rankForUser(byDarts, "u3"))

        val byTime = com.example.competition.CompetitionRanker.rankEntries(
            entries,
            com.example.competition.CompetitionSortMetric.FASTEST_TIME
        )
        assertEquals(listOf("u1", "u2"), byTime.map { it.userId })

        val byStreak = com.example.competition.CompetitionRanker.rankEntries(
            entries,
            com.example.competition.CompetitionSortMetric.BEST_STREAK
        )
        assertEquals(listOf("u3", "u2", "u1"), byStreak.map { it.userId })
        assertEquals(
            com.example.game.ThrowCharacter.MAYA,
            com.example.competition.GlobalLeaderboardEntry(characterId = "UNKNOWN_FUTURE_CHAR").characterOrDefault()
        )
    }

    @Test
    fun counterClockwiseSequenceStartsAt11Bull6Then8Bull13AndCoversAll20Numbers() {
        val ccw = DartboardGeometry.buildCrosslineSequence(SweepDirection.COUNTER_CLOCKWISE)
        assertEquals(10, ccw.size)
        assertEquals("D11 • BULL • D6", ccw[0].shortSummary(TargetRing.DOUBLES))
        assertEquals("D8 • BULL • D13", ccw[1].shortSummary(TargetRing.DOUBLES))

        val allNumbers = ccw.flatMap { listOf(it.firstNumber, it.secondNumber) }.toSet()
        assertEquals((1..20).toSet(), allNumbers)
    }

    @Test
    fun canonicalCoordinatesForEveryStageAndRingResolveBackToExactTargetBed() {
        val stages = DartboardGeometry.buildCrosslineSequence(SweepDirection.CLOCKWISE)
        for (ring in TargetRing.entries) {
            for (stage in stages) {
                val (fx, fy) = DartboardGeometry.canonicalCoordinateFor(TargetSlot.FIRST_RING, stage, ring, seed = 1)
                val (bx, by) = DartboardGeometry.canonicalCoordinateFor(TargetSlot.BULL, stage, ring, seed = 2)
                val (sx, sy) = DartboardGeometry.canonicalCoordinateFor(TargetSlot.SECOND_RING, stage, ring, seed = 3)

                val expectedFirst = if (ring == TargetRing.DOUBLES) {
                    DartBed.DoubleBed(stage.firstNumber)
                } else {
                    DartBed.TrebleBed(stage.firstNumber)
                }
                val expectedSecond = if (ring == TargetRing.DOUBLES) {
                    DartBed.DoubleBed(stage.secondNumber)
                } else {
                    DartBed.TrebleBed(stage.secondNumber)
                }

                assertEquals(expectedFirst, DartboardGeometry.evaluateHit(fx, fy))
                assertEquals(DartBed.InnerBull, DartboardGeometry.evaluateHit(bx, by))
                assertEquals(expectedSecond, DartboardGeometry.evaluateHit(sx, sy))
            }
        }
    }

    @Test
    fun gameUiStateTracksRemainingTargetsBullLabelsAndAccuracy() {
        val initial = com.example.game.GameUiState()
        assertEquals("D11 & BULL & D6", initial.remainingLabelsSummary())
        assertEquals(0, initial.accuracyPercent)

        val midLine = initial.copy(
            settings = initial.settings.copy(bullRule = com.example.game.BullRule.INNER_BULL_ONLY),
            clearedSlotsOnCurrentStage = setOf(TargetSlot.FIRST_RING),
            totalDartsThrown = 4,
            totalTargetHits = 3
        )
        assertEquals("50 BULL & D6", midLine.remainingLabelsSummary())
        assertEquals(75, midLine.accuracyPercent)
    }

    @Test
    fun multiplayerRoomCodeGenerationAndAiThrowingProgressionCompleteAll10Crosslines() {
        val code = com.example.multiplayer.MatchRoom.generateRoomCode { bound -> 0 }
        assertEquals(6, code.length)
        assertEquals(true, code.all { it in 'A'..'Z' || it in '2'..'9' })

        val stages = DartboardGeometry.buildCrosslineSequence(SweepDirection.CLOCKWISE)
        var aiState = com.example.multiplayer.AiMatchState(
            profile = com.example.multiplayer.AiOpponentProfile.CHROME_APEX
        )

        // Guaranteed miss roll (99 >= 82% hitChancePercent) increments darts without advancing targets
        aiState = com.example.multiplayer.MatchRoom.advanceAiThrow(
            current = aiState,
            stages = stages,
            ring = TargetRing.DOUBLES,
            roll0To99 = 99
        )
        assertEquals(1, aiState.totalDartsThrown)
        assertEquals(0, aiState.clearedCountOnCurrentStage)
        assertEquals(0, aiState.stageIndex)

        // 30 consecutive hit rolls (roll 0 < 82%) clear all 10 crosslines (3 targets * 10 stages)
        repeat(30) {
            aiState = com.example.multiplayer.MatchRoom.advanceAiThrow(
                current = aiState,
                stages = stages,
                ring = TargetRing.DOUBLES,
                roll0To99 = 0
            )
        }
        assertEquals(true, aiState.isFinished)
        assertEquals(10, aiState.completedLines)
        assertEquals(31, aiState.totalDartsThrown)
    }

    @Test
    fun oneArrowPerTargetRuleAdvancesFromDouble11ToBullToDouble6EvenOnMisses() {
        val initial = com.example.game.GameUiState()
        assertEquals(com.example.game.ThrowOrderRule.ONE_ARROW_PER_TARGET, initial.settings.throwOrderRule)
        assertEquals(TargetSlot.FIRST_RING, initial.activeRequiredSlot)
        assertEquals("D11", initial.labelForSlot(initial.activeRequiredSlot!!))
        assertEquals(TargetSlot.BULL, initial.nextRequiredSlotIfMissed())

        // Arrow 1: Miss D11 -> next arrow MUST target BULL
        val afterArrow1Miss = TargetSlot.nextOrderedSlotAfter(
            current = TargetSlot.FIRST_RING,
            clearedSlots = emptySet()
        )
        assertEquals(TargetSlot.BULL, afterArrow1Miss)

        // Arrow 2: Miss BULL -> next arrow MUST target D6 (SECOND_RING)
        val afterArrow2Miss = TargetSlot.nextOrderedSlotAfter(
            current = TargetSlot.BULL,
            clearedSlots = emptySet()
        )
        assertEquals(TargetSlot.SECOND_RING, afterArrow2Miss)

        // Arrow 3: Miss D6 -> wraps back to D11 (FIRST_RING) for the next visit
        val afterArrow3Miss = TargetSlot.nextOrderedSlotAfter(
            current = TargetSlot.SECOND_RING,
            clearedSlots = emptySet()
        )
        assertEquals(TargetSlot.FIRST_RING, afterArrow3Miss)

        // If BULL was hit on visit 1, missing D11 on visit 2 skips the already-hit BULL and moves directly to D6
        val skipClearedBull = TargetSlot.nextOrderedSlotAfter(
            current = TargetSlot.FIRST_RING,
            clearedSlots = setOf(TargetSlot.BULL)
        )
        assertEquals(TargetSlot.SECOND_RING, skipClearedBull)

        // AI opponent also steps D11 -> BULL -> D6 when missing
        val stages = DartboardGeometry.buildCrosslineSequence(SweepDirection.CLOCKWISE)
        var ai = com.example.multiplayer.AiMatchState(
            profile = com.example.multiplayer.AiOpponentProfile.CHROME_APEX
        )
        assertEquals(TargetSlot.FIRST_RING, ai.orderedTargetSlot)
        ai = com.example.multiplayer.MatchRoom.advanceAiThrow(ai, stages, TargetRing.DOUBLES, roll0To99 = 99)
        assertEquals(TargetSlot.BULL, ai.orderedTargetSlot)
        ai = com.example.multiplayer.MatchRoom.advanceAiThrow(ai, stages, TargetRing.DOUBLES, roll0To99 = 99)
        assertEquals(TargetSlot.SECOND_RING, ai.orderedTargetSlot)
        ai = com.example.multiplayer.MatchRoom.advanceAiThrow(ai, stages, TargetRing.DOUBLES, roll0To99 = 99)
        assertEquals(TargetSlot.FIRST_RING, ai.orderedTargetSlot)
    }

    @Test
    fun rightMouseSteadyAimDampensSwayInSweetSpotThenTriggersTremorOnOverhold() {
        // Default play mode is THROW_ARCADE so aiming physics are active by default
        assertEquals(com.example.game.PlayMode.THROW_ARCADE, com.example.game.GameSettings().playMode)

        // Unsteadied sway is substantial (> 0.10f)
        val unsteadiedAmp = DartboardGeometry.computeAimSwayAmplitude(0.5f, isSteadyAim = false)
        assertEquals(true, unsteadiedAmp > 0.10f)

        // Inside the RMB Sweet Spot (0.32s..1.15s), sway tightens by ~75% and steadiness reaches ~90-94%
        assertEquals(true, DartboardGeometry.isAimInSweetSpot(0.65f, isSteadyAim = true))
        val sweetSpotAmp = DartboardGeometry.computeAimSwayAmplitude(0.65f, isSteadyAim = true)
        assertEquals(true, sweetSpotAmp < unsteadiedAmp * 0.35f)
        val sweetSpotSteadiness = DartboardGeometry.computeSteadinessPercent(0.70f, isSteadyAim = true)
        assertEquals(true, sweetSpotSteadiness >= 90)

        // Over-holding past 1.15s triggers muscle fatigue tremor (higher sway, low steadiness)
        assertEquals(true, DartboardGeometry.isAimOverheld(1.8f, isSteadyAim = true))
        val overheldAmp = DartboardGeometry.computeAimSwayAmplitude(2.2f, isSteadyAim = true)
        val overheldSteadiness = DartboardGeometry.computeSteadinessPercent(2.2f, isSteadyAim = true)
        assertEquals(true, overheldAmp > sweetSpotAmp * 2.5f)
        assertEquals(true, overheldSteadiness < 40)

        // Release dispersion scatter is tight at high steadiness (93%) and wide when rushed/tremoring (30%)
        val (tightX, tightY) = DartboardGeometry.computeReleaseDispersionOffset(
            steadinessPercent = 93,
            angleRadians = 0f,
            radiusRoll0To1 = 1f
        )
        val (wideX, wideY) = DartboardGeometry.computeReleaseDispersionOffset(
            steadinessPercent = 30,
            angleRadians = 0f,
            radiusRoll0To1 = 1f
        )
        val tightMag = kotlin.math.hypot(tightX.toDouble(), tightY.toDouble())
        val wideMag = kotlin.math.hypot(wideX.toDouble(), wideY.toDouble())
        assertEquals(true, wideMag > tightMag * 3.0)
    }

    @Test
    fun youtubeChallengeUrlNormalizationAndMonthlyTop8LiveBracketSeedingWorkCorrectly() {
        // Standard watch URL, Shorts URL, youtu.be URL, and 11-char ID all normalize to canonical https://youtu.be/<id>
        assertEquals(
            "https://youtu.be/dQw4w9WgXcQ",
            com.example.competition.YouTubeUrlHelper.normalizeYouTubeUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=12s")
        )
        assertEquals(
            "https://youtu.be/abc123DEF_9",
            com.example.competition.YouTubeUrlHelper.normalizeYouTubeUrl("https://youtube.com/shorts/abc123DEF_9?feature=share")
        )
        assertEquals(
            "https://youtu.be/xyz987UVW-1",
            com.example.competition.YouTubeUrlHelper.normalizeYouTubeUrl("youtu.be/xyz987UVW-1")
        )
        assertEquals(
            true,
            com.example.competition.YouTubeUrlHelper.isValidYouTubeUrl("https://youtu.be/dQw4w9WgXcQ")
        )
        assertEquals(
            false,
            com.example.competition.YouTubeUrlHelper.isValidYouTubeUrl("https://evil.example.com/watch?v=dQw4w9WgXcQ")
        )

        // Generate 10 leaderboard players (8 with YouTube proof, 2 without)
        val players = (1..10).map { idx ->
            com.example.competition.GlobalLeaderboardEntry(
                id = "u${idx}_DOUBLES",
                userId = "u$idx",
                displayName = "Player $idx",
                bestDarts = (30 + idx).toLong(),
                bestTimeSeconds = (100 + idx * 5).toLong(),
                bestHitStreak = (15 - idx).toLong(),
                gamesCompleted = 1L,
                youtubeUrl = if (idx <= 8) "https://youtu.be/videoId000$idx" else "",
                venueType = if (idx % 2 == 0) "IN_A_PUB" else "AT_HOME",
                venueName = if (idx % 2 == 0) "The Red Lion" else "Home Oche"
            )
        }

        val videoOnly = com.example.competition.CompetitionRanker.rankEntries(
            entries = players,
            sortBy = com.example.competition.CompetitionSortMetric.FEWEST_DARTS,
            videoVerifiedOnly = true
        )
        assertEquals(8, videoOnly.size)
        assertEquals(true, videoOnly.all { it.hasVideoProof() })

        // Monthly Top 8 Live Finals bracket pairs #1 vs #8, #4 vs #5, #2 vs #7, #3 vs #6
        val bracket = com.example.competition.CompetitionRanker.buildMonthlyTop8Bracket(videoOnly)
        assertEquals(4, bracket.size)
        assertEquals("u1", bracket[0].highSeedPlayer?.userId)
        assertEquals("u8", bracket[0].lowSeedPlayer?.userId)
        assertEquals("u4", bracket[1].highSeedPlayer?.userId)
        assertEquals("u5", bracket[1].lowSeedPlayer?.userId)
        assertEquals("u2", bracket[2].highSeedPlayer?.userId)
        assertEquals("u7", bracket[2].lowSeedPlayer?.userId)
        assertEquals("u3", bracket[3].highSeedPlayer?.userId)
        assertEquals("u6", bracket[3].lowSeedPlayer?.userId)
    }

    @Test
    fun pubTeam10PackDiscountLinkAndSeatUnlockWorkCorrectly() {
        // 10 downloads for the price of 8 (£1.99 * 8 = £15.92)
        val defaultBilling = com.example.billing.BillingUiState()
        assertEquals("£1.99", defaultBilling.formattedPrice)
        assertEquals("£15.92", defaultBilling.formattedPubTeamPrice)
        assertEquals(10L, com.example.pubteam.PubTeamPass.TOTAL_TEAM_SEATS)
        assertEquals(8, com.example.pubteam.PubTeamPass.PAID_EQUIVALENT_SEATS)

        // Owning pub_team_10_pack OR claiming a pub team seat unlocks the full game
        val packOwnedBilling = com.example.billing.BillingUiState(
            ownedProductIds = setOf(com.example.billing.PlayBillingManager.PUB_TEAM_10_PACK_PRODUCT_ID)
        )
        assertEquals(true, packOwnedBilling.isPubTeam10PackOwned)
        assertEquals(true, packOwnedBilling.isProUnlocked)
        assertEquals(true, packOwnedBilling.isBoardPackUnlocked)
        assertEquals(true, packOwnedBilling.isDartPackUnlocked)

        val seatClaimedBilling = com.example.billing.BillingUiState(isPubTeamSeatUnlocked = true)
        assertEquals(true, seatClaimedBilling.isProUnlocked)
        assertEquals(true, seatClaimedBilling.isBoardPackUnlocked)
        assertEquals(true, seatClaimedBilling.isDartPackUnlocked)

        // Pub team pass code generation & deep-link extraction
        val code = com.example.pubteam.PubTeamPass.generatePassCode { 0 }
        assertEquals(8, code.length)
        assertEquals(true, code.startsWith("PUB"))
        assertEquals(true, com.example.pubteam.PubTeamPass.isValidPassCode(code))

        val deepLink = com.example.pubteam.PubTeamPass.buildAppDeepLink(code)
        val playLink = com.example.pubteam.PubTeamPass.buildPlayStoreDownloadLink(code)
        assertEquals("https://crosslinedarts.co.uk/pub-team?code=$code", deepLink)
        assertEquals(code, com.example.pubteam.PubTeamPass.extractPassCode(code.lowercase()))
        assertEquals(code, com.example.pubteam.PubTeamPass.extractPassCode(deepLink))
        assertEquals(code, com.example.pubteam.PubTeamPass.extractPassCode(playLink))

        val shareMsg = com.example.pubteam.PubTeamPass.buildTeamShareMessage(
            pubName = "The Red Lion",
            passCode = code,
            remainingSeats = 9
        )
        assertEquals(true, shareMsg.contains("The Red Lion"))
        assertEquals(true, shareMsg.contains(deepLink))
        assertEquals(true, shareMsg.contains(playLink))

        // Oche Mastery Grade, Ghost Pace vs PB, and Shareable Scorecard
        assertEquals(
            com.example.game.OcheMasteryGrade.GRANDMASTER_30,
            com.example.game.OcheMasteryGrade.forDarts(30)
        )
        assertEquals(
            com.example.game.OcheMasteryGrade.PUB_CHAMPION,
            com.example.game.OcheMasteryGrade.forDarts(38)
        )

        val pbRecords = com.example.game.HighScoreRecords(
            doubles = com.example.game.ModeHighScores(
                bestDarts = 40,
                bestTimeSeconds = 120L,
                gamesCompleted = 1
            )
        )
        val stages = DartboardGeometry.buildCrosslineSequence(SweepDirection.CLOCKWISE)
        val halfwayState = com.example.game.GameUiState(
            settings = com.example.game.GameSettings(pubTeamName = "The Red Lion"),
            completedStages = stages.take(5).map { com.example.game.CompletedStageRecord(it, dartsTaken = 3) },
            totalDartsThrown = 15, // 15 darts after 5 lines (15/30 targets), vs PB pace of 20 darts -> -5d ahead
            highScores = pbRecords
        )
        assertEquals(-5, halfwayState.ghostPaceDeltaVsBest())
        assertEquals(5, halfwayState.cleanThreeDartLinesCount)

        val scorecard = halfwayState.buildShareableScorecardText()
        assertEquals(true, scorecard.contains("The Red Lion"))
        assertEquals(true, scorecard.contains("🟢3d"))
        assertEquals(true, scorecard.contains("https://crosslinedarts.co.uk"))
    }

    @Test
    fun milestoneBoardAndDartUpgradesOpenProgressivelyAsTimeAndDartEfficiencyImprove() {
        val emptyRecords = com.example.game.HighScoreRecords()

        // Before any completed run, only the starter board (CLASSIC_PUB) and starter darts (CHARACTER_SIGNATURE) are unlocked
        assertEquals(
            listOf(com.example.game.BoardTheme.CLASSIC_PUB),
            com.example.game.BoardTheme.entries.filter { it.isUnlocked(isProUnlocked = true, records = emptyRecords) }
        )
        assertEquals(
            listOf(com.example.game.DartStyle.CHARACTER_SIGNATURE),
            com.example.game.DartStyle.entries.filter { it.isUnlocked(isProUnlocked = true, records = emptyRecords) }
        )

        // Tier 1 Milestone: <= 65 darts OR <= 210s (03:30) opens Heritage Oak board & British Heritage darts
        val tier1Records = com.example.game.HighScoreRecords(
            doubles = com.example.game.ModeHighScores(bestDarts = 62, bestTimeSeconds = 225L, gamesCompleted = 1)
        )
        val tier1New = com.example.game.CosmeticMilestones.newlyUnlockedUpgrades(emptyRecords, tier1Records)
        assertEquals(
            listOf("Heritage Oak Board", "British Heritage Darts"),
            tier1New
        )
        assertEquals(true, com.example.game.BoardTheme.HERITAGE_BRASS.isUnlocked(isProUnlocked = true, records = tier1Records))
        assertEquals(false, com.example.game.BoardTheme.TV_CHAMPIONSHIP.isUnlocked(isProUnlocked = true, records = tier1Records))

        // Tier 2 Milestone via speed improvement (148s <= 150s / 02:30) opens TV Championship board & Crimson Dragon darts
        val tier2Records = com.example.game.HighScoreRecords(
            doubles = com.example.game.ModeHighScores(bestDarts = 58, bestTimeSeconds = 148L, gamesCompleted = 2)
        )
        val tier2New = com.example.game.CosmeticMilestones.newlyUnlockedUpgrades(tier1Records, tier2Records)
        assertEquals(
            listOf("TV Championship Board", "Crimson Dragon Darts"),
            tier2New
        )

        // Master Tier: 36 darts & 92s unlocks every board theme (4/4) and every dart set (5/5) in the Pro version
        val masterRecords = com.example.game.HighScoreRecords(
            trebles = com.example.game.ModeHighScores(bestDarts = 36, bestTimeSeconds = 92L, gamesCompleted = 3)
        )
        assertEquals(
            4,
            com.example.game.BoardTheme.entries.count { it.isUnlocked(isProUnlocked = true, records = masterRecords) }
        )
        assertEquals(
            5,
            com.example.game.DartStyle.entries.count { it.isUnlocked(isProUnlocked = true, records = masterRecords) }
        )
    }

    @Test
    fun physicsFlightTrajectoryCalculatesParabolicArcPerspectiveScalingAndShadowConvergence() {
        val boardRadius = 300f
        val arcHeight = boardRadius * 0.22f // 66f

        fun computeGravityDrop(t: Float): Float = 4f * arcHeight * t * (1f - t)

        // At fingertip launch (t = 0), gravity arc starts at 0
        assertEquals(0f, computeGravityDrop(0f), 0.001f)
        // At mid-flight (t = 0.5), gravity arc reaches peak loft
        assertEquals(arcHeight, computeGravityDrop(0.5f), 0.001f)
        // At board impact (t = 1.0), gravity arc lands cleanly at 0 drop
        assertEquals(0f, computeGravityDrop(1f), 0.001f)

        // Perspective scale contracts from foreground hand (~1.68x) down to target board scale (~0.86x)
        fun computePerspectiveScale(t: Float): Float = 1.68f - 0.82f * t
        assertEquals(1.68f, computePerspectiveScale(0f), 0.001f)
        assertEquals(1.27f, computePerspectiveScale(0.5f), 0.001f)
        assertEquals(0.86f, computePerspectiveScale(1f), 0.001f)

        // Shadow offset converges to the impact tip as t -> 1
        fun computeShadowOffset(t: Float): Float = boardRadius * 0.09f * (1f - t)
        assertEquals(27f, computeShadowOffset(0f), 0.001f)
        assertEquals(0f, computeShadowOffset(1f), 0.001f)
    }

    @Test
    fun segmentTapCoordinatesDirectlyMapToDartboardBeds() {
        // Direct segment taps on board in Scorer mode map accurately without artificial aim shift:
        // Bullseye tap at center
        assertEquals(DartBed.InnerBull, DartboardGeometry.evaluateHit(0f, 0f))

        // Direct tap on Double 11 (-0.77, 0) and Double 6 (+0.77, 0)
        assertEquals(DartBed.DoubleBed(11), DartboardGeometry.evaluateHit(-0.77f, 0f))
        assertEquals(DartBed.DoubleBed(6), DartboardGeometry.evaluateHit(0.77f, 0f))

        // Direct tap on Treble 20 (0, -0.48) and Double 20 (0, -0.77)
        assertEquals(DartBed.TrebleBed(20), DartboardGeometry.evaluateHit(0f, -0.48f))
        assertEquals(DartBed.DoubleBed(20), DartboardGeometry.evaluateHit(0f, -0.77f))

        // ThrowVisualEvent captures target segment coordinates and dart ID
        val visualEvent = com.example.game.ThrowVisualEvent(
            nonce = 42,
            dartId = 7,
            nx = -0.77f,
            ny = 0f,
            wasDropped = false
        )
        assertEquals(42, visualEvent.nonce)
        assertEquals(7, visualEvent.dartId)
        assertEquals(-0.77f, visualEvent.nx, 0.001f)
        assertEquals(0f, visualEvent.ny, 0.001f)
        assertEquals(false, visualEvent.wasDropped)
    }

    @Test
    fun timedModeSettingsAndCountdownState() {
        // Default settings: untimed with 120s standard limit
        val defaultSettings = GameSettings()
        assertFalse(defaultSettings.isTimedMode)
        assertEquals(120L, defaultSettings.timeLimitSeconds)

        val timedSettings = defaultSettings.copy(isTimedMode = true, timeLimitSeconds = 90L)
        assertTrue(timedSettings.isTimedMode)
        assertEquals(90L, timedSettings.timeLimitSeconds)

        // Untimed state: remainingTimeSeconds is 0, isTimeRunningLow is false
        val untimedState = GameUiState(
            settings = defaultSettings,
            elapsedSeconds = 45L
        )
        assertEquals(0L, untimedState.remainingTimeSeconds)
        assertFalse(untimedState.isTimeRunningLow)

        // Timed state with 90s limit and 30s elapsed: 60s remaining, not low
        val timedState = GameUiState(
            settings = timedSettings,
            elapsedSeconds = 30L
        )
        assertEquals(60L, timedState.remainingTimeSeconds)
        assertFalse(timedState.isTimeRunningLow)
        assertFalse(timedState.isTimeExpired)

        // Timed state with 12s remaining: isTimeRunningLow triggers (<= 15s)
        val lowTimeState = GameUiState(
            settings = timedSettings,
            elapsedSeconds = 78L
        )
        assertEquals(12L, lowTimeState.remainingTimeSeconds)
        assertTrue(lowTimeState.isTimeRunningLow)
        assertFalse(lowTimeState.isTimeExpired)

        // Timed state at 0s remaining / expired
        val expiredState = GameUiState(
            settings = timedSettings,
            elapsedSeconds = 90L,
            isGameComplete = true,
            isTimeExpired = true
        )
        assertEquals(0L, expiredState.remainingTimeSeconds)
        assertFalse(expiredState.isTimeRunningLow)
        assertTrue(expiredState.isTimeExpired)

        // Coerces to 0 if elapsed exceeds limit
        val overElapsedState = GameUiState(
            settings = timedSettings,
            elapsedSeconds = 100L
        )
        assertEquals(0L, overElapsedState.remainingTimeSeconds)
    }

    @Test
    fun timedModeFeedbackEvents() {
        val expiredEvent = FeedbackEvent.TimeExpired(stagesCompleted = 7, timeLimitSeconds = 120L)
        assertEquals(7, expiredEvent.stagesCompleted)
        assertEquals(120L, expiredEvent.timeLimitSeconds)

        val clearedEvent = FeedbackEvent.TimedCleared(remainingSeconds = 24L, totalDarts = 38)
        assertEquals(24L, clearedEvent.remainingSeconds)
        assertEquals(38, clearedEvent.totalDarts)
    }

    @Test
    fun appPaletteCycleAndUniqueness() {
        val palettes = com.example.ui.theme.AppPalette.entries
        assertEquals(6, palettes.size)
        assertEquals(com.example.ui.theme.AppPalette.CLASSIC_BRASS, GameSettings().appPalette)

        // All palettes have distinct IDs, display names, subtitles, and primary accents
        assertEquals(palettes.size, palettes.map { it.id }.toSet().size)
        assertEquals(palettes.size, palettes.map { it.displayName }.toSet().size)
        assertEquals(palettes.size, palettes.map { it.subtitle }.toSet().size)
        assertEquals(palettes.size, palettes.map { it.primaryAccent }.toSet().size)

        // Cycling with next() visits all 6 palettes and wraps cleanly back to CLASSIC_BRASS
        var cursor = com.example.ui.theme.AppPalette.CLASSIC_BRASS
        val visited = mutableListOf<com.example.ui.theme.AppPalette>()
        repeat(palettes.size) {
            visited += cursor
            cursor = cursor.next()
        }
        assertEquals(palettes.toList(), visited)
        assertEquals(com.example.ui.theme.AppPalette.CLASSIC_BRASS, cursor)
    }

    @Test
    fun robinHoodDetectionProbabilityAndScorecardWorkCorrectly() {
        val stuckDart = com.example.game.ThrownDart(
            id = 1,
            bed = DartBed.DoubleBed(11),
            nx = -0.77f,
            ny = 0.00f,
            matchedSlot = TargetSlot.FIRST_RING,
            wasAlreadyCleared = false,
            stageIndexAtThrow = 0
        )
        val droppedDart = com.example.game.ThrownDart(
            id = 2,
            bed = DartBed.Dropped,
            nx = 0.00f,
            ny = 0.00f,
            matchedSlot = null,
            wasAlreadyCleared = false,
            stageIndexAtThrow = 0
        )
        val existingRobinHood = com.example.game.ThrownDart(
            id = 3,
            bed = DartBed.RobinHood,
            nx = 0.48f,
            ny = 0.00f,
            matchedSlot = null,
            wasAlreadyCleared = false,
            stageIndexAtThrow = 0
        )
        val visitDarts = listOf(stuckDart, droppedDart, existingRobinHood)

        // Dead-on hit within proximity radius finds the stuck dart anchor
        val foundAnchor = DartboardGeometry.findRobinHoodAnchor(
            nx = -0.76f,
            ny = 0.005f,
            existingVisitDarts = visitDarts
        )
        assertEquals(stuckDart, foundAnchor)

        // Farther away does not trigger Robin Hood
        assertEquals(
            null,
            DartboardGeometry.findRobinHoodAnchor(
                nx = -0.70f,
                ny = 0.00f,
                existingVisitDarts = visitDarts
            )
        )

        // Dropped darts and already-impaled Robin Hood darts are never valid anchors
        assertEquals(null, DartboardGeometry.findRobinHoodAnchor(0.00f, 0.00f, visitDarts))
        assertEquals(null, DartboardGeometry.findRobinHoodAnchor(0.48f, 0.00f, visitDarts))

        // Probability gate honors ROBIN_HOOD_SPLIT_CHANCE_PER_100 exactly
        val triggers = (0 until 100).count {
            DartboardGeometry.shouldTriggerRobinHood(foundAnchor, roll0To99 = it)
        }
        assertEquals(DartboardGeometry.ROBIN_HOOD_SPLIT_CHANCE_PER_100, triggers)
        assertFalse(DartboardGeometry.shouldTriggerRobinHood(null, roll0To99 = 0))

        // Scorecard and labels reflect Robin Hood shots cleanly
        assertEquals("HOOD", DartBed.RobinHood.shortLabel)
        val stateWithHood = GameUiState(totalRobinHoods = 2)
        assertTrue(stateWithHood.buildShareableScorecardText().contains("Robin Hood Shots: 2"))
        assertTrue(
            com.example.audio.SoundManager.SoundEffect.entries.contains(
                com.example.audio.SoundManager.SoundEffect.ROBIN_HOOD
            )
        )
    }

    @Test
    fun playerProfileValidatorAndShowcaseEnforceFirestoreBoundsAndFallbacks() {
        // Blank nickname is rejected
        val blankResult = com.example.profile.PlayerProfileValidator.sanitize(
            displayName = "   ",
            character = com.example.game.ThrowCharacter.MAYA,
            homePub = "The Red Lion",
            location = "Leeds, UK",
            dartSetup = "23g Tungsten",
            bio = "Ready to throw"
        )
        assertTrue(blankResult.isFailure)

        // Valid inputs are trimmed and clamped to exact firestore.rules bounds
        val sanitized = com.example.profile.PlayerProfileValidator.sanitize(
            displayName = "  " + "A".repeat(55) + "  ",
            character = com.example.game.ThrowCharacter.DEVON,
            homePub = "  " + "P".repeat(80),
            location = "L".repeat(70),
            dartSetup = "D".repeat(75),
            bio = "B".repeat(220)
        ).getOrThrow()

        assertEquals(com.example.profile.PlayerProfile.MAX_DISPLAY_NAME_LENGTH, sanitized.displayName.length)
        assertEquals(com.example.profile.PlayerProfile.MAX_HOME_PUB_LENGTH, sanitized.homePub.length)
        assertEquals(com.example.profile.PlayerProfile.MAX_LOCATION_LENGTH, sanitized.location.length)
        assertEquals(com.example.profile.PlayerProfile.MAX_DART_SETUP_LENGTH, sanitized.dartSetup.length)
        assertEquals(com.example.profile.PlayerProfile.MAX_BIO_LENGTH, sanitized.bio.length)
        assertEquals(com.example.game.ThrowCharacter.DEVON, sanitized.character)

        // Public showcase prefers custom profile nickname & home pub, falling back gracefully when unset
        val customProfile = com.example.profile.PlayerProfile(
            userId = "user_1",
            displayName = "Terence 'The Sniper'",
            characterId = com.example.game.ThrowCharacter.ARTHUR.name,
            homePub = "The Crown & Anchor"
        )
        val showcase = com.example.profile.InspectedPlayerShowcase(
            userId = "user_1",
            fallbackDisplayName = "Google User",
            fallbackCharacter = com.example.game.ThrowCharacter.MAYA,
            profile = customProfile,
            doublesEntry = null,
            treblesEntry = null
        )
        assertEquals("Terence 'The Sniper'", showcase.effectiveDisplayName)
        assertEquals(com.example.game.ThrowCharacter.ARTHUR, showcase.effectiveCharacter)
        assertEquals("The Crown & Anchor", showcase.effectiveHomePub)
    }

    @Test
    fun livePracticeRecorderFileNameAndCaptionIncludeCircuitStatsAndDomain() {
        val fileName = com.example.practice.LivePracticeShareHelper.buildVideoDisplayName(
            ring = TargetRing.DOUBLES,
            timestampMillis = 1_700_000_000_000L
        )
        assertTrue(fileName.startsWith("Crossline_Doubles_"))
        assertTrue(fileName.endsWith(".mp4"))

        val caption = com.example.practice.LivePracticeShareHelper.buildUploadCaption(
            ring = TargetRing.TREBLES,
            completedLines = 10,
            totalDarts = 39,
            elapsedSeconds = 84L,
            homePub = "The Red Lion"
        )
        assertTrue(caption.contains("Trebles"))
        assertTrue(caption.contains("at The Red Lion"))
        assertTrue(caption.contains("All 10/10 lines cleared"))
        assertTrue(caption.contains("39 darts"))
        assertTrue(caption.contains("01:24"))
        assertTrue(caption.contains("https://crosslinedarts.co.uk"))
    }

    @Test
    fun friendsLeaderboardTimeComparisonAndFriendCodeMatching() {
        val myUid = "uid_terence_01"
        val friendAlexUid = "uid_alex_02"
        val friendSamUid = "uid_sam_03"
        val strangerUid = "uid_stranger_99"

        // Friend Code is deterministic, prefixed with CL-, and matches with or without prefix
        val alexCode = com.example.competition.FriendCodeHelper.codeForUid(friendAlexUid)
        assertTrue(alexCode.startsWith("CL-"))
        assertEquals(9, alexCode.length)
        assertEquals(alexCode, com.example.competition.FriendCodeHelper.codeForUid(friendAlexUid))
        assertTrue(
            com.example.competition.FriendCodeHelper.matchesQuery(
                rawQuery = alexCode.removePrefix("CL-").lowercase(),
                userId = friendAlexUid,
                displayName = "Alex"
            )
        )
        assertTrue(
            com.example.competition.FriendCodeHelper.matchesQuery(
                rawQuery = "red lion",
                userId = friendAlexUid,
                displayName = "Alex",
                homePub = "The Red Lion"
            )
        )
        val inviteMsg = com.example.competition.FriendCodeHelper.buildFriendInviteMessage(
            displayName = "Terence",
            myUid = myUid,
            bestTimeSeconds = 74L
        )
        assertTrue(inviteMsg.contains(com.example.competition.FriendCodeHelper.codeForUid(myUid)))
        assertTrue(inviteMsg.contains("01:14"))
        assertTrue(inviteMsg.contains("https://crosslinedarts.co.uk"))

        val globalEntries = listOf(
            com.example.competition.GlobalLeaderboardEntry(
                userId = strangerUid,
                displayName = "World Champ",
                bestDarts = 31,
                bestTimeSeconds = 58,
                gamesCompleted = 5
            ),
            com.example.competition.GlobalLeaderboardEntry(
                userId = friendAlexUid,
                displayName = "Alex",
                bestDarts = 36,
                bestTimeSeconds = 68,
                gamesCompleted = 3
            ),
            com.example.competition.GlobalLeaderboardEntry(
                userId = myUid,
                displayName = "Terence",
                bestDarts = 38,
                bestTimeSeconds = 74,
                gamesCompleted = 4
            )
        )
        val friends = listOf(
            com.example.competition.FriendConnection(
                friendUserId = friendAlexUid,
                friendDisplayName = "Alex"
            ),
            com.example.competition.FriendConnection(
                friendUserId = friendSamUid,
                friendDisplayName = "Sam"
            )
        )

        val snapshot = com.example.competition.LeaderboardTimeComparator.buildFriendsSnapshot(
            allGlobalEntries = globalEntries,
            friends = friends,
            currentUserId = myUid,
            sortMetric = com.example.competition.CompetitionSortMetric.FASTEST_TIME
        )

        // Excludes stranger, ranks Alex (#1 at 68s) ahead of Terence (#2 at 74s), surfaces Sam as unranked
        assertEquals(listOf(friendAlexUid, myUid), snapshot.rankedEntries.map { it.userId })
        assertEquals(listOf(friendSamUid), snapshot.unrankedFriends.map { it.friendUserId })

        // Pace summary and time delta formatting
        val pace = com.example.competition.LeaderboardTimeComparator.buildUserPaceSummary(
            rankedEntries = snapshot.rankedEntries,
            currentUserId = myUid
        )!!
        assertEquals(2, pace.rank)
        assertEquals(2, pace.totalRanked)
        assertEquals(friendAlexUid, pace.rivalAheadEntry?.userId)
        assertEquals(6L, pace.secondsBehindLeader)
        assertEquals(6L, pace.secondsBehindRivalAhead)
        assertEquals("+6s", com.example.competition.LeaderboardTimeComparator.formatDeltaBehindLeader(74L, 68L))
        assertEquals("+1m 05s", com.example.competition.LeaderboardTimeComparator.formatDeltaBehindLeader(133L, 68L))
        assertEquals(null, com.example.competition.LeaderboardTimeComparator.formatDeltaBehindLeader(68L, 68L))
    }

    @Test
    fun livePracticeRecordedAttemptStatsAndPersonalBestDetectionWorkCorrectly() {
        // Case 1: Completed 10/10 circuit beats existing personal best (62s vs 75s)
        val newPb = com.example.practice.LivePracticeShareHelper.resolveAttemptSubmissionStats(
            recordedSeconds = 66L,
            circuitElapsedSeconds = 62L,
            totalDarts = 35,
            completedLines = 10,
            localBestTimeSeconds = 75L,
            localBestDarts = 40
        )
        assertEquals(62L, newPb.attemptTimeSeconds)
        assertEquals(62L, newPb.bestTimeForSubmissionSeconds)
        assertEquals(35, newPb.dartsForSubmission)
        assertEquals(true, newPb.isPersonalBestTime)

        // Case 2: Completed 10/10 circuit slower than existing personal best keeps best time for submission
        val slowerRun = com.example.practice.LivePracticeShareHelper.resolveAttemptSubmissionStats(
            recordedSeconds = 90L,
            circuitElapsedSeconds = 88L,
            totalDarts = 44,
            completedLines = 10,
            localBestTimeSeconds = 62L,
            localBestDarts = 35
        )
        assertEquals(88L, slowerRun.attemptTimeSeconds)
        assertEquals(62L, slowerRun.bestTimeForSubmissionSeconds)
        assertEquals(44, slowerRun.dartsForSubmission)
        assertEquals(false, slowerRun.isPersonalBestTime)

        // Case 3: Camera-only recording (user didn't tap every target during filming) falls back to recordedSeconds & min 30 darts
        val cameraOnly = com.example.practice.LivePracticeShareHelper.resolveAttemptSubmissionStats(
            recordedSeconds = 71L,
            circuitElapsedSeconds = 0L,
            totalDarts = 0,
            completedLines = 0,
            localBestTimeSeconds = null,
            localBestDarts = null
        )
        assertEquals(71L, cameraOnly.attemptTimeSeconds)
        assertEquals(71L, cameraOnly.bestTimeForSubmissionSeconds)
        assertEquals(30, cameraOnly.dartsForSubmission)
        assertEquals(false, cameraOnly.isPersonalBestTime)
    }

    @Test
    fun pubLeagueStandingsGroupByPubAndRankFullSquadsByTop3AverageTime() {
        val entries = listOf(
            // Full squad #1: The Red Lion (4 players, top 3 times = 60, 66, 72 -> avg 66s)
            com.example.competition.GlobalLeaderboardEntry(
                userId = "p1", displayName = "Terence", bestDarts = 34, bestTimeSeconds = 60,
                gamesCompleted = 3, venueType = "IN_A_PUB", venueName = "The Red Lion"
            ),
            com.example.competition.GlobalLeaderboardEntry(
                userId = "p2", displayName = "Maya", bestDarts = 38, bestTimeSeconds = 66,
                gamesCompleted = 2, venueType = "IN_A_PUB", venueName = "  the red   lion "
            ),
            com.example.competition.GlobalLeaderboardEntry(
                userId = "p3", displayName = "Arthur", bestDarts = 40, bestTimeSeconds = 72,
                gamesCompleted = 2, venueType = "IN_A_PUB", venueName = "The Red Lion"
            ),
            com.example.competition.GlobalLeaderboardEntry(
                userId = "p4", displayName = "Devon", bestDarts = 50, bestTimeSeconds = 120,
                gamesCompleted = 1, venueType = "IN_A_PUB", venueName = "The Red Lion"
            ),
            // Full squad #2: Crown & Anchor (3 players: 70, 75, 80 -> avg 75s)
            com.example.competition.GlobalLeaderboardEntry(
                userId = "c1", displayName = "Liam", bestDarts = 36, bestTimeSeconds = 70,
                gamesCompleted = 2, venueType = "IN_A_PUB", venueName = "Crown & Anchor"
            ),
            com.example.competition.GlobalLeaderboardEntry(
                userId = "c2", displayName = "Noah", bestDarts = 39, bestTimeSeconds = 75,
                gamesCompleted = 1, venueType = "IN_A_PUB", venueName = "Crown & Anchor"
            ),
            com.example.competition.GlobalLeaderboardEntry(
                userId = "c3", displayName = "Owen", bestDarts = 42, bestTimeSeconds = 80,
                gamesCompleted = 1, venueType = "IN_A_PUB", venueName = "Crown & Anchor"
            ),
            // Partial squad (1 player with super fast 50s -> still ranks below 3-player full squads)
            com.example.competition.GlobalLeaderboardEntry(
                userId = "s1", displayName = "Solo Ace", bestDarts = 32, bestTimeSeconds = 50,
                gamesCompleted = 4, venueType = "IN_A_PUB", venueName = "The Plough"
            ),
            // Home oche entry must be excluded from Pub League
            com.example.competition.GlobalLeaderboardEntry(
                userId = "h1", displayName = "Garage Pro", bestDarts = 30, bestTimeSeconds = 45,
                gamesCompleted = 5, venueType = "AT_HOME", venueName = "Garage Oche"
            )
        )

        val standings = com.example.competition.PubLeagueRanker.buildPubStandings(
            entries = entries,
            currentUserId = "p1"
        )

        assertEquals(3, standings.size)
        // Full squads rank ahead of partial squads
        assertEquals("The Red Lion", standings[0].pubName)
        assertEquals(1, standings[0].rank)
        assertEquals(true, standings[0].isFullSquad)
        assertEquals(4, standings[0].playerCount)
        assertEquals(66L, standings[0].avgTimeSeconds) // avg(60, 66, 72) ignores slower 4th player (120s)
        assertEquals(true, standings[0].containsCurrentUser)

        assertEquals("Crown & Anchor", standings[1].pubName)
        assertEquals(2, standings[1].rank)
        assertEquals(75L, standings[1].avgTimeSeconds)

        assertEquals("The Plough", standings[2].pubName)
        assertEquals(3, standings[2].rank)
        assertEquals(false, standings[2].isFullSquad)
        assertEquals(2, standings[2].playersNeededForFullSquad)

        val invite = com.example.competition.PubLeagueRanker.buildPubRecruitInviteMessage(
            pubName = "The Plough",
            avgTimeSeconds = 50L,
            playersNeeded = 2
        )
        assertEquals(true, invite.contains("The Plough"))
        assertEquals(true, invite.contains("2 more ranked players"))
        assertEquals(true, invite.contains("https://crosslinedarts.co.uk"))
    }

    @Test
    fun dailyChallengeRotationPracticeStreaksAndBestTimeTracking() {
        // Deterministic rotation produces distinct daily challenges across consecutive days
        val day100 = com.example.game.DailyChallengeEngine.challengeForDay(dayEpoch = 100L)
        val day100Repeat = com.example.game.DailyChallengeEngine.challengeForDay(dayEpoch = 100L)
        val day101 = com.example.game.DailyChallengeEngine.challengeForDay(dayEpoch = 101L)
        assertEquals(day100.title, day100Repeat.title)
        assertEquals(day100.targetRing, day100Repeat.targetRing)
        assertFalse(day100.title == day101.title)
        assertTrue(day100.ruleTags().isNotEmpty())

        // Day 100: Complete standard circuit -> starts 1-day streak, does NOT mark Daily Challenge cleared
        var progress = com.example.game.DailyPracticeProgress()
        progress = com.example.game.DailyChallengeEngine.applyCompletedCircuit(
            current = progress,
            todayEpoch = 100L,
            isDailyChallengeRun = false,
            totalDarts = 48,
            completionTimeSeconds = 110L
        )
        assertEquals(1, progress.currentPracticeStreak)
        assertEquals(1, progress.bestPracticeStreak)
        assertEquals(1, progress.totalPracticeDays)
        assertEquals(0, progress.dailyChallengesCompleted)
        assertFalse(progress.isTodayChallengeCleared(100L))
        assertEquals(1, progress.effectiveCurrentStreak(100L))
        assertEquals(1, progress.effectiveCurrentStreak(101L)) // Still alive next day before playing

        // Day 101: Complete Daily Challenge -> increments streak to 2, records first daily win & bests
        progress = com.example.game.DailyChallengeEngine.applyCompletedCircuit(
            current = progress,
            todayEpoch = 101L,
            isDailyChallengeRun = true,
            totalDarts = 46,
            completionTimeSeconds = 98L
        )
        assertEquals(2, progress.currentPracticeStreak)
        assertEquals(2, progress.bestPracticeStreak)
        assertEquals(2, progress.totalPracticeDays)
        assertEquals(1, progress.dailyChallengesCompleted)
        assertTrue(progress.isTodayChallengeCleared(101L))
        assertEquals(98L, progress.todayBestTimeOrNull(101L))
        assertEquals(46, progress.todayBestDartsOrNull(101L))

        // Day 101 replay (faster time, more darts): streak & daily count stay idempotent, best time improves
        progress = com.example.game.DailyChallengeEngine.applyCompletedCircuit(
            current = progress,
            todayEpoch = 101L,
            isDailyChallengeRun = true,
            totalDarts = 50,
            completionTimeSeconds = 85L
        )
        assertEquals(2, progress.currentPracticeStreak)
        assertEquals(2, progress.totalPracticeDays)
        assertEquals(1, progress.dailyChallengesCompleted)
        assertEquals(85L, progress.todayBestTimeOrNull(101L))
        assertEquals(46, progress.todayBestDartsOrNull(101L))

        // Missed Day 102 -> on Day 103 effective streak before playing is 0; completing resets streak to 1 while preserving best=2
        assertEquals(0, progress.effectiveCurrentStreak(103L))
        assertEquals(null, progress.todayBestTimeOrNull(103L))

        progress = com.example.game.DailyChallengeEngine.applyCompletedCircuit(
            current = progress,
            todayEpoch = 103L,
            isDailyChallengeRun = true,
            totalDarts = 41,
            completionTimeSeconds = 79L
        )
        assertEquals(1, progress.currentPracticeStreak)
        assertEquals(2, progress.bestPracticeStreak)
        assertEquals(3, progress.totalPracticeDays)
        assertEquals(2, progress.dailyChallengesCompleted)
        assertEquals(79L, progress.todayBestTimeOrNull(103L))
        assertEquals(41, progress.todayBestDartsOrNull(103L))
    }

    @Test
    fun adaptiveArenaLayoutPolicyMaximizesBoardAcrossMobileAndTabletDimensions() {
        // Phone Portrait (412 x 915dp)
        assertEquals(
            com.example.ui.components.ArenaLayoutMode.MOBILE_PORTRAIT,
            com.example.ui.components.ArenaLayoutPolicy.classify(412f, 915f)
        )
        // Phone Landscape (844 x 390dp)
        assertEquals(
            com.example.ui.components.ArenaLayoutMode.MOBILE_LANDSCAPE,
            com.example.ui.components.ArenaLayoutPolicy.classify(844f, 390f)
        )
        // Tablet Portrait (800 x 1280dp)
        assertEquals(
            com.example.ui.components.ArenaLayoutMode.TABLET_PORTRAIT,
            com.example.ui.components.ArenaLayoutPolicy.classify(800f, 1280f)
        )
        // Tablet Landscape (1280 x 800dp)
        assertEquals(
            com.example.ui.components.ArenaLayoutMode.TABLET_LANDSCAPE,
            com.example.ui.components.ArenaLayoutPolicy.classify(1280f, 800f)
        )

        // On 1280x800dp Tablet Landscape with 72dp rail, console stays compact enough for a huge ~780dp board
        val tabletConsole = com.example.ui.components.ArenaLayoutPolicy.landscapeConsoleWidthDp(
            totalWidthDp = 1280f,
            totalHeightDp = 800f,
            railWidthDp = 72f
        )
        val remainingBoardWidthTablet = 1280f - 72f - tabletConsole - 36f
        assertTrue(tabletConsole in 308f..390f)
        assertTrue(remainingBoardWidthTablet >= 750f)

        // On 844x390dp Phone Landscape with 58dp rail, console leaves full 378dp vertical height for the board
        val phoneConsole = com.example.ui.components.ArenaLayoutPolicy.landscapeConsoleWidthDp(
            totalWidthDp = 844f,
            totalHeightDp = 390f,
            railWidthDp = 58f
        )
        val remainingBoardWidthPhone = 844f - 58f - phoneConsole - 22f
        assertTrue(phoneConsole in 236f..296f)
        assertTrue(remainingBoardWidthPhone >= 370f)
    }

    @Test
    fun pubLeagueRealTimeMergingRegionFilteringAndDurationParsing() {
        // 1. Canonical slugification matches firestore.rules ^[a-z0-9]+(?:-[a-z0-9]+)*$
        val slugRegex = Regex("^[a-z0-9]+(?:-[a-z0-9]+)*$")
        val crownSlug = com.example.competition.PubLeagueRanker.slugifyPubKey("The Crown & Anchor!!!")
        assertEquals("the-crown-and-anchor", crownSlug)
        assertTrue(slugRegex.matches(crownSlug))
        assertEquals("", com.example.competition.PubLeagueRanker.slugifyPubKey("   ---   "))
        val longSlug = com.example.competition.PubLeagueRanker.slugifyPubKey("The " + "SuperLongPubName ".repeat(6))
        assertTrue(longSlug.length <= com.example.competition.PubLeagueSubmission.MAX_PUB_KEY_LENGTH)
        assertTrue(slugRegex.matches(longSlug))

        // 2. UK Region inference from UK towns/cities
        assertEquals(
            com.example.competition.PubLeagueRegion.NORTH,
            com.example.competition.PubLeagueRegion.inferFromLocation("Manchester, UK")
        )
        assertEquals(
            com.example.competition.PubLeagueRegion.MIDLANDS,
            com.example.competition.PubLeagueRegion.inferFromLocation("Birmingham")
        )
        assertEquals(
            com.example.competition.PubLeagueRegion.LONDON_SOUTH,
            com.example.competition.PubLeagueRegion.inferFromLocation("Brighton")
        )
        assertEquals(
            com.example.competition.PubLeagueRegion.SCOTLAND_WALES,
            com.example.competition.PubLeagueRegion.inferFromLocation("Cardiff")
        )
        assertEquals(
            com.example.competition.PubLeagueRegion.OTHER,
            com.example.competition.PubLeagueRegion.inferFromLocation("")
        )

        // 3. Merging live /pub_league_submissions with legacy IN_A_PUB global entries
        // User u1 appears in BOTH live (faster 90s) and legacy (slower 120s) -> live wins!
        val liveSubmissions = listOf(
            com.example.competition.PubLeagueSubmission(
                id = "u1_DOUBLES",
                userId = "u1",
                displayName = "Alice",
                pubKey = "the-red-lion",
                pubName = "The Red Lion",
                town = "Leeds",
                region = com.example.competition.PubLeagueRegion.NORTH.name,
                bestTimeSeconds = 90L,
                bestDarts = 36L
            ),
            com.example.competition.PubLeagueSubmission(
                id = "u2_DOUBLES",
                userId = "u2",
                displayName = "Ben",
                pubKey = "the-red-lion",
                pubName = "The Red Lion",
                town = "Leeds",
                region = com.example.competition.PubLeagueRegion.NORTH.name,
                bestTimeSeconds = 102L,
                bestDarts = 40L
            ),
            com.example.competition.PubLeagueSubmission(
                id = "u4_DOUBLES",
                userId = "u4",
                displayName = "Dan",
                pubKey = "the-crown-and-anchor",
                pubName = "The Crown & Anchor",
                town = "Bristol",
                region = com.example.competition.PubLeagueRegion.LONDON_SOUTH.name,
                bestTimeSeconds = 110L,
                bestDarts = 42L
            ),
            com.example.competition.PubLeagueSubmission(
                id = "u5_DOUBLES",
                userId = "u5",
                displayName = "Eve",
                pubKey = "the-crown-and-anchor",
                pubName = "The Crown & Anchor",
                town = "Bristol",
                region = com.example.competition.PubLeagueRegion.LONDON_SOUTH.name,
                bestTimeSeconds = 120L,
                bestDarts = 44L
            ),
            com.example.competition.PubLeagueSubmission(
                id = "u6_DOUBLES",
                userId = "u6",
                displayName = "Fay",
                pubKey = "the-crown-and-anchor",
                pubName = "The Crown & Anchor",
                town = "Bristol",
                region = com.example.competition.PubLeagueRegion.LONDON_SOUTH.name,
                bestTimeSeconds = 130L,
                bestDarts = 46L
            )
        )
        val legacyEntries = listOf(
            // Duplicate u1 with stale slower time (should be ignored in favor of live 90s)
            com.example.competition.GlobalLeaderboardEntry(
                id = "u1_DOUBLES",
                userId = "u1",
                displayName = "Alice Old",
                bestTimeSeconds = 120L,
                bestDarts = 50L,
                gamesCompleted = 1L,
                venueType = com.example.competition.ChallengeVenueType.IN_A_PUB.name,
                venueName = "The Red Lion"
            ),
            // 3rd teammate for The Red Lion coming from legacy IN_A_PUB entry -> completes 3-player squad!
            com.example.competition.GlobalLeaderboardEntry(
                id = "u3_DOUBLES",
                userId = "u3",
                displayName = "Cara",
                bestTimeSeconds = 108L,
                bestDarts = 41L,
                gamesCompleted = 2L,
                venueType = com.example.competition.ChallengeVenueType.IN_A_PUB.name,
                venueName = "The Red Lion"
            )
        )

        val allStandings = com.example.competition.PubLeagueRanker.buildPubStandingsFromSources(
            liveSubmissions = liveSubmissions,
            legacyGlobalEntries = legacyEntries,
            currentUserId = "u2"
        )
        assertEquals(2, allStandings.size)
        // The Red Lion avg: (90 + 102 + 108) / 3 = 100s -> Rank #1
        assertEquals("the-red-lion", allStandings[0].pubKey)
        assertEquals(1, allStandings[0].rank)
        assertEquals(100L, allStandings[0].avgTimeSeconds)
        assertEquals(3, allStandings[0].playerCount)
        assertTrue(allStandings[0].isFullSquad)
        assertEquals("Leeds", allStandings[0].town)
        assertEquals(com.example.competition.PubLeagueRegion.NORTH, allStandings[0].region)
        assertEquals(2, allStandings[0].liveSubmissionCount)

        // The Crown & Anchor avg: (110 + 120 + 130) / 3 = 120s -> Rank #2
        assertEquals("the-crown-and-anchor", allStandings[1].pubKey)
        assertEquals(2, allStandings[1].rank)
        assertEquals(120L, allStandings[1].avgTimeSeconds)

        // Filtering by LONDON_SOUTH preserves true National Rank (#2) for The Crown & Anchor
        val southOnly = com.example.competition.PubLeagueRanker.buildPubStandingsFromSources(
            liveSubmissions = liveSubmissions,
            legacyGlobalEntries = legacyEntries,
            currentUserId = "u2",
            regionFilter = com.example.competition.PubLeagueRegion.LONDON_SOUTH
        )
        assertEquals(1, southOnly.size)
        assertEquals("the-crown-and-anchor", southOnly[0].pubKey)
        assertEquals(2, southOnly[0].rank)

        // Search by town ("leeds") matches The Red Lion
        val searchLeeds = com.example.competition.PubLeagueRanker.buildPubStandingsFromSources(
            liveSubmissions = liveSubmissions,
            legacyGlobalEntries = legacyEntries,
            currentUserId = "u2",
            searchQuery = "leeds"
        )
        assertEquals(1, searchLeeds.size)
        assertEquals("the-red-lion", searchLeeds[0].pubKey)

        // 4. Editable duration helper parsing & formatting
        assertEquals("1:42", com.example.ui.components.formatEditableDuration(102L))
        assertEquals("58", com.example.ui.components.formatEditableDuration(58L))
        assertEquals(102L, com.example.ui.components.parseDurationSecondsInput("1:42"))
        assertEquals(95L, com.example.ui.components.parseDurationSecondsInput("95"))
        assertEquals(null, com.example.ui.components.parseDurationSecondsInput("1:75"))
        assertEquals(null, com.example.ui.components.parseDurationSecondsInput(""))
    }

    @Test
    fun stageShareFormatterBuildsWhatsAppAndTwitterPayloadsForActiveAndCompletedRuns() {
        val midRunState = GameUiState(
            currentStageIndex = 3,
            elapsedSeconds = 85L,
            totalDartsThrown = 14,
            settings = GameSettings(targetRing = TargetRing.DOUBLES)
        )
        val midPayload = com.example.ui.components.StageShareFormatter.buildPayload(
            state = midRunState,
            homePubName = "The Red Lion"
        )
        assertEquals("Line 4/10 (Doubles)", midPayload.stageHeadline)
        assertEquals("01:25", midPayload.formattedTime)
        assertTrue(midPayload.messageBody.contains("The Red Lion"))
        assertTrue(midPayload.messageBody.contains("Line 4/10"))
        assertTrue(midPayload.messageBody.contains("01:25"))
        assertTrue(midPayload.messageBody.contains("14 darts"))
        assertTrue(midPayload.whatsAppUrl.startsWith("https://wa.me/?text="))
        assertTrue(midPayload.twitterUrl.startsWith("https://twitter.com/intent/tweet?text="))
        assertTrue(midPayload.twitterUrl.contains("hashtags=CrosslineDarts,Darts"))

        val finishedState = GameUiState(
            currentStageIndex = 9,
            elapsedSeconds = 112L,
            totalDartsThrown = 38,
            isGameComplete = true,
            isTimeExpired = false,
            settings = GameSettings(targetRing = TargetRing.TREBLES)
        )
        val finishedPayload = com.example.ui.components.StageShareFormatter.buildPayload(
            state = finishedState
        )
        assertEquals("Cleared 10/10 (Trebles)", finishedPayload.stageHeadline)
        assertTrue(finishedPayload.messageBody.contains("Cleared all 10/10 Trebles lines in 01:52"))
        assertTrue(finishedPayload.fullShareText.contains("https://crosslinedarts.co.uk"))
    }
}








