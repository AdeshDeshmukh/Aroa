package com.aroa.app.domain.usecase.symptom

import com.aroa.app.domain.repository.DailyLogRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ToggleSymptomUseCaseTest {

    private val dailyLogRepository: DailyLogRepository = mockk(relaxed = true)
    private lateinit var useCase: ToggleSymptomUseCase

    @BeforeEach
    fun setUp() {
        useCase = ToggleSymptomUseCase(dailyLogRepository)
    }

    @Test
    fun `invoke calls toggleSymptom on repository with correct date and optionId`() = runTest {
        val today = LocalDate.of(2026, 11, 1)
        val optionId = "opt_cramps"

        useCase(today, optionId)

        coVerify { dailyLogRepository.toggleSymptom(today, optionId) }
    }
}

