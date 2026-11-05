package com.aroa.app.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.launch

/**
 * Menstrual Reset Ripple: A soothing, water-like concentric ripple canvas
 * representing the beginning of physical flow and somatic release.
 */
@Composable
fun MenstrualResetRipple(
    modifier: Modifier = Modifier,
    baseColor: Color = Color(0xFFE2738A),
    durationMillis: Int = 3200
) {
    val ripple1 = remember { Animatable(0f) }
    val ripple2 = remember { Animatable(0f) }
    val ripple3 = remember { Animatable(0f) }

    val alpha1 = remember { Animatable(0.85f) }
    val alpha2 = remember { Animatable(0.70f) }
    val alpha3 = remember { Animatable(0.55f) }

    LaunchedEffect(Unit) {
        // Wave 1
        launch {
            ripple1.animateTo(1f, tween(durationMillis, easing = FastOutSlowInEasing))
        }
        launch {
            alpha1.animateTo(0f, tween(durationMillis, easing = LinearEasing))
        }

        // Wave 2 (delayed 350ms)
        launch {
            kotlinx.coroutines.delay(350)
            launch {
                ripple2.animateTo(1f, tween((durationMillis * 0.85).toInt(), easing = FastOutSlowInEasing))
            }
            launch {
                alpha2.animateTo(0f, tween((durationMillis * 0.85).toInt(), easing = LinearEasing))
            }
        }

        // Wave 3 (delayed 700ms)
        launch {
            kotlinx.coroutines.delay(700)
            launch {
                ripple3.animateTo(1f, tween((durationMillis * 0.75).toInt(), easing = FastOutSlowInEasing))
            }
            launch {
                alpha3.animateTo(0f, tween((durationMillis * 0.75).toInt(), easing = LinearEasing))
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val centerOffset = Offset(size.width / 2f, size.height * 0.42f)
        val maxRadius = size.maxDimension * 0.65f

        // Ripple 1
        if (alpha1.value > 0.01f) {
            val r1 = ripple1.value * maxRadius
            drawCircle(
                color = baseColor.copy(alpha = alpha1.value * 0.35f),
                radius = r1,
                center = centerOffset,
                style = Stroke(width = (6f * (1f - ripple1.value)).coerceAtLeast(1.5f))
            )
            // Soft inner thermal wash
            drawCircle(
                color = baseColor.copy(alpha = alpha1.value * 0.08f),
                radius = r1 * 0.85f,
                center = centerOffset
            )
        }

        // Ripple 2
        if (alpha2.value > 0.01f) {
            val r2 = ripple2.value * maxRadius
            drawCircle(
                color = baseColor.copy(alpha = alpha2.value * 0.4f),
                radius = r2,
                center = centerOffset,
                style = Stroke(width = (5f * (1f - ripple2.value)).coerceAtLeast(1.5f))
            )
        }

        // Ripple 3
        if (alpha3.value > 0.01f) {
            val r3 = ripple3.value * maxRadius
            drawCircle(
                color = baseColor.copy(alpha = alpha3.value * 0.45f),
                radius = r3,
                center = centerOffset,
                style = Stroke(width = (4f * (1f - ripple3.value)).coerceAtLeast(1f))
            )
        }
    }
}
