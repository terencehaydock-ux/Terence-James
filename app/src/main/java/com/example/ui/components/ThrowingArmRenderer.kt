package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.DartStyle
import com.example.game.ThrowCharacter
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.CrimsonMiss
import com.example.ui.theme.OcheObsidian
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sin

/**
 * Computes the character's hand/fingertip position in canvas coordinates for the current
 * idle, aiming, or throwing phase, and draws the articulated forearm, sleeve/accessories,
 * hand, and (when still gripped) the held dart.
 */
fun DrawScope.drawCharacterThrowingArm(
    character: ThrowCharacter,
    dartStyle: DartStyle,
    boardCenter: Offset,
    boardRadius: Float,
    aimNormalizedX: Float,
    aimNormalizedY: Float,
    isAiming: Boolean,
    idleBobPhase: Float,
    throwArmProgress: Float // 0f = idle/aiming, 0.01f..1f = active throw whip & follow-through
): Offset {
    val w = size.width
    val h = size.height

    // Base elbow anchored just outside lower-right edge of the canvas
    val baseElbowX = w * 0.88f + aimNormalizedX * boardRadius * 0.14f
    val baseElbowY = h * 1.12f

    // Idle gentle breathing sway
    val idleBobY = sin(idleBobPhase * 2f * PI.toFloat()) * boardRadius * 0.018f
    val idleBobX = sin(idleBobPhase * 2f * PI.toFloat() * 0.5f) * boardRadius * 0.010f

    // Throw kinematics:
    // 0.00..0.22 = quick back-cock windup
    // 0.22..0.46 = explosive forward wrist whip & release
    // 0.46..1.00 = smooth follow-through & settle back to ready
    val isThrowing = throwArmProgress > 0f && throwArmProgress < 1f
    val cockPull: Float
    val forwardThrust: Float
    val gripOpen: Float

    if (!isThrowing) {
        cockPull = if (isAiming) 0.55f else 0f
        forwardThrust = 0f
        gripOpen = 0f
    } else if (throwArmProgress < 0.18f) {
        val p = throwArmProgress / 0.18f
        cockPull = 0.55f + p * 0.45f
        forwardThrust = 0f
        gripOpen = 0f
    } else if (throwArmProgress < 0.44f) {
        val p = (throwArmProgress - 0.18f) / 0.26f
        val ease = 1f - (1f - p) * (1f - p)
        cockPull = (1f - ease)
        forwardThrust = ease
        gripOpen = ((p - 0.35f) / 0.5f).coerceIn(0f, 1f)
    } else {
        val p = (throwArmProgress - 0.44f) / 0.56f
        val ease = 1f - (1f - p) * (1f - p)
        cockPull = 0f
        forwardThrust = 1f - ease
        gripOpen = 1f - ease
    }

    // Hand center position
    val targetLeadX = aimNormalizedX * boardRadius * 0.26f
    val targetLeadY = aimNormalizedY * boardRadius * 0.10f

    val handX = (w * 0.77f + targetLeadX + idleBobX) +
        (cockPull * boardRadius * 0.05f) -
        (forwardThrust * boardRadius * 0.13f)
    val handY = (h * 0.87f + targetLeadY + idleBobY) +
        (cockPull * boardRadius * 0.06f) -
        (forwardThrust * boardRadius * 0.20f)

    val elbow = Offset(baseElbowX, baseElbowY)
    val wrist = Offset(
        x = handX + (elbow.x - handX) * 0.20f,
        y = handY + (elbow.y - handY) * 0.20f
    )
    val hand = Offset(handX, handY)

    val armAngleRad = atan2((hand.y - elbow.y).toDouble(), (hand.x - elbow.x).toDouble())
    val armAngleDeg = Math.toDegrees(armAngleRad).toFloat()
    val forearmWidth = boardRadius * 0.165f
    val wristWidth = boardRadius * 0.118f

    // 1. Soft drop shadow beneath the entire arm so it pops above the dartboard
    drawLine(
        color = Color.Black.copy(alpha = 0.40f),
        start = elbow + Offset(boardRadius * 0.025f, boardRadius * 0.03f),
        end = hand + Offset(boardRadius * 0.025f, boardRadius * 0.03f),
        strokeWidth = forearmWidth * 1.15f,
        cap = StrokeCap.Round
    )

    // 2. Forearm (tapered organic silhouette drawn in rotated local frame from elbow -> wrist)
    val forearmLength = kotlin.math.hypot((wrist.x - elbow.x).toDouble(), (wrist.y - elbow.y).toDouble()).toFloat()
    rotate(degrees = armAngleDeg, pivot = elbow) {
        val armPath = Path().apply {
            moveTo(elbow.x, elbow.y - forearmWidth * 0.56f)
            lineTo(elbow.x + forearmLength, elbow.y - wristWidth * 0.50f)
            lineTo(elbow.x + forearmLength, elbow.y + wristWidth * 0.50f)
            lineTo(elbow.x, elbow.y + forearmWidth * 0.56f)
            close()
        }

        // Base skin or titanium forearm gradient
        drawPath(
            path = armPath,
            brush = Brush.verticalGradient(
                colors = listOf(character.skinHighlight, character.skinBase, character.skinShadow),
                startY = elbow.y - forearmWidth * 0.56f,
                endY = elbow.y + forearmWidth * 0.56f
            )
        )

        // Character-specific sleeve & forearm styling
        val sleeveEnd = forearmLength * 0.44f
        val sleevePath = Path().apply {
            moveTo(elbow.x - boardRadius * 0.06f, elbow.y - forearmWidth * 0.62f)
            lineTo(elbow.x + sleeveEnd, elbow.y - forearmWidth * 0.54f)
            lineTo(elbow.x + sleeveEnd, elbow.y + forearmWidth * 0.54f)
            lineTo(elbow.x - boardRadius * 0.06f, elbow.y + forearmWidth * 0.62f)
            close()
        }
        drawPath(path = sleevePath, color = character.sleevePrimary)

        // Sleeve trim / cuff detail
        if (character.hasWatch) {
            // Arthur: crisp folded white dress-shirt cuff + classic gold wristwatch
            val cuffPath = Path().apply {
                moveTo(elbow.x + sleeveEnd * 0.78f, elbow.y - forearmWidth * 0.56f)
                lineTo(elbow.x + sleeveEnd * 1.12f, elbow.y - forearmWidth * 0.52f)
                lineTo(elbow.x + sleeveEnd * 1.12f, elbow.y + forearmWidth * 0.52f)
                lineTo(elbow.x + sleeveEnd * 0.78f, elbow.y + forearmWidth * 0.56f)
                close()
            }
            drawPath(path = cuffPath, color = character.sleeveAccent)

            // Gold watch strap + dial at wrist
            val watchX = elbow.x + forearmLength * 0.84f
            drawRoundRect(
                color = Color(0xFF4B3222),
                topLeft = Offset(watchX - boardRadius * 0.024f, elbow.y - wristWidth * 0.54f),
                size = Size(boardRadius * 0.048f, wristWidth * 1.08f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawCircle(
                color = character.accessoryColor,
                radius = wristWidth * 0.34f,
                center = Offset(watchX, elbow.y - wristWidth * 0.08f)
            )
            drawCircle(
                color = ChalkIvory,
                radius = wristWidth * 0.24f,
                center = Offset(watchX, elbow.y - wristWidth * 0.08f)
            )
        } else if (character.hasWristband) {
            // Maya: gold jersey stripe + crisp athletic sweatband on wrist
            drawLine(
                color = character.sleeveAccent,
                start = Offset(elbow.x + sleeveEnd - boardRadius * 0.02f, elbow.y - forearmWidth * 0.53f),
                end = Offset(elbow.x + sleeveEnd - boardRadius * 0.02f, elbow.y + forearmWidth * 0.53f),
                strokeWidth = boardRadius * 0.024f
            )
            val bandX = elbow.x + forearmLength * 0.77f
            drawRoundRect(
                color = character.accessoryColor,
                topLeft = Offset(bandX, elbow.y - wristWidth * 0.55f),
                size = Size(boardRadius * 0.095f, wristWidth * 1.10f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawLine(
                color = character.sleevePrimary,
                start = Offset(bandX + boardRadius * 0.048f, elbow.y - wristWidth * 0.52f),
                end = Offset(bandX + boardRadius * 0.048f, elbow.y + wristWidth * 0.52f),
                strokeWidth = boardRadius * 0.018f
            )
        } else if (character.hasForearmStripe) {
            // Devon: metallic gold pro tournament piping + sleek compression band
            drawLine(
                color = character.sleeveAccent,
                start = Offset(elbow.x, elbow.y - forearmWidth * 0.14f),
                end = Offset(elbow.x + sleeveEnd, elbow.y - forearmWidth * 0.12f),
                strokeWidth = boardRadius * 0.026f
            )
            drawLine(
                color = character.sleeveAccent,
                start = Offset(elbow.x + sleeveEnd, elbow.y - forearmWidth * 0.54f),
                end = Offset(elbow.x + sleeveEnd, elbow.y + forearmWidth * 0.54f),
                strokeWidth = boardRadius * 0.020f
            )
            val bandX = elbow.x + forearmLength * 0.76f
            drawRoundRect(
                color = Color(0xFF15191E),
                topLeft = Offset(bandX, elbow.y - wristWidth * 0.53f),
                size = Size(boardRadius * 0.06f, wristWidth * 1.06f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawLine(
                color = character.accessoryColor,
                start = Offset(bandX + boardRadius * 0.03f, elbow.y - wristWidth * 0.52f),
                end = Offset(bandX + boardRadius * 0.03f, elbow.y + wristWidth * 0.52f),
                strokeWidth = boardRadius * 0.012f
            )
        } else if (character.isRobotic) {
            // Chrome-9: cybernetic armor plate seams + glowing cyan servo wrist ring
            drawLine(
                color = OcheObsidian.copy(alpha = 0.7f),
                start = Offset(elbow.x + sleeveEnd, elbow.y - forearmWidth * 0.52f),
                end = Offset(elbow.x + sleeveEnd, elbow.y + forearmWidth * 0.52f),
                strokeWidth = boardRadius * 0.018f
            )
            drawLine(
                color = character.accessoryColor.copy(alpha = 0.85f),
                start = Offset(elbow.x + sleeveEnd * 0.35f, elbow.y),
                end = Offset(elbow.x + forearmLength * 0.78f, elbow.y),
                strokeWidth = boardRadius * 0.016f,
                cap = StrokeCap.Round
            )
            val servoX = elbow.x + forearmLength * 0.85f
            drawRoundRect(
                color = Color(0xFF1C232B),
                topLeft = Offset(servoX - boardRadius * 0.035f, elbow.y - wristWidth * 0.56f),
                size = Size(boardRadius * 0.07f, wristWidth * 1.12f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawLine(
                color = character.accessoryColor,
                start = Offset(servoX, elbow.y - wristWidth * 0.50f),
                end = Offset(servoX, elbow.y + wristWidth * 0.50f),
                strokeWidth = boardRadius * 0.018f,
                cap = StrokeCap.Round
            )
        }
    }

    // 3. Hand & Articulated Pinch Fingers
    val palmRadius = wristWidth * 0.62f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(character.skinHighlight, character.skinBase, character.skinShadow),
            center = hand + Offset(-palmRadius * 0.25f, -palmRadius * 0.25f),
            radius = palmRadius * 1.4f
        ),
        radius = palmRadius,
        center = hand
    )

    // Fingertip positions spread slightly open when dart releases
    val pinchSpread = gripOpen * boardRadius * 0.055f
    val indexTip = hand + Offset(-boardRadius * 0.055f - pinchSpread * 0.5f, -boardRadius * 0.088f - pinchSpread)
    val thumbTip = hand + Offset(-boardRadius * 0.095f - pinchSpread * 0.7f, -boardRadius * 0.025f + pinchSpread * 0.6f)
    val middleTip = hand + Offset(boardRadius * 0.010f + pinchSpread * 0.4f, -boardRadius * 0.092f - pinchSpread * 0.7f)

    // Back finger (middle)
    drawLine(
        color = character.skinShadow,
        start = hand + Offset(boardRadius * 0.02f, -boardRadius * 0.01f),
        end = middleTip,
        strokeWidth = wristWidth * 0.30f,
        cap = StrokeCap.Round
    )
    // Index finger
    drawLine(
        color = character.skinBase,
        start = hand + Offset(-boardRadius * 0.01f, -boardRadius * 0.02f),
        end = indexTip,
        strokeWidth = wristWidth * 0.32f,
        cap = StrokeCap.Round
    )

    val releasePoint = Offset(
        x = (indexTip.x + thumbTip.x) / 2f,
        y = (indexTip.y + thumbTip.y) / 2f
    )

    // 4. Held dart visible in hand before release (idle, aiming, or early windup)
    val dartStillInHand = !isThrowing || throwArmProgress < 0.24f
    if (dartStillInHand) {
        val aimTarget = Offset(
            x = boardCenter.x + aimNormalizedX * boardRadius,
            y = boardCenter.y + aimNormalizedY * boardRadius
        )
        val pointAngleDeg = Math.toDegrees(
            atan2((aimTarget.y - releasePoint.y).toDouble(), (aimTarget.x - releasePoint.x).toDouble())
        ).toFloat()

        drawPerspectiveDartBody(
            position = releasePoint,
            angleDegrees = pointAngleDeg,
            scale = 1.38f,
            boardRadius = boardRadius,
            character = character,
            dartStyle = dartStyle,
            alpha = 1f
        )
    }

    // Thumb drawn on top of the held dart barrel for authentic 3D grip depth!
    drawLine(
        color = character.skinHighlight,
        start = hand + Offset(-boardRadius * 0.03f, boardRadius * 0.02f),
        end = thumbTip,
        strokeWidth = wristWidth * 0.34f,
        cap = StrokeCap.Round
    )
    if (character.isRobotic) {
        drawCircle(
            color = character.accessoryColor,
            radius = boardRadius * 0.015f,
            center = hand
        )
    }

    return releasePoint
}

/**
 * Draws a 3D perspective dart flying along a smooth physics projectile trajectory from the character's
 * hand to the target board segment, complete with dynamic gravity arc, aerodynamic flight flutter,
 * perspective depth scaling, converging shadow, and aerodynamic speed trail.
 */
fun DrawScope.drawFlyingDartTrajectory(
    startPos: Offset,
    targetPos: Offset,
    progress: Float, // 0f..1f (physics spring progression)
    boardRadius: Float,
    character: ThrowCharacter,
    dartStyle: DartStyle,
    wobbleAngleDegrees: Float = 0f,
    impactRecoil: Float = 0f
) {
    val t = progress.coerceIn(0f, 1f)
    // Physical projectile arc height peaking cleanly above direct sightline:
    // lofting vertically against gravity and descending towards target
    val arcHeight = boardRadius * 0.22f
    val curX = startPos.x + (targetPos.x - startPos.x) * t
    val gravityDrop = 4f * arcHeight * t * (1f - t)
    val curY = startPos.y + (targetPos.y - startPos.y) * t - gravityDrop
    val currentPos = Offset(curX, curY)

    // Compute instantaneous flight tangent for natural dart pitch + aerodynamic flutter
    val prevT = (t - 0.035f).coerceAtLeast(0f)
    val prevX = startPos.x + (targetPos.x - startPos.x) * prevT
    val prevGravity = 4f * arcHeight * prevT * (1f - prevT)
    val prevY = startPos.y + (targetPos.y - startPos.y) * prevT - prevGravity
    val basePitchDeg = Math.toDegrees(atan2((curY - prevY).toDouble(), (curX - prevX).toDouble())).toFloat()
    val totalAngleDeg = basePitchDeg + wobbleAngleDegrees * (1f - t)

    // 1. Sleek aerodynamic flight streak behind the dart (proportional to velocity)
    val trailColor = dartStyle.resolveTrail(character)
    val trailStartT = (t - 0.26f).coerceAtLeast(0f)
    val trailX = startPos.x + (targetPos.x - startPos.x) * trailStartT
    val trailY = startPos.y + (targetPos.y - startPos.y) * trailStartT - 4f * arcHeight * trailStartT * (1f - trailStartT)
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                trailColor.copy(alpha = 0f),
                trailColor.copy(alpha = 0.65f * (1f - t * 0.35f))
            ),
            start = Offset(trailX, trailY),
            end = currentPos
        ),
        start = Offset(trailX, trailY),
        end = currentPos,
        strokeWidth = boardRadius * (0.044f * (1.2f - 0.5f * t)),
        cap = StrokeCap.Round
    )

    // 2. Converging 3D cast shadow on the dartboard surface (perspective height convergence)
    // At release (t=0), shadow is large and displaced far from the dart; at board (t=1), shadow locks under tip!
    val shadowOffset = Offset(
        boardRadius * (0.09f * (1f - t)),
        boardRadius * (0.16f * (1f - t)) + gravityDrop * 0.45f
    )
    val shadowRadius = boardRadius * (0.052f - 0.026f * t)
    val shadowAlpha = (0.14f + 0.40f * t).coerceIn(0f, 0.55f)
    drawCircle(
        color = Color.Black.copy(alpha = shadowAlpha),
        radius = shadowRadius,
        center = currentPos + shadowOffset
    )

    // 3. Perspective-scaled 3D dart body (large in foreground near hand -> crisp board scale at landing)
    val scale = (1.68f - 0.82f * t + impactRecoil * 0.08f).coerceAtLeast(0.7f)
    drawPerspectiveDartBody(
        position = currentPos,
        angleDegrees = totalAngleDeg,
        scale = scale,
        boardRadius = boardRadius,
        character = character,
        dartStyle = dartStyle,
        alpha = 1f
    )
}

/**
 * Draws the tumbling bounce-out dart falling off the board when the random dropped-dart event triggers.
 */
fun DrawScope.drawDroppedDartFall(
    impactPos: Offset,
    fallProgress: Float, // 0f..1f (physics spring fall)
    boardRadius: Float,
    character: ThrowCharacter,
    dartStyle: DartStyle
) {
    val t = fallProgress.coerceIn(0f, 1f)
    // Wire bounce spark ring at impact point
    if (t < 0.42f) {
        val sparkT = t / 0.42f
        drawCircle(
            color = CrimsonMiss.copy(alpha = (1f - sparkT) * 0.85f),
            radius = boardRadius * (0.028f + sparkT * 0.11f),
            center = impactPos,
            style = Stroke(width = boardRadius * 0.015f)
        )
    }

    // Physical bounce off the wire: initial rebound upwards & right, then gravity parabola drop
    val fallX = impactPos.x + boardRadius * (0.18f * t)
    val fallY = impactPos.y + boardRadius * (-0.12f * t + 1.55f * t * t)
    val tumblePos = Offset(fallX, fallY)
    val fadeAlpha = (1f - t * 0.85f).coerceIn(0f, 1f)

    drawPerspectiveDartBody(
        position = tumblePos,
        angleDegrees = -50f + t * 380f,
        scale = 0.90f + 0.15f * t,
        boardRadius = boardRadius,
        character = character,
        dartStyle = dartStyle,
        alpha = fadeAlpha
    )
}

/**
 * Shared stylized steel-tip dart body (tip, tungsten barrel with knurl rings, shaft, and diamond flights)
 * drawn along angleDegrees (0° = pointing right, -90° = pointing up).
 */
fun DrawScope.drawPerspectiveDartBody(
    position: Offset,
    angleDegrees: Float,
    scale: Float,
    boardRadius: Float,
    character: ThrowCharacter,
    dartStyle: DartStyle = DartStyle.CHARACTER_SIGNATURE,
    alpha: Float
) {
    val unit = boardRadius * 0.095f * scale
    val barrelColor = dartStyle.resolveBarrel(character)
    val flightPrimary = dartStyle.resolveFlightPrimary(character)
    val flightSecondary = dartStyle.resolveFlightSecondary(character)

    rotate(degrees = angleDegrees, pivot = position) {
        // Steel needle tip (forward of center)
        drawLine(
            color = Color(0xFFE2E8F0).copy(alpha = alpha),
            start = Offset(position.x + unit * 0.35f, position.y),
            end = Offset(position.x + unit * 1.15f, position.y),
            strokeWidth = (unit * 0.12f).coerceAtLeast(1.6f),
            cap = StrokeCap.Round
        )

        // Tungsten barrel
        drawLine(
            color = barrelColor.copy(alpha = alpha),
            start = Offset(position.x - unit * 0.42f, position.y),
            end = Offset(position.x + unit * 0.40f, position.y),
            strokeWidth = (unit * 0.32f).coerceAtLeast(4f),
            cap = StrokeCap.Round
        )

        // Barrel grip rings
        for (ringOffset in listOf(-0.22f, -0.05f, 0.12f)) {
            drawLine(
                color = dartStyle.gripRingColor.copy(alpha = 0.88f * alpha),
                start = Offset(position.x + unit * ringOffset, position.y - unit * 0.13f),
                end = Offset(position.x + unit * ringOffset, position.y + unit * 0.13f),
                strokeWidth = (unit * 0.07f).coerceAtLeast(1.2f)
            )
        }

        // Slim shaft
        drawLine(
            color = dartStyle.shaftColor.copy(alpha = alpha),
            start = Offset(position.x - unit * 1.18f, position.y),
            end = Offset(position.x - unit * 0.40f, position.y),
            strokeWidth = (unit * 0.16f).coerceAtLeast(2.2f),
            cap = StrokeCap.Round
        )

        // Upper & lower diamond flights
        val upperFlight = Path().apply {
            moveTo(position.x - unit * 0.90f, position.y - unit * 0.04f)
            lineTo(position.x - unit * 1.32f, position.y - unit * 0.46f)
            lineTo(position.x - unit * 1.78f, position.y - unit * 0.34f)
            lineTo(position.x - unit * 1.62f, position.y - unit * 0.03f)
            close()
        }
        val lowerFlight = Path().apply {
            moveTo(position.x - unit * 0.90f, position.y + unit * 0.04f)
            lineTo(position.x - unit * 1.32f, position.y + unit * 0.46f)
            lineTo(position.x - unit * 1.78f, position.y + unit * 0.34f)
            lineTo(position.x - unit * 1.62f, position.y + unit * 0.03f)
            close()
        }

        drawPath(path = upperFlight, color = flightPrimary.copy(alpha = alpha))
        drawPath(path = lowerFlight, color = flightPrimary.copy(alpha = 0.88f * alpha))

        // Accent stripe across the flight center
        drawLine(
            color = flightSecondary.copy(alpha = alpha),
            start = Offset(position.x - unit * 1.05f, position.y),
            end = Offset(position.x - unit * 1.72f, position.y),
            strokeWidth = (unit * 0.11f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
    }
}
