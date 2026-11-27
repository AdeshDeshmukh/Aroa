package com.aroa.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.data.security.BiometricAuthManager
import com.aroa.app.domain.model.enums.GoalType
import com.aroa.app.domain.usecase.onboarding.CompleteOnboardingUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface OnboardingEvent {
    data object Completed : OnboardingEvent
    data class ShowError(val message: String) : OnboardingEvent
}

class OnboardingViewModel(
    private val completeOnboardingUseCase: CompleteOnboardingUseCase,
    private val biometricAuthManager: BiometricAuthManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private val _event = MutableSharedFlow<OnboardingEvent>()
    val event: SharedFlow<OnboardingEvent> = _event.asSharedFlow()

    fun onGoalSelected(goal: GoalType) {
        _uiState.update { it.copy(selectedGoal = goal) }
    }

    fun onDateSelected(date: LocalDate?) {
        _uiState.update { it.copy(lastPeriodStartDate = date) }
    }

    fun onCycleLengthChanged(length: Int) {
        _uiState.update { it.copy(averageCycleLength = length.coerceIn(21, 45)) }
    }

    fun onPeriodDurationChanged(duration: Int) {
        _uiState.update { it.copy(averagePeriodDuration = duration.coerceIn(2, 10)) }
    }

    fun onBiometricToggle(enabled: Boolean) {
        if (enabled && !biometricAuthManager.canAuthenticate()) {
            _uiState.update { it.copy(error = biometricAuthManager.unavailableMessage()) }
            return
        }
        _uiState.update { it.copy(enableBiometricLock = enabled, error = null) }
    }

    fun nextStep() {
        if (_uiState.value.currentStep < 2) {
            _uiState.update { it.copy(currentStep = it.currentStep + 1) }
        } else {
            completeOnboarding()
        }
    }

    fun previousStep() {
        if (_uiState.value.currentStep > 0) {
            _uiState.update { it.copy(currentStep = it.currentStep - 1) }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.isSubmitting) return@launch
            if (state.enableBiometricLock && !biometricAuthManager.canAuthenticate()) {
                _uiState.update { it.copy(error = biometricAuthManager.unavailableMessage()) }
                return@launch
            }
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            val result = completeOnboardingUseCase(
                goal = state.selectedGoal,
                lastPeriodStartDate = state.lastPeriodStartDate,
                averageCycleLength = state.averageCycleLength,
                averagePeriodDuration = state.averagePeriodDuration,
                enableBiometricLock = state.enableBiometricLock
            )
            if (result.isSuccess) {
                _event.emit(OnboardingEvent.Completed)
            } else {
                val message = "Could not save initial profile"
                _uiState.update { it.copy(isSubmitting = false, error = message) }
                _event.emit(OnboardingEvent.ShowError(message))
            }
        }
    }
}
