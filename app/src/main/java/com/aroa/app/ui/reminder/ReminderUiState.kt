package com.aroa.app.ui.reminder

import com.aroa.app.domain.model.Reminder

data class ReminderUiState(
    val reminders: List<Reminder> = emptyList(),
    val isLoading: Boolean = false
)

