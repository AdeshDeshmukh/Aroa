package com.aroa.app.data.repository

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.PeriodDay
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.usecase.calendar.LogPeriodDayUseCase
import com.aroa.app.domain.usecase.calendar.LogPeriodResult
import com.aroa.app.domain.usecase.calendar.RemovePeriodDayUseCase
import com.aroa.app.domain.usecase.statistics.ToggleExcludeCycleUseCase
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import net.sqlcipher.database.SupportFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CyclePersistenceTest {
    private lateinit var database: AroaDatabase
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val databaseName = "cycle-persistence-${UUID.randomUUID()}.db"
    private val start = LocalDate.of(2025, 1, 1)
    private val cycle = Cycle(id = "existing-cycle", startDate = start, periodDuration = 2)

    @Before
    fun openDatabase() {
        database = Room.databaseBuilder(context, AroaDatabase::class.java, databaseName)
            .openHelperFactory(SupportFactory(ByteArray(32) { 1 }))
            .build()
    }

    @After
    fun closeDatabase() {
        database.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun cycleUpdatesPreserveLoggedDatesAndIntensitiesAfterReopen() = runBlocking {
        val cycles = CycleRepositoryImpl(database.cycleDao())
        val days = PeriodDayRepositoryImpl(database.periodDayDao())
        seedCycle()
        val logPeriodDay = LogPeriodDayUseCase(cycles, days)

        assertTrue(logPeriodDay(start.plusDays(2), FlowIntensity.LIGHT) is LogPeriodResult.Success)
        assertEquals(3, cycles.getCycleById(cycle.id)?.periodDuration)
        assertEquals(
            listOf(
                start to FlowIntensity.HEAVY,
                start.plusDays(1) to FlowIntensity.MEDIUM,
                start.plusDays(2) to FlowIntensity.LIGHT
            ),
            recordedDays(cycle.id)
        )

        val nextStart = start.plusDays(28)
        val next = logPeriodDay(nextStart, FlowIntensity.HEAVY) as LogPeriodResult.Success
        ToggleExcludeCycleUseCase(cycles)(cycle.id)
        RemovePeriodDayUseCase(cycles, days)(start)

        database.close()
        openDatabase()

        val savedCycle = database.cycleDao().getCycleById(cycle.id)
        assertEquals(start.plusDays(1), savedCycle?.startDate)
        assertEquals(nextStart.minusDays(1), savedCycle?.endDate)
        assertEquals(true, savedCycle?.isExcludedFromCalculations)
        assertEquals(
            listOf(start.plusDays(1) to FlowIntensity.MEDIUM, start.plusDays(2) to FlowIntensity.LIGHT),
            recordedDays(cycle.id)
        )
        assertEquals(listOf(nextStart to FlowIntensity.HEAVY), recordedDays(next.cycle.id))
    }

    @Test
    fun duplicateStartDateDoesNotReplaceExistingCycle() = runBlocking {
        val cycles = CycleRepositoryImpl(database.cycleDao())
        seedCycle()

        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking { cycles.saveCycle(cycle.copy(id = "different-cycle")) }
        }

        assertEquals(cycle.id, cycles.getCycleById(cycle.id)?.id)
        assertNull(cycles.getCycleById("different-cycle"))
        assertEquals(
            listOf(start to FlowIntensity.HEAVY, start.plusDays(1) to FlowIntensity.MEDIUM),
            recordedDays(cycle.id)
        )
    }

    @Test
    fun deletingCycleStillDeletesItsPeriodDays() = runBlocking {
        val cycles = CycleRepositoryImpl(database.cycleDao())
        seedCycle()

        cycles.deleteCycle(cycle)

        assertNull(cycles.getCycleById(cycle.id))
        assertTrue(recordedDays(cycle.id).isEmpty())
    }

    private suspend fun seedCycle() {
        CycleRepositoryImpl(database.cycleDao()).saveCycle(cycle)
        val days = PeriodDayRepositoryImpl(database.periodDayDao())
        days.savePeriodDay(PeriodDay("first", cycle.id, start, FlowIntensity.HEAVY))
        days.savePeriodDay(PeriodDay("second", cycle.id, start.plusDays(1), FlowIntensity.MEDIUM))
    }

    private suspend fun recordedDays(cycleId: String): List<Pair<LocalDate, FlowIntensity>> =
        database.periodDayDao().getPeriodDaysForCycleOnce(cycleId).map { it.date to it.flowIntensity }
}
