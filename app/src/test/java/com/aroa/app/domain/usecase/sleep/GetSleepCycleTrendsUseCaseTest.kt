package com.aroa.app.domain.usecase.sleep

import com.aroa.app.data.local.datastore.UserPreferences
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.DailyLog
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.SleepQuality
import com.aroa.app.domain.model.enums.TemperatureUnit
import com.aroa.app.domain.model.enums.TrackingMode
import com.aroa.app.domain.model.sleep.SleepTrendRange
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.DailyLogRepository
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class GetSleepCycleTrendsUseCaseTest {
    private val dailyLogs = mockk<DailyLogRepository>()
    private val cycles = mockk<CycleRepository>()
    private val preferences = mockk<UserPreferencesDataStore>()
    private val useCase = GetSleepCycleTrendsUseCase(dailyLogs, cycles, preferences)
    private val today = LocalDate.of(2026, 11, 20)
    private val currentStart = today.minusDays(3)
    private val historical = Cycle(
        id = "previous",
        startDate = currentStart.minusDays(26),
        endDate = currentStart.minusDays(1),
        cycleLength = 26,
        periodDuration = 4
    )
    private val current = Cycle(id = "current", startDate = currentStart, periodDuration = 2)

    @Test
    fun `zero is a recorded duration and missing durations stay empty`() = runTest {
        setup(emptyList(), listOf(
            DailyLog(id = "zero", date = today, sleepHours = 0f),
            DailyLog(id = "rating", date = today.minusDays(1), sleepQuality = SleepQuality.OKAY)
        ))
        val result = useCase(today = today).first()

        assertEquals(7, result.records.size)
        assertEquals(1, result.analysis.loggedDaysCount)
        assertEquals(0f, result.analysis.overallAverageHours)
        assertEquals(0f, result.records.last().hours)
        assertNull(result.records[result.records.lastIndex - 1].hours)
        assertEquals(SleepQuality.OKAY, result.records[result.records.lastIndex - 1].quality)
        assertEquals(setOf(CyclePhase.UNKNOWN), result.records.map { it.phase }.toSet())
    }

    @Test
    fun `a night uses its containing cycle and reports the number of observations`() = runTest {
        setup(listOf(current, historical), listOf(
            DailyLog(id = "previous", date = currentStart.minusDays(2), sleepHours = 6.5f),
            DailyLog(id = "current", date = currentStart, sleepHours = 7.5f),
            DailyLog(id = "after", date = today, sleepHours = 8.5f)
        ))
        val result = useCase(range = SleepTrendRange.FOURTEEN_DAYS, today = today).first()
        val records = result.records.associateBy { it.date }

        assertEquals(14, records.size)
        assertEquals(CyclePhase.LUTEAL, records.getValue(currentStart.minusDays(2)).phase)
        assertEquals(CyclePhase.MENSTRUAL, records.getValue(currentStart).phase)
        assertEquals(CyclePhase.UNKNOWN, records.getValue(today).phase)
        assertEquals(1, result.analysis.phaseSummaries.getValue(CyclePhase.LUTEAL).loggedDays)
        assertEquals(6.5f, result.analysis.phaseSummaries.getValue(CyclePhase.LUTEAL).averageHours)
        assertEquals(7.5f, result.analysis.overallAverageHours)
    }

    @Test
    fun `gaps exclusions and non-cycle modes leave phase unknown`() = runTest {
        setup(
            listOf(current, historical.copy(endDate = currentStart.minusDays(3))),
            emptyList()
        )
        val gap = useCase(today = today).first()
        assertEquals(CyclePhase.UNKNOWN, gap.records.first { it.date == currentStart.minusDays(2) }.phase)
        assertNull(gap.analysis.overallAverageHours)

        setup(listOf(current, historical.copy(isExcludedFromCalculations = true)), emptyList())
        val excluded = useCase(today = today).first()
        assertEquals(CyclePhase.UNKNOWN, excluded.records.first { it.date == currentStart.minusDays(2) }.phase)

        setup(listOf(current, historical), emptyList(), mode = TrackingMode.PREGNANCY)
        assertEquals(setOf(CyclePhase.UNKNOWN), useCase(today = today).first().records.map { it.phase }.toSet())
    }

    private fun setup(items: List<Cycle>, logs: List<DailyLog>, mode: TrackingMode = TrackingMode.MENSTRUAL) {
        every { dailyLogs.getDailyLogsInRange(any(), today) } returns flowOf(logs)
        every { cycles.getAllCycles() } returns flowOf(items)
        every { preferences.userPreferences } returns flowOf(
            UserPreferences(true, "SYSTEM", TemperatureUnit.CELSIUS, 14, true, false, trackingMode = mode)
        )
    }
}
