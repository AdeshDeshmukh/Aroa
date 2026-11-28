package com.aroa.app.domain.usecase.clinical

import android.content.ContextWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aroa.app.data.export.ClinicalReportExporter
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.data.local.db.encryption.DatabasePassphrase
import com.aroa.app.data.local.db.entity.CycleEntity
import com.aroa.app.data.local.db.entity.DailyLogEntity
import com.aroa.app.data.local.db.entity.SymptomEntryEntity
import com.aroa.app.data.local.db.protectedDatabaseBuilder
import com.aroa.app.data.repository.CycleRepositoryImpl
import com.aroa.app.data.repository.DailyLogRepositoryImpl
import com.aroa.app.data.repository.PeriodDayRepositoryImpl
import com.aroa.app.data.repository.SymptomRepositoryImpl
import com.aroa.app.domain.model.DailyLog
import com.aroa.app.domain.model.DailyLogChange
import com.aroa.app.domain.model.enums.SleepQuality
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ClinicalReportPersistenceTest {
    private val target = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "report-test-${UUID.randomUUID()}"
    private val cache = File(target.cacheDir, name)
    private val cycleStart = LocalDate.of(2026, 4, 1)
    private lateinit var database: AroaDatabase

    @Before
    fun open() {
        database = protectedDatabaseBuilder(target, name, { DatabasePassphrase(ByteArray(32) { 3 }) }).build()
    }

    @After
    fun close() {
        database.close()
        target.deleteDatabase(name)
        cache.deleteRecursively()
    }

    @Test
    fun rangedObservationFlowEmitsWhenOnlyLinkedSymptomsChange() = runBlocking {
        database.seedDefaults()
        val day = DailyLogEntity("day", cycleStart)
        database.dailyLogDao().insertNew(day)
        val repository = DailyLogRepositoryImpl(database)
        val snapshots = Channel<List<DailyLog>>(Channel.UNLIMITED)

        coroutineScope {
            val collector = launch {
                repository.getDailyLogsInRange(cycleStart, cycleStart).collect { snapshots.send(it) }
            }
            try {
                assertTrue(withTimeout(10_000) { snapshots.receive() }.single().selectedSymptomOptionIds.isEmpty())
                database.symptomEntryDao().insertNew(SymptomEntryEntity("headache", day.id, "opt_headache"))
                assertEquals(setOf("opt_headache"), withTimeout(10_000) { snapshots.receive() }.single().selectedSymptomOptionIds)
            } finally {
                collector.cancelAndJoin()
            }
        }
    }

    @Test
    fun concurrentDatedEditsPreserveOtherFieldsAndTheirSymptoms() = runBlocking {
        database.seedDefaults()
        val repository = DailyLogRepositoryImpl(database)
        val otherDate = cycleStart.plusDays(1)
        repository.saveDailyLogDetails(otherDate, listOf(DailyLogChange.Water(250)))
        assertNull(repository.getDailyLogOnce(otherDate)?.sleepHours)

        coroutineScope {
            val sleep = async {
                repository.saveDailyLogDetails(cycleStart, listOf(DailyLogChange.SleepDuration(0f)))
            }
            val water = async {
                repeat(3) { repository.saveDailyLogDetails(cycleStart, listOf(DailyLogChange.Water(250))) }
            }
            val symptoms = async { repository.toggleSymptom(cycleStart, "opt_headache") }
            val notes = async {
                repository.saveDailyLogDetails(cycleStart, listOf(DailyLogChange.Notes("Recorded note")))
            }
            val quality = async {
                repository.saveDailyLogDetails(cycleStart, listOf(DailyLogChange.SleepRating(SleepQuality.DISTURBED)))
            }
            listOf(sleep, water, symptoms, notes, quality).forEach { it.await() }
        }

        val saved = requireNotNull(repository.getDailyLogOnce(cycleStart))
        assertEquals(0f, saved.sleepHours)
        assertEquals(750, saved.waterIntakeMl)
        assertEquals("Recorded note", saved.notes)
        assertEquals(SleepQuality.DISTURBED, saved.sleepQuality)
        assertEquals(setOf("opt_headache"), saved.selectedSymptomOptionIds)
        assertEquals(2, database.dailyLogDao().getAllDailyLogsOnce().size)
    }

    @Test
    fun reportAndCsvSeparateSymptomDaysFromAffectedCyclesAlongsideExcludedHistory() = runBlocking {
        database.seedDefaults()
        val cycle = CycleEntity(
            "cycle", cycleStart, cycleStart.plusDays(27), 28,
            periodDuration = 5, isExcludedFromCalculations = true
        )
        database.cycleDao().insertNew(cycle)
        for (offset in listOf(-2L, 0L, 1L, 2L)) {
            val day = DailyLogEntity("day-$offset", cycleStart.plusDays(offset))
            database.dailyLogDao().insertNew(day)
            database.symptomEntryDao().insertNew(SymptomEntryEntity("symptom-$offset", day.id, "opt_headache"))
        }
        val report = GetClinicalReportUseCase(
            CycleRepositoryImpl(database.cycleDao()),
            PeriodDayRepositoryImpl(database.periodDayDao()),
            DailyLogRepositoryImpl(database),
            SymptomRepositoryImpl(database.symptomDao())
        )(today = cycleStart.plusDays(35)).first()

        val headache = report.topSymptoms.single()
        assertEquals(4, headache.loggedDays)
        assertEquals(1, headache.affectedCycles)
        assertEquals("Cycle days 1–3 · 1 outside", headache.timingSummary)
        assertNull(report.averageCycleLength)
        assertNull(report.averagePeriodDuration)
        assertEquals(1, report.cycleStrips.size)
        assertTrue(report.cycleStrips.single().isExcluded)

        val context = object : ContextWrapper(target) {
            override fun getCacheDir(): File = cache
        }
        val csv = ClinicalReportExporter.generateRawCsv(context, report)
        assertTrue(csv.readText().contains("\"Headache\",4,1,\"Cycle days 1–3 · 1 outside\""))
        assertTrue(csv.readText().contains("Average_Cycle_Length_Days,,0"))
    }
}
