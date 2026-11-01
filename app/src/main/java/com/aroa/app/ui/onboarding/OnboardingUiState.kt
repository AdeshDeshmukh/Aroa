package com.aroa.app.ui.onboarding

import com.aroa.app.domain.model.enums.GoalType
import java.time.LocalDate

data class OnboardingUiState(
    val currentStep: Int = 0,
    val selectedGoal: GoalType = GoalType.TRACK_CYCLE,
    val lastPeriodStartDate: LocalDate = LocalDate.now().minusDays(14),
    val averageCycleLength: Int = 28,
    val averagePeriodDuration: Int = 5,
    val enableBiometricLock: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: String? = null
)
