package com.aroa.app.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.random.Random

private data class BloomParticle(
    val initialXRatio: Float,
    val initialYRatio: Float,
    val size: Float,
    val speedRatio: Float,
    val driftRatio: Float,
    val color: Color
)

/**
 * Follicular Bloom Canvas: Renders an upward floating constellation of gentle
 * glowing motes and light particles representing ascending follicular vitality.
 */
@Composable
fun FollicularBloomCanvas(
    modifier: Modifier = Modifier,
    durationMillis: Int = 3800
) {
    val progress = remember { Animatable(0f) }

    val particles = remember {
        val colors = listOf(
            Color(0xFFE2738A), // Rose
            Color(0xFFF7C59F), // Peach/Gold
            Color(0xFFE08D79), // Warm Coral
            Color(0xFFFDEEF0)  // Soft Dawn White
        )
        List(28) {
            BloomParticle(
                initialXRatio = Random.nextFloat(),
                initialYRatio = 0.70f + Random.nextFloat() * 0.35f,
                size = 3.5f + Random.nextFloat() * 5.5f,
                speedRatio = 0.55f + Random.nextFloat() * 0.65f,
                driftRatio = (Random.nextFloat() - 0.5f) * 0.15f,
                color = colors[Random.nextInt(colors.size)]
            )
        }
    }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis, easing = LinearEasing))
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        val alphaOverall = when {
            p < 0.2f -> p / 0.2f
            p > 0.75f -> (1f - p) / 0.25f
            else -> 1f
        }

        particles.forEach { particle ->
            val currentY = (particle.initialYRatio - (p * particle.speedRatio)) * size.height
            val currentX = (particle.initialXRatio + (p * particle.driftRatio)) * size.width

            if (currentY in 0f..size.height && currentX in 0f..size.width) {
                // Soft glow halo
                drawCircle(
                    color = particle.color.copy(alpha = alphaOverall * 0.25f),
                    radius = particle.size * 2.2f,
                    center = Offset(currentX, currentY)
                )
                // Core bright particle
                drawCircle(
                    color = particle.color.copy(alpha = alphaOverall * 0.85f),
                    radius = particle.size,
                    center = Offset(currentX, currentY)
                )
            }
        }
    }
}
