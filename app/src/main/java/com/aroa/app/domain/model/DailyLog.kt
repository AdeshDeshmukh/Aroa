package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.SleepQuality
import java.time.LocalDate

data class DailyLog(
    val id: String,
    val date: LocalDate,
    val notes: String? = null,
    val basalBodyTemperature: Float? = null, // Celsius
    val weight: Float? = null, // Kilograms
    val sleepHours: Float? = null,
    val sleepQuality: SleepQuality? = null,
    val waterIntakeMl: Int? = null,
    val selectedSymptomOptionIds: Set<String> = emptySet()
)

