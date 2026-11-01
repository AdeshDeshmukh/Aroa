package com.aroa.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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

    val flowColor = when (state.flowIntensity) {
        FlowIntensity.SPOTTING -> AroaMauve.copy(alpha = 0.5f)
        FlowIntensity.LIGHT -> AroaRose.copy(alpha = 0.65f)
        FlowIntensity.MEDIUM -> AroaRose
        FlowIntensity.HEAVY -> AroaBerry
        null -> Color.Transparent
    }

    val isFlowLogged = state.flowIntensity != null
    val contentColor = when {
        isFlowLogged -> Color.White
        !state.isCurrentMonth -> MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
        state.isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(CircleShape)
            .then(
                if (state.isSelected && !state.isToday) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                } else if (state.isToday) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                } else {
                    Modifier
                }
            )
            .background(flowColor, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = rememberRipple(bounded = true, radius = 20.dp),
                onClick = onClick
            )
            .semantics { contentDescription = dayDescription },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = state.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (state.isToday || isFlowLogged) FontWeight.Bold else FontWeight.Normal,
                color = contentColor
            )

            // Cycle day indicator or small dot if available and not full bleeding day
            if (state.cycleDayNumber != null && !isFlowLogged && state.isCurrentMonth) {
                Text(
                    text = state.cycleDayNumber.toString(),
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.outline
                )
            } else if (state.flowIntensity == FlowIntensity.SPOTTING) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .background(AroaRose, CircleShape)
                )
            }
        }
    }
}

