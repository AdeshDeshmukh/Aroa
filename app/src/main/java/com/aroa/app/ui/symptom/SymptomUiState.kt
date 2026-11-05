package com.aroa.app.ui.symptom

import com.aroa.app.domain.model.SymptomCategory
import com.aroa.app.domain.model.enums.SleepQuality
import java.time.LocalDate

data class SymptomUiState(
    val date: LocalDate = LocalDate.now(),
    val categories: List<SymptomCategory> = emptyList(),
    val selectedSymptomIds: Set<String> = emptySet(),
    val notes: String = "",
    val bbt: String = "",
    val weight: String = "",
    val sleepHours: Float = 7.5f,
    val sleepQuality: SleepQuality? = null,
    val waterIntakeMl: Int = 0,
    val isLoading: Boolean = false
)

