package com.aroa.app.domain.usecase.statistics

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.model.AnomalyType
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.DailyLog
import com.aroa.app.domain.model.SymptomCategory
import com.aroa.app.domain.model.SymptomOption
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.DailyLogRepository
import com.aroa.app.domain.repository.SymptomRepository
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

class AnalyzeSymptomPatternsUseCaseTest {

    private val cycleRepository = mockk<CycleRepository>(relaxed = true)
    private val dailyLogRepository = mockk<DailyLogRepository>(relaxed = true)
    private val symptomRepository = mockk<SymptomRepository>(relaxed = true)
    private val userPreferencesDataStore = mockk<UserPreferencesDataStore>(relaxed = true)

    private lateinit var useCase: AnalyzeSymptomPatternsUseCase

    private val mockCategories = listOf(
        SymptomCategory(
            id = "cat_pain",
            name = "Pain & Discomfort",
            icon = "pain",
            color = "#E57373",
            sortOrder = 1,
            options = listOf(
                SymptomOption(id = "cramps_pelvic", categoryId = "cat_pain", name = "Pelvic Cramps", sortOrder = 1),
                SymptomOption(id = "headache_tension", categoryId = "cat_pain", name = "Headache", sortOrder = 2)
            )
        ),
        SymptomCategory(
            id = "cat_digestive",
            name = "Digestion",
            icon = "digestion",
            color = "#81C784",
            sortOrder = 2,
            options = listOf(
                SymptomOption(id = "bloating_mild", categoryId = "cat_digestive", name = "Bloating", sortOrder = 1)
            )
        )
    )

    @BeforeEach
    fun setUp() {
        useCase = AnalyzeSymptomPatternsUseCase(
            cycleRepository = cycleRepository,
            dailyLogRepository = dailyLogRepository,
            symptomRepository = symptomRepository,
            userPreferencesDataStore = userPreferencesDataStore
        )
    }

    @Test
    fun `fewer than 2 completed cycles returns insufficient data`() {
        val cycles = listOf(
            Cycle(
                id = "c1",
                startDate = LocalDate.of(2026, 8, 1),
                endDate = LocalDate.of(2026, 8, 29),
                cycleLength = 28,
                periodDuration = 5
            )
        )

        val report = useCase.analyze(
            allCycles = cycles,
            dailyLogs = emptyList(),
            categories = mockCategories,
            lutealPhaseLength = 14
        )

        assertFalse(report.hasSufficientData)
        assertEquals(1, report.completedCyclesCount)
        assertTrue(report.recurringSymptoms.isEmpty())
        assertTrue(report.anomalies.isEmpty())
    }

    @Test
    fun `cycle length variation exceeding 7 days triggers irregularity anomaly`() {
        val cycles = listOf(
            Cycle(
                id = "c1",
                startDate = LocalDate.of(2026, 7, 1),
                endDate = LocalDate.of(2026, 7, 26),
                cycleLength = 25,
                periodDuration = 5
            ),
            Cycle(
                id = "c2",
                startDate = LocalDate.of(2026, 7, 26),
                endDate = LocalDate.of(2026, 8, 29),
                cycleLength = 34,
                periodDuration = 5
            )
        )

        val report = useCase.analyze(
            allCycles = cycles,
            dailyLogs = emptyList(),
            categories = mockCategories,
            lutealPhaseLength = 14
        )

        assertTrue(report.hasSufficientData)
        val irregularityAnomaly = report.anomalies.find { it.type == AnomalyType.IRREGULAR_CYCLE_LENGTH }
        assertTrue(irregularityAnomaly != null)
        assertTrue(irregularityAnomaly!!.title.contains(">7 days"))
    }

    @Test
    fun `cycles shorter than 21 days trigger frequent cycles anomaly`() {
        val cycles = listOf(
            Cycle(
                id = "c1",
                startDate = LocalDate.of(2026, 7, 1),
                endDate = LocalDate.of(2026, 7, 20),
                cycleLength = 19,
                periodDuration = 4
            ),
            Cycle(
                id = "c2",
                startDate = LocalDate.of(2026, 7, 20),
                endDate = LocalDate.of(2026, 8, 11),
                cycleLength = 22,
                periodDuration = 4
            )
        )

        val report = useCase.analyze(
            allCycles = cycles,
            dailyLogs = emptyList(),
            categories = mockCategories,
            lutealPhaseLength = 14
        )

        assertTrue(report.anomalies.any { it.type == AnomalyType.FREQUENT_CYCLES })
    }

    @Test
    fun `cycles longer than 35 days trigger infrequent cycles anomaly`() {
        val cycles = listOf(
            Cycle(
                id = "c1",
                startDate = LocalDate.of(2026, 7, 1),
                endDate = LocalDate.of(2026, 8, 8),
                cycleLength = 38,
                periodDuration = 5
            ),
            Cycle(
                id = "c2",
                startDate = LocalDate.of(2026, 8, 8),
                endDate = LocalDate.of(2026, 9, 7),
                cycleLength = 30,
                periodDuration = 5
            )
        )

        val report = useCase.analyze(
            allCycles = cycles,
            dailyLogs = emptyList(),
            categories = mockCategories,
            lutealPhaseLength = 14
        )

        assertTrue(report.anomalies.any { it.type == AnomalyType.INFREQUENT_CYCLES })
    }

    @Test
    fun `period duration exceeding 8 days triggers prolonged menstruation anomaly`() {
        val cycles = listOf(
            Cycle(
                id = "c1",
                startDate = LocalDate.of(2026, 7, 1),
                endDate = LocalDate.of(2026, 7, 29),
                cycleLength = 28,
                periodDuration = 9
            ),
            Cycle(
                id = "c2",
                startDate = LocalDate.of(2026, 7, 29),
                endDate = LocalDate.of(2026, 8, 26),
                cycleLength = 28,
                periodDuration = 5
            )
        )

        val report = useCase.analyze(
            allCycles = cycles,
            dailyLogs = emptyList(),
            categories = mockCategories,
            lutealPhaseLength = 14
        )

        assertTrue(report.anomalies.any { it.type == AnomalyType.PROLONGED_MENSTRUATION })
    }

    @Test
    fun `recurring luteal symptoms in at least 50 percent of cycles detected with clinical insights`() {
        // Cycle 1: Aug 1 to Aug 28 (Luteal: Aug 15 to Aug 28)
        // Cycle 2: Aug 28 to Sep 25 (Luteal: Sep 12 to Sep 25)
        val cycles = listOf(
            Cycle(
                id = "c1",
                startDate = LocalDate.of(2026, 8, 1),
                endDate = LocalDate.of(2026, 8, 28),
                cycleLength = 28,
                periodDuration = 5
            ),
            Cycle(
                id = "c2",
                startDate = LocalDate.of(2026, 8, 28),
                endDate = LocalDate.of(2026, 9, 25),
                cycleLength = 28,
                periodDuration = 5
            )
        )

        val dailyLogs = listOf(
            // Cycle 1 Luteal log (Aug 24)
            DailyLog(
                id = "dl1",
                date = LocalDate.of(2026, 8, 24),
                selectedSymptomOptionIds = setOf("cramps_pelvic", "bloating_mild")
            ),
            // Cycle 2 Luteal log (Sep 22)
            DailyLog(
                id = "dl2",
                date = LocalDate.of(2026, 9, 22),
                selectedSymptomOptionIds = setOf("cramps_pelvic")
            ),
            // Follicular log in Cycle 2 (Sep 3) - should not count as luteal
            DailyLog(
                id = "dl3",
                date = LocalDate.of(2026, 9, 3),
                selectedSymptomOptionIds = setOf("bloating_mild")
            )
        )

        val report = useCase.analyze(
            allCycles = cycles,
            dailyLogs = dailyLogs,
            categories = mockCategories,
            lutealPhaseLength = 14
        )

        assertTrue(report.hasSufficientData)
        // Cramps occurred in both cycle 1 and cycle 2 luteal phases (100% frequency)
        val crampsPattern = report.recurringSymptoms.find { it.symptomId == "cramps_pelvic" }
        assertTrue(crampsPattern != null)
        assertEquals(2, crampsPattern!!.occurrenceCount)
        assertEquals(100, crampsPattern.frequencyPercent)
        assertEquals(CyclePhase.LUTEAL, crampsPattern.phase)
        assertTrue(crampsPattern.clinicalInsight.contains("Logged in"))

        // Bloating only occurred in cycle 1's luteal phase (50% frequency, but only 1 occurrence, minimum is 2)
        val bloatPattern = report.recurringSymptoms.find { it.symptomId == "bloating_mild" }
        assertEquals(null, bloatPattern)
    }

    @Test
    fun `one symptom date in overlapping cycles cannot create a recurring pattern`() {
        val start = LocalDate.of(2026, 7, 1)
        val cycles = listOf(
            Cycle("first", start, start.plusDays(30), 31),
            Cycle("second", start.plusDays(14), start.plusDays(36), 23)
        )
        val observation = DailyLog(
            "single", start.plusDays(27), selectedSymptomOptionIds = setOf("headache_tension")
        )

        val report = useCase.analyze(cycles, listOf(observation), mockCategories)

        assertTrue(report.hasSufficientData)
        assertTrue(report.recurringSymptoms.isEmpty())
    }
}

