package com.aroa.app.ui.calendar

import app.cash.turbine.test
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.PeriodDay
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.PeriodDayRepository
import com.aroa.app.domain.usecase.calendar.LogPeriodDayUseCase
import com.aroa.app.domain.usecase.calendar.LogPeriodResult
import com.aroa.app.domain.usecase.calendar.RemovePeriodDayUseCase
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
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val cycleRepository: CycleRepository = mockk(relaxed = true)
    private val periodDayRepository: PeriodDayRepository = mockk(relaxed = true)
    private val logPeriodDayUseCase: LogPeriodDayUseCase = mockk(relaxed = true)
    private val removePeriodDayUseCase: RemovePeriodDayUseCase = mockk(relaxed = true)

    private lateinit var viewModel: CalendarViewModel

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { periodDayRepository.getAllPeriodDays() } returns flowOf(emptyList())
        coEvery { cycleRepository.getAllCycles() } returns flowOf(emptyList())
        viewModel = CalendarViewModel(
            cycleRepository,
            periodDayRepository,
            logPeriodDayUseCase,
            removePeriodDayUseCase
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `navigation changes current YearMonth correctly`() = runTest {
        val initialMonth = YearMonth.now()
        assertEquals(initialMonth, viewModel.uiState.value.currentYearMonth)

        viewModel.onNextMonth()
        assertEquals(initialMonth.plusMonths(1), viewModel.uiState.value.currentYearMonth)

        viewModel.onPreviousMonth()
        assertEquals(initialMonth, viewModel.uiState.value.currentYearMonth)
    }

    @Test
    fun `onDateSelected updates selectedDate and currentYearMonth if date is in different month`() = runTest {
        val targetDate = LocalDate.of(2027, 5, 15)
        viewModel.onDateSelected(targetDate)

        assertEquals(targetDate, viewModel.uiState.value.selectedDate)
        assertEquals(YearMonth.of(2027, 5), viewModel.uiState.value.currentYearMonth)
    }

    @Test
    fun `sheet open and dismiss toggles isPeriodLogSheetOpen`() = runTest {
        assertFalse(viewModel.uiState.value.isPeriodLogSheetOpen)

        viewModel.onOpenLogSheet()
        assertTrue(viewModel.uiState.value.isPeriodLogSheetOpen)

        viewModel.onDismissLogSheet()
        assertFalse(viewModel.uiState.value.isPeriodLogSheetOpen)
    }

    @Test
    fun `onSavePeriodLog invokes logPeriodDayUseCase`() = runTest {
        val today = LocalDate.now()
        val cycle = Cycle(id = "c-1", startDate = today)
        val periodDay = PeriodDay(id = "p-1", cycleId = "c-1", date = today, flowIntensity = FlowIntensity.HEAVY)

        coEvery {
            logPeriodDayUseCase(today, FlowIntensity.HEAVY, false)
        } returns LogPeriodResult.Success(cycle, periodDay)

        viewModel.onSavePeriodLog(FlowIntensity.HEAVY)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { logPeriodDayUseCase(today, FlowIntensity.HEAVY, false) }
        assertFalse(viewModel.uiState.value.isPeriodLogSheetOpen)
    }

    @Test
    fun `onRemovePeriodLog invokes removePeriodDayUseCase`() = runTest {
        val today = LocalDate.now()
        viewModel.onRemovePeriodLog()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { removePeriodDayUseCase(today) }
        assertFalse(viewModel.uiState.value.isPeriodLogSheetOpen)
    }

    @Test
    fun `spotting confirmation saves the original date while cancel does not write it`() = runTest {
        val date = LocalDate.now().minusDays(5)
        val cycle = Cycle("existing", date.minusDays(12))
        coEvery { logPeriodDayUseCase(date, FlowIntensity.HEAVY, false) } returns LogPeriodResult.ShortCycleWarning(12)
        coEvery { logPeriodDayUseCase(date, FlowIntensity.SPOTTING, false) } returns LogPeriodResult.Success(
            cycle, PeriodDay("spotting", cycle.id, date, FlowIntensity.SPOTTING)
        )

        viewModel.onDateSelected(date)
        viewModel.onSavePeriodLog(FlowIntensity.HEAVY)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onDismissShortCycleWarning()
        viewModel.onLogSpotting()
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 0) { logPeriodDayUseCase(any(), FlowIntensity.SPOTTING, any()) }

        viewModel.onSavePeriodLog(FlowIntensity.HEAVY)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onDateSelected(date.plusDays(1))
        viewModel.onLogSpotting()
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) { logPeriodDayUseCase(date, FlowIntensity.SPOTTING, false) }
        assertEquals(PeriodEditOutcome.SAVED, viewModel.periodEdits.value.outcome)
    }

    @Test
    fun `onDateSelected opens day detail sheet and dismiss closes it`() = runTest {
        val targetDate = LocalDate.now().plusDays(2)
        assertFalse(viewModel.uiState.value.isDayDetailSheetOpen)

        viewModel.onDateSelected(targetDate)
        assertTrue(viewModel.uiState.value.isDayDetailSheetOpen)

        viewModel.onDismissDayDetailSheet()
        assertFalse(viewModel.uiState.value.isDayDetailSheetOpen)
    }

    @Test
    fun `daysMap marks fertile window and ovulation when cycle history exists`() = runTest {
        val startDate = LocalDate.of(2026, 11, 1)
        val cycle = Cycle(id = "c-1", startDate = startDate, cycleLength = 28)
        coEvery { cycleRepository.getAllCycles() } returns flowOf(listOf(cycle))

        viewModel = CalendarViewModel(
            cycleRepository,
            periodDayRepository,
            logPeriodDayUseCase,
            removePeriodDayUseCase
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val map = viewModel.uiState.value.daysMap
        val ovulationDay = map[LocalDate.of(2026, 11, 15)]
        assertTrue(ovulationDay?.isOvulationPredicted == true)
        assertTrue(ovulationDay?.isFertileWindow == true)
    }
}

