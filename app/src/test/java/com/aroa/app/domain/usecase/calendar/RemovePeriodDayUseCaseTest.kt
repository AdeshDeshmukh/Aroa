package com.aroa.app.domain.usecase.calendar

import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.PeriodDay
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.PeriodDayRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

class RemovePeriodDayUseCaseTest {

    private val cycleRepository: CycleRepository = mockk(relaxed = true)
    private val periodDayRepository: PeriodDayRepository = mockk(relaxed = true)
    private lateinit var useCase: RemovePeriodDayUseCase

    @BeforeEach
    fun setUp() {
        useCase = RemovePeriodDayUseCase(cycleRepository, periodDayRepository)
    }

    @Test
    fun `removing non-existent period day does nothing`() = runTest {
        val date = LocalDate.of(2026, 10, 1)
        coEvery { periodDayRepository.getPeriodDayByDate(date) } returns null

        useCase(date)

        coVerify(exactly = 0) { periodDayRepository.deletePeriodDay(any()) }
    }

    @Test
    fun `removing period day deletes record and recalculates period duration`() = runTest {
        val day1 = LocalDate.of(2026, 10, 1)
        val day2 = LocalDate.of(2026, 10, 2)
        val day3 = LocalDate.of(2026, 10, 3)

        val periodDayToRemove = PeriodDay(id = "p-3", cycleId = "c-1", date = day3, flowIntensity = FlowIntensity.LIGHT)
        val cycle = Cycle(id = "c-1", startDate = day1, periodDuration = 3, periodEndDate = day3)

        val allDays = listOf(
            PeriodDay(id = "p-1", cycleId = "c-1", date = day1, flowIntensity = FlowIntensity.HEAVY),
            PeriodDay(id = "p-2", cycleId = "c-1", date = day2, flowIntensity = FlowIntensity.MEDIUM),
            periodDayToRemove
        )

        coEvery { periodDayRepository.getPeriodDayByDate(day3) } returns periodDayToRemove
        coEvery { cycleRepository.getCycleById("c-1") } returns cycle
        coEvery { periodDayRepository.getPeriodDaysForCycleOnce("c-1") } returns allDays

        useCase(day3)

        coVerify { periodDayRepository.deletePeriodDay(periodDayToRemove) }
        coVerify {
            cycleRepository.saveCycle(match {
                it.id == "c-1" && it.periodDuration == 2 && it.periodEnd == day2
            })
        }
    }
}

