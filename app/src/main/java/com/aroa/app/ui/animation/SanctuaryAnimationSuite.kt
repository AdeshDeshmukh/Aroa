package com.aroa.app.ui.animation

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aroa.app.R
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun QuietPause(modifier: Modifier = Modifier) {
    var running by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val tint = MaterialTheme.colorScheme.primary

    LaunchedEffect(running) {
        progress.snapTo(0f)
        if (running && ValueAnimator.areAnimatorsEnabled()) {
            progress.animateTo(1f, tween(5_600, easing = LinearEasing))
            running = false
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (running) {
                Canvas(Modifier.fillMaxWidth().height(68.dp)) {
                    val wave = sin(PI * progress.value).toFloat().coerceIn(0f, 1f)
                    drawCircle(tint.copy(alpha = 0.16f), radius = (15f + wave * 10f).dp.toPx())
                    drawCircle(
                        color = tint.copy(alpha = 0.5f - wave * 0.25f),
                        radius = (22f + wave * 8f).dp.toPx(),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
                Text(
                    text = stringResource(R.string.sleep_quiet_pause_caption),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
            TextButton(onClick = { running = !running }) {
                Text(stringResource(if (running) R.string.sleep_quiet_pause_end else R.string.sleep_quiet_pause_start))
            }
        }
    }
}
