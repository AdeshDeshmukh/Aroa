package com.aroa.app.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aroa.app.R

private val settledFrame = ArchRiseFrame(
    launcherAlpha = 0f,
    reveal = 1f,
    dotAlpha = 1f,
    titleAlpha = 1f,
    screenAlpha = 1f
)

@Composable
internal fun AroaLaunchTransition(
    playOnEntry: Boolean,
    bypass: Boolean,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val frame by remember { derivedStateOf { archRiseFrame(progress.value) } }
    var finished by remember { mutableStateOf(!playOnEntry) }
    val showLaunch = !finished && !bypass

    LaunchedEffect(showLaunch) {
        if (showLaunch) {
            progress.animateTo(1f, tween(ARCH_RISE_DURATION_MS, easing = LinearEasing))
        }
        finished = true
    }

    Box(Modifier.fillMaxSize()) {
        // Let the destination prepare underneath the reveal. Suppress its accessibility
        // actions and touch input until the overlay is dismissed.
        Box(if (showLaunch) Modifier.clearAndSetSemantics { } else Modifier) {
            content()
        }
        if (showLaunch) {
            AroaSplashScreen(
                modifier = Modifier.matchParentSize().pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    }
                },
                frame = { frame }
            )
        }
    }
}

@Composable
internal fun AroaSplashScreen(
    modifier: Modifier = Modifier,
    frame: () -> ArchRiseFrame = { settledFrame }
) {
    val dotColor = colorResource(R.color.aurora_dot)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = frame().screenAlpha }
            .background(colorResource(R.color.aurora_launch_surface)),
        contentAlignment = Alignment.Center
    ) {
        val markWidth = minOf(maxWidth * 0.45f, maxHeight * 0.30f, 200.dp)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.width(markWidth).aspectRatio(256f / 214f),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.aurora_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier
                        .width(markWidth * 0.56f)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            val opacity = frame().launcherAlpha
                            alpha = opacity
                            scaleX = 1.12f - opacity * 0.12f
                            scaleY = scaleX
                        }
                        .background(colorResource(R.color.aurora_cream), RoundedCornerShape(27))
                )
                Image(
                    painter = painterResource(R.drawable.aurora_arch),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val reveal = frame().reveal
                            translationY = size.height * 0.08f * (1f - reveal)
                            compositingStrategy = if (reveal < 1f) {
                                CompositingStrategy.Offscreen
                            } else {
                                CompositingStrategy.Auto
                            }
                        }
                        .drawWithContent {
                            val reveal = frame().reveal
                            if (reveal > 0f) {
                                drawContent()
                                if (reveal < 1f) {
                                    val fadeWidth = size.height * 0.14f
                                    val front = (size.height + fadeWidth) * (1f - reveal)
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.White),
                                            startY = front - fadeWidth,
                                            endY = front
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                            }
                        }
                )
                Canvas(Modifier.fillMaxSize()) {
                    val opacity = frame().dotAlpha
                    if (opacity > 0f) {
                        val settling = 1f - opacity
                        drawCircle(
                            color = dotColor,
                            radius = size.width * (24f / 256f) * (1f - 0.38f * settling),
                            center = Offset(size.width * (134f / 256f), size.height * (148f / 214f + 0.05f * settling)),
                            alpha = opacity
                        )
                    }
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = stringResource(R.string.app_name),
                color = colorResource(R.color.aurora_wordmark),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = FontFamily.Serif,
                    fontSize = 28.sp
                ),
                maxLines = 1,
                modifier = Modifier.graphicsLayer { alpha = frame().titleAlpha }
            )
        }
    }
}
