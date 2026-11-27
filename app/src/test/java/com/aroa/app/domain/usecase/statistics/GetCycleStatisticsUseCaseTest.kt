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

    @Test
    fun `all exclusions keep the chart and leave estimates unavailable`() = runTest {
        val start = LocalDate.of(2026, 9, 1)
        coEvery { cycleRepository.getAllCycles() } returns flowOf(listOf(
            Cycle("excluded", start, start.plusDays(27), 28, periodDuration = 5, isExcludedFromCalculations = true)
        ))

        val stats = useCase(TimeWindow.SIX_MONTHS, start.plusDays(28)).first()

        org.junit.jupiter.api.Assertions.assertNull(stats.averageCycleLength)
        org.junit.jupiter.api.Assertions.assertNull(stats.averagePeriodDuration)
        org.junit.jupiter.api.Assertions.assertNull(stats.regularity)
        assertEquals(1, stats.completedCycleCount)
        assertEquals(0, stats.usableCycleCount)
        assertTrue(stats.chartPoints.single().isExcluded)
    }

    @Test
    fun `weighted lengths and bleeding means report their separate sample sizes`() = runTest {
        val start = LocalDate.of(2025, 1, 1)
        coEvery { cycleRepository.getAllCycles() } returns flowOf((0..6).map { index ->
            val date = start.plusDays(index * 28L)
            Cycle("cycle-$index", date, date.plusDays(27), 28, periodDuration = if (index < 2) 5 else null)
        })

        val stats = useCase(TimeWindow.ALL_TIME, start.plusYears(1)).first()
        assertEquals(7, stats.usableCycleCount)
        assertEquals(6, stats.lengthSampleCount)
        assertEquals(2, stats.durationSampleCount)
    }
}

