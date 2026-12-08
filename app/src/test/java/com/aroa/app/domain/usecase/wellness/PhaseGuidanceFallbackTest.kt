package com.aroa.app.domain.usecase.wellness

import com.aroa.app.data.repository.HygieneRepositoryImpl
import com.aroa.app.data.repository.NutritionGuideRepositoryImpl
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.usecase.sleep.GetSleepGuidanceUseCase
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PhaseGuidanceFallbackTest {
    @Test
    fun `a missing phase never selects the luteal guidance`() {
        val sleep = GetSleepGuidanceUseCase()
        val nutrition = NutritionGuideRepositoryImpl()
        val hygiene = HygieneRepositoryImpl()

        assertNull(sleep(CyclePhase.UNKNOWN, cycleDay = 15))
        assertEquals(CyclePhase.UNKNOWN, nutrition.getGuideForPhase(CyclePhase.UNKNOWN).phase)
        assertTrue(hygiene.getDailyHygieneTip(CyclePhase.UNKNOWN, 15).phaseApplicability.isEmpty())
    }

    @Test
    fun `phase guides remain available when the user knows their phase`() {
        val nutrition = NutritionGuideRepositoryImpl()
        val hygiene = HygieneRepositoryImpl()

        assertEquals(4, nutrition.getAllGuides().size)
        assertEquals(CyclePhase.LUTEAL, nutrition.getGuideForPhase(CyclePhase.LUTEAL).phase)
        assertTrue(CyclePhase.LUTEAL in hygiene.getDailyHygieneTip(CyclePhase.LUTEAL, 23).phaseApplicability)
        assertEquals(CyclePhase.LUTEAL, GetSleepGuidanceUseCase()(CyclePhase.LUTEAL, cycleDay = 23)?.phase)
    }
}
