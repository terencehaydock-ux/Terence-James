package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.example.ui.theme.AppPalette
import kotlin.math.PI
import kotlin.math.sin

private data class ArenaDustMote(
    val baseX: Float,
    val baseY: Float,
    val radiusFactor: Float,
    val speedFactor: Float,
    val phase: Float,
    val driftAmp: Float,
    val maxAlpha: Float,
    val usePrimaryAccent: Boolean
)

/**
 * Lightweight 60fps volumetric overhead oche spotlight cone & slow-drifting golden dust motes
 * layered over the pub darts arena backdrop to give the room atmospheric championship depth.
 */
@Composable
fun ArenaAtmosphereLayer(
    palette: AppPalette,
    modifier: Modifier = Modifier
) {
    val motes = remember {
        val rng = java.util.Random(50180L)
        List(20) { idx ->
            ArenaDustMote(
                baseX = 0.08f + rng.nextFloat() * 0.84f,
                baseY = rng.nextFloat(),
                radiusFactor = 0.0028f + rng.nextFloat() * 0.0052f,
                speedFactor = 0.55f + rng.nextFloat() * 0.85f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                driftAmp = 0.015f + rng.nextFloat() * 0.030f,
                maxAlpha = 0.14f + rng.nextFloat() * 0.24f,
                usePrimaryAccent = idx % 3 != 0
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "arena_atmosphere")
    val driftPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mote_drift"
    )
    val lampBreath by transition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lamp_breath"
    )

    val conePath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val minDim = minOf(w, h)

        // 1. Volumetric overhead brass oche spotlight cone pouring downward toward the board
        conePath.reset()
        conePath.moveTo(w * 0.34f, 0f)
        conePath.lineTo(w * 0.66f, 0f)
        conePath.lineTo(w * 0.96f, h * 0.78f)
        conePath.lineTo(w * 0.04f, h * 0.78f)
        conePath.close()

        drawPath(
            path = conePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    palette.primaryBright.copy(alpha = 0.14f * lampBreath),
                    palette.primaryAccent.copy(alpha = 0.06f * lampBreath),
                    Color.Transparent
                ),
                startY = 0f,
                endY = h * 0.78f
            )
        )

        // Warm overhead fixture source halo at top center
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.primaryBright.copy(alpha = 0.18f * lampBreath),
                    palette.primaryAccent.copy(alpha = 0.05f * lampBreath),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, 0f),
                radius = minDim * 0.62f
            ),
            radius = minDim * 0.62f,
            center = Offset(w * 0.5f, 0f)
        )

        // 2. Slow-drifting illuminated dust motes sparkling gently inside the spotlight beam
        motes.forEach { mote ->
            val yFrac = (mote.baseY - driftPhase * mote.speedFactor + 2f) % 1f
            val xFrac = mote.baseX +
                sin(driftPhase * 2f * PI.toFloat() * mote.speedFactor + mote.phase) * mote.driftAmp
            val shimmer = 0.45f + 0.55f * sin(driftPhase * 4f * PI.toFloat() + mote.phase)
            // Brighter inside the upper/middle spotlight cone, softer near the bottom floor
            val beamAttenuation = (1.1f - yFrac * 0.75f).coerceIn(0.2f, 1f)
            val moteAlpha = (mote.maxAlpha * shimmer * beamAttenuation).coerceIn(0f, 0.42f)
            val moteColor = if (mote.usePrimaryAccent) palette.primaryBright else palette.secondaryAccent
            val cx = xFrac * w
            val cy = yFrac * h
            val r = (minDim * mote.radiusFactor).coerceAtLeast(1.4f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = moteAlpha * 0.9f),
                        moteColor.copy(alpha = moteAlpha * 0.55f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r * 2.4f
                ),
                radius = r * 2.4f,
                center = Offset(cx, cy)
            )
        }

        // 3. Cinema broadcast edge vignette anchoring focus on the hero dartboard
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.36f)
                ),
                center = Offset(w * 0.5f, h * 0.46f),
                radius = maxOf(w, h) * 0.76f
            )
        )
    }
}
