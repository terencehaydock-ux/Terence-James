package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.game.BoardTheme
import com.example.game.BullRule
import com.example.game.CompletedStageRecord
import com.example.game.CrosslineStage
import com.example.game.DartBed
import com.example.game.DartStyle
import com.example.game.DartboardGeometry
import com.example.game.PlayMode
import com.example.game.TargetRing
import com.example.game.TargetSlot
import com.example.game.ThrowCharacter
import com.example.game.ThrowVisualEvent
import com.example.game.ThrownDart
import com.example.ui.theme.BoardOuterRim
import com.example.ui.theme.BoardSurround
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.ChalkWarm
import com.example.ui.theme.CrimsonMiss
import com.example.ui.theme.EmeraldHit
import com.example.ui.theme.OcheObsidian
import com.example.ui.theme.SisalBlack
import com.example.ui.theme.SisalCream
import com.example.ui.theme.SisalGreen
import com.example.ui.theme.SisalRed
import com.example.ui.theme.SpiderWire
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val BOARD_RADIUS_FRACTION = 0.493f

@Composable
fun DartboardCanvas(
    activeStage: CrosslineStage,
    clearedSlots: Set<TargetSlot>,
    activeRequiredSlot: TargetSlot? = null,
    completedStages: List<CompletedStageRecord>,
    currentVisitDarts: List<ThrownDart>,
    playMode: PlayMode,
    targetRing: TargetRing,
    bullRule: BullRule,
    selectedCharacter: ThrowCharacter,
    boardTheme: BoardTheme,
    dartStyle: DartStyle,
    lastThrowVisual: ThrowVisualEvent?,
    isGameComplete: Boolean,
    isSteadyAimLocked: Boolean = false,
    onBoardImpact: (nx: Float, ny: Float) -> Unit,
    onAimingChanged: (Boolean) -> Unit,
    onSteadyStateChanged: (isSteady: Boolean, steadinessPercent: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val boardDescription = stringResource(R.string.cd_dartboard)
    val robinHoodCalloutText = stringResource(R.string.canvas_robin_hood_callout)

    val latestOnImpact by rememberUpdatedState(onBoardImpact)
    val latestOnAimingChanged by rememberUpdatedState(onAimingChanged)
    val latestOnSteadyStateChanged by rememberUpdatedState(onSteadyStateChanged)
    val latestIsComplete by rememberUpdatedState(isGameComplete)
    val latestSteadyAimLocked by rememberUpdatedState(isSteadyAimLocked)

    val numberTypeface = remember(context) {
        runCatching { ResourcesCompat.getFont(context, R.font.barlow_condensed) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
    }

    // Smoothly rotate the golden crossline laser beam when advancing to the next stage
    val animatedLineAngle by animateFloatAsState(
        targetValue = activeStage.rotationFromHorizontalDegrees,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "crossline_rotation"
    )

    // Smoothly contract/expand the crossline beam between the Double ring and Treble ring
    val targetBeamRadiusRatio = when (targetRing) {
        TargetRing.DOUBLES -> (DartboardGeometry.DOUBLE_INNER_RADIUS + DartboardGeometry.DOUBLE_OUTER_RADIUS) / 2f
        TargetRing.TREBLES -> (DartboardGeometry.TREBLE_INNER_RADIUS + DartboardGeometry.TREBLE_OUTER_RADIUS) / 2f
    }
    val animatedBeamRadiusRatio by animateFloatAsState(
        targetValue = targetBeamRadiusRatio,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "crossline_beam_radius"
    )

    // Subtle breathing pulse on remaining open targets & subtle oche arm idle sway
    val infiniteTransition = rememberInfiniteTransition(label = "board_idle")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val idleBobPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "idle_arm_bob"
    )
    val beamFlowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "beam_flow_phase"
    )
    val targetRipplePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "target_ripple_phase"
    )

    // Throw Arcade & Right-Mouse-Button (RMB) Steady Aim state
    var isAiming by remember { mutableStateOf(false) }
    var isRightMouseSteady by remember { mutableStateOf(false) }
    var aimAnchorNormalized by remember { mutableStateOf(Offset.Zero) }
    var aimSwayNormalized by remember { mutableStateOf(Offset.Zero) }
    var aimHoldSeconds by remember { mutableFloatStateOf(0f) }
    var aimPhaseSeedSeconds by remember { mutableFloatStateOf(0f) }
    val effectiveSteadyAim = isRightMouseSteady || isSteadyAimLocked
    val currentSteadinessPercent = DartboardGeometry.computeSteadinessPercent(aimHoldSeconds, effectiveSteadyAim)

    // If an emulator translates a physical right-click while aiming into an Android Back event,
    // toggle Right-Mouse Steady Aim instead of navigating away.
    BackHandler(enabled = isAiming) {
        isRightMouseSteady = !isRightMouseSteady
    }

    // Pre-computed deterministic compressed sisal bristle pores & fiber veins (zero per-frame allocation)
    val sisalGrainDots = remember {
        val rng = java.util.Random(18020L)
        List(240) {
            val r = kotlin.math.sqrt(rng.nextFloat()) * 0.99f
            val theta = rng.nextFloat() * (2f * PI.toFloat())
            val sizeFactor = 0.0022f + rng.nextFloat() * 0.0036f
            val isLight = rng.nextBoolean()
            val alpha = 0.032f + rng.nextFloat() * 0.052f
            SisalGrainSpec(
                nx = (cos(theta.toDouble()) * r).toFloat(),
                ny = (sin(theta.toDouble()) * r).toFloat(),
                sizeFactor = sizeFactor,
                isLight = isLight,
                alpha = alpha
            )
        }
    }

    // Unified Throw Visual Timeline (Arm whip -> 3D Dart Flight -> Stick Ripple OR Bounce-Out Tumble)
    var activeThrow by remember { mutableStateOf<ThrowVisualEvent?>(null) }
    var lastLandedDartId by remember { mutableStateOf<Int?>(null) }
    val armThrowProgress = remember { Animatable(0f) }
    val dartFlightProgress = remember { Animatable(0f) }
    val dartImpactRecoil = remember { Animatable(0f) }
    val dropFallProgress = remember { Animatable(1f) }
    val rippleProgress = remember { Animatable(1f) }
    val robinHoodBurstProgress = remember { Animatable(1f) }
    val hitCalloutProgress = remember { Animatable(1f) }
    val lineClearFlashProgress = remember { Animatable(1f) }
    var isDartAirborne by remember { mutableStateOf(false) }
    var isDropFalling by remember { mutableStateOf(false) }
    var ripplePoint by remember { mutableStateOf<Offset?>(null) }
    var robinHoodPoint by remember { mutableStateOf<Offset?>(null) }
    var hitCalloutPoint by remember { mutableStateOf<Offset?>(null) }
    var hitCalloutLabel by remember { mutableStateOf<String?>(null) }
    var hitCalloutIsBull by remember { mutableStateOf(false) }
    var prevCompletedCount by remember { mutableStateOf(completedStages.size) }

    // Trigger full-board emerald & gold ring celebration flash whenever a crossline stage is cleared
    LaunchedEffect(completedStages.size) {
        if (completedStages.size > prevCompletedCount) {
            lineClearFlashProgress.snapTo(0f)
            lineClearFlashProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 920, easing = FastOutSlowInEasing)
            )
        }
        prevCompletedCount = completedStages.size
    }

    LaunchedEffect(lastThrowVisual?.nonce) {
        val event = lastThrowVisual ?: return@LaunchedEffect
        activeThrow = event
        isDartAirborne = false
        isDropFalling = false
        armThrowProgress.snapTo(0f)
        dartFlightProgress.snapTo(0f)
        dartImpactRecoil.snapTo(0f)
        dropFallProgress.snapTo(1f)

        // 1. Arm whip and follow-through animated with a snappy physics spring
        val armJob = launch {
            armThrowProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            armThrowProgress.snapTo(0f)
        }

        // 2. Dart releases from fingertips as arm reaches forward whip extension (~75ms)
        delay(75)
        isDartAirborne = true
        // Physics-based flight: initial throw launch velocity + spring damping towards the board plane
        dartFlightProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            initialVelocity = 3.4f
        )
        isDartAirborne = false
        lastLandedDartId = event.dartId

        if (event.wasDropped) {
            isDropFalling = true
            dropFallProgress.snapTo(0f)
            dropFallProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                initialVelocity = 2.0f
            )
            isDropFalling = false
        } else {
            ripplePoint = Offset(event.nx, event.ny)
            if (event.wasRobinHood) {
                robinHoodPoint = Offset(event.nx, event.ny)
                launch {
                    robinHoodBurstProgress.snapTo(0f)
                    robinHoodBurstProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 1650, easing = FastOutSlowInEasing)
                    )
                }
            }
            // Trigger floating on-board hit badge for target hits & bullseyes
            val landedDart = currentVisitDarts.firstOrNull { it.id == event.dartId }
            if (!event.wasRobinHood && landedDart != null && landedDart.matchedSlot != null) {
                hitCalloutPoint = Offset(event.nx, event.ny)
                hitCalloutIsBull = landedDart.matchedSlot == TargetSlot.BULL
                hitCalloutLabel = if (hitCalloutIsBull) "BULLSEYE!" else "HIT ${landedDart.bed.shortLabel}!"
                launch {
                    hitCalloutProgress.snapTo(0f)
                    hitCalloutProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing)
                    )
                }
            }
            // Sisal impact shockwave ripple + micro-recoil spring of the newly embedded dart
            launch {
                rippleProgress.snapTo(0f)
                rippleProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                dartImpactRecoil.snapTo(if (event.wasRobinHood) 1.55f else 1f)
                dartImpactRecoil.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = if (event.wasRobinHood) Spring.DampingRatioLowBouncy else Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessHigh
                    )
                )
            }
        }

        armJob.join()
        activeThrow = null
    }

    // Organic hand sway loop while holding to aim (with RMB Sweet-Spot window and over-hold tremor)
    LaunchedEffect(isAiming, effectiveSteadyAim) {
        latestOnAimingChanged(isAiming)
        if (!isAiming) {
            aimSwayNormalized = Offset.Zero
            aimHoldSeconds = 0f
            latestOnSteadyStateChanged(effectiveSteadyAim, DartboardGeometry.computeSteadinessPercent(0f, effectiveSteadyAim))
            return@LaunchedEffect
        }
        val startNanos = withFrameNanos { it }
        while (isAiming) {
            val now = withFrameNanos { it }
            val elapsed = (now - startNanos) / 1_000_000_000f
            aimHoldSeconds = elapsed
            val amp = DartboardGeometry.computeAimSwayAmplitude(elapsed, effectiveSteadyAim)
            val overheld = DartboardGeometry.isAimOverheld(elapsed, effectiveSteadyAim)
            val freqScale = when {
                overheld -> 2.15f
                effectiveSteadyAim -> 0.85f
                else -> 1.35f
            }
            val t = (elapsed + aimPhaseSeedSeconds) * freqScale
            val swayX = (sin(t * 2.7f) * 0.68f + cos(t * 4.9f) * 0.32f) * amp
            val swayY = (cos(t * 2.1f) * 0.68f + sin(t * 4.3f) * 0.32f) * amp
            aimSwayNormalized = Offset(swayX, swayY)
            latestOnSteadyStateChanged(
                effectiveSteadyAim,
                DartboardGeometry.computeSteadinessPercent(elapsed, effectiveSteadyAim)
            )
        }
    }

    val fingerVerticalOffsetPx = with(density) { 54.dp.toPx() }

    val inputModifier = Modifier.pointerInput(playMode) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (latestIsComplete) return@awaitEachGesture

            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = min(size.width, size.height) * BOARD_RADIUS_FRACTION
            if (radius <= 0f) return@awaitEachGesture

            if (playMode == PlayMode.SCORER) {
                down.consume()
                var latestPos = down.position
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull() ?: break
                    if (change.pressed) {
                        latestPos = change.position
                        change.consume()
                    } else {
                        change.consume()
                        break
                    }
                }
                // Scorer mode direct segment tap: precise touch coordinate without artificial scatter or arcade offset
                val nx = ((latestPos.x - center.x) / radius).coerceIn(-1.02f, 1.02f)
                val ny = ((latestPos.y - center.y) / radius).coerceIn(-1.02f, 1.02f)
                latestOnImpact(nx, ny)
                return@awaitEachGesture
            }

            val initialButtons = currentEvent.buttons
            val startedWithRightButton = initialButtons.isSecondaryPressed
            val isMousePointer = down.type == PointerType.Mouse || startedWithRightButton

            fun toAimNormalized(pos: Offset, useMouseAlignment: Boolean): Offset {
                val verticalShift = if (useMouseAlignment) 0f else fingerVerticalOffsetPx
                val shiftedY = pos.y - verticalShift
                val nx = ((pos.x - center.x) / radius).coerceIn(-0.98f, 0.98f)
                val ny = ((shiftedY - center.y) / radius).coerceIn(-0.98f, 0.98f)
                return Offset(nx, ny)
            }

            fun computeFinalThrowImpact(): Offset {
                val steadyActiveNow = isRightMouseSteady || latestSteadyAimLocked
                val liveSteadiness = DartboardGeometry.computeSteadinessPercent(aimHoldSeconds, steadyActiveNow)
                val (dispX, dispY) = DartboardGeometry.computeReleaseDispersionOffset(
                    steadinessPercent = liveSteadiness,
                    angleRadians = kotlin.random.Random.nextFloat() * (2f * PI.toFloat()),
                    radiusRoll0To1 = kotlin.random.Random.nextFloat()
                )
                return aimAnchorNormalized + aimSwayNormalized + Offset(dispX, dispY)
            }

            // Every throw on the dartboard canvas engages live aiming, randomized initial hand sway, and release scatter
            val phaseSeed = 0.35f + kotlin.random.Random.nextFloat() * 4.5f
            aimPhaseSeedSeconds = phaseSeed
            isRightMouseSteady = startedWithRightButton
            val initialSteady = startedWithRightButton || latestSteadyAimLocked
            val initialAmp = DartboardGeometry.computeAimSwayAmplitude(0f, initialSteady)
            val initT = phaseSeed * (if (initialSteady) 0.85f else 1.35f)
            aimSwayNormalized = Offset(
                x = (sin(initT * 2.7f) * 0.68f + cos(initT * 4.9f) * 0.32f) * initialAmp,
                y = (cos(initT * 2.1f) * 0.68f + sin(initT * 4.3f) * 0.32f) * initialAmp
            )
            aimHoldSeconds = 0f
            isAiming = true
            aimAnchorNormalized = toAimNormalized(
                pos = down.position,
                useMouseAlignment = isMousePointer || isRightMouseSteady || latestSteadyAimLocked
            )
            down.consume()

            var wasPrimaryDown = initialButtons.isPrimaryPressed
            var hasFiredDuringHold = false

            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull() ?: break
                val secPressed = event.buttons.isSecondaryPressed
                val priPressed = event.buttons.isPrimaryPressed
                val anyPointerPressed = event.changes.any { it.pressed } || secPressed || priPressed

                // Pressing Right Mouse Button at any point engages Steady Aim
                if (secPressed && !isRightMouseSteady) {
                    isRightMouseSteady = true
                }

                val useMouseCursorAlignment =
                    change.type == PointerType.Mouse || isMousePointer || isRightMouseSteady || latestSteadyAimLocked

                if (!hasFiredDuringHold) {
                    aimAnchorNormalized = toAimNormalized(change.position, useMouseCursorAlignment)
                }

                // If aiming with Right Mouse Button held and player clicks Left Mouse Button, fire immediately!
                if (startedWithRightButton && secPressed && priPressed && !wasPrimaryDown && !hasFiredDuringHold) {
                    val finalAim = computeFinalThrowImpact()
                    hasFiredDuringHold = true
                    isAiming = false
                    isRightMouseSteady = false
                    change.consume()
                    latestOnImpact(
                        finalAim.x.coerceIn(-1.02f, 1.02f),
                        finalAim.y.coerceIn(-1.02f, 1.02f)
                    )
                }
                wasPrimaryDown = priPressed

                if (!anyPointerPressed) {
                    change.consume()
                    if (!hasFiredDuringHold) {
                        val finalAim = computeFinalThrowImpact()
                        isAiming = false
                        isRightMouseSteady = false
                        latestOnImpact(
                            finalAim.x.coerceIn(-1.02f, 1.02f),
                            finalAim.y.coerceIn(-1.02f, 1.02f)
                        )
                    } else {
                        isAiming = false
                        isRightMouseSteady = false
                    }
                    break
                } else {
                    change.consume()
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val boardSquareSize = minOf(maxWidth, maxHeight)
        Box(
            modifier = Modifier
                .size(boardSquareSize)
                .align(Alignment.Center)
                .semantics { contentDescription = boardDescription }
                .testTag("dartboard_canvas")
                .then(inputModifier),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val boardRadius = min(size.width, size.height) * BOARD_RADIUS_FRACTION

            val doubleOuterR = boardRadius * DartboardGeometry.DOUBLE_OUTER_RADIUS
            val doubleInnerR = boardRadius * DartboardGeometry.DOUBLE_INNER_RADIUS
            val trebleOuterR = boardRadius * DartboardGeometry.TREBLE_OUTER_RADIUS
            val trebleInnerR = boardRadius * DartboardGeometry.TREBLE_INNER_RADIUS
            val outerBullR = boardRadius * DartboardGeometry.OUTER_BULL_RADIUS
            val innerBullR = boardRadius * DartboardGeometry.INNER_BULL_RADIUS
            val numberRingR = boardRadius * DartboardGeometry.NUMBER_RING_RADIUS

            // 1. Overhead oche lamp bloom + deep wall drop shadow beneath cabinet
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        boardTheme.spotlightColor.copy(alpha = 0.28f),
                        boardTheme.spotlightColor.copy(alpha = 0.08f),
                        boardTheme.backdropBottom.copy(alpha = 0f)
                    ),
                    center = Offset(center.x, center.y - boardRadius * 0.16f),
                    radius = boardRadius * 1.18f
                ),
                radius = boardRadius * 1.18f,
                center = Offset(center.x, center.y - boardRadius * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.72f),
                        Color.Black.copy(alpha = 0.42f),
                        Color.Transparent
                    ),
                    center = Offset(center.x + boardRadius * 0.025f, center.y + boardRadius * 0.048f),
                    radius = boardRadius * 1.07f
                ),
                radius = boardRadius * 1.07f,
                center = Offset(center.x + boardRadius * 0.025f, center.y + boardRadius * 0.048f)
            )

            // 2. 3D Bevelled Cabinet Surround + Brushed Metallic Rim + Number Ring Wire & Clips
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        boardTheme.surroundColor.copy(alpha = 1f),
                        boardTheme.surroundColor,
                        Color.Black.copy(alpha = 0.88f)
                    ),
                    center = Offset(center.x, center.y - boardRadius * 0.38f),
                    radius = boardRadius * 1.38f
                ),
                radius = boardRadius,
                center = center
            )
            // Brushed metallic outer rim with specular top-left highlight sweep
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        boardTheme.outerRimColor.copy(alpha = 0.55f),
                        boardTheme.outerRimColor.copy(alpha = 0.30f),
                        boardTheme.outerRimColor.copy(alpha = 0.65f),
                        ChalkIvory.copy(alpha = 0.72f),
                        boardTheme.outerRimColor.copy(alpha = 0.92f),
                        boardTheme.outerRimColor.copy(alpha = 0.55f)
                    ),
                    center = center
                ),
                radius = boardRadius,
                center = center,
                style = Stroke(width = (boardRadius * 0.016f).coerceAtLeast(1.8f))
            )
            // Subtle inner specular bevel ring
            drawCircle(
                color = ChalkIvory.copy(alpha = 0.10f),
                radius = boardRadius * 0.985f,
                center = center,
                style = Stroke(width = (boardRadius * 0.004f).coerceAtLeast(0.8f))
            )

            // Authentic outer metallic number-ring wire + 4 mounting clips
            val wireRingR = numberRingR * 1.088f
            drawCircle(
                color = Color.Black.copy(alpha = 0.55f),
                radius = wireRingR,
                center = Offset(center.x + boardRadius * 0.005f, center.y + boardRadius * 0.008f),
                style = Stroke(width = (boardRadius * 0.008f).coerceAtLeast(1.2f))
            )
            drawCircle(
                color = boardTheme.spiderWire.copy(alpha = 0.42f),
                radius = wireRingR,
                center = center,
                style = Stroke(width = (boardRadius * 0.006f).coerceAtLeast(1.0f))
            )
            for (clipDeg in listOf(45.0, 135.0, 225.0, 315.0)) {
                val clipRad = Math.toRadians(clipDeg)
                val cStart = Offset(
                    x = center.x + (cos(clipRad) * (doubleOuterR * 1.01f)).toFloat(),
                    y = center.y + (sin(clipRad) * (doubleOuterR * 1.01f)).toFloat()
                )
                val cEnd = Offset(
                    x = center.x + (cos(clipRad) * (wireRingR * 1.02f)).toFloat(),
                    y = center.y + (sin(clipRad) * (wireRingR * 1.02f)).toFloat()
                )
                val rivetPt = Offset(
                    x = center.x + (cos(clipRad) * (wireRingR * 1.015f)).toFloat(),
                    y = center.y + (sin(clipRad) * (wireRingR * 1.015f)).toFloat()
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.55f),
                    start = cStart + Offset(1.5f, 2f),
                    end = cEnd + Offset(1.5f, 2f),
                    strokeWidth = (boardRadius * 0.016f).coerceAtLeast(2.2f),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = boardTheme.outerRimColor.copy(alpha = 0.72f),
                    start = cStart,
                    end = cEnd,
                    strokeWidth = (boardRadius * 0.014f).coerceAtLeast(2f),
                    cap = StrokeCap.Round
                )
                // Brushed brass/steel mounting rivet
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ChalkIvory.copy(alpha = 0.9f), boardTheme.outerRimColor, OcheObsidian),
                        center = rivetPt + Offset(-1f, -1f),
                        radius = (boardRadius * 0.018f).coerceAtLeast(3f)
                    ),
                    radius = (boardRadius * 0.012f).coerceAtLeast(2.2f),
                    center = rivetPt
                )
            }
            // Subtle studio catch-light diagonal sheen across the dark cabinet surround
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        ChalkIvory.copy(alpha = 0.09f),
                        Color.Transparent,
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.24f)
                    ),
                    start = Offset(center.x - boardRadius, center.y - boardRadius),
                    end = Offset(center.x + boardRadius, center.y + boardRadius)
                ),
                radius = boardRadius * 0.985f,
                center = center
            )

            // Recessed sisal bed shadow collar
            drawCircle(
                color = Color.Black.copy(alpha = 0.65f),
                radius = doubleOuterR * 1.018f,
                center = center
            )

            // 3. All 20 wedges (single, double, treble rings)
            for (i in 0 until 20) {
                val startAngle = DartboardGeometry.wedgeStartDegrees(i)
                val sweep = DartboardGeometry.WEDGE_SWEEP_DEGREES
                val isEven = i % 2 == 0
                val singleColor = if (isEven) boardTheme.singleDark else boardTheme.singleLight
                val ringColor = if (isEven) boardTheme.ringPrimary else boardTheme.ringSecondary

                drawArc(
                    color = singleColor,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = Offset(center.x - doubleInnerR, center.y - doubleInnerR),
                    size = Size(doubleInnerR * 2f, doubleInnerR * 2f)
                )

                drawAnnularWedge(
                    center = center,
                    innerRadius = doubleInnerR,
                    outerRadius = doubleOuterR,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    color = ringColor
                )

                drawAnnularWedge(
                    center = center,
                    innerRadius = trebleInnerR,
                    outerRadius = trebleOuterR,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    color = ringColor
                )
            }

            // 4. Outer Bull (25) & Inner Bull (50) with tactile enamel depth
            drawCircle(color = boardTheme.outerBull, radius = outerBullR, center = center)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.28f)
                    ),
                    center = center,
                    radius = outerBullR
                ),
                radius = outerBullR,
                center = center
            )
            drawCircle(color = boardTheme.innerBull, radius = innerBullR, center = center)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.26f),
                        Color.Transparent
                    ),
                    center = Offset(center.x - innerBullR * 0.28f, center.y - innerBullR * 0.28f),
                    radius = innerBullR * 0.85f
                ),
                radius = innerBullR,
                center = center
            )

            // 4b. Compressed Sisal Bristle Micro-Grain, Directional Overhead Spotlight & Surface Vignette
            sisalGrainDots.forEach { grain ->
                drawCircle(
                    color = (if (grain.isLight) ChalkIvory else Color.Black).copy(alpha = grain.alpha),
                    radius = (doubleOuterR * grain.sizeFactor).coerceAtLeast(0.8f),
                    center = Offset(
                        x = center.x + grain.nx * doubleOuterR,
                        y = center.y + grain.ny * doubleOuterR
                    )
                )
            }
            // Subtle pressed-sisal biscuit seams (authentic hair-thin natural fiber lines)
            for (seamDeg in listOf(12.0, 88.0, 154.0, 232.0, 308.0)) {
                val sRad = Math.toRadians(seamDeg)
                drawLine(
                    color = Color.Black.copy(alpha = 0.075f),
                    start = Offset(
                        x = center.x + (cos(sRad) * outerBullR * 1.4f).toFloat(),
                        y = center.y + (sin(sRad) * outerBullR * 1.4f).toFloat()
                    ),
                    end = Offset(
                        x = center.x + (cos(sRad) * doubleOuterR * 0.96f).toFloat(),
                        y = center.y + (sin(sRad) * doubleOuterR * 0.96f).toFloat()
                    ),
                    strokeWidth = (boardRadius * 0.0022f).coerceAtLeast(0.7f)
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.13f),
                        Color.White.copy(alpha = 0.03f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.24f)
                    ),
                    center = Offset(center.x - doubleOuterR * 0.14f, center.y - doubleOuterR * 0.28f),
                    radius = doubleOuterR * 1.24f
                ),
                radius = doubleOuterR,
                center = center
            )
            // Subtle sisal fiber concentric sheen texture + recessed double-wire edge shadow
            for (texFraction in listOf(0.24f, 0.42f, 0.68f, 0.85f)) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.028f),
                    radius = doubleOuterR * texFraction,
                    center = center,
                    style = Stroke(width = (boardRadius * 0.002f).coerceAtLeast(0.6f))
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.26f)
                    ),
                    center = center,
                    radius = doubleOuterR
                ),
                radius = doubleOuterR,
                center = center
            )

            // 5. Pro 3D Razor-Blade Spider Wiring (recessed shadow groove + metallic specular edge)
            val bladeWireWidth = (boardRadius * 0.0030f).coerceAtLeast(0.85f)
            val wireShadowShift = Offset(boardRadius * 0.0022f, boardRadius * 0.0028f)
            // Radial wedge dividers
            for (i in 0 until 20) {
                val boundaryDeg = DartboardGeometry.wedgeStartDegrees(i)
                val rad = Math.toRadians(boundaryDeg.toDouble())
                val start = Offset(
                    x = center.x + (cos(rad) * outerBullR).toFloat(),
                    y = center.y + (sin(rad) * outerBullR).toFloat()
                )
                val end = Offset(
                    x = center.x + (cos(rad) * doubleOuterR).toFloat(),
                    y = center.y + (sin(rad) * doubleOuterR).toFloat()
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.34f),
                    start = start + wireShadowShift,
                    end = end + wireShadowShift,
                    strokeWidth = bladeWireWidth * 1.05f
                )
                drawLine(
                    color = boardTheme.spiderWire.copy(alpha = 0.42f),
                    start = start,
                    end = end,
                    strokeWidth = bladeWireWidth * 0.78f
                )
            }
            // Concentric razor rings (doubles, trebles, bulls) with metallic sheen
            for (ringR in listOf(doubleOuterR, doubleInnerR, trebleOuterR, trebleInnerR, outerBullR, innerBullR)) {
                val isPrimaryRing = ringR == doubleOuterR || ringR == outerBullR || ringR == innerBullR
                drawCircle(
                    color = Color.Black.copy(alpha = if (isPrimaryRing) 0.44f else 0.28f),
                    radius = ringR,
                    center = center + wireShadowShift,
                    style = Stroke(width = bladeWireWidth * (if (isPrimaryRing) 1.35f else 1.0f))
                )
                drawCircle(
                    color = boardTheme.spiderWire.copy(alpha = if (isPrimaryRing) 0.62f else 0.42f),
                    radius = ringR,
                    center = center,
                    style = Stroke(width = bladeWireWidth * (if (isPrimaryRing) 1.05f else 0.75f))
                )
            }

            // 6. Completed lines emerald rim progress ticks with soft bloom
            completedStages.forEach { record ->
                listOf(record.stage.firstWedgeIndex, record.stage.secondWedgeIndex).forEach { wedgeIdx ->
                    val startA = DartboardGeometry.wedgeStartDegrees(wedgeIdx) + 3f
                    val tickSize = Size(boardRadius * 1.984f, boardRadius * 1.984f)
                    val tickTopLeft = Offset(center.x - boardRadius * 0.992f, center.y - boardRadius * 0.992f)
                    drawArc(
                        color = EmeraldHit.copy(alpha = 0.28f),
                        startAngle = startA - 1f,
                        sweepAngle = DartboardGeometry.WEDGE_SWEEP_DEGREES - 4f,
                        useCenter = false,
                        topLeft = tickTopLeft,
                        size = tickSize,
                        style = Stroke(width = boardRadius * 0.040f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = EmeraldHit.copy(alpha = 0.85f),
                        startAngle = startA,
                        sweepAngle = DartboardGeometry.WEDGE_SWEEP_DEGREES - 6f,
                        useCenter = false,
                        topLeft = tickTopLeft,
                        size = tickSize,
                        style = Stroke(width = boardRadius * 0.020f, cap = StrokeCap.Round)
                    )
                }
            }

            // 6b. Active Crossline Highlights, Expanding Target Pulse Ripples & Flowing Sightline Beam
            if (!isGameComplete) {
                val firstCleared = TargetSlot.FIRST_RING in clearedSlots
                val bullCleared = TargetSlot.BULL in clearedSlots
                val secondCleared = TargetSlot.SECOND_RING in clearedSlots

                val firstFocused = activeRequiredSlot == null || activeRequiredSlot == TargetSlot.FIRST_RING
                val bullFocused = activeRequiredSlot == null || activeRequiredSlot == TargetSlot.BULL
                val secondFocused = activeRequiredSlot == null || activeRequiredSlot == TargetSlot.SECOND_RING

                val activeRingInnerR = if (targetRing == TargetRing.DOUBLES) doubleInnerR else trebleInnerR
                val activeRingOuterR = if (targetRing == TargetRing.DOUBLES) doubleOuterR else trebleOuterR

                drawTargetRingHighlight(
                    center = center,
                    wedgeIndex = activeStage.firstWedgeIndex,
                    innerR = activeRingInnerR,
                    outerR = activeRingOuterR,
                    isCleared = firstCleared,
                    isFocused = firstFocused,
                    pulseAlpha = pulseAlpha,
                    ripplePhase = targetRipplePhase,
                    glowColor = boardTheme.beamGlow,
                    coreColor = boardTheme.beamCore
                )

                drawTargetRingHighlight(
                    center = center,
                    wedgeIndex = activeStage.secondWedgeIndex,
                    innerR = activeRingInnerR,
                    outerR = activeRingOuterR,
                    isCleared = secondCleared,
                    isFocused = secondFocused,
                    pulseAlpha = pulseAlpha,
                    ripplePhase = targetRipplePhase,
                    glowColor = boardTheme.beamGlow,
                    coreColor = boardTheme.beamCore
                )

                val bullHighlightRadius = if (bullRule == BullRule.INNER_BULL_ONLY) {
                    innerBullR
                } else {
                    outerBullR
                }
                if (bullCleared) {
                    drawCircle(
                        color = EmeraldHit.copy(alpha = 0.45f),
                        radius = bullHighlightRadius,
                        center = center
                    )
                    drawCircle(
                        color = EmeraldHit,
                        radius = bullHighlightRadius,
                        center = center,
                        style = Stroke(width = boardRadius * 0.018f)
                    )
                } else {
                    val bullAlphaScale = if (bullFocused) 1f else 0.35f
                    if (bullFocused) {
                        // Expanding radar pulse ring around active bullseye
                        val bullRippleR = bullHighlightRadius * (1.0f + targetRipplePhase * 0.95f)
                        val bullRippleAlpha = (1f - targetRipplePhase).coerceIn(0f, 1f) * 0.65f
                        drawCircle(
                            color = boardTheme.beamCore.copy(alpha = bullRippleAlpha),
                            radius = bullRippleR,
                            center = center,
                            style = Stroke(width = boardRadius * 0.012f * (1f - targetRipplePhase * 0.5f))
                        )
                    }
                    drawCircle(
                        color = boardTheme.beamCore.copy(alpha = (0.25f + pulseAlpha * 0.30f) * bullAlphaScale),
                        radius = bullHighlightRadius * (if (bullFocused) 1.28f else 1.08f),
                        center = center
                    )
                    drawCircle(
                        color = boardTheme.beamCore.copy(alpha = if (bullFocused) 1f else 0.45f),
                        radius = bullHighlightRadius,
                        center = center,
                        style = Stroke(width = boardRadius * (if (bullFocused) 0.020f else 0.012f))
                    )
                }

                val beamRad = Math.toRadians(180.0 + animatedLineAngle.toDouble())
                val beamMidR = boardRadius * animatedBeamRadiusRatio
                val startPt = Offset(
                    x = center.x + (cos(beamRad) * beamMidR).toFloat(),
                    y = center.y + (sin(beamRad) * beamMidR).toFloat()
                )
                val endPt = Offset(
                    x = center.x - (cos(beamRad) * beamMidR).toFloat(),
                    y = center.y - (sin(beamRad) * beamMidR).toFloat()
                )
                // Soft wide atmospheric bloom beam
                drawLine(
                    color = boardTheme.beamGlow.copy(alpha = 0.16f + pulseAlpha * 0.14f),
                    start = startPt,
                    end = endPt,
                    strokeWidth = boardRadius * 0.062f,
                    cap = StrokeCap.Round
                )
                // Crisp inner glowing beam
                drawLine(
                    color = boardTheme.beamCore.copy(alpha = 0.30f + pulseAlpha * 0.15f),
                    start = startPt,
                    end = endPt,
                    strokeWidth = boardRadius * 0.020f,
                    cap = StrokeCap.Round
                )
                // Animated flowing dashed sightline core
                val dashOn = boardRadius * 0.036f
                val dashOff = boardRadius * 0.022f
                val dashCycle = dashOn + dashOff
                drawLine(
                    color = boardTheme.beamCore.copy(alpha = 0.88f),
                    start = startPt,
                    end = endPt,
                    strokeWidth = boardRadius * 0.010f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(dashOn, dashOff),
                        phase = -beamFlowPhase * dashCycle
                    )
                )
            }

            // 7. Number Ring Labels with crisp shadow & backlit active medallions
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                typeface = numberTypeface
                setShadowLayer(
                    (boardRadius * 0.018f).coerceAtLeast(3f),
                    0f,
                    (boardRadius * 0.008f).coerceAtLeast(1.5f),
                    android.graphics.Color.BLACK
                )
            }
            for (i in 0 until 20) {
                val num = DartboardGeometry.BOARD_NUMBERS[i]
                val isFirstActive = !isGameComplete && i == activeStage.firstWedgeIndex
                val isSecondActive = !isGameComplete && i == activeStage.secondWedgeIndex
                val isActive = isFirstActive || isSecondActive
                val isHitOnCurrent = (isFirstActive && TargetSlot.FIRST_RING in clearedSlots) ||
                    (isSecondActive && TargetSlot.SECOND_RING in clearedSlots)

                val angleRad = Math.toRadians(DartboardGeometry.wedgeCenterDegrees(i).toDouble())
                val tx = center.x + (cos(angleRad) * numberRingR).toFloat()
                val ty = center.y + (sin(angleRad) * numberRingR).toFloat()

                // Backlit brass/emerald medallion around the two active opposite target numbers
                if (isActive) {
                    val badgeColor = if (isHitOnCurrent) EmeraldHit else boardTheme.beamCore
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                badgeColor.copy(alpha = if (isHitOnCurrent) 0.42f else 0.30f + pulseAlpha * 0.22f),
                                badgeColor.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(tx, ty),
                            radius = boardRadius * 0.125f
                        ),
                        radius = boardRadius * 0.125f,
                        center = Offset(tx, ty)
                    )
                    drawCircle(
                        color = OcheObsidian.copy(alpha = 0.72f),
                        radius = boardRadius * 0.088f,
                        center = Offset(tx, ty)
                    )
                    drawCircle(
                        color = badgeColor.copy(alpha = 0.92f),
                        radius = boardRadius * 0.088f,
                        center = Offset(tx, ty),
                        style = Stroke(width = boardRadius * 0.011f)
                    )
                }

                textPaint.textSize = if (isActive) boardRadius * 0.126f else boardRadius * 0.098f
                textPaint.color = when {
                    isHitOnCurrent -> EmeraldHit.toArgb()
                    isActive -> boardTheme.beamCore.toArgb()
                    else -> boardTheme.numberColor.copy(alpha = 0.92f).toArgb()
                }
                val metrics = textPaint.fontMetrics
                val baselineY = ty - (metrics.ascent + metrics.descent) / 2f
                drawContext.canvas.nativeCanvas.drawText(num.toString(), tx, baselineY, textPaint)
            }

            // 9. Sisal Impact Shockwave Ripple + Directional Spark Burst
            val ripplePt = ripplePoint
            if (ripplePt != null && rippleProgress.value < 1f) {
                val p = rippleProgress.value
                val rx = center.x + ripplePt.x * boardRadius
                val ry = center.y + ripplePt.y * boardRadius
                val landedDart = currentVisitDarts.firstOrNull { it.id == lastLandedDartId }
                val isTargetHit = landedDart?.matchedSlot != null
                val burstColor = if (isTargetHit) EmeraldHit else boardTheme.beamCore
                drawCircle(
                    color = burstColor.copy(alpha = (1f - p) * 0.85f),
                    radius = boardRadius * (0.025f + p * 0.135f),
                    center = Offset(rx, ry),
                    style = Stroke(width = boardRadius * 0.015f * (1f - p * 0.55f))
                )
                val sparkCount = if (isTargetHit) 10 else 6
                for (sIdx in 0 until sparkCount) {
                    val sAngle = sIdx * (2.0 * PI / sparkCount) + 0.25
                    val sStartR = boardRadius * (0.018f + p * 0.065f)
                    val sEndR = boardRadius * (0.042f + p * (if (isTargetHit) 0.145f else 0.095f))
                    drawLine(
                        color = (if (sIdx % 2 == 0) burstColor else ChalkIvory).copy(alpha = (1f - p) * 0.90f),
                        start = Offset(rx + (cos(sAngle) * sStartR).toFloat(), ry + (sin(sAngle) * sStartR).toFloat()),
                        end = Offset(rx + (cos(sAngle) * sEndR).toFloat(), ry + (sin(sAngle) * sEndR).toFloat()),
                        strokeWidth = (boardRadius * 0.008f * (1f - p * 0.4f)).coerceAtLeast(1.2f),
                        cap = StrokeCap.Round
                    )
                }
            }

            // 10. Current Visit Stuck Dart Pins (skip dropped darts & dart currently in mid-air!)
            val hiddenInFlightId = if (isDartAirborne || (activeThrow != null && armThrowProgress.value < 0.25f)) {
                activeThrow?.dartId
            } else {
                null
            }
            val activeFlightPrimary = dartStyle.resolveFlightPrimary(selectedCharacter)
            val activeFlightSecondary = dartStyle.resolveFlightSecondary(selectedCharacter)
            currentVisitDarts.forEach { dart ->
                if (dart.bed is DartBed.Dropped) return@forEach
                if (dart.id == hiddenInFlightId) return@forEach
                val px = center.x + dart.nx * boardRadius
                val py = center.y + dart.ny * boardRadius
                val isRecentLanding = dart.id == lastLandedDartId && dartImpactRecoil.value > 0.005f
                if (dart.bed is DartBed.RobinHood) {
                    drawRobinHoodPin(
                        anchorPosition = Offset(px, py),
                        boardRadius = boardRadius,
                        flightColor = activeFlightPrimary,
                        accentColor = BrassGoldBright,
                        recoil = if (isRecentLanding) dartImpactRecoil.value else 0f
                    )
                } else {
                    val pinColor = when {
                        dart.matchedSlot != null -> EmeraldHit
                        dart.wasAlreadyCleared -> boardTheme.beamGlow
                        else -> activeFlightPrimary
                    }
                    drawDartPin(
                        position = Offset(px, py),
                        boardRadius = boardRadius,
                        flightColor = pinColor,
                        accentColor = activeFlightSecondary,
                        recoil = if (isRecentLanding) dartImpactRecoil.value else 0f
                    )
                }
            }

            // 10b. Robin Hood Splinter Sparks & Championship On-Board Callout Badge
            val hoodPt = robinHoodPoint
            if (hoodPt != null && robinHoodBurstProgress.value < 1f) {
                drawRobinHoodBurstAndCallout(
                    impactPos = Offset(
                        x = center.x + hoodPt.x * boardRadius,
                        y = center.y + hoodPt.y * boardRadius
                    ),
                    boardCenter = center,
                    boardRadius = boardRadius,
                    progress = robinHoodBurstProgress.value,
                    calloutText = robinHoodCalloutText,
                    typeface = numberTypeface,
                    accentColor = BrassGoldBright,
                    secondaryColor = EmeraldHit
                )
            }

            // 10c. Line-Cleared Emerald/Gold Ring Celebration Sweep & Floating Target Hit Callout
            if (lineClearFlashProgress.value < 1f) {
                val lp = lineClearFlashProgress.value
                val flashAlpha = (1f - lp).coerceIn(0f, 1f)
                drawCircle(
                    color = EmeraldHit.copy(alpha = flashAlpha * 0.55f),
                    radius = doubleOuterR * (0.94f + lp * 0.16f),
                    center = center,
                    style = Stroke(width = boardRadius * 0.042f * (1f - lp * 0.65f))
                )
                drawCircle(
                    color = BrassGoldBright.copy(alpha = flashAlpha * 0.48f),
                    radius = doubleOuterR * (0.86f + lp * 0.22f),
                    center = center,
                    style = Stroke(width = boardRadius * 0.018f * (1f - lp * 0.5f))
                )
            }
            val hitPt = hitCalloutPoint
            val hitText = hitCalloutLabel
            if (hitPt != null && hitText != null && hitCalloutProgress.value < 1f) {
                drawFloatingHitCallout(
                    impactPos = Offset(
                        x = center.x + hitPt.x * boardRadius,
                        y = center.y + hitPt.y * boardRadius
                    ),
                    boardCenter = center,
                    boardRadius = boardRadius,
                    progress = hitCalloutProgress.value,
                    text = hitText,
                    typeface = numberTypeface,
                    accentColor = if (hitCalloutIsBull) BrassGoldBright else EmeraldHit
                )
            }

            // 11. Precision Holographic Optical Aiming Reticle (rotating focus arcs + sweet-spot lock meter)
            if (isAiming) {
                val liveAim = aimAnchorNormalized + aimSwayNormalized
                val reticleCenter = Offset(
                    x = center.x + liveAim.x * boardRadius,
                    y = center.y + liveAim.y * boardRadius
                )
                val inSweetSpot = DartboardGeometry.isAimInSweetSpot(aimHoldSeconds, effectiveSteadyAim)
                val isOverheld = DartboardGeometry.isAimOverheld(aimHoldSeconds, effectiveSteadyAim)
                val normSteadiness = ((currentSteadinessPercent - 25f) / 70f).coerceIn(0f, 1f)
                val ringRadius = boardRadius * (0.112f - normSteadiness * 0.064f)
                val reticlePrimary = when {
                    isOverheld -> CrimsonMiss
                    inSweetSpot -> EmeraldHit
                    else -> BrassGoldBright
                }

                // Soft radial optical halo for high contrast on both black & cream sisal beds
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            OcheObsidian.copy(alpha = 0.42f),
                            reticlePrimary.copy(alpha = if (inSweetSpot) 0.24f else 0.14f),
                            Color.Transparent
                        ),
                        center = reticleCenter,
                        radius = ringRadius * 1.48f
                    ),
                    radius = ringRadius * 1.48f,
                    center = reticleCenter
                )
                // Dark backing stroke so reticle stays razor-sharp against bright cream segments
                drawCircle(
                    color = OcheObsidian.copy(alpha = 0.78f),
                    radius = ringRadius,
                    center = reticleCenter,
                    style = Stroke(width = boardRadius * 0.017f)
                )
                drawCircle(
                    color = reticlePrimary,
                    radius = ringRadius,
                    center = reticleCenter,
                    style = Stroke(width = boardRadius * 0.010f)
                )

                // Live steadiness progress sweep arc wrapping the optical ring
                val focusArcR = ringRadius * 1.24f
                val focusSweep = (normSteadiness * 360f).coerceIn(28f, 360f)
                drawArc(
                    color = reticlePrimary.copy(alpha = 0.22f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(reticleCenter.x - focusArcR, reticleCenter.y - focusArcR),
                    size = Size(focusArcR * 2f, focusArcR * 2f),
                    style = Stroke(width = boardRadius * 0.006f)
                )
                drawArc(
                    color = reticlePrimary.copy(alpha = 0.92f),
                    startAngle = -90f,
                    sweepAngle = focusSweep,
                    useCenter = false,
                    topLeft = Offset(reticleCenter.x - focusArcR, reticleCenter.y - focusArcR),
                    size = Size(focusArcR * 2f, focusArcR * 2f),
                    style = Stroke(width = boardRadius * 0.0085f, cap = StrokeCap.Round)
                )

                // Rotating optical corner brackets when Steady Aim / Sweet Spot is engaged
                if (effectiveSteadyAim || inSweetSpot) {
                    val bracketR = ringRadius * 1.44f
                    val rotDeg = beamFlowPhase * (if (inSweetSpot) 90f else 180f)
                    for (quad in 0 until 4) {
                        drawArc(
                            color = (if (isOverheld) CrimsonMiss else reticlePrimary).copy(alpha = 0.85f),
                            startAngle = rotDeg + quad * 90f - 16f,
                            sweepAngle = 32f,
                            useCenter = false,
                            topLeft = Offset(reticleCenter.x - bracketR, reticleCenter.y - bracketR),
                            size = Size(bracketR * 2f, bracketR * 2f),
                            style = Stroke(width = boardRadius * 0.0075f, cap = StrokeCap.Round)
                        )
                    }
                }

                // Precision crosshair ticks with dark outline + bright inner core
                val tickInner = ringRadius * 0.42f
                val tickOuter = ringRadius * 1.38f
                val tickStroke = boardRadius * 0.0085f
                for (angle in listOf(0.0, PI / 2, PI, 3 * PI / 2)) {
                    val s = Offset(
                        reticleCenter.x + (cos(angle) * tickInner).toFloat(),
                        reticleCenter.y + (sin(angle) * tickInner).toFloat()
                    )
                    val e = Offset(
                        reticleCenter.x + (cos(angle) * tickOuter).toFloat(),
                        reticleCenter.y + (sin(angle) * tickOuter).toFloat()
                    )
                    drawLine(
                        color = OcheObsidian.copy(alpha = 0.75f),
                        start = s,
                        end = e,
                        strokeWidth = tickStroke * 1.7f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = reticlePrimary,
                        start = s,
                        end = e,
                        strokeWidth = tickStroke,
                        cap = StrokeCap.Round
                    )
                }
                // Pinpoint laser center dot
                drawCircle(
                    color = OcheObsidian,
                    radius = boardRadius * 0.015f,
                    center = reticleCenter
                )
                drawCircle(
                    color = ChalkIvory,
                    radius = boardRadius * 0.0095f,
                    center = reticleCenter
                )

                // Framed tactical telemetry pill above the reticle
                val labelText = when {
                    isOverheld -> "TREMOR! $currentSteadinessPercent%"
                    inSweetSpot -> "SWEET SPOT • $currentSteadinessPercent%"
                    effectiveSteadyAim -> "LOCKING… $currentSteadinessPercent%"
                    else -> "AIM $currentSteadinessPercent%"
                }
                val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = reticlePrimary.toArgb()
                    textAlign = Paint.Align.CENTER
                    textSize = (boardRadius * 0.044f).coerceAtLeast(14f)
                    typeface = numberTypeface
                    isFakeBoldText = true
                }
                val badgeW = labelPaint.measureText(labelText) + boardRadius * 0.065f
                val badgeH = (boardRadius * 0.078f).coerceAtLeast(22f)
                val badgeCenterY = (reticleCenter.y - ringRadius * 1.80f).coerceAtLeast(boardRadius * 0.09f)
                val badgeCenterX = reticleCenter.x.coerceIn(
                    center.x - boardRadius * 0.72f,
                    center.x + boardRadius * 0.72f
                )
                val badgeCorner = androidx.compose.ui.geometry.CornerRadius(badgeH / 2f, badgeH / 2f)
                drawRoundRect(
                    color = OcheObsidian.copy(alpha = 0.88f),
                    topLeft = Offset(badgeCenterX - badgeW / 2f, badgeCenterY - badgeH / 2f),
                    size = Size(badgeW, badgeH),
                    cornerRadius = badgeCorner
                )
                drawRoundRect(
                    color = reticlePrimary.copy(alpha = 0.85f),
                    topLeft = Offset(badgeCenterX - badgeW / 2f, badgeCenterY - badgeH / 2f),
                    size = Size(badgeW, badgeH),
                    cornerRadius = badgeCorner,
                    style = Stroke(width = (boardRadius * 0.0055f).coerceAtLeast(1.2f))
                )
                val fm = labelPaint.fontMetrics
                drawContext.canvas.nativeCanvas.drawText(
                    labelText,
                    badgeCenterX,
                    badgeCenterY - (fm.ascent + fm.descent) / 2f,
                    labelPaint
                )
            }

            // 12. Character Throwing Arm (live articulated forearm, hand & held dart at lower-right)
            val liveAimPoint = when {
                isAiming -> aimAnchorNormalized + aimSwayNormalized
                activeThrow != null -> Offset(activeThrow!!.nx, activeThrow!!.ny)
                else -> Offset.Zero
            }
            val handReleasePos = drawCharacterThrowingArm(
                character = selectedCharacter,
                dartStyle = dartStyle,
                boardCenter = center,
                boardRadius = boardRadius,
                aimNormalizedX = liveAimPoint.x,
                aimNormalizedY = liveAimPoint.y,
                isAiming = isAiming,
                idleBobPhase = idleBobPhase,
                throwArmProgress = armThrowProgress.value
            )

            // 13. 3D Perspective Flying Dart Trajectory (from character's hand to board impact!)
            val currentThrow = activeThrow
            if (currentThrow != null && isDartAirborne) {
                val targetPos = Offset(
                    x = center.x + currentThrow.nx * boardRadius,
                    y = center.y + currentThrow.ny * boardRadius
                )
                val flightT = dartFlightProgress.value
                val wobbleDeg = sin(flightT * 5f * PI.toFloat()) * 8f * (1f - flightT)
                drawFlyingDartTrajectory(
                    startPos = handReleasePos,
                    targetPos = targetPos,
                    progress = flightT,
                    boardRadius = boardRadius,
                    character = selectedCharacter,
                    dartStyle = dartStyle,
                    wobbleAngleDegrees = wobbleDeg,
                    impactRecoil = dartImpactRecoil.value
                )
            }

            // 14. Dropped / Bounced-Out Dart Tumble Animation
            if (currentThrow != null && isDropFalling) {
                val impactPos = Offset(
                    x = center.x + currentThrow.nx * boardRadius,
                    y = center.y + currentThrow.ny * boardRadius
                )
                drawDroppedDartFall(
                    impactPos = impactPos,
                    fallProgress = dropFallProgress.value,
                    boardRadius = boardRadius,
                    character = selectedCharacter,
                    dartStyle = dartStyle
                )
            }
        }
        }
    }
}

private fun DrawScope.drawAnnularWedge(
    center: Offset,
    innerRadius: Float,
    outerRadius: Float,
    startAngle: Float,
    sweepAngle: Float,
    color: Color
) {
    val midRadius = (innerRadius + outerRadius) / 2f
    val thickness = outerRadius - innerRadius
    drawArc(
        color = color,
        startAngle = startAngle,
        sweepAngle = sweepAngle,
        useCenter = false,
        topLeft = Offset(center.x - midRadius, center.y - midRadius),
        size = Size(midRadius * 2f, midRadius * 2f),
        style = Stroke(width = thickness)
    )
}

private fun DrawScope.drawTargetRingHighlight(
    center: Offset,
    wedgeIndex: Int,
    innerR: Float,
    outerR: Float,
    isCleared: Boolean,
    isFocused: Boolean = true,
    pulseAlpha: Float,
    ripplePhase: Float = 0f,
    glowColor: Color,
    coreColor: Color
) {
    val startA = DartboardGeometry.wedgeStartDegrees(wedgeIndex)
    val sweep = DartboardGeometry.WEDGE_SWEEP_DEGREES
    val midR = (innerR + outerR) / 2f
    val bandThickness = outerR - innerR

    if (isCleared) {
        drawAnnularWedge(
            center = center,
            innerRadius = innerR,
            outerRadius = outerR,
            startAngle = startA,
            sweepAngle = sweep,
            color = EmeraldHit.copy(alpha = 0.72f)
        )
        drawArc(
            color = EmeraldHit,
            startAngle = startA,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(center.x - outerR, center.y - outerR),
            size = Size(outerR * 2f, outerR * 2f),
            style = Stroke(width = bandThickness * 0.24f)
        )
    } else if (isFocused) {
        drawArc(
            color = glowColor.copy(alpha = 0.24f + pulseAlpha * 0.38f),
            startAngle = startA - 1.5f,
            sweepAngle = sweep + 3f,
            useCenter = false,
            topLeft = Offset(center.x - midR, center.y - midR),
            size = Size(midR * 2f, midR * 2f),
            style = Stroke(width = bandThickness * 1.85f)
        )
        drawAnnularWedge(
            center = center,
            innerRadius = innerR,
            outerRadius = outerR,
            startAngle = startA,
            sweepAngle = sweep,
            color = coreColor.copy(alpha = 0.45f + pulseAlpha * 0.30f)
        )
        drawArc(
            color = coreColor,
            startAngle = startA,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(center.x - outerR, center.y - outerR),
            size = Size(outerR * 2f, outerR * 2f),
            style = Stroke(width = bandThickness * 0.24f)
        )
        // Expanding golden pulse ring centered on the active target bed
        val centerRad = Math.toRadians(DartboardGeometry.wedgeCenterDegrees(wedgeIndex).toDouble())
        val targetPt = Offset(
            x = center.x + (cos(centerRad) * midR).toFloat(),
            y = center.y + (sin(centerRad) * midR).toFloat()
        )
        val rippleAlpha = (1f - ripplePhase).coerceIn(0f, 1f) * 0.72f
        drawCircle(
            color = coreColor.copy(alpha = rippleAlpha),
            radius = bandThickness * (0.45f + ripplePhase * 1.15f),
            center = targetPt,
            style = Stroke(width = (bandThickness * 0.20f * (1f - ripplePhase * 0.5f)).coerceAtLeast(1.2f))
        )
    } else {
        // Secondary upcoming target on the line (dimmed while waiting for its arrow turn)
        drawAnnularWedge(
            center = center,
            innerRadius = innerR,
            outerRadius = outerR,
            startAngle = startA,
            sweepAngle = sweep,
            color = coreColor.copy(alpha = 0.16f)
        )
        drawArc(
            color = coreColor.copy(alpha = 0.40f),
            startAngle = startA,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(center.x - outerR, center.y - outerR),
            size = Size(outerR * 2f, outerR * 2f),
            style = Stroke(width = bandThickness * 0.14f)
        )
    }
}

private fun DrawScope.drawDartPin(
    position: Offset,
    boardRadius: Float,
    flightColor: Color,
    accentColor: Color,
    recoil: Float = 0f
) {
    val recoilAngle = if (recoil > 0f) sin(recoil * 4f * PI.toFloat()) * 4.5f * recoil else 0f
    rotate(degrees = recoilAngle, pivot = position) {
        val pinRadius = (boardRadius * 0.028f).coerceAtLeast(4.5f)
        // Slight 3D perspective protrusion of the tail toward the lower-right viewer angle
        val tailOffset = Offset(boardRadius * 0.017f, boardRadius * 0.013f)
        val tailPos = position + tailOffset
        val shadowEnd = position + Offset(boardRadius * 0.044f, boardRadius * 0.056f)

        // 1. Soft directional shadow cast across the sisal by the protruding dart
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Black.copy(alpha = 0.58f), Color.Black.copy(alpha = 0.16f)),
                start = position,
                end = shadowEnd
            ),
            start = position,
            end = shadowEnd,
            strokeWidth = pinRadius * 0.72f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color.Black.copy(alpha = 0.34f),
            radius = pinRadius * 1.15f,
            center = shadowEnd
        )

        // 2. Crisp steel point entry dimple in the sisal
        drawCircle(
            color = OcheObsidian,
            radius = pinRadius * 0.36f,
            center = position
        )

        // 3. Tapered metallic tungsten barrel protruding out to the flight collar
        drawLine(
            color = Color(0xFF94A3B8),
            start = position,
            end = tailPos,
            strokeWidth = pinRadius * 0.52f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = ChalkIvory.copy(alpha = 0.85f),
            start = position + Offset(-pinRadius * 0.06f, -pinRadius * 0.08f),
            end = tailPos + Offset(-pinRadius * 0.06f, -pinRadius * 0.08f),
            strokeWidth = pinRadius * 0.16f,
            cap = StrokeCap.Round
        )

        // 4. Sculpted 4-wing molded diamond flights (lit upper fins + shaded lower fins)
        val wingSpan = pinRadius * 1.72f
        val wingWidth = pinRadius * 0.52f
        for (finIdx in 0 until 4) {
            val finAngleDeg = 45f + finIdx * 90f
            val isLitFin = finIdx == 2 || finIdx == 3
            val finFill = if (isLitFin) flightColor else flightColor.copy(alpha = 0.76f)
            rotate(degrees = finAngleDeg, pivot = tailPos) {
                val finPath = Path().apply {
                    moveTo(tailPos.x, tailPos.y)
                    lineTo(tailPos.x + wingSpan * 0.55f, tailPos.y - wingWidth * 0.55f)
                    lineTo(tailPos.x + wingSpan, tailPos.y)
                    lineTo(tailPos.x + wingSpan * 0.55f, tailPos.y + wingWidth * 0.55f)
                    close()
                }
                drawPath(path = finPath, color = finFill)
                drawPath(
                    path = finPath,
                    color = (if (isLitFin) ChalkIvory else accentColor).copy(alpha = 0.48f),
                    style = Stroke(width = (boardRadius * 0.0024f).coerceAtLeast(0.75f))
                )
            }
        }

        // 5. Rear flight hub & metallic collar cap
        drawCircle(
            color = OcheObsidian,
            radius = pinRadius * 0.72f,
            center = tailPos
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ChalkIvory, accentColor, OcheObsidian),
                center = tailPos + Offset(-pinRadius * 0.16f, -pinRadius * 0.16f),
                radius = pinRadius * 0.65f
            ),
            radius = pinRadius * 0.48f,
            center = tailPos
        )
    }
}

/**
 * Renders a Robin Hood dart impaled directly into the tail/shaft of the underlying dart:
 * draws a golden split-collar halo at the stem joint, a tilted protruding metallic barrel,
 * and an elevated rear flight cluster visibly piggybacking off the anchor dart.
 */
private fun DrawScope.drawRobinHoodPin(
    anchorPosition: Offset,
    boardRadius: Float,
    flightColor: Color,
    accentColor: Color,
    recoil: Float = 0f
) {
    val recoilAngle = if (recoil > 0f) sin(recoil * 5f * PI.toFloat()) * 7f * recoil else 0f
    rotate(degrees = recoilAngle, pivot = anchorPosition) {
        val pinRadius = (boardRadius * 0.026f).coerceAtLeast(4f)
        // Elevated 3D rear flight position protruding out from the first dart's hub
        val rearOffset = Offset(boardRadius * 0.048f, boardRadius * 0.036f)
        val rearCenter = anchorPosition + rearOffset

        // Golden split-shaft ring marking the exact impalement point
        drawCircle(
            color = accentColor.copy(alpha = 0.88f),
            radius = pinRadius * 1.32f,
            center = anchorPosition,
            style = Stroke(width = (boardRadius * 0.008f).coerceAtLeast(1.5f))
        )

        // Drop shadow for the piggybacking 2nd dart
        drawLine(
            color = Color.Black.copy(alpha = 0.48f),
            start = anchorPosition + Offset(boardRadius * 0.012f, boardRadius * 0.018f),
            end = rearCenter + Offset(boardRadius * 0.024f, boardRadius * 0.034f),
            strokeWidth = pinRadius * 0.65f,
            cap = StrokeCap.Round
        )

        // Protruding tungsten barrel & shaft jammed into the first dart's tail
        drawLine(
            color = ChalkWarm,
            start = anchorPosition,
            end = rearCenter,
            strokeWidth = pinRadius * 0.56f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accentColor,
            start = anchorPosition,
            end = Offset(
                x = anchorPosition.x + rearOffset.x * 0.45f,
                y = anchorPosition.y + rearOffset.y * 0.45f
            ),
            strokeWidth = pinRadius * 0.34f,
            cap = StrokeCap.Round
        )

        // Piggybacking sculpted 4-fin molded diamond flights (closer to viewer in perspective)
        val rearWingSpan = pinRadius * 1.92f
        val rearWingWidth = pinRadius * 0.58f
        for (finIdx in 0 until 4) {
            val finAngleDeg = 22f + finIdx * 90f
            val isLit = finIdx == 2 || finIdx == 3
            val finFill = if (finIdx % 2 == 0) accentColor else flightColor
            rotate(degrees = finAngleDeg, pivot = rearCenter) {
                val finPath = Path().apply {
                    moveTo(rearCenter.x, rearCenter.y)
                    lineTo(rearCenter.x + rearWingSpan * 0.56f, rearCenter.y - rearWingWidth * 0.56f)
                    lineTo(rearCenter.x + rearWingSpan, rearCenter.y)
                    lineTo(rearCenter.x + rearWingSpan * 0.56f, rearCenter.y + rearWingWidth * 0.56f)
                    close()
                }
                drawPath(path = finPath, color = if (isLit) finFill else finFill.copy(alpha = 0.78f))
                drawPath(
                    path = finPath,
                    color = ChalkIvory.copy(alpha = 0.52f),
                    style = Stroke(width = (boardRadius * 0.0026f).coerceAtLeast(0.8f))
                )
            }
        }

        drawCircle(
            color = OcheObsidian,
            radius = pinRadius * 0.88f,
            center = rearCenter
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ChalkIvory, accentColor, OcheObsidian),
                center = rearCenter + Offset(-pinRadius * 0.2f, -pinRadius * 0.2f),
                radius = pinRadius * 0.72f
            ),
            radius = pinRadius * 0.54f,
            center = rearCenter
        )
    }
}

private data class SisalGrainSpec(
    val nx: Float,
    val ny: Float,
    val sizeFactor: Float,
    val isLight: Boolean,
    val alpha: Float
)

private fun DrawScope.drawFloatingHitCallout(
    impactPos: Offset,
    boardCenter: Offset,
    boardRadius: Float,
    progress: Float,
    text: String,
    typeface: Typeface,
    accentColor: Color
) {
    val fadeIn = (progress / 0.14f).coerceIn(0f, 1f)
    val fadeOut = ((1f - progress) / 0.28f).coerceIn(0f, 1f)
    val alpha = (fadeIn * fadeOut).coerceIn(0f, 1f)
    if (alpha <= 0.01f) return

    val rise = boardRadius * (0.075f + progress * 0.095f)
    val cx = impactPos.x.coerceIn(boardCenter.x - boardRadius * 0.62f, boardCenter.x + boardRadius * 0.62f)
    val cy = (impactPos.y - rise).coerceAtLeast(boardCenter.y - boardRadius * 0.86f)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor.copy(alpha = alpha).toArgb()
        textAlign = Paint.Align.CENTER
        textSize = (boardRadius * 0.056f).coerceAtLeast(15f)
        this.typeface = typeface
        isFakeBoldText = true
    }
    val w = paint.measureText(text) + boardRadius * 0.075f
    val h = (boardRadius * 0.098f).coerceAtLeast(24f)
    val corner = androidx.compose.ui.geometry.CornerRadius(h / 2f, h / 2f)

    drawRoundRect(
        color = OcheObsidian.copy(alpha = 0.88f * alpha),
        topLeft = Offset(cx - w / 2f, cy - h / 2f),
        size = Size(w, h),
        cornerRadius = corner
    )
    drawRoundRect(
        color = accentColor.copy(alpha = 0.92f * alpha),
        topLeft = Offset(cx - w / 2f, cy - h / 2f),
        size = Size(w, h),
        cornerRadius = corner,
        style = Stroke(width = (boardRadius * 0.0065f).coerceAtLeast(1.4f))
    )
    val fm = paint.fontMetrics
    drawContext.canvas.nativeCanvas.drawText(text, cx, cy - (fm.ascent + fm.descent) / 2f, paint)
}

/**
 * Draws the celebratory splinter-shard spark burst, dual shockwave rings, and floating
 * championship callout pill above the impaled dart when a rare Robin Hood occurs.
 */
private fun DrawScope.drawRobinHoodBurstAndCallout(
    impactPos: Offset,
    boardCenter: Offset,
    boardRadius: Float,
    progress: Float,
    calloutText: String,
    typeface: Typeface,
    accentColor: Color,
    secondaryColor: Color
) {
    // 1. Expanding dual shockwave rings + radial flight-splinter sparks (0..0.55)
    if (progress < 0.62f) {
        val burstT = (progress / 0.62f).coerceIn(0f, 1f)
        val ringAlpha = (1f - burstT).coerceIn(0f, 1f)
        drawCircle(
            color = accentColor.copy(alpha = ringAlpha * 0.90f),
            radius = boardRadius * (0.04f + burstT * 0.19f),
            center = impactPos,
            style = Stroke(width = boardRadius * 0.016f * (1f - burstT * 0.55f))
        )
        drawCircle(
            color = secondaryColor.copy(alpha = ringAlpha * 0.72f),
            radius = boardRadius * (0.02f + burstT * 0.13f),
            center = impactPos,
            style = Stroke(width = boardRadius * 0.010f * (1f - burstT * 0.4f))
        )

        val shardCount = 8
        for (i in 0 until shardCount) {
            val angle = (i * (2.0 * PI / shardCount)) + 0.35
            val startR = boardRadius * (0.025f + burstT * 0.09f)
            val endR = boardRadius * (0.065f + burstT * 0.17f)
            val shardStart = Offset(
                x = impactPos.x + (cos(angle) * startR).toFloat(),
                y = impactPos.y + (sin(angle) * startR).toFloat()
            )
            val shardEnd = Offset(
                x = impactPos.x + (cos(angle) * endR).toFloat(),
                y = impactPos.y + (sin(angle) * endR).toFloat()
            )
            drawLine(
                color = (if (i % 2 == 0) accentColor else ChalkIvory).copy(alpha = ringAlpha * 0.92f),
                start = shardStart,
                end = shardEnd,
                strokeWidth = (boardRadius * 0.011f * (1f - burstT * 0.4f)).coerceAtLeast(1.5f),
                cap = StrokeCap.Round
            )
        }
    }

    // 2. Floating championship callout pill ("ROBIN HOOD! • 0 PTS")
    val fadeIn = (progress / 0.12f).coerceIn(0f, 1f)
    val fadeOut = ((1f - progress) / 0.24f).coerceIn(0f, 1f)
    val badgeAlpha = (fadeIn * fadeOut).coerceIn(0f, 1f)
    if (badgeAlpha <= 0.01f) return

    val floatRise = boardRadius * (0.11f + progress * 0.10f)
    val clampedX = impactPos.x.coerceIn(
        boardCenter.x - boardRadius * 0.56f,
        boardCenter.x + boardRadius * 0.56f
    )
    val clampedY = (impactPos.y - floatRise).coerceAtLeast(boardCenter.y - boardRadius * 0.86f)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor.copy(alpha = badgeAlpha).toArgb()
        textAlign = Paint.Align.CENTER
        textSize = (boardRadius * 0.068f).coerceAtLeast(18f)
        this.typeface = typeface
        isFakeBoldText = true
    }
    val textWidth = textPaint.measureText(calloutText)
    val padH = boardRadius * 0.055f
    val pillW = textWidth + padH * 2f
    val pillH = (boardRadius * 0.125f).coerceAtLeast(28f)
    val topLeft = Offset(clampedX - pillW / 2f, clampedY - pillH / 2f)
    val corner = androidx.compose.ui.geometry.CornerRadius(pillH / 2f, pillH / 2f)

    drawRoundRect(
        color = OcheObsidian.copy(alpha = 0.92f * badgeAlpha),
        topLeft = topLeft,
        size = Size(pillW, pillH),
        cornerRadius = corner
    )
    drawRoundRect(
        color = accentColor.copy(alpha = 0.95f * badgeAlpha),
        topLeft = topLeft,
        size = Size(pillW, pillH),
        cornerRadius = corner,
        style = Stroke(width = (boardRadius * 0.008f).coerceAtLeast(1.8f))
    )

    val metrics = textPaint.fontMetrics
    val baselineY = clampedY - (metrics.ascent + metrics.descent) / 2f
    drawContext.canvas.nativeCanvas.drawText(calloutText, clampedX, baselineY, textPaint)
}
