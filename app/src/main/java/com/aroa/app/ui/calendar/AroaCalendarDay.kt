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
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.ui.theme.AroaBerry
import com.aroa.app.ui.theme.AroaMauve
import com.aroa.app.ui.theme.AroaRose
import com.aroa.app.ui.theme.AroaRoseSubtle
import com.aroa.app.ui.theme.CalendarFertileWindow
import com.aroa.app.ui.theme.CalendarFertileWindowGlow
import com.aroa.app.ui.theme.CalendarOvulationDay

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
            .semantics { contentDescription = dayDescription },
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
                        state.isPeriodPredicted -> Modifier.border(1.5.dp, AroaRose.copy(alpha = 0.6f), CircleShape)
                        state.isOvulationPredicted -> Modifier.border(1.5.dp, CalendarOvulationDay, CircleShape)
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
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(1.dp)
            ) {
                Text(
                    text = state.date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (state.isToday || isFlowLogged || state.isOvulationPredicted) FontWeight.Bold else FontWeight.Normal,
                    color = contentColor
                )

                // Sub-indicator: Cycle Day Number or Ovulation Beacon
                if (state.isOvulationPredicted && !isFlowLogged) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .background(CalendarOvulationDay, CircleShape)
                    )
                } else if (state.cycleDayNumber != null && !isFlowLogged && state.isCurrentMonth) {
                    Text(
                        text = state.cycleDayNumber.toString(),
                        fontSize = 8.sp,
                        color = if (state.isFertileWindow) CalendarFertileWindow else MaterialTheme.colorScheme.outline
                    )
                } else if (state.isPeriodPredicted) {
                    Text(
                        text = "exp",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Medium,
                        color = AroaRose
                    )
                }
            }
        }
    }
}
