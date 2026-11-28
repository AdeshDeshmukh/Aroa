package com.aroa.app.ui.reminder

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.aroa.app.domain.notification.NotificationPayloadBuilder
import com.aroa.app.widget.AroaWidgetDataHelper
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aroa.app.R
import com.aroa.app.domain.model.Reminder
import com.aroa.app.domain.model.enums.ReminderType
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun ReminderCard(
    reminder: Reminder,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleDiscreet: (Boolean) -> Unit,
    onUpdateTime: ((LocalTime) -> Unit)? = null,
    onUpdateDaysBefore: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
    globalDiscreet: Boolean = false,
    requireAppUnlock: Boolean = false
) {
    val context = LocalContext.current
    val timeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    val preview = NotificationPayloadBuilder.buildPayload(
        type = reminder.type,
        isDiscreet = reminder.isDiscreet || globalDiscreet,
        daysBefore = reminder.daysBefore,
        customTitle = reminder.customTitle,
        requireAppUnlock = requireAppUnlock
    )

    val (title, icon) = when (reminder.type) {
        ReminderType.PERIOD_APPROACHING -> Pair("Period Approaching", Icons.Default.CalendarMonth)
        ReminderType.PERIOD_LATE -> Pair("Late Period Reminder", Icons.Default.EditCalendar)
        ReminderType.FERTILE_WINDOW -> Pair("Fertile Window Reminder", Icons.Default.WaterDrop)
        ReminderType.LOG_SYMPTOMS -> Pair("Daily Symptom Check-in", Icons.Default.Notifications)
        ReminderType.PILL_REMINDER -> Pair("Pill / Medication Reminder", Icons.Default.Medication)
        ReminderType.PHASE_TRANSITION -> Pair("Phase Transition Announcement", Icons.Default.CalendarMonth)
        ReminderType.SLEEP_PHASE_REMINDER -> Pair(stringResource(R.string.sleep_reminder_title), Icons.Default.AccessTime)
        ReminderType.NUTRITION_PHASE_REMINDER -> Pair("Phase Nutrition & Nourishment", Icons.Default.Notifications)
        ReminderType.HYGIENE_PHASE_REMINDER -> Pair("Sanctuary Care & Hygiene", Icons.Default.Shield)
        ReminderType.CUSTOM -> Pair(reminder.customTitle ?: "Custom Reminder", Icons.Default.Notifications)
    }

    val scheduleSubtitle = when (reminder.type) {
        ReminderType.PERIOD_APPROACHING -> "${reminder.daysBefore ?: 2} days before period at ${reminder.timeOfDay.format(timeFormatter)}"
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
            // Header: Icon + Title + Enable Toggle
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
                Spacer(modifier = Modifier.height(14.dp))

                // Time Configuration Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Notification time",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier.clickable {
                            TimePickerDialog(
                                context,
                                { _, hourOfDay, minute ->
                                    onUpdateTime?.invoke(LocalTime.of(hourOfDay, minute))
                                },
                                reminder.timeOfDay.hour,
                                reminder.timeOfDay.minute,
                                DateFormat.is24HourFormat(context)
                            ).show()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = reminder.timeOfDay.format(timeFormatter),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Days before selector (for PERIOD_APPROACHING)
                if (reminder.type == ReminderType.PERIOD_APPROACHING) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Notify:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        listOf(1, 2, 3, 5).forEach { days ->
                            val isSelected = (reminder.daysBefore ?: 2) == days
                            FilterChip(
                                selected = isSelected,
                                onClick = { onUpdateDaysBefore?.invoke(days) },
                                label = {
                                    Text(
                                        text = "${days}d before",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Discreet Notification Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (reminder.isDiscreet) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null,
                            tint = if (reminder.isDiscreet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Discreet mode",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.reminder_display_preview, preview.title, preview.body),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    Switch(
                        checked = reminder.isDiscreet,
                        onCheckedChange = onToggleDiscreet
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
    val privateWidget = remember { AroaWidgetDataHelper.computeWidgetData(isDiscreet = true) }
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
                text = stringResource(
                    R.string.discreet_display_preview,
                    NotificationPayloadBuilder.DISCREET_TITLE,
                    NotificationPayloadBuilder.DISCREET_BODY,
                    privateWidget.dayHeadline,
                    privateWidget.phaseBadge,
                    privateWidget.countdownText,
                    privateWidget.actionText
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}
