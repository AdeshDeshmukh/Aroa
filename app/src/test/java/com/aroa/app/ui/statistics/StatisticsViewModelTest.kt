package com.aroa.app.ui.statistics

import com.aroa.app.domain.model.BbtThermalShiftResult
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.CyclePatternReport
import com.aroa.app.domain.model.CycleStatistics
import com.aroa.app.domain.model.enums.CycleRegularity
import com.aroa.app.domain.model.enums.TimeWindow
import com.aroa.app.domain.usecase.statistics.AnalyzeSymptomPatternsUseCase
import com.aroa.app.domain.usecase.statistics.GetBbtThermalShiftUseCase
import com.aroa.app.domain.usecase.statistics.GetCycleHistoryUseCase
import com.aroa.app.domain.usecase.statistics.GetCycleStatisticsUseCase
import com.aroa.app.domain.usecase.statistics.ToggleExcludeCycleUseCase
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
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val getCycleStatisticsUseCase: GetCycleStatisticsUseCase = mockk(relaxed = true)
    private val getCycleHistoryUseCase: GetCycleHistoryUseCase = mockk(relaxed = true)
    private val toggleExcludeCycleUseCase: ToggleExcludeCycleUseCase = mockk(relaxed = true)
    private val analyzeSymptomPatternsUseCase: AnalyzeSymptomPatternsUseCase = mockk(relaxed = true)
    private val getBbtThermalShiftUseCase: GetBbtThermalShiftUseCase = mockk(relaxed = true)

    private lateinit var viewModel: StatisticsViewModel

    private val mockStats = CycleStatistics(
        averageCycleLength = 28.5,
        averagePeriodDuration = 5.0,
        minCycleLength = 28,
        maxCycleLength = 29,
        regularity = CycleRegularity.REGULAR,
        completedCycleCount = 2,
        chartPoints = emptyList()
    )

    private val mockHistory = listOf(
        Cycle(
            id = "c1",
            startDate = LocalDate.of(2026, 9, 1),
            endDate = LocalDate.of(2026, 9, 29),
            cycleLength = 28,
            periodDuration = 5
        )
    )

    private val mockReport = CyclePatternReport(
        recurringSymptoms = emptyList(),
        anomalies = emptyList(),
        completedCyclesCount = 2,
        hasSufficientData = true
    )

    private val mockBbt = BbtThermalShiftResult(
        dataPoints = emptyList(),
        hasTemperatureShift = true,
        shiftStartCycleDay = 14
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { getCycleStatisticsUseCase(any(), any()) } returns flowOf(mockStats)
        coEvery { getCycleHistoryUseCase() } returns flowOf(mockHistory)
        coEvery { analyzeSymptomPatternsUseCase() } returns flowOf(mockReport)
        coEvery { getBbtThermalShiftUseCase() } returns flowOf(mockBbt)

        viewModel = StatisticsViewModel(
            getCycleStatisticsUseCase,
            getCycleHistoryUseCase,
            toggleExcludeCycleUseCase,
            analyzeSymptomPatternsUseCase,
            getBbtThermalShiftUseCase
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `uiState emits statistics and cycle history`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(28.5, viewModel.uiState.value.statistics?.averageCycleLength)
        assertEquals(1, viewModel.uiState.value.historyCycles.size)
        assertEquals(TimeWindow.SIX_MONTHS, viewModel.uiState.value.selectedTimeWindow)
    }

    @Test
    fun `onTimeWindowSelected updates time window state`() = runTest {
        viewModel.onTimeWindowSelected(TimeWindow.ONE_YEAR)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(TimeWindow.ONE_YEAR, viewModel.uiState.value.selectedTimeWindow)
    }

    @Test
    fun `onToggleExcludeCycle invokes toggleExcludeCycleUseCase`() = runTest {
        viewModel.onToggleExcludeCycle("c1")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { toggleExcludeCycleUseCase("c1") }
    }

    @Test
    fun `uiState emits patternReport from AnalyzeSymptomPatternsUseCase`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        org.junit.jupiter.api.Assertions.assertNotNull(viewModel.uiState.value.patternReport)
        assertEquals(2, viewModel.uiState.value.patternReport?.completedCyclesCount)
        org.junit.jupiter.api.Assertions.assertTrue(viewModel.uiState.value.patternReport?.hasSufficientData == true)
    }

    @Test
    fun `uiState emits bbtResult from GetBbtThermalShiftUseCase`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val bbt = viewModel.uiState.value.bbtResult
        org.junit.jupiter.api.Assertions.assertNotNull(bbt)
        org.junit.jupiter.api.Assertions.assertTrue(bbt?.hasTemperatureShift == true)
        assertEquals(14, bbt?.shiftStartCycleDay)
    }
}

