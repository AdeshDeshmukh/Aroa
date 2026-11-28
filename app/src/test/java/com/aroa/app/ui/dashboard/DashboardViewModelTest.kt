package com.aroa.app.ui.dashboard

import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.PeriodDay
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.usecase.calendar.LogPeriodDayUseCase
import com.aroa.app.domain.usecase.calendar.LogPeriodResult
import com.aroa.app.domain.usecase.calendar.PeriodHistoryUndo
import com.aroa.app.domain.usecase.dashboard.DashboardData
import com.aroa.app.domain.usecase.dashboard.GetDashboardDataUseCase
import com.aroa.app.ui.animation.CeremonyType
import com.aroa.app.ui.calendar.PeriodEditOutcome
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val getDashboardDataUseCase: GetDashboardDataUseCase = mockk(relaxed = true)
    private val logPeriodDayUseCase: LogPeriodDayUseCase = mockk(relaxed = true)
    private val getSleepCycleTrendsUseCase: com.aroa.app.domain.usecase.sleep.GetSleepCycleTrendsUseCase = mockk(relaxed = true)
    private val dates = MutableStateFlow(LocalDate.now())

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
        coEvery { logPeriodDayUseCase(any(), any(), any()) } returns savedFlow(FlowIntensity.MEDIUM)
        coEvery { getDashboardDataUseCase.invoke(any()) } returns flowOf(mockDashboardData)
        coEvery { getSleepCycleTrendsUseCase.invoke(any(), any()) } returns flowOf(
            com.aroa.app.domain.model.sleep.SleepCycleTrendData(
                records = emptyList(),
                analysis = com.aroa.app.domain.model.sleep.SleepTrendAnalysis(
                    overallAverageHours = null,
                    loggedDaysCount = 0,
                    phaseSummaries = emptyMap()
                )
            )
        )
        viewModel = DashboardViewModel(getDashboardDataUseCase, logPeriodDayUseCase, getSleepCycleTrendsUseCase, dates)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `midnight opens the current date sleep window without changing its range`() = runTest {
        val first = dates.value
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { getSleepCycleTrendsUseCase(com.aroa.app.domain.model.sleep.SleepTrendRange.SEVEN_DAYS, first) }

        dates.value = first.plusDays(1)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(dates.value, viewModel.today.value)
        coVerify { getSleepCycleTrendsUseCase(com.aroa.app.domain.model.sleep.SleepTrendRange.SEVEN_DAYS, dates.value) }
    }

    @Test
    fun `uiState emits values from GetDashboardDataUseCase`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(12, viewModel.uiState.value.cycleDay)
        assertEquals(28, viewModel.uiState.value.totalCycleDays)
        assertEquals(CyclePhase.FOLLICULAR, viewModel.uiState.value.currentPhase)
        assertEquals(16, viewModel.uiState.value.countdownDays)
        assertFalse(viewModel.uiState.value.isCurrentlyBleeding)
        assertEquals(com.aroa.app.domain.model.enums.TrackingMode.MENSTRUAL, viewModel.uiState.value.trackingMode)
    }

    @Test
    fun `uiState emits pregnancy status when in pregnancy tracking mode`() = runTest {
        val pregnancyData = mockDashboardData.copy(
            trackingMode = com.aroa.app.domain.model.enums.TrackingMode.PREGNANCY,
            periodPrediction = null,
            countdownDays = null,
            daysLate = null,
            pregnancyStatus = com.aroa.app.domain.calculator.PregnancyCalculator.calculatePregnancyStatus(
                lmpDate = LocalDate.now().minusWeeks(10),
                today = LocalDate.now()
            )
        )
        coEvery { getDashboardDataUseCase.invoke(any()) } returns flowOf(pregnancyData)
        val vm = DashboardViewModel(getDashboardDataUseCase, logPeriodDayUseCase, getSleepCycleTrendsUseCase, dates)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(com.aroa.app.domain.model.enums.TrackingMode.PREGNANCY, vm.uiState.value.trackingMode)
        org.junit.jupiter.api.Assertions.assertNotNull(vm.uiState.value.pregnancyStatus)
        assertEquals(10, vm.uiState.value.pregnancyStatus?.gestationalAgeWeeks)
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

    @Test
    fun `dashboard waits for an actual short cycle commit before celebrating`() = runTest {
        coEvery { logPeriodDayUseCase(any(), FlowIntensity.HEAVY, false) } returns LogPeriodResult.ShortCycleWarning(12)
        coEvery { logPeriodDayUseCase(any(), FlowIntensity.HEAVY, true) } returns savedFlow(FlowIntensity.HEAVY, true)

        viewModel.onOpenPeriodLogSheet()
        viewModel.onSavePeriodLog(FlowIntensity.HEAVY)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(12, viewModel.periodEdits.value.pending?.daysElapsed)
        assertNull(viewModel.periodEdits.value.outcome)
        assertNull(viewModel.uiState.value.activeCeremony)

        viewModel.onConfirmShortCycle()
        testDispatcher.scheduler.advanceUntilIdle()
        assertNull(viewModel.periodEdits.value.pending)
        assertEquals(PeriodEditOutcome.SAVED, viewModel.periodEdits.value.outcome)
        assertEquals(CeremonyType.PERIOD_START, viewModel.uiState.value.activeCeremony)
    }

    @Test
    fun `a failed dashboard write keeps the sheet open and shows failure without a ceremony`() = runTest {
        coEvery { logPeriodDayUseCase(any(), any(), any()) } throws IllegalStateException("Synthetic storage failure")

        viewModel.onOpenPeriodLogSheet()
        viewModel.onSavePeriodLog(FlowIntensity.HEAVY)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isPeriodLogSheetOpen)
        assertEquals(PeriodEditOutcome.FAILED, viewModel.periodEdits.value.outcome)
        assertNull(viewModel.uiState.value.activeCeremony)
    }

    @Test
    fun `saving an unchanged flow keeps undo for the last actual write`() = runTest {
        val previous = mockk<PeriodHistoryUndo>()
        coEvery { logPeriodDayUseCase(any(), FlowIntensity.LIGHT, false) } returns
            savedFlow(FlowIntensity.LIGHT).copy(undo = previous)

        viewModel.onSavePeriodLog(FlowIntensity.LIGHT)
        testDispatcher.scheduler.advanceUntilIdle()

        coEvery { logPeriodDayUseCase(any(), FlowIntensity.LIGHT, false) } returns savedFlow(FlowIntensity.LIGHT)
        viewModel.onSavePeriodLog(FlowIntensity.LIGHT)
        testDispatcher.scheduler.advanceUntilIdle()

        assertSame(previous, viewModel.periodEdits.value.undo)
    }

    @Test
    fun `uiState emits hormonalInsight when provided by GetDashboardDataUseCase`() = runTest {
        val mockInsight = com.aroa.app.domain.model.DailyHormonalInsight(
            cycleDay = 12,
            cycleLength = 28,
            phase = CyclePhase.FOLLICULAR,
            subPhaseTitle = "Follicular Awakening",
            headline = "Estrogen Ascending",
            energyNarrative = "High focus",
            bodySignal = "Creamy cervical fluid",
            nutritionTip = "Cruciferous greens",
            movementTip = "Strength training",
            hormonalLevels = com.aroa.app.domain.model.HormonalLevelEstimates(
                estrogenPercent = 65,
                progesteronePercent = 10,
                lhPercent = 22,
                fshPercent = 45
            )
        )

        coEvery { getDashboardDataUseCase.invoke(any()) } returns flowOf(
            mockDashboardData.copy(hormonalInsight = mockInsight)
        )

        val vm = DashboardViewModel(getDashboardDataUseCase, logPeriodDayUseCase, getSleepCycleTrendsUseCase, dates)
        testDispatcher.scheduler.advanceUntilIdle()

        val insight = vm.uiState.value.hormonalInsight
        org.junit.jupiter.api.Assertions.assertNotNull(insight)
        assertEquals("Follicular Awakening", insight?.subPhaseTitle)
        assertEquals(65, insight?.hormonalLevels?.estrogenPercent)
    }

    private fun savedFlow(intensity: FlowIntensity, started: Boolean = false): LogPeriodResult.Success {
        val date = LocalDate.now()
        val cycle = Cycle("synthetic-cycle", date)
        return LogPeriodResult.Success(cycle, PeriodDay("synthetic-day", cycle.id, date, intensity), started)
    }
}

