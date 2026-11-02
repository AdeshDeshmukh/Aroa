package com.aroa.app.domain.usecase.calendar

import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.PeriodDay
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.PeriodDayRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

class LogPeriodDayUseCaseTest {

    private val cycleRepository: CycleRepository = mockk(relaxed = true)
    private val periodDayRepository: PeriodDayRepository = mockk(relaxed = true)
    private lateinit var useCase: LogPeriodDayUseCase

    @BeforeEach
    fun setUp() {
        useCase = LogPeriodDayUseCase(cycleRepository, periodDayRepository)
    }

    @Test
    fun `logging day when period day already exists updates its flow intensity`() = runTest {
        val date = LocalDate.of(2026, 10, 1)
        val existing = PeriodDay(
            id = "p-1",
            cycleId = "c-1",
            date = date,
            flowIntensity = FlowIntensity.LIGHT
        )
        val cycle = Cycle(id = "c-1", startDate = date)

        coEvery { periodDayRepository.getPeriodDayByDate(date) } returns existing
        coEvery { cycleRepository.getCycleById("c-1") } returns cycle

        val result = useCase(date, FlowIntensity.HEAVY)

        assertTrue(result is LogPeriodResult.Success)
        coVerify { periodDayRepository.savePeriodDay(match { it.flowIntensity == FlowIntensity.HEAVY }) }
    }

    @Test
    fun `logging day after 28 days closes previous cycle and creates new cycle`() = runTest {
        val previousStart = LocalDate.of(2026, 10, 1)
        val newStart = LocalDate.of(2026, 10, 29)
        val previousCycle = Cycle(
            id = "c-old",
            startDate = previousStart,
            endDate = null
        )

        coEvery { periodDayRepository.getPeriodDayByDate(newStart) } returns null
        coEvery { cycleRepository.getCycleForDate(newStart) } returns previousCycle
        coEvery { cycleRepository.getAllCycles() } returns flowOf(listOf(previousCycle))
        coEvery { periodDayRepository.getPeriodDaysForCycleOnce(any()) } returns emptyList()

        val result = useCase(newStart, FlowIntensity.MEDIUM)

        assertTrue(result is LogPeriodResult.Success)
        // Verify previous cycle was closed on day before new cycle
        coVerify {
            cycleRepository.saveCycle(match {
                it.id == "c-old" && it.endDate == newStart.minusDays(1) && it.cycleLength == 28
            })
        }
    }

    @Test
    fun `logging day with gap under 21 days returns ShortCycleWarning when not forced`() = runTest {
        val cycleStart = LocalDate.of(2026, 10, 1)
        val breakDate = LocalDate.of(2026, 10, 15) // 14 days later
        val currentCycle = Cycle(
            id = "c-1",
            startDate = cycleStart,
            endDate = null
        )
        val initialPeriodDays = listOf(
            PeriodDay(id = "p-1", cycleId = "c-1", date = cycleStart, flowIntensity = FlowIntensity.HEAVY)
        )

        coEvery { periodDayRepository.getPeriodDayByDate(breakDate) } returns null
        coEvery { cycleRepository.getCycleForDate(breakDate) } returns currentCycle
        coEvery { cycleRepository.getAllCycles() } returns flowOf(listOf(currentCycle))
        coEvery { periodDayRepository.getPeriodDaysForCycleOnce("c-1") } returns initialPeriodDays

        val result = useCase(breakDate, FlowIntensity.HEAVY, forceCreateCycle = false)

        assertTrue(result is LogPeriodResult.ShortCycleWarning)
        val warning = result as LogPeriodResult.ShortCycleWarning
        assertEquals(14, warning.daysElapsed)
    }

    @Test
    fun `logging day with gap under 21 days succeeds when forceCreateCycle is true`() = runTest {
        val cycleStart = LocalDate.of(2026, 10, 1)
        val breakDate = LocalDate.of(2026, 10, 15) // 14 days later
        val currentCycle = Cycle(
            id = "c-1",
            startDate = cycleStart,
            endDate = null
        )
        val initialPeriodDays = listOf(
            PeriodDay(id = "p-1", cycleId = "c-1", date = cycleStart, flowIntensity = FlowIntensity.HEAVY)
        )

        coEvery { periodDayRepository.getPeriodDayByDate(breakDate) } returns null
        coEvery { cycleRepository.getCycleForDate(breakDate) } returns currentCycle
        coEvery { cycleRepository.getAllCycles() } returns flowOf(listOf(currentCycle))
        coEvery { periodDayRepository.getPeriodDaysForCycleOnce(any()) } returns initialPeriodDays

        val result = useCase(breakDate, FlowIntensity.HEAVY, forceCreateCycle = true)

        assertTrue(result is LogPeriodResult.Success)
        coVerify {
            cycleRepository.saveCycle(match {
                it.id == "c-1" && it.endDate == breakDate.minusDays(1)
            })
        }
    }
}

