package com.aroa.app.ui.reminder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.domain.model.enums.ReminderType
import com.aroa.app.domain.usecase.reminder.GetRemindersUseCase
import com.aroa.app.domain.usecase.reminder.ToggleReminderUseCase
import com.aroa.app.domain.usecase.reminder.UpdateDiscreetModeUseCase
import com.aroa.app.domain.usecase.reminder.UpdateReminderTimeUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime

class ReminderViewModel(
    getRemindersUseCase: GetRemindersUseCase,
    private val toggleReminderUseCase: ToggleReminderUseCase,
    private val updateReminderTimeUseCase: UpdateReminderTimeUseCase,
    private val updateDiscreetModeUseCase: UpdateDiscreetModeUseCase
) : ViewModel() {

    val uiState: StateFlow<ReminderUiState> = getRemindersUseCase().map { list ->
        ReminderUiState(reminders = list, isLoading = false)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReminderUiState(isLoading = true)
    )

    fun onToggleReminder(type: ReminderType, enabled: Boolean) {
        viewModelScope.launch {
            toggleReminderUseCase(type, enabled)
        }
    }

    fun toggleReminder(type: ReminderType, enabled: Boolean) = onToggleReminder(type, enabled)

    fun onUpdateTime(type: ReminderType, time: LocalTime) {
        viewModelScope.launch {
            updateReminderTimeUseCase(type, time)
        }
    }

    fun onToggleDiscreet(type: ReminderType, isDiscreet: Boolean) {
        viewModelScope.launch {
            updateDiscreetModeUseCase(type, isDiscreet)
        }
    }

    fun updateDiscreetMode(type: ReminderType, isDiscreet: Boolean) = onToggleDiscreet(type, isDiscreet)
}

