package com.aroa.domain.model

import com.aroa.domain.model.enums.ReminderType
import kotlinx.datetime.LocalTime

data class Reminder(
    val id: String,
    val type: ReminderType,
    val isEnabled: Boolean,
    val timeOfDay: LocalTime,
    val daysBefore: Int? = null,
    val customTitle: String? = null,
    val isDiscreet: Boolean = true
)

