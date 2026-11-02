package com.aroa.app.ui.dashboard

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aroa.app.R
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.ui.theme.AroaBerry
import com.aroa.app.ui.theme.AroaMauve
import com.aroa.app.ui.theme.AroaPeach
import com.aroa.app.ui.theme.AroaRose
import com.aroa.app.ui.theme.AroaViolet

@Composable
fun AroaCycleRing(
    cycleDay: Int,
    totalCycleDays: Int,
    currentPhase: CyclePhase,
    countdownDays: Int?,
    daysLate: Int?,
    modifier: Modifier = Modifier
) {
    var animationPlayed by remember { mutableFloatStateOf(0f) }
    val progress = (cycleDay.toFloat() / totalCycleDays.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = animationPlayed * progress,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "cycle_ring_progress"
    )

    LaunchedEffect(key1 = true) {
        animationPlayed = 1f
    }

    val phaseColor = when (currentPhase) {
        CyclePhase.MENSTRUAL -> AroaRose
        CyclePhase.FOLLICULAR -> AroaMauve
        CyclePhase.OVULATORY -> AroaViolet
        CyclePhase.LUTEAL -> AroaPeach
        CyclePhase.UNKNOWN -> MaterialTheme.colorScheme.outline
    }

    val phaseLabel = when (currentPhase) {
        CyclePhase.MENSTRUAL -> stringResource(R.string.phase_menstrual)
        CyclePhase.FOLLICULAR -> stringResource(R.string.phase_follicular)
        CyclePhase.OVULATORY -> stringResource(R.string.phase_ovulatory)
        CyclePhase.LUTEAL -> stringResource(R.string.phase_luteal)
        CyclePhase.UNKNOWN -> stringResource(R.string.phase_unknown)
    }

    val cdDescription = "Cycle Ring: Day $cycleDay of $totalCycleDays, $phaseLabel"

    Box(
        modifier = modifier
            .size(280.dp)
            .aspectRatio(1f)
            .semantics { contentDescription = cdDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            val strokeWidth = 18.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
            val arcSize = Size(diameter, diameter)

            // 1. Background full track
            drawArc(
                color = phaseColor.copy(alpha = 0.15f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // 2. Active Progress Arc
            val sweep = animatedProgress * 360f
            if (sweep > 0f) {
                drawArc(
                    color = phaseColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        // Center Typography
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = stringResource(R.string.label_cycle_day, cycleDay),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = phaseLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = phaseColor
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Countdown / Late Pill
            val statusText = when {
                daysLate != null && daysLate > 0 -> stringResource(R.string.label_period_late, daysLate)
                countdownDays == 0 -> stringResource(R.string.label_period_today)
                countdownDays != null -> stringResource(R.string.label_period_countdown, countdownDays)
                else -> ""
            }

            if (statusText.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (daysLate != null) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (daysLate != null) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

