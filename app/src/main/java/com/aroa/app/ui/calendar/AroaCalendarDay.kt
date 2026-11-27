package com.aroa.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aroa.app.R
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.ui.theme.AroaBerry
import com.aroa.app.ui.theme.AroaMauve
import com.aroa.app.ui.theme.AroaRose
import com.aroa.app.ui.theme.AroaRoseSubtle
import com.aroa.app.ui.theme.CalendarFertileWindow
import com.aroa.app.ui.theme.CalendarFertileWindowGlow
import com.aroa.app.ui.theme.CalendarFollicular
import com.aroa.app.ui.theme.CalendarLuteal
import com.aroa.app.ui.theme.CalendarOvulationDay
import com.aroa.app.ui.theme.CalendarOvulationStar

@Composable
fun AroaCalendarDay(
    state: CalendarDayState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dayDescription = stringResource(
        R.string.calendar_day_label,
        state.date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() },
        state.date.month.name.lowercase().replaceFirstChar { it.uppercase() },
        state.date.dayOfMonth
    )

    val isFlowLogged = state.flowIntensity != null
    val flowDescription = state.flowIntensity?.let {
        stringResource(R.string.calendar_logged_flow, stringResource(it.labelResource))
    } ?: if (state.isPeriodPredicted) stringResource(R.string.calendar_predicted_period) else null

    val flowColor = when (state.flowIntensity) {
        FlowIntensity.SPOTTING -> AroaMauve.copy(alpha = 0.5f)
        FlowIntensity.LIGHT -> AroaRose.copy(alpha = 0.65f)
        FlowIntensity.MEDIUM -> AroaRose
        FlowIntensity.HEAVY -> AroaBerry
        null -> Color.Transparent
    }

    val contentColor = when {
        isFlowLogged -> Color.White
        state.isOvulationPredicted -> CalendarOvulationDay
        state.isPeriodPredicted -> AroaRose
        !state.isCurrentMonth -> MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
        state.isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    val fertileShape = when (state.fertileStripPosition) {
        FertileStripPosition.START -> RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
        FertileStripPosition.END -> RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)
        FertileStripPosition.MIDDLE -> RoundedCornerShape(0.dp)
        FertileStripPosition.SINGLE -> CircleShape
        null -> CircleShape
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(vertical = 2.dp)
            .semantics { contentDescription = listOfNotNull(dayDescription, flowDescription).joinToString(". ") },
        contentAlignment = Alignment.Center
    ) {
        // 1. Continuous Connected Fertile Window Strip Layer
        if (state.isFertileWindow && !isFlowLogged) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 3.dp)
                    .background(CalendarFertileWindowGlow, fertileShape)
            )
        }

        // 2. Day Cell Circle / Pill
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .then(
                    when {
                        state.isSelected -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        state.isToday -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        state.isOvulationPredicted && !isFlowLogged -> Modifier.border(1.5.dp, CalendarOvulationDay, CircleShape)
                        state.isPeriodPredicted && !isFlowLogged -> Modifier.border(1.5.dp, AroaRose.copy(alpha = 0.5f), CircleShape)
                        else -> Modifier
                    }
                )
                .background(
                    when {
                        isFlowLogged -> flowColor
                        state.isPeriodPredicted -> AroaRoseSubtle
                        state.isOvulationPredicted -> CalendarFertileWindowGlow
                        else -> Color.Transparent
                    },
                    CircleShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, radius = 18.dp),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = state.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (state.isToday || isFlowLogged || state.isOvulationPredicted) FontWeight.Bold else FontWeight.Normal,
                color = contentColor
            )
        }

        // 3. Subtle Watercolor Phase Dot or Peak Star below the day cell
        if (state.isCurrentMonth) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 1.dp)
            ) {
                when {
                    state.isOvulationPredicted && !isFlowLogged -> {
                        Text(
                            text = "★",
                            fontSize = 8.sp,
                            color = CalendarOvulationStar,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 8.sp
                        )
                    }
                    isFlowLogged || state.isPeriodPredicted -> {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .background(AroaRose, CircleShape)
                        )
                    }
                    state.cyclePhase == CyclePhase.FOLLICULAR -> {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .background(CalendarFollicular, CircleShape)
                        )
                    }
                    state.cyclePhase == CyclePhase.LUTEAL -> {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .background(CalendarLuteal, CircleShape)
                        )
                    }
                    state.isFertileWindow -> {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .background(CalendarFertileWindow, CircleShape)
                        )
                    }
                }
            }
        }
    }
}
