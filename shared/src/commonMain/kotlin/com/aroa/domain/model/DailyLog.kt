package com.aroa.domain.model

import kotlinx.datetime.LocalDate

data class DailyLog(
    val id: String,
    val date: LocalDate,
    val notes: String? = null,
    val basalBodyTemperature: Float? = null, // Celsius
    val weight: Float? = null, // Kilograms
    val sleepHours: Float? = null,
    val waterIntakeMl: Int? = null,
    val selectedSymptomOptionIds: Set<String> = emptySet()
)

