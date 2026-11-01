package com.aroa.app.ui.reminder

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aroa.app.domain.model.Reminder
import com.aroa.app.domain.model.enums.ReminderType
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun ReminderCard(
    reminder: Reminder,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleDiscreet: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val timeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

    val (title, icon) = when (reminder.type) {
        ReminderType.PERIOD_APPROACHING -> Pair("Period Approaching", Icons.Default.CalendarMonth)
        ReminderType.PERIOD_LATE -> Pair("Late Period Reminder", Icons.Default.EditCalendar)
        ReminderType.FERTILE_WINDOW -> Pair("Fertile Window Reminder", Icons.Default.WaterDrop)
        ReminderType.LOG_SYMPTOMS -> Pair("Daily Symptom Check-in", Icons.Default.Notifications)
        ReminderType.PILL_REMINDER -> Pair("Pill / Medication Reminder", Icons.Default.Medication)
        ReminderType.CUSTOM -> Pair(reminder.customTitle ?: "Custom Reminder", Icons.Default.Notifications)
    }

    val scheduleSubtitle = when (reminder.type) {
        ReminderType.PERIOD_APPROACHING -> "${reminder.daysBefore ?: 2} days before at ${reminder.timeOfDay.format(timeFormatter)}"
        ReminderType.PERIOD_LATE -> "If 1+ days late at ${reminder.timeOfDay.format(timeFormatter)}"
        else -> "Daily at ${reminder.timeOfDay.format(timeFormatter)}"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = scheduleSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                Switch(
                    checked = reminder.isEnabled,
                    onCheckedChange = onToggleEnabled
                )
            }

            if (reminder.isEnabled) {
                Spacer(modifier = Modifier.height(12.dp))

                // Discreet Notification Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (reminder.isDiscreet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Discreet mode (locks health preview)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    Switch(
                        checked = reminder.isDiscreet,
                        onCheckedChange = onToggleDiscreet,
                        modifier = Modifier.size(width = 40.dp, height = 24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DiscreetModePrivacyCard(
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Privacy Guarantee: Discreet reminders show 'Aroa — You have a reminder' on your lock screen so sensitive cycle details are never exposed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

