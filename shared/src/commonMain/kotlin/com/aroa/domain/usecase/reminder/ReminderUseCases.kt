package com.aroa.domain.usecase.reminder

import com.aroa.domain.model.Reminder
import com.aroa.domain.model.enums.ReminderType
import com.aroa.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalTime

class GetRemindersUseCase constructor(
    private val reminderRepository: ReminderRepository
) {
    operator fun invoke(): Flow<List<Reminder>> = reminderRepository.getAllReminders()
}

class ToggleReminderUseCase constructor(
    private val reminderRepository: ReminderRepository
) {
    suspend operator fun invoke(type: ReminderType, enabled: Boolean) {
        reminderRepository.toggleReminder(type, enabled)
    }
}

class UpdateReminderTimeUseCase constructor(
    private val reminderRepository: ReminderRepository
) {
    suspend operator fun invoke(type: ReminderType, time: LocalTime) {
        reminderRepository.updateReminderTime(type, time)
    }
}

class UpdateDiscreetModeUseCase constructor(
    private val reminderRepository: ReminderRepository
) {
    suspend operator fun invoke(type: ReminderType, isDiscreet: Boolean) {
        reminderRepository.updateDiscreetMode(type, isDiscreet)
    }
}

