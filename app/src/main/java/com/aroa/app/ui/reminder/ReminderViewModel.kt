package com.aroa.app.ui.reminder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.domain.model.enums.ReminderType
import com.aroa.app.domain.usecase.reminder.GetRemindersUseCase
import com.aroa.app.domain.usecase.reminder.ToggleReminderUseCase
import com.aroa.app.domain.usecase.reminder.UpdateDiscreetModeUseCase
import com.aroa.app.domain.usecase.reminder.UpdateReminderDaysBeforeUseCase
import com.aroa.app.domain.usecase.reminder.UpdateReminderTimeUseCase
import com.aroa.app.notification.reminderPrivacyMutex
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalTime

class ReminderViewModel(
    getRemindersUseCase: GetRemindersUseCase,
    private val toggleReminderUseCase: ToggleReminderUseCase,
    private val updateReminderTimeUseCase: UpdateReminderTimeUseCase,
    private val updateDiscreetModeUseCase: UpdateDiscreetModeUseCase,
    private val updateReminderDaysBeforeUseCase: UpdateReminderDaysBeforeUseCase
) : ViewModel() {

    val uiState: StateFlow<ReminderUiState> = getRemindersUseCase().map { list ->
        ReminderUiState(reminders = list, isLoading = false)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ReminderUiState(isLoading = true)
    )

    fun onToggleReminder(type: ReminderType, enabled: Boolean) {
        viewModelScope.launch {
            reminderPrivacyMutex.withLock { toggleReminderUseCase(type, enabled) }
        }
    }

    fun toggleReminder(type: ReminderType, enabled: Boolean) = onToggleReminder(type, enabled)

    fun onUpdateTime(type: ReminderType, time: LocalTime) {
        viewModelScope.launch {
            reminderPrivacyMutex.withLock { updateReminderTimeUseCase(type, time) }
        }
    }

    fun onUpdateDaysBefore(type: ReminderType, daysBefore: Int) {
        viewModelScope.launch {
            reminderPrivacyMutex.withLock { updateReminderDaysBeforeUseCase(type, daysBefore) }
        }
    }

    fun onToggleDiscreet(type: ReminderType, isDiscreet: Boolean, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                reminderPrivacyMutex.withLock {
                    updateDiscreetModeUseCase(type, isDiscreet)
                    onSaved()
                }
            }
        }
    }

    fun updateDiscreetMode(type: ReminderType, isDiscreet: Boolean, onSaved: () -> Unit = {}) =
        onToggleDiscreet(type, isDiscreet, onSaved)
}

