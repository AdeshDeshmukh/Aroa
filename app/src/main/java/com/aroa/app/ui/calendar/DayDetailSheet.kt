package com.aroa.app.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.ui.theme.AroaBerry
import com.aroa.app.ui.theme.AroaCashmereTerracotta
import com.aroa.app.ui.theme.AroaMauve
import com.aroa.app.ui.theme.AroaNectarContainerLight
import com.aroa.app.ui.theme.AroaRose
import com.aroa.app.ui.theme.AroaSunriseLilac
import com.aroa.app.ui.theme.AroaSunriseLilacContainer
import com.aroa.app.ui.theme.AroaSunsetNectar
import com.aroa.app.ui.theme.CalendarFertileWindow
import com.aroa.app.ui.theme.CalendarOvulationDay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailSheet(
    date: LocalDate,
    cycleDayNumber: Int?,
    cyclePhase: CyclePhase?,
    flowIntensity: FlowIntensity?,
    isOvulationDay: Boolean,
    isFertileWindow: Boolean,
    isFertilitySuppressed: Boolean,
    sheetState: SheetState,
    onLogFlowClick: () -> Unit,
    onLogSymptomsClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            // Date Header & Cycle Day Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = date.format(dateFormatter),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (cycleDayNumber != null) "Cycle Day $cycleDayNumber" else "Cycle details",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Phase Chip Pill
                val (phaseText, phaseBg, phaseColor) = when {
                    flowIntensity != null -> Triple("Period Day", AroaRose.copy(alpha = 0.2f), AroaRose)
                    isOvulationDay -> Triple("Ovulation Day", AroaNectarContainerLight, CalendarOvulationDay)
                    isFertileWindow -> Triple("Fertile Window", AroaNectarContainerLight, AroaSunsetNectar)
                    cyclePhase == CyclePhase.FOLLICULAR -> Triple("Follicular Phase", AroaSunriseLilacContainer, AroaSunriseLilac)
                    cyclePhase == CyclePhase.LUTEAL -> Triple("Luteal Phase", AroaRose.copy(alpha = 0.15f), AroaCashmereTerracotta)
                    else -> Triple("Cycle Day", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = phaseBg,
                    border = BorderStroke(1.dp, phaseColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = phaseText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = phaseColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Hormonal & Wellbeing Guidance Card (Female Psychology Rooted)
            val guidanceText = when {
                flowIntensity != null -> "Rest, stay warm, and replenish hydration and iron. Your body is releasing and renewing."
                isOvulationDay -> "Estrogen peaks today. You may notice higher energy, glowing skin, and heightened social confidence."
                isFertileWindow -> "Estrogen is steadily rising, boosting endurance, motivation, and positive mood."
                cyclePhase == CyclePhase.FOLLICULAR -> "Fresh beginnings: Estrogen levels are rising, ushering in mental clarity and renewal."
                cyclePhase == CyclePhase.LUTEAL -> "Progesterone is high: Prioritize gentle movement, nourishing comfort foods, and restful sleep."
                else -> "Listen closely to your body's natural cues and log how you feel today."
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(20.dp)
                            .padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = guidanceText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Fertility Status Row
            if (!isFertilitySuppressed) {
                val fertilityLabel = when {
                    isOvulationDay -> "Peak Chance of Conception"
                    isFertileWindow -> "High Chance of Conception"
                    else -> "Low Chance of Conception"
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = if (isFertileWindow) AroaSunsetNectar else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = fertilityLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onLogFlowClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Opacity,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (flowIntensity != null) "Edit Flow" else "Log Period",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Button(
                    onClick = onLogSymptomsClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Log Vitals",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
