package com.aroa.app.domain.usecase.reminder

import com.aroa.app.domain.model.Reminder
import com.aroa.app.domain.model.enums.ReminderType
import com.aroa.app.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalTime
import javax.inject.Inject

class GetRemindersUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository
) {
    operator fun invoke(): Flow<List<Reminder>> = reminderRepository.getAllReminders()
}

class ToggleReminderUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository
) {
    suspend operator fun invoke(type: ReminderType, enabled: Boolean) {
        reminderRepository.toggleReminder(type, enabled)
    }
}

class UpdateReminderTimeUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository
) {
    suspend operator fun invoke(type: ReminderType, time: LocalTime) {
        reminderRepository.updateReminderTime(type, time)
    }
}

class UpdateDiscreetModeUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository
) {
    suspend operator fun invoke(type: ReminderType, isDiscreet: Boolean) {
        reminderRepository.updateDiscreetMode(type, isDiscreet)
    }
}

