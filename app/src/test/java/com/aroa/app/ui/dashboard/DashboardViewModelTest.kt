package com.aroa.app.ui.dashboard

import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.usecase.calendar.LogPeriodDayUseCase
import com.aroa.app.domain.usecase.dashboard.DashboardData
import com.aroa.app.domain.usecase.dashboard.GetDashboardDataUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val getDashboardDataUseCase: GetDashboardDataUseCase = mockk(relaxed = true)
    private val logPeriodDayUseCase: LogPeriodDayUseCase = mockk(relaxed = true)

    private lateinit var viewModel: DashboardViewModel

    private val mockDashboardData = DashboardData(
        currentCycle = null,
        cycleDayNumber = 12,
        currentPhase = CyclePhase.FOLLICULAR,
        periodPrediction = null,
        countdownDays = 16,
        daysLate = null,
        isCurrentlyBleeding = false,
        totalCycleDays = 28,
        periodDuration = 5
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { getDashboardDataUseCase.invoke(any()) } returns flowOf(mockDashboardData)
        viewModel = DashboardViewModel(getDashboardDataUseCase, logPeriodDayUseCase)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `uiState emits values from GetDashboardDataUseCase`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(12, viewModel.uiState.value.cycleDay)
        assertEquals(28, viewModel.uiState.value.totalCycleDays)
        assertEquals(CyclePhase.FOLLICULAR, viewModel.uiState.value.currentPhase)
        assertEquals(16, viewModel.uiState.value.countdownDays)
        assertFalse(viewModel.uiState.value.isCurrentlyBleeding)
    }

    @Test
    fun `sheet open and dismiss toggles isPeriodLogSheetOpen`() = runTest {
        assertFalse(viewModel.uiState.value.isPeriodLogSheetOpen)

        viewModel.onOpenPeriodLogSheet()
        assertTrue(viewModel.uiState.value.isPeriodLogSheetOpen)

        viewModel.onDismissPeriodLogSheet()
        assertFalse(viewModel.uiState.value.isPeriodLogSheetOpen)
    }

    @Test
    fun `onSavePeriodLog invokes logPeriodDayUseCase with today date`() = runTest {
        viewModel.onSavePeriodLog(FlowIntensity.MEDIUM)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify {
            logPeriodDayUseCase(
                date = LocalDate.now(),
                flowIntensity = FlowIntensity.MEDIUM,
                forceCreateCycle = false
            )
        }
        assertFalse(viewModel.uiState.value.isPeriodLogSheetOpen)
    }
}

