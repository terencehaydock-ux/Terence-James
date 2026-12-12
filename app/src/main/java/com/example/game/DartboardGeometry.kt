package com.example.game

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object DartboardGeometry {
    /** Standard clock dartboard numbering clockwise from 12 o'clock (top). */
    val BOARD_NUMBERS: List<Int> = listOf(
        20, 1, 18, 4, 13, 6, 10, 15, 2, 17, 3, 19, 7, 16, 8, 11, 14, 9, 12, 5
    )

    const val START_FIRST_WEDGE_INDEX = 15 // Number 11 (9 o'clock)
    const val WEDGE_SWEEP_DEGREES = 18f

    // Normalized radii relative to the full board surround radius (1.0f)
    const val INNER_BULL_RADIUS = 0.058f
    const val OUTER_BULL_RADIUS = 0.132f
    const val TREBLE_INNER_RADIUS = 0.445f
    const val TREBLE_OUTER_RADIUS = 0.520f
    const val DOUBLE_INNER_RADIUS = 0.720f
    const val DOUBLE_OUTER_RADIUS = 0.820f
    const val NUMBER_RING_RADIUS = 0.912f
    const val SURROUND_RADIUS = 1.000f

    /**
     * Generates all 10 diameter crosslines around the dartboard starting from Double 11 - Bull - Double 6.
     * Clockwise: (11,6) -> (14,10) -> (9,15) -> (12,2) -> (5,17) -> (20,3) -> (1,19) -> (18,7) -> (4,16) -> (13,8).
     */
    fun buildCrosslineSequence(direction: SweepDirection): List<CrosslineStage> {
        val step = if (direction == SweepDirection.CLOCKWISE) 1 else -1
        return List(10) { stageIndex ->
            val firstIdx = Math.floorMod(START_FIRST_WEDGE_INDEX + stageIndex * step, 20)
            val secondIdx = (firstIdx + 10) % 20
            val firstNum = BOARD_NUMBERS[firstIdx]
            val secondNum = BOARD_NUMBERS[secondIdx]
            val angleDeg = stageIndex * step * WEDGE_SWEEP_DEGREES
            CrosslineStage(
                index = stageIndex,
                firstWedgeIndex = firstIdx,
                secondWedgeIndex = secondIdx,
                firstNumber = firstNum,
                secondNumber = secondNum,
                rotationFromHorizontalDegrees = angleDeg
            )
        }
    }

    /** Center angle in standard Canvas degrees (0° = 3 o'clock, 90° = 6 o'clock, 180° = 9 o'clock, -90° = 12 o'clock). */
    fun wedgeCenterDegrees(wedgeIndex: Int): Float = -90f + wedgeIndex * WEDGE_SWEEP_DEGREES

    /** Start angle in standard Canvas degrees for drawing a wedge arc. */
    fun wedgeStartDegrees(wedgeIndex: Int): Float = wedgeCenterDegrees(wedgeIndex) - (WEDGE_SWEEP_DEGREES / 2f)

    /** Evaluates normalized board coordinates (nx, ny) where board surround radius = 1.0f. */
    fun evaluateHit(nx: Float, ny: Float): DartBed {
        val r = hypot(nx.toDouble(), ny.toDouble()).toFloat()
        if (r <= INNER_BULL_RADIUS) return DartBed.InnerBull
        if (r <= OUTER_BULL_RADIUS) return DartBed.OuterBull
        if (r > DOUBLE_OUTER_RADIUS) return DartBed.Miss

        val angleRad = atan2(ny.toDouble(), nx.toDouble())
        val degFromTop = ((Math.toDegrees(angleRad) + 90.0 + 360.0) % 360.0)
        val wedgeIndex = (((degFromTop + 9.0) % 360.0) / 18.0).toInt().coerceIn(0, 19)
        val number = BOARD_NUMBERS[wedgeIndex]

        return when {
            r >= DOUBLE_INNER_RADIUS -> DartBed.DoubleBed(number)
            r in TREBLE_INNER_RADIUS..TREBLE_OUTER_RADIUS -> DartBed.TrebleBed(number)
            else -> DartBed.SingleBed(number)
        }
    }

    /** Returns a realistic pin landing coordinate inside a specific target bed (used for button scoring). */
    fun canonicalCoordinateFor(
        slot: TargetSlot,
        stage: CrosslineStage,
        targetRing: TargetRing,
        seed: Int
    ): Pair<Float, Float> {
        val jitterAngle = ((seed * 37 % 11) - 5) * 0.008f
        val jitterRadius = ((seed * 53 % 9) - 4) * 0.0035f
        val ringMidRadius = when (targetRing) {
            TargetRing.DOUBLES -> (DOUBLE_INNER_RADIUS + DOUBLE_OUTER_RADIUS) / 2f
            TargetRing.TREBLES -> (TREBLE_INNER_RADIUS + TREBLE_OUTER_RADIUS) / 2f
        }
        return when (slot) {
            TargetSlot.FIRST_RING -> {
                val r = ringMidRadius + jitterRadius
                val rad = Math.toRadians(wedgeCenterDegrees(stage.firstWedgeIndex).toDouble()) + jitterAngle
                Pair((cos(rad) * r).toFloat(), (sin(rad) * r).toFloat())
            }
            TargetSlot.SECOND_RING -> {
                val r = ringMidRadius + jitterRadius
                val rad = Math.toRadians(wedgeCenterDegrees(stage.secondWedgeIndex).toDouble()) + jitterAngle
                Pair((cos(rad) * r).toFloat(), (sin(rad) * r).toFloat())
            }
            TargetSlot.BULL -> {
                val rad = (seed * 2.1) % (2.0 * PI)
                val r = 0.022f + (seed % 3) * 0.008f
                Pair((cos(rad) * r).toFloat(), (sin(rad) * r).toFloat())
            }
        }
    }

    /** Returns a realistic off-target coordinate for a recorded miss via the Miss button. */
    fun missCoordinate(stage: CrosslineStage, seed: Int): Pair<Float, Float> {
        // Place miss pin slightly outside the double ring near an off-line angle
        val offAngleDeg = wedgeCenterDegrees((stage.firstWedgeIndex + 3 + (seed % 5)) % 20)
        val rad = Math.toRadians(offAngleDeg.toDouble())
        val r = 0.62f + (seed % 3) * 0.03f
        return Pair((cos(rad) * r).toFloat(), (sin(rad) * r).toFloat())
    }

    /**
     * Evaluates whether a dart randomly drops/bounces out given a probability out of 100
     * and a uniform roll in 0..99.
     */
    fun shouldDropDart(dropRatePer100: Int, roll0To99: Int): Boolean {
        val clampedRate = dropRatePer100.coerceIn(0, 100)
        return clampedRate > 0 && roll0To99 in 0 until clampedRate
    }

    /**
     * Normalized distance threshold (relative to board surround radius = 1.0f) within which
     * an incoming dart lands directly on the flight/shaft hub of a dart already stuck in the board.
     */
    const val ROBIN_HOOD_PROXIMITY_RADIUS = 0.024f

    /**
     * Probability (out of 100) that a dart landing dead-on an existing dart's flight hub
     * splits the shaft and sticks into it (a Robin Hood) instead of deflecting beside it.
     */
    const val ROBIN_HOOD_SPLIT_CHANCE_PER_100 = 35

    /**
     * Finds the closest dart already embedded in the board during the current visit whose shaft
     * lies within [proximityRadius] of the incoming dart at ([nx], [ny]).
     * Dropped darts and already-impaled Robin Hood darts are excluded as anchors.
     */
    fun findRobinHoodAnchor(
        nx: Float,
        ny: Float,
        existingVisitDarts: List<ThrownDart>,
        proximityRadius: Float = ROBIN_HOOD_PROXIMITY_RADIUS
    ): ThrownDart? {
        return existingVisitDarts
            .asSequence()
            .filter { it.bed !is DartBed.Dropped && it.bed !is DartBed.RobinHood }
            .map { dart -> dart to hypot((nx - dart.nx).toDouble(), (ny - dart.ny).toDouble()).toFloat() }
            .filter { (_, dist) -> dist <= proximityRadius }
            .minByOrNull { (_, dist) -> dist }
            ?.first
    }

    /**
     * Evaluates whether a dead-on stem hit triggers a Robin Hood shaft-split given a roll in 0..99.
     */
    fun shouldTriggerRobinHood(
        anchorDart: ThrownDart?,
        roll0To99: Int,
        splitChancePer100: Int = ROBIN_HOOD_SPLIT_CHANCE_PER_100
    ): Boolean {
        if (anchorDart == null) return false
        val clamped = splitChancePer100.coerceIn(0, 100)
        return clamped > 0 && roll0To99 in 0 until clamped
    }

    /** Sway damping factor inside the Right Mouse Button (RMB) Steady Aim sweet-spot window. */
    const val STEADY_AIM_SWAY_DAMPING = 0.24f

    /** Optimal hold window (in seconds) for Right Mouse Button Steady Aim before arm fatigue sets in. */
    const val STEADY_SWEET_SPOT_START_SEC = 0.32f
    const val STEADY_SWEET_SPOT_END_SEC = 1.15f

    /** Returns true when the player is holding inside the optimal Steady Aim breath window. */
    fun isAimInSweetSpot(elapsedSeconds: Float, isSteadyAim: Boolean): Boolean {
        return isSteadyAim && elapsedSeconds in STEADY_SWEET_SPOT_START_SEC..STEADY_SWEET_SPOT_END_SEC
    }

    /** Returns true when the player has held their throw too long and arm tremor/fatigue has set in. */
    fun isAimOverheld(elapsedSeconds: Float, isSteadyAim: Boolean): Boolean {
        val threshold = if (isSteadyAim) STEADY_SWEET_SPOT_END_SEC else 1.65f
        return elapsedSeconds > threshold
    }

    /**
     * Computes the normalized hand sway amplitude while aiming.
     * - Unsteadied aiming has substantial natural figure-8 drift (0.112..0.138) wider than a double bed.
     * - Holding Right Mouse Button (Steady Aim) pulls sway down into a tight sweet spot (0.32s..1.15s),
     *   but holding past 1.15s triggers muscle fatigue and rapid arm tremor!
     */
    fun computeAimSwayAmplitude(elapsedSeconds: Float, isSteadyAim: Boolean): Float {
        val safeElapsed = elapsedSeconds.coerceAtLeast(0f)
        val baseAmp = if (safeElapsed < 0.65f) {
            0.138f - (safeElapsed / 0.65f) * 0.026f
        } else if (safeElapsed <= 1.65f) {
            0.112f + 0.018f * sin((safeElapsed - 0.65f) * 2.2f)
        } else {
            // Unsteadied over-hold arm fatigue
            val over = (safeElapsed - 1.65f).coerceAtMost(1.5f)
            0.125f + over * 0.035f
        }

        return if (isSteadyAim) {
            when {
                safeElapsed < STEADY_SWEET_SPOT_START_SEC -> {
                    // Pulling into focus (0.0s -> 0.32s)
                    val t = (safeElapsed / STEADY_SWEET_SPOT_START_SEC).coerceIn(0f, 1f)
                    val factor = 0.58f - t * (0.58f - STEADY_AIM_SWAY_DAMPING)
                    baseAmp * factor
                }
                safeElapsed <= STEADY_SWEET_SPOT_END_SEC -> {
                    // In the green Sweet Spot (0.32s -> 1.15s): ~76-80% sway reduction, but still alive
                    val midProgress = ((safeElapsed - STEADY_SWEET_SPOT_START_SEC) /
                        (STEADY_SWEET_SPOT_END_SEC - STEADY_SWEET_SPOT_START_SEC)).coerceIn(0f, 1f)
                    val breathingCurve = STEADY_AIM_SWAY_DAMPING + 0.04f * sin(midProgress * PI.toFloat())
                    baseAmp * breathingCurve
                }
                else -> {
                    // Over-hold muscle fatigue (> 1.15s): rapid tremor penalty!
                    val overSeconds = (safeElapsed - STEADY_SWEET_SPOT_END_SEC).coerceAtMost(1.4f)
                    (0.038f + overSeconds * 0.095f).coerceAtMost(0.165f)
                }
            }
        } else {
            baseAmp
        }
    }

    /**
     * Computes the normalized (nx, ny) hand sway offset at [elapsedSeconds].
     */
    fun computeAimSwayOffset(elapsedSeconds: Float, isSteadyAim: Boolean): Pair<Float, Float> {
        val safeElapsed = elapsedSeconds.coerceAtLeast(0f)
        val swayAmp = computeAimSwayAmplitude(safeElapsed, isSteadyAim)
        val overheld = isAimOverheld(safeElapsed, isSteadyAim)
        val freqScale = when {
            overheld -> 2.15f // Fast muscle tremor when over-holding breath
            isSteadyAim -> 0.85f
            else -> 1.35f
        }
        val t = safeElapsed * freqScale
        val swayX = (sin(t * 2.7f) * 0.68f + cos(t * 4.9f) * 0.32f) * swayAmp
        val swayY = (cos(t * 2.1f) * 0.68f + sin(t * 4.3f) * 0.32f) * swayAmp
        return Pair(swayX, swayY)
    }

    /**
     * Returns a user-facing steadiness percentage (0..100) for the aiming HUD.
     * Peaks in the 0.32s..1.15s RMB Sweet Spot (90-94%), and drops sharply if over-held into tremor.
     */
    fun computeSteadinessPercent(elapsedSeconds: Float, isSteadyAim: Boolean): Int {
        val safeElapsed = elapsedSeconds.coerceAtLeast(0f)
        return if (isSteadyAim) {
            when {
                safeElapsed < STEADY_SWEET_SPOT_START_SEC -> {
                    val progress = (safeElapsed / STEADY_SWEET_SPOT_START_SEC).coerceIn(0f, 1f)
                    (64f + progress * 26f).toInt().coerceIn(64, 90)
                }
                safeElapsed <= STEADY_SWEET_SPOT_END_SEC -> {
                    val mid = 1f - kotlin.math.abs(
                        ((safeElapsed - 0.72f) / 0.43f)
                    ).coerceIn(0f, 1f)
                    (89f + mid * 5f).toInt().coerceIn(89, 94)
                }
                else -> {
                    val over = ((safeElapsed - STEADY_SWEET_SPOT_END_SEC) / 1.1f).coerceIn(0f, 1f)
                    (88f - over * 63f).toInt().coerceIn(25, 88)
                }
            }
        } else {
            if (safeElapsed <= 1.65f) {
                val progress = (safeElapsed / 0.65f).coerceIn(0f, 1f)
                (28f + progress * 30f).toInt().coerceIn(28, 58)
            } else {
                val over = ((safeElapsed - 1.65f) / 1.2f).coerceIn(0f, 1f)
                (58f - over * 30f).toInt().coerceIn(28, 58)
            }
        }
    }

    /**
     * Computes realistic finger-release dispersion when the dart leaves the hand.
     * High steadiness (releasing inside the RMB Sweet Spot) yields tight grouping (~0.015f max),
     * whereas rushing an unsteadied throw or over-holding into arm tremor produces wide scatter (~0.062f).
     */
    fun computeReleaseDispersionOffset(
        steadinessPercent: Int,
        angleRadians: Float,
        radiusRoll0To1: Float
    ): Pair<Float, Float> {
        val clampedSteadiness = steadinessPercent.coerceIn(20, 96)
        // At 94% steadiness -> maxRadius ~0.015f; at 55% -> ~0.042f; at 28% -> ~0.064f
        val instability = (100f - clampedSteadiness) / 75f
        val maxScatterRadius = 0.008f + instability * instability * 0.054f
        val r = maxScatterRadius * kotlin.math.sqrt(radiusRoll0To1.coerceIn(0f, 1f).toDouble()).toFloat()
        val dx = (cos(angleRadians.toDouble()) * r).toFloat()
        val dy = (sin(angleRadians.toDouble()) * r).toFloat()
        return Pair(dx, dy)
    }
}

