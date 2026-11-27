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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import net.sqlcipher.database.SupportFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        seedCycle()
        val logPeriodDay = LogPeriodDayUseCase(database)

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
        RemovePeriodDayUseCase(database)(start)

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

    @Test
    fun overlappingDateRemovalCanBeUndoneWithoutOverwritingNewChanges() = runBlocking {
        seedCycle()
        val newestStart = start.plusDays(30)
        val olderObservation = PeriodDay("old-overlap", cycle.id, newestStart, FlowIntensity.LIGHT)
        val newerCycle = Cycle("newest", newestStart)
        val newerObservation = PeriodDay("new-overlap", newerCycle.id, newestStart, FlowIntensity.HEAVY)
        val cycleRepository = CycleRepositoryImpl(database.cycleDao())
        val dayRepository = PeriodDayRepositoryImpl(database.periodDayDao())
        cycleRepository.saveCycle(newerCycle)
        dayRepository.savePeriodDay(olderObservation)
        dayRepository.savePeriodDay(newerObservation)
        val loggedBefore = database.periodDayDao().getAllPeriodDaysOnce().toSet()
        val cyclesBefore = database.cycleDao().getAllCyclesOnce().toSet()
        val remove = RemovePeriodDayUseCase(database)
        val edit = LogPeriodDayUseCase(database)

        val undo = checkNotNull(remove(newestStart))
        assertTrue(database.periodDayDao().getAllPeriodDaysOnce().none { it.date == newestStart })
        assertNull(cycleRepository.getCycleById(newerCycle.id))
        assertTrue(edit.undo(undo))
        assertEquals(loggedBefore, database.periodDayDao().getAllPeriodDaysOnce().toSet())
        assertEquals(cyclesBefore, database.cycleDao().getAllCyclesOnce().toSet())

        val staleUndo = checkNotNull(remove(newestStart))
        edit(start.plusDays(2), FlowIntensity.MEDIUM)
        assertFalse(edit.undo(staleUndo))
        assertTrue(database.periodDayDao().getAllPeriodDaysOnce().none { it.date == newestStart })
        assertEquals(FlowIntensity.MEDIUM, dayRepository.getPeriodDayByDate(start.plusDays(2))?.flowIntensity)
    }

    @Test
    fun simultaneousLogsLeaveExactlyOneOpenCycle() = runBlocking {
        seedCycle()
        val log = LogPeriodDayUseCase(database)
        val nextDate = start.plusDays(28)
        coroutineScope {
            val first = async { log(nextDate, FlowIntensity.HEAVY) }
            val second = async { log(nextDate.plusDays(1), FlowIntensity.MEDIUM) }
            assertTrue(first.await() is LogPeriodResult.Success)
            assertTrue(second.await() is LogPeriodResult.Success)
        }
        val records = database.periodDayDao().getAllPeriodDaysOnce()
        assertEquals(setOf(start, start.plusDays(1), nextDate, nextDate.plusDays(1)), records.map { it.date }.toSet())
        val cycles = database.cycleDao().getAllCyclesOnce()
        assertEquals(2, cycles.size)
        assertEquals(1, cycles.count { it.endDate == null })
    }

    @Test
    fun failedChildInsertRollsBackParentChanges() = runBlocking {
        seedCycle()
        val originalCycles = database.cycleDao().getAllCyclesOnce()
        val originalDays = database.periodDayDao().getAllPeriodDaysOnce()
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER stop_test_insert BEFORE INSERT ON period_day BEGIN SELECT RAISE(ABORT, 'fixture'); END"
        )

        val result = runCatching { LogPeriodDayUseCase(database)(start.plusDays(30), FlowIntensity.HEAVY) }

        assertTrue(result.isFailure)
        assertEquals(originalCycles, database.cycleDao().getAllCyclesOnce())
        assertEquals(originalDays, database.periodDayDao().getAllPeriodDaysOnce())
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
