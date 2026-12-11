package com.aroa.app.ui.symptom

import com.aroa.app.domain.model.DailyLog
import com.aroa.app.domain.model.DailyLogChange
import com.aroa.app.domain.model.SymptomCategory
import com.aroa.app.domain.model.SymptomOption
import com.aroa.app.domain.model.enums.SleepQuality
import com.aroa.app.domain.usecase.symptom.GetDailyLogUseCase
import com.aroa.app.domain.usecase.symptom.GetSymptomCatalogUseCase
import com.aroa.app.domain.usecase.symptom.SaveDailyLogDetailsUseCase
import com.aroa.app.domain.usecase.symptom.ToggleSymptomUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class SymptomViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val getSymptomCatalogUseCase: GetSymptomCatalogUseCase = mockk(relaxed = true)
    private val getDailyLogUseCase: GetDailyLogUseCase = mockk(relaxed = true)
    private val toggleSymptomUseCase: ToggleSymptomUseCase = mockk(relaxed = true)
    private val saveDailyLogDetailsUseCase: SaveDailyLogDetailsUseCase = mockk(relaxed = true)

    private lateinit var viewModel: SymptomViewModel

    private val mockCategories = listOf(
        SymptomCategory(
            id = "cat_pain",
            name = "Pain",
            icon = "🤕",
            color = "#FF5252",
            sortOrder = 1,
            options = listOf(SymptomOption("opt_cramps", "cat_pain", "Cramps", 1))
        )
    )

    private val mockDailyLog = DailyLog(
        id = "log-1",
        date = LocalDate.now(),
        notes = "Felt slightly fatigued",
        waterIntakeMl = 500,
        sleepHours = 8.0f,
        selectedSymptomOptionIds = setOf("opt_cramps")
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { getSymptomCatalogUseCase() } returns flowOf(mockCategories)
        coEvery { getDailyLogUseCase(any()) } returns flowOf(mockDailyLog)

        viewModel = SymptomViewModel(
            getSymptomCatalogUseCase,
            getDailyLogUseCase,
            toggleSymptomUseCase,
            saveDailyLogDetailsUseCase
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `uiState emits categories and existing daily log data`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.categories.size)
        assertEquals(setOf("opt_cramps"), viewModel.uiState.value.selectedSymptomIds)
        assertEquals("Felt slightly fatigued", viewModel.uiState.value.notes)
        assertEquals(500, viewModel.uiState.value.waterIntakeMl)
    }

    @Test
    fun `onToggleSymptom triggers toggleSymptomUseCase`() = runTest {
        viewModel.onToggleSymptom("opt_cramps")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { toggleSymptomUseCase(any(), "opt_cramps") }
    }

    @Test
    fun `water changes write only the dated water delta`() = runTest {
        viewModel.onIncrementWater()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { saveDailyLogDetailsUseCase(mockDailyLog.date, listOf(DailyLogChange.Water(250))) }
        viewModel.onDecrementWater()
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { saveDailyLogDetailsUseCase(mockDailyLog.date, listOf(DailyLogChange.Water(-250))) }
    }

    @Test
    fun `sleep quality feedback runs only after a successful write`() = runTest {
        val date = mockDailyLog.date
        var confirmations = 0

        viewModel.recordSleepQuality(date, SleepQuality.OKAY) { confirmations++ }
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, confirmations)
        coVerify { saveDailyLogDetailsUseCase(date, listOf(DailyLogChange.SleepRating(SleepQuality.OKAY))) }

        coEvery { saveDailyLogDetailsUseCase(date, listOf(DailyLogChange.SleepRating(SleepQuality.DISTURBED))) } throws
            IllegalStateException("Write failed")
        viewModel.recordSleepQuality(date, SleepQuality.DISTURBED) { confirmations++ }
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, confirmations)
        assertEquals(SymptomSaveError.SLEEP_QUALITY_WRITE_FAILED, viewModel.uiState.value.saveError)
    }

    @Test
    fun `switching dates drops an unfinished draft and leaves absent sleep empty`() = runTest {
        val next = mockDailyLog.date.minusDays(2)
        coEvery { getDailyLogUseCase(next) } returns flowOf(null)
        viewModel.onNotesChanged("Draft for the first date")
        viewModel.onDateSelected(next)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(next, viewModel.uiState.value.date)
        assertEquals("", viewModel.uiState.value.notes)
        assertNull(viewModel.uiState.value.sleepHours)
        viewModel.onIncrementWater()
        viewModel.onSleepHoursChanged(0f)
        viewModel.saveVitals()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { saveDailyLogDetailsUseCase(next, listOf(DailyLogChange.Water(250))) }
        coVerify(exactly = 1) { saveDailyLogDetailsUseCase(next, listOf(DailyLogChange.SleepDuration(0f))) }
        coVerify(exactly = 2) { saveDailyLogDetailsUseCase(any(), any()) }
    }
}
