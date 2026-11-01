package com.aroa.app.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun MonthCalendarGrid(
    yearMonth: YearMonth,
    daysMap: Map<LocalDate, CalendarDayState>,
    selectedDate: LocalDate?,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    firstDayOfWeek: DayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek
) {
    val daysOfWeek = rememberDaysOfWeek(firstDayOfWeek)
    val gridDays = rememberGridDays(yearMonth, firstDayOfWeek)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Weekday Headers (e.g. S, M, T, W, T, F, S)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            daysOfWeek.forEach { dayOfWeek ->
                Text(
                    text = dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }

        // Calendar Week Rows
        val weeks = gridDays.chunked(7)
        weeks.forEach { weekDays ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                weekDays.forEach { date ->
                    val defaultState = CalendarDayState(
                        date = date,
                        isCurrentMonth = date.month == yearMonth.month,
                        isToday = date == LocalDate.now(),
                        isSelected = date == selectedDate
                    )
                    val dayState = (daysMap[date] ?: defaultState).copy(
                        isCurrentMonth = date.month == yearMonth.month,
                        isSelected = date == selectedDate
                    )

                    AroaCalendarDay(
                        state = dayState,
                        onClick = { onDayClick(date) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun rememberDaysOfWeek(firstDayOfWeek: DayOfWeek): List<DayOfWeek> {
    val days = DayOfWeek.values().toList()
    val startIndex = days.indexOf(firstDayOfWeek)
    return days.subList(startIndex, days.size) + days.subList(0, startIndex)
}

private fun rememberGridDays(yearMonth: YearMonth, firstDayOfWeek: DayOfWeek): List<LocalDate> {
    val firstOfMonth = yearMonth.atDay(1)
    val lastOfMonth = yearMonth.atEndOfMonth()

    // Find previous padding days
    var startDay = firstOfMonth
    while (startDay.dayOfWeek != firstDayOfWeek) {
        startDay = startDay.minusDays(1)
    }

    // Build the grid until we finish the last week
    val grid = mutableListOf<LocalDate>()
    var current = startDay
    while (current.isBefore(lastOfMonth) || current.dayOfWeek != firstDayOfWeek || grid.size % 7 != 0) {
        grid.add(current)
        current = current.plusDays(1)
    }
    return grid
}

