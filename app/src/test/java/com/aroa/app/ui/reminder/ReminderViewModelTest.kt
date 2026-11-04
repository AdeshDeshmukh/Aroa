package com.aroa.app.ui.reminder

import com.aroa.app.domain.model.Reminder
import com.aroa.app.domain.model.enums.ReminderType
import com.aroa.app.domain.usecase.reminder.GetRemindersUseCase
import com.aroa.app.domain.usecase.reminder.ToggleReminderUseCase
import com.aroa.app.domain.usecase.reminder.UpdateDiscreetModeUseCase
import com.aroa.app.domain.usecase.reminder.UpdateReminderDaysBeforeUseCase
import com.aroa.app.domain.usecase.reminder.UpdateReminderTimeUseCase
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
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val getRemindersUseCase: GetRemindersUseCase = mockk(relaxed = true)
    private val toggleReminderUseCase: ToggleReminderUseCase = mockk(relaxed = true)
    private val updateReminderTimeUseCase: UpdateReminderTimeUseCase = mockk(relaxed = true)
    private val updateDiscreetModeUseCase: UpdateDiscreetModeUseCase = mockk(relaxed = true)
    private val updateReminderDaysBeforeUseCase: UpdateReminderDaysBeforeUseCase = mockk(relaxed = true)

    private lateinit var viewModel: ReminderViewModel

    private val mockReminders = listOf(
        Reminder(
            id = "rem_1",
            type = ReminderType.PERIOD_APPROACHING,
            isEnabled = true,
            timeOfDay = LocalTime.of(9, 0),
            daysBefore = 2,
            isDiscreet = true
        )
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { getRemindersUseCase() } returns flowOf(mockReminders)

        viewModel = ReminderViewModel(
            getRemindersUseCase,
            toggleReminderUseCase,
            updateReminderTimeUseCase,
            updateDiscreetModeUseCase,
            updateReminderDaysBeforeUseCase
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `uiState emits reminders list`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.reminders.size)
        assertEquals(ReminderType.PERIOD_APPROACHING, viewModel.uiState.value.reminders[0].type)
    }

    @Test
    fun `onToggleReminder invokes toggleReminderUseCase`() = runTest {
        viewModel.onToggleReminder(ReminderType.PERIOD_APPROACHING, false)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { toggleReminderUseCase(ReminderType.PERIOD_APPROACHING, false) }
    }

    @Test
    fun `onUpdateTime invokes updateReminderTimeUseCase`() = runTest {
        val newTime = LocalTime.of(11, 30)
        viewModel.onUpdateTime(ReminderType.PERIOD_APPROACHING, newTime)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { updateReminderTimeUseCase(ReminderType.PERIOD_APPROACHING, newTime) }
    }

    @Test
    fun `onToggleDiscreet invokes updateDiscreetModeUseCase`() = runTest {
        viewModel.onToggleDiscreet(ReminderType.PERIOD_APPROACHING, false)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { updateDiscreetModeUseCase(ReminderType.PERIOD_APPROACHING, false) }
    }

    @Test
    fun `onUpdateDaysBefore invokes updateReminderDaysBeforeUseCase`() = runTest {
        viewModel.onUpdateDaysBefore(ReminderType.PERIOD_APPROACHING, 3)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { updateReminderDaysBeforeUseCase(ReminderType.PERIOD_APPROACHING, 3) }
    }
}

