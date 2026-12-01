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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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

    // Unified Throw Visual Timeline (Arm whip -> 3D Dart Flight -> Stick Ripple OR Bounce-Out Tumble)
    var activeThrow by remember { mutableStateOf<ThrowVisualEvent?>(null) }
    val armThrowProgress = remember { Animatable(0f) }
    val dartFlightProgress = remember { Animatable(0f) }
    val dropFallProgress = remember { Animatable(1f) }
    val rippleProgress = remember { Animatable(1f) }
    var isDartAirborne by remember { mutableStateOf(false) }
    var isDropFalling by remember { mutableStateOf(false) }
    var ripplePoint by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(lastThrowVisual?.nonce) {
        val event = lastThrowVisual ?: return@LaunchedEffect
        activeThrow = event
        isDartAirborne = false
        isDropFalling = false
        armThrowProgress.snapTo(0f)
        dartFlightProgress.snapTo(0f)
        dropFallProgress.snapTo(1f)

        // Launch arm whip + follow-through concurrently with dart flight
        val armJob = launch {
            armThrowProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 390, easing = FastOutSlowInEasing)
            )
            armThrowProgress.snapTo(0f)
        }

        // Dart releases from fingertips right as the arm whips forward (~85ms)
        delay(85)
        isDartAirborne = true
        dartFlightProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 225, easing = LinearEasing)
        )
        isDartAirborne = false

        if (event.wasDropped) {
            isDropFalling = true
            dropFallProgress.snapTo(0f)
            dropFallProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 500, easing = LinearEasing)
            )
            isDropFalling = false
        } else {
            ripplePoint = Offset(event.nx, event.ny)
            launch {
                rippleProgress.snapTo(0f)
                rippleProgress.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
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
            val radius = min(size.width, size.height) * 0.465f
            if (radius <= 0f) return@awaitEachGesture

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
                val boardRadius = min(size.width, size.height) * 0.465f

            val doubleOuterR = boardRadius * DartboardGeometry.DOUBLE_OUTER_RADIUS
            val doubleInnerR = boardRadius * DartboardGeometry.DOUBLE_INNER_RADIUS
            val trebleOuterR = boardRadius * DartboardGeometry.TREBLE_OUTER_RADIUS
            val trebleInnerR = boardRadius * DartboardGeometry.TREBLE_INNER_RADIUS
            val outerBullR = boardRadius * DartboardGeometry.OUTER_BULL_RADIUS
            val innerBullR = boardRadius * DartboardGeometry.INNER_BULL_RADIUS
            val numberRingR = boardRadius * DartboardGeometry.NUMBER_RING_RADIUS

            // 1. Atmospheric spotlight behind the board
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        boardTheme.spotlightColor.copy(alpha = 0.20f),
                        boardTheme.backdropBottom.copy(alpha = 0f)
                    ),
                    center = center,
                    radius = boardRadius * 1.12f
                ),
                radius = boardRadius * 1.12f,
                center = center
            )

            // 2. Outer cabinet surround + metallic bevel
            drawCircle(color = boardTheme.surroundColor, radius = boardRadius, center = center)
            drawCircle(
                color = boardTheme.outerRimColor,
                radius = boardRadius,
                center = center,
                style = Stroke(width = boardRadius * 0.018f)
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

            // 4. Outer Bull (25) & Inner Bull (50)
            drawCircle(color = boardTheme.outerBull, radius = outerBullR, center = center)
            drawCircle(color = boardTheme.innerBull, radius = innerBullR, center = center)

            // 5. Completed lines subtle emerald rim ticks
            completedStages.forEach { record ->
                listOf(record.stage.firstWedgeIndex, record.stage.secondWedgeIndex).forEach { wedgeIdx ->
                    val startA = DartboardGeometry.wedgeStartDegrees(wedgeIdx) + 3f
                    drawArc(
                        color = EmeraldHit.copy(alpha = 0.65f),
                        startAngle = startA,
                        sweepAngle = DartboardGeometry.WEDGE_SWEEP_DEGREES - 6f,
                        useCenter = false,
                        topLeft = Offset(center.x - boardRadius * 0.992f, center.y - boardRadius * 0.992f),
                        size = Size(boardRadius * 1.984f, boardRadius * 1.984f),
                        style = Stroke(width = boardRadius * 0.022f, cap = StrokeCap.Round)
                    )
                }
            }

            // 6. Active Crossline Highlights & Sightline Beam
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
                drawLine(
                    color = boardTheme.beamGlow.copy(alpha = 0.24f),
                    start = startPt,
                    end = endPt,
                    strokeWidth = boardRadius * 0.045f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = boardTheme.beamCore.copy(alpha = 0.78f),
                    start = startPt,
                    end = endPt,
                    strokeWidth = boardRadius * 0.010f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(boardRadius * 0.035f, boardRadius * 0.022f),
                        0f
                    )
                )
            }

            // 7. Metallic Spider Wires
            val wireWidth = (boardRadius * 0.0055f).coerceAtLeast(1.2f)
            val ringRadii = listOf(innerBullR, outerBullR, trebleInnerR, trebleOuterR, doubleInnerR, doubleOuterR)
            ringRadii.forEach { r ->
                drawCircle(
                    color = boardTheme.spiderWire.copy(alpha = 0.78f),
                    radius = r,
                    center = center,
                    style = Stroke(width = wireWidth)
                )
            }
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
                    color = boardTheme.spiderWire.copy(alpha = 0.68f),
                    start = start,
                    end = end,
                    strokeWidth = wireWidth
                )
            }

            // 8. Number Ring Labels
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                typeface = numberTypeface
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

                // Highlight halo ring around the two active opposite target numbers
                if (isActive) {
                    val badgeColor = if (isHitOnCurrent) EmeraldHit else boardTheme.beamCore
                    drawCircle(
                        color = badgeColor.copy(alpha = if (isHitOnCurrent) 0.24f else 0.18f + pulseAlpha * 0.14f),
                        radius = boardRadius * 0.088f,
                        center = Offset(tx, ty)
                    )
                    drawCircle(
                        color = badgeColor.copy(alpha = 0.85f),
                        radius = boardRadius * 0.088f,
                        center = Offset(tx, ty),
                        style = Stroke(width = boardRadius * 0.010f)
                    )
                }

                textPaint.textSize = if (isActive) boardRadius * 0.126f else boardRadius * 0.098f
                textPaint.color = when {
                    isHitOnCurrent -> EmeraldHit.toArgb()
                    isActive -> boardTheme.beamCore.toArgb()
                    else -> boardTheme.numberColor.copy(alpha = 0.88f).toArgb()
                }
                val metrics = textPaint.fontMetrics
                val baselineY = ty - (metrics.ascent + metrics.descent) / 2f
                drawContext.canvas.nativeCanvas.drawText(num.toString(), tx, baselineY, textPaint)
            }

            // 9. Impact Ripple Effect
            val ripplePt = ripplePoint
            if (ripplePt != null && rippleProgress.value < 1f) {
                val p = rippleProgress.value
                val rx = center.x + ripplePt.x * boardRadius
                val ry = center.y + ripplePt.y * boardRadius
                drawCircle(
                    color = boardTheme.beamCore.copy(alpha = (1f - p) * 0.78f),
                    radius = boardRadius * (0.03f + p * 0.12f),
                    center = Offset(rx, ry),
                    style = Stroke(width = boardRadius * 0.014f * (1f - p * 0.5f))
                )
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
                val pinColor = when {
                    dart.matchedSlot != null -> EmeraldHit
                    dart.wasAlreadyCleared -> boardTheme.beamGlow
                    else -> activeFlightPrimary
                }
                drawDartPin(
                    position = Offset(px, py),
                    boardRadius = boardRadius,
                    flightColor = pinColor,
                    accentColor = activeFlightSecondary
                )
            }

            // 11. Precision Aiming Reticle (with RMB Sweet-Spot Window & Over-Hold Muscle Tremor)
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

                drawCircle(
                    color = reticlePrimary.copy(alpha = if (inSweetSpot) 0.28f else 0.20f),
                    radius = ringRadius,
                    center = reticleCenter
                )
                drawCircle(
                    color = reticlePrimary,
                    radius = ringRadius,
                    center = reticleCenter,
                    style = Stroke(width = boardRadius * 0.011f)
                )
                if (effectiveSteadyAim) {
                    // Outer precision lock ring showing sweet-spot lock vs over-hold fatigue warning
                    drawCircle(
                        color = (if (isOverheld) CrimsonMiss else BrassGoldBright).copy(alpha = 0.85f),
                        radius = ringRadius * 1.26f,
                        center = reticleCenter,
                        style = Stroke(
                            width = boardRadius * 0.007f,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(boardRadius * 0.022f, boardRadius * 0.014f),
                                0f
                            )
                        )
                    )
                }
                val tickInner = ringRadius * 0.42f
                val tickOuter = ringRadius * 1.40f
                val tickStroke = boardRadius * 0.009f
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
                        color = reticlePrimary,
                        start = s,
                        end = e,
                        strokeWidth = tickStroke,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(
                    color = ChalkIvory,
                    radius = boardRadius * 0.011f,
                    center = reticleCenter
                )

                // Live steadiness & breath-window badge above the reticle
                val labelText = when {
                    isOverheld -> "TREMOR! $currentSteadinessPercent%"
                    inSweetSpot -> "SWEET SPOT $currentSteadinessPercent%"
                    effectiveSteadyAim -> "FOCUS… $currentSteadinessPercent%"
                    else -> "SWAY $currentSteadinessPercent% • HOLD RMB"
                }
                val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = reticlePrimary.toArgb()
                    textAlign = Paint.Align.CENTER
                    textSize = (boardRadius * 0.048f).coerceAtLeast(15f)
                    typeface = numberTypeface
                    isFakeBoldText = true
                    setShadowLayer(6f, 0f, 2f, android.graphics.Color.BLACK)
                }
                drawContext.canvas.nativeCanvas.drawText(
                    labelText,
                    reticleCenter.x,
                    (reticleCenter.y - ringRadius * 1.65f).coerceAtLeast(boardRadius * 0.08f),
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
                drawFlyingDartTrajectory(
                    startPos = handReleasePos,
                    targetPos = targetPos,
                    progress = dartFlightProgress.value,
                    boardRadius = boardRadius,
                    character = selectedCharacter,
                    dartStyle = dartStyle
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
            style = Stroke(width = bandThickness * 0.22f)
        )
    } else if (isFocused) {
        drawArc(
            color = glowColor.copy(alpha = 0.24f + pulseAlpha * 0.38f),
            startAngle = startA - 1.5f,
            sweepAngle = sweep + 3f,
            useCenter = false,
            topLeft = Offset(center.x - midR, center.y - midR),
            size = Size(midR * 2f, midR * 2f),
            style = Stroke(width = bandThickness * 1.72f)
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
            style = Stroke(width = bandThickness * 0.22f)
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
    accentColor: Color
) {
    val shadowOffset = Offset(boardRadius * 0.018f, boardRadius * 0.026f)
    val pinRadius = (boardRadius * 0.026f).coerceAtLeast(4f)
    val wingSpan = pinRadius * 1.55f

    drawCircle(
        color = Color.Black.copy(alpha = 0.50f),
        radius = pinRadius * 1.15f,
        center = position + shadowOffset
    )

    val wingStroke = pinRadius * 0.48f
    drawLine(
        color = flightColor,
        start = Offset(position.x - wingSpan, position.y - wingSpan),
        end = Offset(position.x + wingSpan, position.y + wingSpan),
        strokeWidth = wingStroke,
        cap = StrokeCap.Round
    )
    drawLine(
        color = flightColor,
        start = Offset(position.x + wingSpan, position.y - wingSpan),
        end = Offset(position.x - wingSpan, position.y + wingSpan),
        strokeWidth = wingStroke,
        cap = StrokeCap.Round
    )

    drawCircle(
        color = OcheObsidian,
        radius = pinRadius * 0.85f,
        center = position
    )
    drawCircle(
        color = accentColor,
        radius = pinRadius * 0.52f,
        center = position
    )
}
