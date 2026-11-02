package com.aroa.app.domain.usecase.statistics

import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.enums.TimeWindow
import com.aroa.app.domain.repository.CycleRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

class GetCycleStatisticsUseCaseTest {

    private val cycleRepository: CycleRepository = mockk(relaxed = true)
    private lateinit var useCase: GetCycleStatisticsUseCase

    @BeforeEach
    fun setUp() {
        useCase = GetCycleStatisticsUseCase(cycleRepository)
    }

    @Test
    fun `statistics computes correct averages and min max lengths`() = runTest {
        val today = LocalDate.of(2026, 11, 1)

        val completedCycles = listOf(
            Cycle(
                id = "c1",
                startDate = LocalDate.of(2026, 8, 1),
                endDate = LocalDate.of(2026, 8, 28),
                cycleLength = 28,
                periodDuration = 5
            ),
            Cycle(
                id = "c2",
                startDate = LocalDate.of(2026, 8, 29),
                endDate = LocalDate.of(2026, 9, 27),
                cycleLength = 30,
                periodDuration = 5
            )
        )

        coEvery { cycleRepository.getAllCycles() } returns flowOf(completedCycles)

        val stats = useCase(TimeWindow.SIX_MONTHS, today).first()

        assertEquals(2, stats.completedCycleCount)
        assertEquals(28, stats.minCycleLength)
        assertEquals(30, stats.maxCycleLength)
        assertEquals(5.0, stats.averagePeriodDuration)
        assertEquals(2, stats.chartPoints.size)
    }

    @Test
    fun `excluded cycles are omitted from calculation averages`() = runTest {
        val today = LocalDate.of(2026, 11, 1)

        val completedCycles = listOf(
            Cycle(
                id = "c1",
                startDate = LocalDate.of(2026, 8, 1),
                endDate = LocalDate.of(2026, 8, 28),
                cycleLength = 28,
                periodDuration = 5
            ),
            Cycle(
                id = "c2",
                startDate = LocalDate.of(2026, 8, 29),
                endDate = LocalDate.of(2026, 10, 15),
                cycleLength = 48,
                periodDuration = 6,
                isExcludedFromCalculations = true // Outlier excluded by user
            )
        )

        coEvery { cycleRepository.getAllCycles() } returns flowOf(completedCycles)

        val stats = useCase(TimeWindow.SIX_MONTHS, today).first()

        // Average should only consider c1 (28 days)
        assertEquals(28.0, stats.averageCycleLength)
        // Chart points should still show c2 with isExcluded = true
        assertTrue(stats.chartPoints.any { it.isExcluded })
    }
}

