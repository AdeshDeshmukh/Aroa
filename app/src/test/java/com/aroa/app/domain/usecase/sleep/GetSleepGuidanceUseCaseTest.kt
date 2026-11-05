package com.aroa.app.domain.usecase.sleep

import com.aroa.app.domain.model.enums.CyclePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GetSleepGuidanceUseCaseTest {

    private val useCase = GetSleepGuidanceUseCase()

    @Test
    fun `menstrual phase recommends high sleep hours and pelvic warmth protocol`() {
        val guidance = useCase(CyclePhase.MENSTRUAL, cycleDay = 2)

        assertEquals(CyclePhase.MENSTRUAL, guidance.phase)
        assertTrue(guidance.idealHoursMin >= 8.0)
        assertTrue(guidance.idealHoursMax >= 9.0)
        assertTrue(guidance.eveningProtocols.isNotEmpty())
        assertNotNull(guidance.temperatureRecommendation)
    }

    @Test
    fun `follicular phase highlights neuroplastic REM and daytime sunlight`() {
        val guidance = useCase(CyclePhase.FOLLICULAR, cycleDay = 8)

        assertEquals(CyclePhase.FOLLICULAR, guidance.phase)
        assertTrue(guidance.idealHoursMin in 7.0..8.0)
        assertTrue(guidance.phaseHeadline.contains("REM", ignoreCase = true))
    }

    @Test
    fun `late luteal phase flags progesterone thermoregulation and cool room prep`() {
        val guidance = useCase(CyclePhase.LUTEAL, cycleDay = 25)

        assertEquals(CyclePhase.LUTEAL, guidance.phase)
        assertTrue(guidance.idealHoursMin >= 8.0)
        assertTrue(guidance.temperatureRecommendation.contains("18°C") || guidance.temperatureRecommendation.contains("Cool"))
        assertNotNull(guidance.phaseWarning)
    }
}

