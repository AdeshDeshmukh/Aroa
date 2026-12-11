package com.aroa.app.ui.dashboard

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
    cycleDay: Int?,
    totalCycleDays: Int?,
    currentPhase: CyclePhase,
    countdownDays: Int?,
    daysLate: Int?,
    isPeriodLogged: Boolean,
    modifier: Modifier = Modifier
) {
    var animationPlayed by remember { mutableFloatStateOf(0f) }
    val progress = if (cycleDay != null && totalCycleDays != null && totalCycleDays > 0) {
        (cycleDay.toFloat() / totalCycleDays).coerceIn(0f, 1f)
    } else 0f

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
        CyclePhase.UNKNOWN -> null
    }

    val dayLabel = if (cycleDay == null) {
        stringResource(R.string.dashboard_cycle_start_here)
    } else {
        stringResource(R.string.label_cycle_day, cycleDay)
    }

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val ringSize = minOf(maxWidth, 224.dp)
        val placeDayInRing = maxWidth >= 180.dp && LocalDensity.current.fontScale <= 1.3f
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.width(ringSize).aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    val strokeWidth = 18.dp.toPx()
                    val diameter = (size.minDimension - strokeWidth).coerceAtLeast(0f)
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

                if (placeDayInRing) CycleDayLabel(dayLabel, Modifier.padding(horizontal = 38.dp))
            }
            if (!placeDayInRing) CycleDayLabel(dayLabel)
            if (phaseLabel != null) {
                Text(
                    text = if (isPeriodLogged) stringResource(R.string.dashboard_recorded_bleeding)
                        else stringResource(R.string.dashboard_estimated_phase, phaseLabel),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }

            val status = when {
                daysLate != null && daysLate > 0 -> stringResource(R.string.label_period_late, daysLate)
                countdownDays == 0 -> stringResource(R.string.label_period_today)
                countdownDays != null -> stringResource(R.string.label_period_countdown, countdownDays)
                else -> null
            }
            if (status != null) {
                Spacer(Modifier.height(8.dp))
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CycleDayLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
}
