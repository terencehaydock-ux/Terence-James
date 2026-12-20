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
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Computes the character's hand/fingertip position in canvas coordinates for the current
 * idle, aiming, or throwing phase, and draws an anatomically contoured forearm, tailored
 * sleeve & accessories, articulated multi-segment fingers gripping the dart, and a subtle
 * chalk-dust (or servo-ion) puff on release.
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
    val baseElbowX = w * 0.89f + aimNormalizedX * boardRadius * 0.14f
    val baseElbowY = h * 1.13f

    // Character-tuned gentle breathing sway (Chrome-9 is near-rock-steady)
    val swayScale = character.idleSwayScale
    val idleBobY = sin(idleBobPhase * 2f * PI.toFloat()) * boardRadius * 0.018f * swayScale
    val idleBobX = sin(idleBobPhase * 2f * PI.toFloat() * 0.5f) * boardRadius * 0.010f * swayScale

    // Character-specific throw kinematics:
    // 0 .. windupFraction = back-cock draw
    // windupFraction .. releaseFraction = explosive forward wrist whip & release
    // releaseFraction .. 1.0 = smooth follow-through & settle back to oche ready
    val isThrowing = throwArmProgress > 0f && throwArmProgress < 1f
    val windupEnd = character.windupFraction
    val releaseEnd = character.releaseFraction
    val cockPull: Float
    val forwardThrust: Float
    val gripOpen: Float
    val wristFlickDeg: Float

    if (!isThrowing) {
        cockPull = (if (isAiming) 0.56f else 0f) * character.cockMultiplier
        forwardThrust = 0f
        gripOpen = 0f
        wristFlickDeg = if (isAiming) 5f else 0f
    } else if (throwArmProgress < windupEnd) {
        val p = (throwArmProgress / windupEnd).coerceIn(0f, 1f)
        val smoothP = p * p * (3f - 2f * p)
        cockPull = (0.56f + smoothP * 0.44f) * character.cockMultiplier
        forwardThrust = 0f
        gripOpen = 0f
        wristFlickDeg = 5f + smoothP * 9f
    } else if (throwArmProgress < releaseEnd) {
        val p = ((throwArmProgress - windupEnd) / (releaseEnd - windupEnd)).coerceIn(0f, 1f)
        val ease = 1f - (1f - p) * (1f - p) * (1f - p)
        cockPull = (1f - ease) * character.cockMultiplier
        forwardThrust = ease * character.thrustMultiplier
        gripOpen = ((p - 0.30f) / 0.52f).coerceIn(0f, 1f)
        wristFlickDeg = 14f - ease * 32f
    } else {
        val p = ((throwArmProgress - releaseEnd) / (1f - releaseEnd)).coerceIn(0f, 1f)
        val ease = 1f - (1f - p) * (1f - p)
        cockPull = 0f
        forwardThrust = (1f - ease) * character.thrustMultiplier
        gripOpen = 1f - ease
        wristFlickDeg = -18f * (1f - ease)
    }

    // Hand center position
    val targetLeadX = aimNormalizedX * boardRadius * 0.26f
    val targetLeadY = aimNormalizedY * boardRadius * 0.10f

    val handX = (w * 0.77f + targetLeadX + idleBobX) +
        (cockPull * boardRadius * 0.052f) -
        (forwardThrust * boardRadius * 0.132f)
    val handY = (h * 0.87f + targetLeadY + idleBobY) +
        (cockPull * boardRadius * 0.058f) -
        (forwardThrust * boardRadius * 0.205f)

    val elbow = Offset(baseElbowX, baseElbowY)
    val wrist = Offset(
        x = handX + (elbow.x - handX) * 0.19f,
        y = handY + (elbow.y - handY) * 0.19f
    )
    val hand = Offset(handX, handY)

    val armAngleRad = atan2((hand.y - elbow.y).toDouble(), (hand.x - elbow.x).toDouble())
    val armAngleDeg = Math.toDegrees(armAngleRad).toFloat()
    val forearmWidth = boardRadius * 0.172f
    val wristWidth = boardRadius * 0.112f
    val forearmLength = hypot((wrist.x - elbow.x).toDouble(), (wrist.y - elbow.y).toDouble()).toFloat()

    // 1. Dual-layer soft cast shadow beneath the arm & hand (ambient penumbra + crisp core)
    drawLine(
        color = Color.Black.copy(alpha = 0.22f),
        start = elbow + Offset(boardRadius * 0.040f, boardRadius * 0.048f),
        end = hand + Offset(boardRadius * 0.036f, boardRadius * 0.044f),
        strokeWidth = forearmWidth * 1.38f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.Black.copy(alpha = 0.34f),
        start = elbow + Offset(boardRadius * 0.020f, boardRadius * 0.026f),
        end = hand + Offset(boardRadius * 0.018f, boardRadius * 0.024f),
        strokeWidth = forearmWidth * 1.02f,
        cap = StrokeCap.Round
    )

    // 2. Anatomically Contoured Forearm, Tailored Sleeve & Accessories
    rotate(degrees = armAngleDeg, pivot = elbow) {
        val x0 = elbow.x
        val y0 = elbow.y
        val xW = elbow.x + forearmLength
        val fHalf = forearmWidth * 0.56f
        val wHalf = wristWidth * 0.50f

        // Organic muscular forearm contour (curved brachioradialis top & flexor belly bottom)
        val armPath = Path().apply {
            moveTo(x0, y0 - fHalf * 0.94f)
            cubicTo(
                x0 + forearmLength * 0.26f, y0 - fHalf * 1.12f,
                x0 + forearmLength * 0.64f, y0 - wHalf * 1.18f,
                xW, y0 - wHalf * 0.96f
            )
            lineTo(xW, y0 + wHalf * 0.96f)
            cubicTo(
                x0 + forearmLength * 0.62f, y0 + wHalf * 1.24f,
                x0 + forearmLength * 0.28f, y0 + fHalf * 1.18f,
                x0, y0 + fHalf * 0.96f
            )
            close()
        }

        // Cylindrical 3D skin or brushed titanium shading with warm overhead oche key light
        drawPath(
            path = armPath,
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to character.skinHighlight,
                    0.22f to character.skinBase,
                    0.66f to character.skinBase,
                    0.88f to character.skinShadow,
                    1.00f to Color.Black.copy(alpha = 0.62f)
                ),
                startY = y0 - fHalf * 1.12f,
                endY = y0 + fHalf * 1.18f
            )
        )

        // Subtle anatomical muscle/tendon contour shading along mid-forearm (human players)
        if (!character.isRobotic) {
            drawLine(
                color = character.skinShadow.copy(alpha = 0.26f),
                start = Offset(x0 + forearmLength * 0.44f, y0 + fHalf * 0.14f),
                end = Offset(x0 + forearmLength * 0.94f, y0 + wHalf * 0.16f),
                strokeWidth = (boardRadius * 0.016f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
            // Subtle warm overhead oche light sheen along upper ridge
            drawLine(
                color = Color(0xFFFFF4DC).copy(alpha = 0.24f),
                start = Offset(x0 + forearmLength * 0.10f, y0 - fHalf * 0.72f),
                end = Offset(x0 + forearmLength * 0.92f, y0 - wHalf * 0.64f),
                strokeWidth = (boardRadius * 0.016f).coerceAtLeast(1.6f),
                cap = StrokeCap.Round
            )
            // Subtle wrist bone (ulnar styloid) specular catch-light
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        character.skinHighlight.copy(alpha = 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(xW - boardRadius * 0.032f, y0 - wHalf * 0.35f),
                    radius = wristWidth * 0.28f
                ),
                radius = wristWidth * 0.28f,
                center = Offset(xW - boardRadius * 0.032f, y0 - wHalf * 0.35f)
            )
        } else {
            // Brushed titanium metallic specular streak + dark carbon underside reflection
            drawLine(
                color = Color.White.copy(alpha = 0.50f),
                start = Offset(x0 + forearmLength * 0.06f, y0 - fHalf * 0.68f),
                end = Offset(x0 + forearmLength * 0.90f, y0 - wHalf * 0.58f),
                strokeWidth = (boardRadius * 0.018f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
            // Machined bevel highlight edge
            drawPath(
                path = armPath,
                color = Color.White.copy(alpha = 0.18f),
                style = Stroke(width = (boardRadius * 0.006f).coerceAtLeast(1f))
            )
        }

        // Character-specific contoured sleeve with fabric folds / armor plates
        val sleeveEnd = forearmLength * 0.43f
        val sleevePath = Path().apply {
            moveTo(x0 - boardRadius * 0.07f, y0 - fHalf * 1.12f)
            cubicTo(
                x0 + sleeveEnd * 0.45f, y0 - fHalf * 1.22f,
                x0 + sleeveEnd * 0.82f, y0 - fHalf * 1.06f,
                x0 + sleeveEnd, y0 - fHalf * 0.98f
            )
            lineTo(x0 + sleeveEnd, y0 + fHalf * 1.00f)
            cubicTo(
                x0 + sleeveEnd * 0.78f, y0 + fHalf * 1.12f,
                x0 + sleeveEnd * 0.40f, y0 + fHalf * 1.24f,
                x0 - boardRadius * 0.07f, y0 + fHalf * 1.14f
            )
            close()
        }
        // Soft sleeve cast shadow onto skin right past hem
        drawLine(
            color = Color.Black.copy(alpha = 0.34f),
            start = Offset(x0 + sleeveEnd + boardRadius * 0.008f, y0 - fHalf * 0.95f),
            end = Offset(x0 + sleeveEnd + boardRadius * 0.008f, y0 + fHalf * 0.95f),
            strokeWidth = (boardRadius * 0.022f).coerceAtLeast(2.2f),
            cap = StrokeCap.Round
        )
        drawPath(
            path = sleevePath,
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to character.sleevePrimary.copy(alpha = 0.96f),
                    0.18f to character.sleevePrimary,
                    0.68f to character.sleevePrimary.copy(alpha = 0.92f),
                    1.00f to Color.Black.copy(alpha = 0.68f)
                ),
                startY = y0 - fHalf * 1.18f,
                endY = y0 + fHalf * 1.22f
            )
        )
        // Fabric drape fold lines & top specular rim on sleeve
        drawLine(
            color = Color.White.copy(alpha = 0.16f),
            start = Offset(x0 - boardRadius * 0.02f, y0 - fHalf * 0.90f),
            end = Offset(x0 + sleeveEnd * 0.92f, y0 - fHalf * 0.76f),
            strokeWidth = (boardRadius * 0.012f).coerceAtLeast(1.3f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.Black.copy(alpha = 0.24f),
            start = Offset(x0 + sleeveEnd * 0.20f, y0 + fHalf * 0.12f),
            end = Offset(x0 + sleeveEnd * 0.88f, y0 + fHalf * 0.36f),
            strokeWidth = (boardRadius * 0.011f).coerceAtLeast(1.1f),
            cap = StrokeCap.Round
        )

        // Character-specific cuff & wrist accessory craftsmanship
        if (character.hasWatch) {
            // Arthur: crisp double-rolled white Oxford shirt cuff + vintage gold watch with dial hands & glass glint
            val cuffPath = Path().apply {
                moveTo(x0 + sleeveEnd * 0.72f, y0 - fHalf * 1.08f)
                lineTo(x0 + sleeveEnd * 1.14f, y0 - fHalf * 0.96f)
                lineTo(x0 + sleeveEnd * 1.14f, y0 + fHalf * 0.98f)
                lineTo(x0 + sleeveEnd * 0.72f, y0 + fHalf * 1.10f)
                close()
            }
            drawPath(
                path = cuffPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFDFBF7),
                        character.sleeveAccent,
                        Color(0xFFA9A091)
                    ),
                    startY = y0 - fHalf * 1.08f,
                    endY = y0 + fHalf * 1.10f
                )
            )
            // Rolled cuff crease shadow
            drawLine(
                color = Color.Black.copy(alpha = 0.22f),
                start = Offset(x0 + sleeveEnd * 0.92f, y0 - fHalf * 1.00f),
                end = Offset(x0 + sleeveEnd * 0.92f, y0 + fHalf * 1.00f),
                strokeWidth = (boardRadius * 0.010f).coerceAtLeast(1.1f)
            )

            // Antique gold wristwatch on stitched brown leather strap
            val watchX = x0 + forearmLength * 0.83f
            val strapW = boardRadius * 0.052f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF6B442A), Color(0xFF3E2414), Color(0xFF211209)),
                    startY = y0 - wHalf * 1.14f,
                    endY = y0 + wHalf * 1.14f
                ),
                topLeft = Offset(watchX - strapW / 2f, y0 - wHalf * 1.12f),
                size = Size(strapW, wHalf * 2.24f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            // Gold watch case & chamfered bezel
            val dialCenter = Offset(watchX, y0 - wHalf * 0.08f)
            val dialR = wristWidth * 0.36f
            drawCircle(
                color = Color.Black.copy(alpha = 0.40f),
                radius = dialR * 1.08f,
                center = dialCenter + Offset(boardRadius * 0.008f, boardRadius * 0.010f)
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFF1C4), character.accessoryColor, Color(0xFF8C621C)),
                    start = dialCenter - Offset(dialR, dialR),
                    end = dialCenter + Offset(dialR, dialR)
                ),
                radius = dialR,
                center = dialCenter
            )
            // Cream dial face
            drawCircle(
                color = ChalkIvory,
                radius = dialR * 0.74f,
                center = dialCenter
            )
            // Minute/hour hands at classic 10:10
            drawLine(
                color = Color(0xFF1F242A),
                start = dialCenter,
                end = dialCenter + Offset(-dialR * 0.38f, -dialR * 0.24f),
                strokeWidth = (dialR * 0.14f).coerceAtLeast(1.1f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF1F242A),
                start = dialCenter,
                end = dialCenter + Offset(dialR * 0.44f, -dialR * 0.32f),
                strokeWidth = (dialR * 0.10f).coerceAtLeast(0.9f),
                cap = StrokeCap.Round
            )
            // Sapphire crystal diagonal catch-light
            drawLine(
                color = Color.White.copy(alpha = 0.65f),
                start = dialCenter + Offset(-dialR * 0.44f, -dialR * 0.22f),
                end = dialCenter + Offset(-dialR * 0.06f, -dialR * 0.56f),
                strokeWidth = (dialR * 0.15f).coerceAtLeast(1.1f),
                cap = StrokeCap.Round
            )
        } else if (character.hasWristband) {
            // Maya: brushed gold jersey trim + chevron accent + knit athletic wristband
            drawLine(
                color = character.sleeveAccent,
                start = Offset(x0 + sleeveEnd - boardRadius * 0.022f, y0 - fHalf * 0.96f),
                end = Offset(x0 + sleeveEnd - boardRadius * 0.022f, y0 + fHalf * 0.98f),
                strokeWidth = boardRadius * 0.024f
            )
            drawLine(
                color = character.sleeveAccent.copy(alpha = 0.45f),
                start = Offset(x0 + sleeveEnd * 0.22f, y0 - fHalf * 0.42f),
                end = Offset(x0 + sleeveEnd * 0.76f, y0 - fHalf * 0.08f),
                strokeWidth = (boardRadius * 0.012f).coerceAtLeast(1.2f),
                cap = StrokeCap.Round
            )
            // Ribbed white athletic wristband with emerald accent stripe
            val bandX = x0 + forearmLength * 0.74f
            val bandW = boardRadius * 0.102f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFFFFF), character.accessoryColor, Color(0xFFBEB7AA)),
                    startY = y0 - wHalf * 1.14f,
                    endY = y0 + wHalf * 1.14f
                ),
                topLeft = Offset(bandX, y0 - wHalf * 1.14f),
                size = Size(bandW, wHalf * 2.28f),
                cornerRadius = CornerRadius(7f, 7f)
            )
            drawLine(
                color = character.sleevePrimary,
                start = Offset(bandX + bandW * 0.50f, y0 - wHalf * 1.10f),
                end = Offset(bandX + bandW * 0.50f, y0 + wHalf * 1.10f),
                strokeWidth = boardRadius * 0.022f
            )
            drawLine(
                color = character.sleeveAccent,
                start = Offset(bandX + bandW * 0.24f, y0 - wHalf * 1.08f),
                end = Offset(bandX + bandW * 0.24f, y0 + wHalf * 1.08f),
                strokeWidth = boardRadius * 0.009f
            )
        } else if (character.hasForearmStripe) {
            // Devon: metallic gold championship piping + diagonal geometric seam + sleek carbon compression band
            drawLine(
                color = character.sleeveAccent,
                start = Offset(x0, y0 - fHalf * 0.20f),
                end = Offset(x0 + sleeveEnd, y0 - fHalf * 0.14f),
                strokeWidth = boardRadius * 0.024f
            )
            drawLine(
                color = character.sleeveAccent.copy(alpha = 0.82f),
                start = Offset(x0 + sleeveEnd, y0 - fHalf * 0.96f),
                end = Offset(x0 + sleeveEnd, y0 + fHalf * 0.98f),
                strokeWidth = boardRadius * 0.020f
            )
            val bandX = x0 + forearmLength * 0.75f
            val bandW = boardRadius * 0.072f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF2B323C), Color(0xFF13171C), Color(0xFF0A0D10)),
                    startY = y0 - wHalf * 1.12f,
                    endY = y0 + wHalf * 1.12f
                ),
                topLeft = Offset(bandX, y0 - wHalf * 1.10f),
                size = Size(bandW, wHalf * 2.20f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            // Brushed gold clasp strip
            drawLine(
                color = character.accessoryColor,
                start = Offset(bandX + bandW * 0.50f, y0 - wHalf * 1.04f),
                end = Offset(bandX + bandW * 0.50f, y0 + wHalf * 1.04f),
                strokeWidth = boardRadius * 0.015f
            )
        } else if (character.isRobotic) {
            // Chrome-9: precision armor seam + glowing cyan optical conduit + hydraulic rod + servo wrist collar
            drawLine(
                color = OcheObsidian.copy(alpha = 0.85f),
                start = Offset(x0 + sleeveEnd, y0 - fHalf * 0.96f),
                end = Offset(x0 + sleeveEnd, y0 + fHalf * 0.96f),
                strokeWidth = boardRadius * 0.020f
            )
            // Secondary forearm armor plate seam
            drawLine(
                color = OcheObsidian.copy(alpha = 0.60f),
                start = Offset(x0 + forearmLength * 0.64f, y0 - wHalf * 1.12f),
                end = Offset(x0 + forearmLength * 0.64f, y0 + wHalf * 1.12f),
                strokeWidth = boardRadius * 0.012f
            )
            // Glowing cyan energy conduit + soft ambient glow
            drawLine(
                color = character.accessoryColor.copy(alpha = 0.28f),
                start = Offset(x0 + sleeveEnd * 0.30f, y0),
                end = Offset(x0 + forearmLength * 0.82f, y0),
                strokeWidth = boardRadius * 0.044f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = character.accessoryColor.copy(alpha = 0.95f),
                start = Offset(x0 + sleeveEnd * 0.30f, y0),
                end = Offset(x0 + forearmLength * 0.82f, y0),
                strokeWidth = boardRadius * 0.015f,
                cap = StrokeCap.Round
            )
            // Articulated titanium hydraulic piston rod along upper forearm
            drawLine(
                color = Color(0xFFD8E4EE),
                start = Offset(x0 + sleeveEnd * 0.95f, y0 - fHalf * 0.44f),
                end = Offset(x0 + forearmLength * 0.78f, y0 - wHalf * 0.44f),
                strokeWidth = boardRadius * 0.014f,
                cap = StrokeCap.Round
            )
            // Servo wrist ring collar with luminous cyan LED band
            val servoX = x0 + forearmLength * 0.84f
            val servoW = boardRadius * 0.078f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF0F172A)),
                    startY = y0 - wHalf * 1.18f,
                    endY = y0 + wHalf * 1.18f
                ),
                topLeft = Offset(servoX - servoW / 2f, y0 - wHalf * 1.16f),
                size = Size(servoW, wHalf * 2.32f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawLine(
                color = character.accessoryColor,
                start = Offset(servoX, y0 - wHalf * 1.04f),
                end = Offset(servoX, y0 + wHalf * 1.04f),
                strokeWidth = boardRadius * 0.020f,
                cap = StrokeCap.Round
            )
        }
    }

    // 3. Sculpted Anatomical Palm & Curled Supporting Fingers (Back Layer)
    val palmRadius = wristWidth * 0.64f
    val flickRad = Math.toRadians(wristFlickDeg.toDouble())
    val flickCos = cos(flickRad).toFloat()
    val flickSin = sin(flickRad).toFloat()
    fun Offset.applyWristFlick(): Offset {
        val dx = x - hand.x
        val dy = y - hand.y
        return Offset(hand.x + dx * flickCos - dy * flickSin, hand.y + dx * flickSin + dy * flickCos)
    }

    // Pinch spread widens organically as fingers open on release
    val pinchSpread = gripOpen * boardRadius * 0.060f

    // Multi-segment finger joint coordinates (knuckle -> mid-joint -> fingertip)
    val pinkyKnuckle = (hand + Offset(boardRadius * 0.040f, boardRadius * 0.020f)).applyWristFlick()
    val pinkyMid = (hand + Offset(boardRadius * 0.052f, -boardRadius * 0.024f)).applyWristFlick()
    val pinkyTip = (hand + Offset(boardRadius * 0.024f + pinchSpread * 0.25f, -boardRadius * 0.044f - pinchSpread * 0.2f)).applyWristFlick()

    val ringKnuckle = (hand + Offset(boardRadius * 0.028f, -boardRadius * 0.002f)).applyWristFlick()
    val ringMid = (hand + Offset(boardRadius * 0.040f, -boardRadius * 0.056f)).applyWristFlick()
    val ringTip = (hand + Offset(boardRadius * 0.010f + pinchSpread * 0.35f, -boardRadius * 0.072f - pinchSpread * 0.45f)).applyWristFlick()

    val middleKnuckle = (hand + Offset(boardRadius * 0.012f, -boardRadius * 0.020f)).applyWristFlick()
    val middleMid = (hand + Offset(boardRadius * 0.018f + pinchSpread * 0.15f, -boardRadius * 0.074f - pinchSpread * 0.35f)).applyWristFlick()
    val middleTip = (hand + Offset(-boardRadius * 0.014f + pinchSpread * 0.42f, -boardRadius * 0.104f - pinchSpread * 0.72f)).applyWristFlick()

    val indexKnuckle = (hand + Offset(-boardRadius * 0.016f, -boardRadius * 0.030f)).applyWristFlick()
    val indexMid = (hand + Offset(-boardRadius * 0.036f - pinchSpread * 0.22f, -boardRadius * 0.080f - pinchSpread * 0.55f)).applyWristFlick()
    val indexTip = (hand + Offset(-boardRadius * 0.068f - pinchSpread * 0.55f, -boardRadius * 0.094f - pinchSpread * 0.98f)).applyWristFlick()

    val thumbBase = (hand + Offset(-boardRadius * 0.026f, boardRadius * 0.028f)).applyWristFlick()
    val thumbMid = (hand + Offset(-boardRadius * 0.072f - pinchSpread * 0.30f, boardRadius * 0.010f + pinchSpread * 0.28f)).applyWristFlick()
    val thumbTip = (hand + Offset(-boardRadius * 0.104f - pinchSpread * 0.72f, -boardRadius * 0.026f + pinchSpread * 0.62f)).applyWristFlick()

    // Draw back curled pinky & ring fingers first for authentic 3D depth layering
    drawSculptedFinger(
        base = pinkyKnuckle,
        mid = pinkyMid,
        tip = pinkyTip,
        baseWidth = wristWidth * 0.26f,
        tipWidth = wristWidth * 0.19f,
        primaryColor = character.skinShadow,
        highlightColor = character.skinBase.copy(alpha = 0.55f),
        shadowColor = Color.Black.copy(alpha = 0.38f),
        isRobotic = character.isRobotic,
        robotAccent = character.accessoryColor
    )
    drawSculptedFinger(
        base = ringKnuckle,
        mid = ringMid,
        tip = ringTip,
        baseWidth = wristWidth * 0.29f,
        tipWidth = wristWidth * 0.21f,
        primaryColor = character.skinShadow.copy(alpha = 0.95f),
        highlightColor = character.skinBase.copy(alpha = 0.70f),
        shadowColor = Color.Black.copy(alpha = 0.32f),
        isRobotic = character.isRobotic,
        robotAccent = character.accessoryColor
    )

    // Sculpted palm silhouette (organic metacarpal profile instead of plain circle)
    val palmPath = Path().apply {
        moveTo(hand.x - palmRadius * 0.85f, hand.y + palmRadius * 0.42f)
        cubicTo(
            hand.x - palmRadius * 1.08f, hand.y - palmRadius * 0.32f,
            hand.x - palmRadius * 0.42f, hand.y - palmRadius * 1.04f,
            hand.x + palmRadius * 0.32f, hand.y - palmRadius * 0.86f
        )
        cubicTo(
            hand.x + palmRadius * 0.96f, hand.y - palmRadius * 0.62f,
            hand.x + palmRadius * 1.04f, hand.y + palmRadius * 0.34f,
            hand.x + palmRadius * 0.54f, hand.y + palmRadius * 0.86f
        )
        cubicTo(
            hand.x + palmRadius * 0.06f, hand.y + palmRadius * 1.06f,
            hand.x - palmRadius * 0.62f, hand.y + palmRadius * 0.92f,
            hand.x - palmRadius * 0.85f, hand.y + palmRadius * 0.42f
        )
        close()
    }
    drawPath(
        path = palmPath,
        brush = Brush.radialGradient(
            colors = listOf(character.skinHighlight, character.skinBase, character.skinShadow),
            center = hand + Offset(-palmRadius * 0.28f, -palmRadius * 0.32f),
            radius = palmRadius * 1.45f
        )
    )

    // Middle & index gripping fingers (drawn behind the dart barrel so the dart nests into the pinch)
    drawSculptedFinger(
        base = middleKnuckle,
        mid = middleMid,
        tip = middleTip,
        baseWidth = wristWidth * 0.32f,
        tipWidth = wristWidth * 0.23f,
        primaryColor = character.skinBase.copy(alpha = 0.92f),
        highlightColor = character.skinHighlight.copy(alpha = 0.65f),
        shadowColor = character.skinShadow,
        isRobotic = character.isRobotic,
        robotAccent = character.accessoryColor
    )
    drawSculptedFinger(
        base = indexKnuckle,
        mid = indexMid,
        tip = indexTip,
        baseWidth = wristWidth * 0.34f,
        tipWidth = wristWidth * 0.25f,
        primaryColor = character.skinBase,
        highlightColor = character.skinHighlight,
        shadowColor = character.skinShadow,
        isRobotic = character.isRobotic,
        robotAccent = character.accessoryColor
    )

    val releasePoint = Offset(
        x = (indexTip.x + thumbTip.x) * 0.50f,
        y = (indexTip.y + thumbTip.y) * 0.50f
    )

    // 4. Held dart nested naturally inside the 3-finger pinch before release
    val dartReleaseThreshold = windupEnd + (releaseEnd - windupEnd) * 0.26f
    val dartStillInHand = !isThrowing || throwArmProgress < dartReleaseThreshold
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
            scale = 1.40f,
            boardRadius = boardRadius,
            character = character,
            dartStyle = dartStyle,
            alpha = 1f
        )
    }

    // 5. Foreground Opposable Thumb (drawn OVER the dart barrel for authentic 3D wrap!)
    // Soft thumb cast shadow onto the dart barrel & palm
    drawLine(
        color = Color.Black.copy(alpha = 0.34f),
        start = thumbBase + Offset(boardRadius * 0.004f, boardRadius * 0.012f),
        end = thumbTip + Offset(boardRadius * 0.004f, boardRadius * 0.014f),
        strokeWidth = wristWidth * 0.36f,
        cap = StrokeCap.Round
    )
    // Sculpted thenar pad (thumb muscle cushion)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(character.skinHighlight, character.skinBase, character.skinShadow),
            center = thumbBase + Offset(-boardRadius * 0.012f, -boardRadius * 0.008f),
            radius = wristWidth * 0.44f
        ),
        radius = wristWidth * 0.38f,
        center = thumbBase
    )
    drawSculptedFinger(
        base = thumbBase,
        mid = thumbMid,
        tip = thumbTip,
        baseWidth = wristWidth * 0.37f,
        tipWidth = wristWidth * 0.28f,
        primaryColor = character.skinHighlight,
        highlightColor = Color(0xFFFFF6E5).copy(alpha = if (character.isRobotic) 0.55f else 0.32f),
        shadowColor = character.skinShadow,
        isRobotic = character.isRobotic,
        robotAccent = character.accessoryColor
    )

    // Robotic dorsal palm core LED indicator (Chrome-9)
    if (character.isRobotic) {
        drawCircle(
            color = character.accessoryColor.copy(alpha = 0.28f),
            radius = boardRadius * 0.036f,
            center = hand
        )
        drawCircle(
            color = character.accessoryColor,
            radius = boardRadius * 0.015f,
            center = hand
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = boardRadius * 0.006f,
            center = hand
        )
    }

    // 6. Subtle Fingertip Chalk Dust Puff (or Cyan Ion Spark for Chrome-9) upon dart release!
    if (isThrowing && throwArmProgress >= dartReleaseThreshold) {
        val dustWindow = 0.44f
        val dustProgress = ((throwArmProgress - dartReleaseThreshold) / dustWindow).coerceIn(0f, 1f)
        if (dustProgress < 1f) {
            drawReleaseChalkPuff(
                origin = releasePoint,
                progress = dustProgress,
                boardRadius = boardRadius,
                dustColor = character.releaseDustColor,
                isRobotic = character.isRobotic
            )
        }
    }

    return releasePoint
}

/**
 * Draws an articulated 2-segment curved finger (knuckle -> middle joint -> fingertip) with
 * smooth cylindrical shading, joint crease detail, and subtle overhead fingernail/tip rim glint.
 */
private fun DrawScope.drawSculptedFinger(
    base: Offset,
    mid: Offset,
    tip: Offset,
    baseWidth: Float,
    tipWidth: Float,
    primaryColor: Color,
    highlightColor: Color,
    shadowColor: Color,
    isRobotic: Boolean,
    robotAccent: Color
) {
    // Proximal phalanx (base -> mid) with underside shadow + primary body
    drawLine(
        color = shadowColor.copy(alpha = 0.65f),
        start = base + Offset(0f, baseWidth * 0.14f),
        end = mid + Offset(0f, baseWidth * 0.12f),
        strokeWidth = baseWidth,
        cap = StrokeCap.Round
    )
    drawLine(
        color = primaryColor,
        start = base,
        end = mid,
        strokeWidth = baseWidth * 0.94f,
        cap = StrokeCap.Round
    )
    // Distal phalanx (mid -> tip) slightly tapered
    drawLine(
        color = shadowColor.copy(alpha = 0.55f),
        start = mid + Offset(0f, tipWidth * 0.12f),
        end = tip + Offset(0f, tipWidth * 0.12f),
        strokeWidth = tipWidth * 1.06f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = primaryColor,
        start = mid,
        end = tip,
        strokeWidth = tipWidth,
        cap = StrokeCap.Round
    )
    // Overhead directional specular highlight along the finger ridge
    drawLine(
        color = highlightColor.copy(alpha = if (isRobotic) 0.55f else 0.36f),
        start = base + Offset(-baseWidth * 0.14f, -baseWidth * 0.16f),
        end = mid + Offset(-tipWidth * 0.12f, -tipWidth * 0.14f),
        strokeWidth = (baseWidth * 0.24f).coerceAtLeast(1.2f),
        cap = StrokeCap.Round
    )
    // Subtle fingertip / nail catch-light
    drawCircle(
        color = Color.White.copy(alpha = if (isRobotic) 0.45f else 0.18f),
        radius = tipWidth * 0.24f,
        center = tip + Offset(-tipWidth * 0.12f, -tipWidth * 0.14f)
    )
    // Middle joint crease (or precision servo pin on Chrome-9)
    if (isRobotic) {
        drawCircle(
            color = Color(0xFF1E293B),
            radius = tipWidth * 0.32f,
            center = mid
        )
        drawCircle(
            color = robotAccent.copy(alpha = 0.90f),
            radius = tipWidth * 0.14f,
            center = mid
        )
    } else {
        drawCircle(
            color = shadowColor.copy(alpha = 0.28f),
            radius = tipWidth * 0.18f,
            center = mid + Offset(tipWidth * 0.08f, tipWidth * 0.06f)
        )
    }
}

/**
 * Renders a delicate chalk-dust release puff (or crisp cybernetic ion sparks for Chrome-9)
 * dispersing softly from the fingertips as the dart launches.
 */
private fun DrawScope.drawReleaseChalkPuff(
    origin: Offset,
    progress: Float,
    boardRadius: Float,
    dustColor: Color,
    isRobotic: Boolean
) {
    val ease = 1f - (1f - progress) * (1f - progress)
    val fade = (1f - progress).coerceIn(0f, 1f)

    if (isRobotic) {
        // Quick servo lock-release ring + directional cyan sparks
        drawCircle(
            color = dustColor.copy(alpha = fade * 0.55f),
            radius = boardRadius * (0.025f + ease * 0.095f),
            center = origin,
            style = Stroke(width = (boardRadius * 0.008f * fade).coerceAtLeast(0.8f))
        )
    }

    for (i in 0 until 9) {
        val angleRad = (-155f + i * 24f) * (PI / 180.0)
        val speed = 0.045f + (i % 3) * 0.032f
        val dist = boardRadius * speed * ease
        val driftY = if (isRobotic) 0f else -boardRadius * 0.022f * progress
        val p = Offset(
            x = origin.x + (cos(angleRad) * dist).toFloat(),
            y = origin.y + (sin(angleRad) * dist).toFloat() + driftY
        )
        val radius = if (isRobotic) {
            boardRadius * (0.006f + (i % 2) * 0.004f) * fade
        } else {
            boardRadius * (0.014f + (i % 3) * 0.009f) * (0.65f + ease * 0.95f)
        }
        val alpha = if (isRobotic) fade * 0.85f else fade * 0.26f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    dustColor.copy(alpha = alpha),
                    dustColor.copy(alpha = alpha * 0.35f),
                    Color.Transparent
                ),
                center = p,
                radius = radius.coerceAtLeast(1f)
            ),
            radius = radius.coerceAtLeast(1f),
            center = p
        )
    }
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

    // 1. Dual-layer aerodynamic flight streak behind the dart (outer wake + luminous core)
    val trailColor = dartStyle.resolveTrail(character)
    val outerTrailStartT = (t - 0.30f).coerceAtLeast(0f)
    val outerTrailX = startPos.x + (targetPos.x - startPos.x) * outerTrailStartT
    val outerTrailY = startPos.y + (targetPos.y - startPos.y) * outerTrailStartT -
        4f * arcHeight * outerTrailStartT * (1f - outerTrailStartT)
    val coreTrailStartT = (t - 0.17f).coerceAtLeast(0f)
    val coreTrailX = startPos.x + (targetPos.x - startPos.x) * coreTrailStartT
    val coreTrailY = startPos.y + (targetPos.y - startPos.y) * coreTrailStartT -
        4f * arcHeight * coreTrailStartT * (1f - coreTrailStartT)

    // Wide translucent aerodynamic wake
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                trailColor.copy(alpha = 0f),
                trailColor.copy(alpha = 0.34f * (1f - t * 0.30f))
            ),
            start = Offset(outerTrailX, outerTrailY),
            end = currentPos
        ),
        start = Offset(outerTrailX, outerTrailY),
        end = currentPos,
        strokeWidth = boardRadius * (0.068f * (1.22f - 0.50f * t)),
        cap = StrokeCap.Round
    )
    // Crisp high-energy inner streak
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                trailColor.copy(alpha = 0f),
                Color.White.copy(alpha = 0.72f * (1f - t * 0.35f))
            ),
            start = Offset(coreTrailX, coreTrailY),
            end = currentPos
        ),
        start = Offset(coreTrailX, coreTrailY),
        end = currentPos,
        strokeWidth = boardRadius * (0.020f * (1.18f - 0.45f * t)),
        cap = StrokeCap.Round
    )

    // 2. Converging soft 3D cast shadow on the dartboard surface (perspective height convergence)
    val shadowOffset = Offset(
        boardRadius * (0.09f * (1f - t)),
        boardRadius * (0.16f * (1f - t)) + gravityDrop * 0.45f
    )
    val shadowCenter = currentPos + shadowOffset
    val shadowRadius = boardRadius * (0.068f - 0.032f * t)
    val shadowAlpha = (0.18f + 0.42f * t).coerceIn(0f, 0.58f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Black.copy(alpha = shadowAlpha),
                Color.Black.copy(alpha = shadowAlpha * 0.42f),
                Color.Transparent
            ),
            center = shadowCenter,
            radius = shadowRadius
        ),
        radius = shadowRadius,
        center = shadowCenter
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
        // 1. Tapered hardened steel needle tip with top metallic glint
        val needlePath = Path().apply {
            moveTo(position.x + unit * 0.34f, position.y - unit * 0.068f)
            lineTo(position.x + unit * 1.18f, position.y)
            lineTo(position.x + unit * 0.34f, position.y + unit * 0.068f)
            close()
        }
        drawPath(
            path = needlePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFF8FAFC).copy(alpha = alpha),
                    Color(0xFFB4C0CE).copy(alpha = alpha),
                    Color(0xFF475569).copy(alpha = alpha)
                ),
                startY = position.y - unit * 0.07f,
                endY = position.y + unit * 0.07f
            )
        )
        drawLine(
            color = Color.White.copy(alpha = 0.85f * alpha),
            start = Offset(position.x + unit * 0.42f, position.y - unit * 0.022f),
            end = Offset(position.x + unit * 1.02f, position.y - unit * 0.004f),
            strokeWidth = (unit * 0.028f).coerceAtLeast(0.8f),
            cap = StrokeCap.Round
        )

        // 2. Sculpted cylindrical tungsten barrel with tapered nose cone & 3D specular shading
        val barrelHalfH = unit * 0.168f
        val barrelPath = Path().apply {
            moveTo(position.x - unit * 0.44f, position.y - barrelHalfH * 0.82f)
            lineTo(position.x + unit * 0.24f, position.y - barrelHalfH)
            lineTo(position.x + unit * 0.44f, position.y - barrelHalfH * 0.42f)
            lineTo(position.x + unit * 0.44f, position.y + barrelHalfH * 0.42f)
            lineTo(position.x + unit * 0.24f, position.y + barrelHalfH)
            lineTo(position.x - unit * 0.44f, position.y + barrelHalfH * 0.82f)
            close()
        }
        drawPath(
            path = barrelPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.88f * alpha),
                    barrelColor.copy(alpha = alpha),
                    barrelColor.copy(alpha = 0.92f * alpha),
                    Color(0xFF14181F).copy(alpha = 0.86f * alpha)
                ),
                startY = position.y - barrelHalfH,
                endY = position.y + barrelHalfH
            )
        )
        // Bright axial specular reflection strip along the upper-middle cylinder crest
        drawLine(
            color = Color.White.copy(alpha = 0.62f * alpha),
            start = Offset(position.x - unit * 0.36f, position.y - barrelHalfH * 0.46f),
            end = Offset(position.x + unit * 0.28f, position.y - barrelHalfH * 0.50f),
            strokeWidth = (unit * 0.042f).coerceAtLeast(1.1f),
            cap = StrokeCap.Round
        )

        // Machined knurl grip rings (dark recessed groove + bright chamfered edge)
        for (ringOffset in listOf(-0.24f, -0.09f, 0.06f, 0.20f)) {
            val rx = position.x + unit * ringOffset
            drawLine(
                color = Color.Black.copy(alpha = 0.52f * alpha),
                start = Offset(rx - unit * 0.015f, position.y - barrelHalfH * 0.88f),
                end = Offset(rx - unit * 0.015f, position.y + barrelHalfH * 0.88f),
                strokeWidth = (unit * 0.048f).coerceAtLeast(1.0f)
            )
            drawLine(
                color = dartStyle.gripRingColor.copy(alpha = 0.92f * alpha),
                start = Offset(rx + unit * 0.016f, position.y - barrelHalfH * 0.86f),
                end = Offset(rx + unit * 0.016f, position.y + barrelHalfH * 0.86f),
                strokeWidth = (unit * 0.038f).coerceAtLeast(0.9f)
            )
        }

        // 3. Slim anodized shaft with cylindrical highlight & metallic stem collar
        val shaftHalfH = unit * 0.075f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.45f * alpha),
                    dartStyle.shaftColor.copy(alpha = alpha),
                    Color.Black.copy(alpha = 0.65f * alpha)
                ),
                startY = position.y - shaftHalfH,
                endY = position.y + shaftHalfH
            ),
            topLeft = Offset(position.x - unit * 1.18f, position.y - shaftHalfH),
            size = Size(unit * 0.78f, shaftHalfH * 2f),
            cornerRadius = CornerRadius(shaftHalfH, shaftHalfH)
        )
        // Metallic stem lock ring between barrel and shaft
        drawLine(
            color = BrassGoldBright.copy(alpha = 0.90f * alpha),
            start = Offset(position.x - unit * 0.44f, position.y - barrelHalfH * 0.66f),
            end = Offset(position.x - unit * 0.44f, position.y + barrelHalfH * 0.66f),
            strokeWidth = (unit * 0.055f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )

        // 4. Multi-faceted sculpted upper & lower diamond flights with specular trim
        val upperFlight = Path().apply {
            moveTo(position.x - unit * 0.88f, position.y - unit * 0.04f)
            lineTo(position.x - unit * 1.32f, position.y - unit * 0.48f)
            lineTo(position.x - unit * 1.80f, position.y - unit * 0.35f)
            lineTo(position.x - unit * 1.64f, position.y - unit * 0.03f)
            close()
        }
        val lowerFlight = Path().apply {
            moveTo(position.x - unit * 0.88f, position.y + unit * 0.04f)
            lineTo(position.x - unit * 1.32f, position.y + unit * 0.48f)
            lineTo(position.x - unit * 1.80f, position.y + unit * 0.35f)
            lineTo(position.x - unit * 1.64f, position.y + unit * 0.03f)
            close()
        }

        drawPath(
            path = upperFlight,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.32f * alpha),
                    flightPrimary.copy(alpha = alpha),
                    flightPrimary.copy(alpha = 0.76f * alpha)
                ),
                start = Offset(position.x - unit * 1.32f, position.y - unit * 0.48f),
                end = Offset(position.x - unit * 1.40f, position.y)
            )
        )
        drawPath(
            path = lowerFlight,
            brush = Brush.linearGradient(
                colors = listOf(
                    flightPrimary.copy(alpha = 0.88f * alpha),
                    Color.Black.copy(alpha = 0.35f * alpha)
                ),
                start = Offset(position.x - unit * 1.32f, position.y),
                end = Offset(position.x - unit * 1.40f, position.y + unit * 0.48f)
            )
        )
        // Diagonal racing stripe across upper flight wing
        val wingStripe = Path().apply {
            moveTo(position.x - unit * 1.18f, position.y - unit * 0.34f)
            lineTo(position.x - unit * 1.32f, position.y - unit * 0.48f)
            lineTo(position.x - unit * 1.54f, position.y - unit * 0.42f)
            lineTo(position.x - unit * 1.38f, position.y - unit * 0.24f)
            close()
        }
        drawPath(path = wingStripe, color = flightSecondary.copy(alpha = 0.78f * alpha))

        // Crisp beveled metallic flight rim highlights
        drawPath(
            path = upperFlight,
            color = Color.White.copy(alpha = 0.46f * alpha),
            style = Stroke(width = (unit * 0.032f).coerceAtLeast(0.8f))
        )
        drawPath(
            path = lowerFlight,
            color = flightSecondary.copy(alpha = 0.34f * alpha),
            style = Stroke(width = (unit * 0.028f).coerceAtLeast(0.75f))
        )

        // Central crest spine & rear flight protector cap
        drawLine(
            color = flightSecondary.copy(alpha = alpha),
            start = Offset(position.x - unit * 0.96f, position.y),
            end = Offset(position.x - unit * 1.74f, position.y),
            strokeWidth = (unit * 0.11f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.55f * alpha),
            start = Offset(position.x - unit * 1.00f, position.y - unit * 0.022f),
            end = Offset(position.x - unit * 1.66f, position.y - unit * 0.022f),
            strokeWidth = (unit * 0.032f).coerceAtLeast(0.8f),
            cap = StrokeCap.Round
        )
    }
}
