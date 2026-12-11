package com.aroa.app.ui.symptom

import com.aroa.app.domain.model.SymptomCategory
import com.aroa.app.domain.model.enums.SleepQuality
import java.time.LocalDate

enum class SymptomSaveError { INVALID_TEMPERATURE, WRITE_FAILED, SLEEP_QUALITY_WRITE_FAILED }

data class SymptomUiState(
    val date: LocalDate = LocalDate.now(),
    val categories: List<SymptomCategory> = emptyList(),
    val selectedSymptomIds: Set<String> = emptySet(),
    val notes: String = "",
    val bbt: String = "",
    val sleepHours: Float? = null,
    val sleepQuality: SleepQuality? = null,
    val waterIntakeMl: Int = 0,
    val isLoading: Boolean = false,
    val saveError: SymptomSaveError? = null
)
