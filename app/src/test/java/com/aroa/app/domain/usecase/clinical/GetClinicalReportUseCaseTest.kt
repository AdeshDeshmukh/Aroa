package com.aroa.app.domain.usecase.clinical

import app.cash.turbine.test
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.DailyLog
import com.aroa.app.domain.model.SymptomCategory
import com.aroa.app.domain.model.SymptomOption
import com.aroa.app.domain.model.UserProfile
import com.aroa.app.domain.model.enums.CycleRegularity
import com.aroa.app.domain.model.enums.GoalType
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.DailyLogRepository
import com.aroa.app.domain.repository.SymptomRepository
import com.aroa.app.domain.repository.UserProfileRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

class GetClinicalReportUseCaseTest {

    private val cycleRepository = mockk<CycleRepository>()
    private val userProfileRepository = mockk<UserProfileRepository>()
    private val dailyLogRepository = mockk<DailyLogRepository>()
    private val symptomRepository = mockk<SymptomRepository>()

    private lateinit var useCase: GetClinicalReportUseCase

    private val today = LocalDate.of(2026, 11, 1)

    @BeforeEach
    fun setUp() {
        useCase = GetClinicalReportUseCase(
            cycleRepository = cycleRepository,
            userProfileRepository = userProfileRepository,
            dailyLogRepository = dailyLogRepository,
            symptomRepository = symptomRepository
        )
    }

    @Test
    fun `invoke aggregates completed cycles into clinical summary metrics`() = runTest {
        val cycle1 = Cycle(
            id = "c1",
            startDate = LocalDate.of(2026, 9, 1),
            endDate = LocalDate.of(2026, 9, 29),
            periodDuration = 5,
            cycleLength = 28
        )
        val cycle2 = Cycle(
            id = "c2",
            startDate = LocalDate.of(2026, 9, 29),
            endDate = LocalDate.of(2026, 10, 27),
            periodDuration = 5,
            cycleLength = 28
        )

        every { cycleRepository.getAllCycles() } returns flowOf(listOf(cycle1, cycle2))
        every { userProfileRepository.getUserProfile() } returns flowOf(
            UserProfile(id = "u1", onboardingGoal = GoalType.TRACK_CYCLE, averageCycleLength = 28, averagePeriodDuration = 5)
        )
        every { dailyLogRepository.getDailyLogsInRange(any(), any()) } returns flowOf(
            listOf(
                DailyLog(id = "d1", date = LocalDate.of(2026, 9, 1), selectedSymptomOptionIds = setOf("opt_cramps")),
                DailyLog(id = "d2", date = LocalDate.of(2026, 9, 2), selectedSymptomOptionIds = setOf("opt_cramps", "opt_dis_spotting"))
            )
        )
        every { symptomRepository.getCategoriesWithOptions() } returns flowOf(
            listOf(
                SymptomCategory(
                    id = "cat_pain",
                    name = "Pain",
                    icon = "🤕",
                    color = "#FF5252",
                    sortOrder = 1,
                    options = listOf(SymptomOption("opt_cramps", "cat_pain", "Pelvic Cramps", 1))
                ),
                SymptomCategory(
                    id = "cat_discharge",
                    name = "Discharge",
                    icon = "💧",
                    color = "#00BCD4",
                    sortOrder = 2,
                    options = listOf(SymptomOption("opt_dis_spotting", "cat_discharge", "Spotting", 2))
                )
            )
        )

        useCase(evaluationMonths = 6, today = today).test {
            val report = awaitItem()

            assertEquals(2, report.completedCycleCount)
            assertEquals(28.0, report.averageCycleLength, 0.1)
            assertEquals(5.0, report.averagePeriodDuration, 0.1)
            assertEquals(CycleRegularity.REGULAR, report.regularity)
            assertEquals(1, report.intermenstrualSpottingCount)
            assertEquals(2, report.cycleStrips.size)

            val cramps = report.topSymptoms.firstOrNull { it.symptomId == "opt_cramps" }
            assertNotNull(cramps)
            assertEquals(2, cramps?.occurrences)

            cancelAndIgnoreRemainingEvents()
        }
    }
}

