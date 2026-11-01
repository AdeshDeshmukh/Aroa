package com.aroa.ui.reminder

import com.aroa.domain.model.Reminder

data class ReminderUiState(
    val reminders: List<Reminder> = emptyList(),
    val isLoading: Boolean = false
)

