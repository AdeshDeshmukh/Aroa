package com.aroa.app.ui.onboarding

import app.cash.turbine.test
import com.aroa.app.domain.model.enums.GoalType
import com.aroa.app.domain.usecase.onboarding.CompleteOnboardingUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val completeOnboardingUseCase = mockk<CompleteOnboardingUseCase>()
    private lateinit var viewModel: OnboardingViewModel

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = OnboardingViewModel(completeOnboardingUseCase)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should update goal when selected`() {
        viewModel.onGoalSelected(GoalType.TRY_TO_CONCEIVE)
        assertEquals(GoalType.TRY_TO_CONCEIVE, viewModel.uiState.value.selectedGoal)
    }

    @Test
    fun `should advance steps and complete when reaching final step`() = runTest(testDispatcher) {
        coEvery { completeOnboardingUseCase(any(), any(), any(), any(), any()) } returns Result.success(Unit)

        assertEquals(0, viewModel.uiState.value.currentStep)

        viewModel.nextStep()
        assertEquals(1, viewModel.uiState.value.currentStep)

        viewModel.nextStep()
        assertEquals(2, viewModel.uiState.value.currentStep)

        viewModel.event.test {
            viewModel.nextStep() // Triggers completeOnboarding
            testDispatcher.scheduler.advanceUntilIdle()

            val event = awaitItem()
            assertEquals(OnboardingEvent.Completed, event)
        }
    }

    @Test
    fun `should clamp cycle length between 21 and 45 days`() {
        viewModel.onCycleLengthChanged(10) // below min
        assertEquals(21, viewModel.uiState.value.averageCycleLength)

        viewModel.onCycleLengthChanged(60) // above max
        assertEquals(45, viewModel.uiState.value.averageCycleLength)

        viewModel.onCycleLengthChanged(30)
        assertEquals(30, viewModel.uiState.value.averageCycleLength)
    }

    @Test
    fun `should clamp period duration between 2 and 10 days`() {
        viewModel.onPeriodDurationChanged(1) // below min
        assertEquals(2, viewModel.uiState.value.averagePeriodDuration)

        viewModel.onPeriodDurationChanged(15) // above max
        assertEquals(10, viewModel.uiState.value.averagePeriodDuration)

        viewModel.onPeriodDurationChanged(6)
        assertEquals(6, viewModel.uiState.value.averagePeriodDuration)
    }
}
