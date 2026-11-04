package com.aroa.app.data.repository

import com.aroa.app.data.local.db.dao.ReminderDao
import com.aroa.app.data.local.db.entity.ReminderEntity
import com.aroa.app.domain.model.enums.ReminderType
import com.aroa.app.notification.ReminderScheduler
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalTime

class ReminderRepositoryImplTest {

    private val reminderDao: ReminderDao = mockk(relaxed = true)
    private val reminderScheduler: ReminderScheduler = mockk(relaxed = true)
    private lateinit var repository: ReminderRepositoryImpl

    private val sampleEntity = ReminderEntity(
        id = "rem_period_approaching",
        type = ReminderType.PERIOD_APPROACHING,
        isEnabled = true,
        timeOfDay = LocalTime.of(9, 0),
        daysBefore = 2,
        isDiscreet = true
    )

    @BeforeEach
    fun setUp() {
        coEvery { reminderDao.getReminderByTypeOnce(ReminderType.PERIOD_APPROACHING) } returns sampleEntity
        repository = ReminderRepositoryImpl(reminderDao, reminderScheduler)
    }

    @Test
    fun `toggleReminder to false updates entity and cancels schedule`() = runTest {
        repository.toggleReminder(ReminderType.PERIOD_APPROACHING, false)

        val slot = slot<ReminderEntity>()
        coVerify { reminderDao.update(capture(slot)) }
        assertFalse(slot.captured.isEnabled)

        verify { reminderScheduler.cancelReminder(ReminderType.PERIOD_APPROACHING) }
    }

    @Test
    fun `toggleReminder to true updates entity and schedules reminder`() = runTest {
        val disabledEntity = sampleEntity.copy(isEnabled = false)
        coEvery { reminderDao.getReminderByTypeOnce(ReminderType.PERIOD_APPROACHING) } returns disabledEntity

        repository.toggleReminder(ReminderType.PERIOD_APPROACHING, true)

        val slot = slot<ReminderEntity>()
        coVerify { reminderDao.update(capture(slot)) }
        assertTrue(slot.captured.isEnabled)

        coVerify { reminderScheduler.scheduleReminder(any()) }
    }

    @Test
    fun `updateReminderTime updates time and reschedules if enabled`() = runTest {
        val newTime = LocalTime.of(8, 30)
        repository.updateReminderTime(ReminderType.PERIOD_APPROACHING, newTime)

        val slot = slot<ReminderEntity>()
        coVerify { reminderDao.update(capture(slot)) }
        assertEquals(newTime, slot.captured.timeOfDay)

        coVerify { reminderScheduler.scheduleReminder(match { it.timeOfDay == newTime }) }
    }

    @Test
    fun `updateDaysBefore updates days and reschedules if enabled`() = runTest {
        repository.updateDaysBefore(ReminderType.PERIOD_APPROACHING, 3)

        val slot = slot<ReminderEntity>()
        coVerify { reminderDao.update(capture(slot)) }
        assertEquals(3, slot.captured.daysBefore)

        coVerify { reminderScheduler.scheduleReminder(match { it.daysBefore == 3 }) }
    }

    @Test
    fun `updateDiscreetMode updates discreet flag in database`() = runTest {
        repository.updateDiscreetMode(ReminderType.PERIOD_APPROACHING, false)

        val slot = slot<ReminderEntity>()
        coVerify { reminderDao.update(capture(slot)) }
        assertFalse(slot.captured.isDiscreet)
    }
}

