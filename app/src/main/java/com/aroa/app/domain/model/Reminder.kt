package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.ReminderType
import java.time.LocalTime

data class Reminder(
    val id: String,
    val type: ReminderType,
    val isEnabled: Boolean,
    val timeOfDay: LocalTime,
    val daysBefore: Int? = null,
    val customTitle: String? = null,
    val isDiscreet: Boolean = true
)

