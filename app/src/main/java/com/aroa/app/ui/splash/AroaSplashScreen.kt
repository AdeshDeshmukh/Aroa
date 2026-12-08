package com.aroa.app.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.aroa.app.R

// Android 12 and later already own the launch artwork. This overlay is for older devices.
@Composable
internal fun AroaLaunchTransition(
    playOnEntry: Boolean,
    bypass: Boolean,
    coveredBySystemSplash: Boolean = false,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    var finished by remember { mutableStateOf(!playOnEntry) }
    val showLaunch = !finished && !bypass

    LaunchedEffect(showLaunch) {
        if (showLaunch) {
            progress.animateTo(1f, tween(AURORA_EXIT_DURATION_MS, easing = LinearEasing))
        }
        finished = true
    }

    Box(Modifier.fillMaxSize()) {
        Box(if (showLaunch || coveredBySystemSplash) Modifier.clearAndSetSemantics { } else Modifier) {
            content()
        }
        if (showLaunch) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorResource(R.color.aurora_launch_surface))
                    .testTag("aurora-launch")
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.aurora_arch),
                    contentDescription = null,
                    modifier = Modifier
                        .width(minOf(maxWidth * 0.36f, maxHeight * 0.30f, 144.dp))
                        .aspectRatio(256f / 214f)
                        .graphicsLayer { alpha = launchMarkAlpha(progress.value) }
                )
            }
        }
    }
}

@Composable
internal fun AroaLaunchSurface() {
    Box(Modifier.fillMaxSize().background(colorResource(R.color.aurora_launch_surface)))
}
