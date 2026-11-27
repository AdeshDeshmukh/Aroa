package com.aroa.app.domain.usecase.dashboard

import app.cash.turbine.test
import com.aroa.app.data.local.datastore.UserPreferences
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.PeriodDay
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.model.enums.TemperatureUnit
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.PeriodDayRepository
import com.aroa.app.domain.repository.UserProfileRepository
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GetDashboardDataUseCaseTest {
    @Test
    fun `saved spotting and undo are observed when the cycle row does not change`() = runTest {
        val today = LocalDate.of(2026, 2, 1)
        val cycle = Cycle("cycle", today.minusDays(12), periodDuration = 5)
        val cycles = mockk<CycleRepository>()
        every { cycles.observeCurrentCycle() } returns flowOf(cycle)
        every { cycles.getAllCycles() } returns flowOf(listOf(cycle))
        val periodDays = mockk<PeriodDayRepository>()
        val observations = MutableStateFlow<List<PeriodDay>>(emptyList())
        every { periodDays.getPeriodDaysBetween(today, today) } returns observations
        val profiles = mockk<UserProfileRepository>()
        every { profiles.getUserProfile() } returns flowOf(null)
        val preferences = mockk<UserPreferencesDataStore>()
        every { preferences.userPreferences } returns flowOf(
            UserPreferences(true, "SYSTEM", TemperatureUnit.CELSIUS, 14, true, false)
        )

        GetDashboardDataUseCase(cycles, periodDays, profiles, preferences)(today).test {
            assertFalse(awaitItem().isCurrentlyBleeding)
            observations.value = listOf(PeriodDay("spot", cycle.id, today, FlowIntensity.SPOTTING))
            val saved = awaitItem()
            assertTrue(saved.isCurrentlyBleeding)
            assertEquals(FlowIntensity.SPOTTING, saved.loggedFlowIntensity)
            observations.value = emptyList()
            val undone = awaitItem()
            assertFalse(undone.isCurrentlyBleeding)
            assertNull(undone.loggedFlowIntensity)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
