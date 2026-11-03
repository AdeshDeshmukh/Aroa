package com.aroa.app.domain.usecase.dashboard

import com.aroa.app.domain.model.enums.CyclePhase
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GetDailyHormonalInsightUseCaseTest {

    private lateinit var useCase: GetDailyHormonalInsightUseCase

    @BeforeEach
    fun setUp() {
        useCase = GetDailyHormonalInsightUseCase()
    }

    @Test
    fun `menstrual phase on day 2 produces menstrual renewal insight and baseline hormones`() {
        val insight = useCase(
            cycleDay = 2,
            totalCycleDays = 28,
            periodDuration = 5,
            lutealPhaseLength = 14
        )

        assertEquals(CyclePhase.MENSTRUAL, insight.phase)
        assertEquals("Menstrual Renewal", insight.subPhaseTitle)
        assertTrue(insight.headline.contains("Gentle Reset"))
        assertTrue(insight.nutritionTip.contains("iron"))
        assertTrue(insight.movementTip.contains("restorative") || insight.movementTip.contains("rest"))
        assertEquals(18, insight.hormonalLevels.estrogenPercent)
        assertEquals(8, insight.hormonalLevels.progesteronePercent)
    }

    @Test
    fun `follicular phase on day 8 produces rising estrogen and creative focus tips`() {
        val insight = useCase(
            cycleDay = 8,
            totalCycleDays = 28,
            periodDuration = 5,
            lutealPhaseLength = 14
        )

        assertEquals(CyclePhase.FOLLICULAR, insight.phase)
        assertEquals("Follicular Awakening", insight.subPhaseTitle)
        assertTrue(insight.headline.contains("Estrogen Ascending"))
        assertTrue(insight.energyNarrative.contains("dopamine"))
        assertTrue(insight.hormonalLevels.estrogenPercent in 25..75)
        assertEquals(10, insight.hormonalLevels.progesteronePercent)
    }

    @Test
    fun `ovulation surge on day 14 produces peak ovulatory radiance and high LH`() {
        val insight = useCase(
            cycleDay = 14,
            totalCycleDays = 28,
            periodDuration = 5,
            lutealPhaseLength = 14
        )

        assertEquals(CyclePhase.OVULATORY, insight.phase)
        assertEquals("Peak Ovulatory Radiance", insight.subPhaseTitle)
        assertTrue(insight.headline.contains("Peak Ovulatory Surge"))
        assertTrue(insight.bodySignal.contains("spinnbarkeit") || insight.bodySignal.contains("stretchy"))
        assertEquals(95, insight.hormonalLevels.estrogenPercent)
        assertEquals(95, insight.hormonalLevels.lhPercent)
    }

    @Test
    fun `mid luteal phase on day 20 produces mid luteal sanctuary and progesterone dominance`() {
        val insight = useCase(
            cycleDay = 20,
            totalCycleDays = 28,
            periodDuration = 5,
            lutealPhaseLength = 14
        )

        assertEquals(CyclePhase.LUTEAL, insight.phase)
        assertEquals("Mid Luteal Sanctuary", insight.subPhaseTitle)
        assertTrue(insight.headline.contains("Progesterone Peak"))
        assertTrue(insight.energyNarrative.contains("GABA") || insight.energyNarrative.contains("calm"))
        assertEquals(90, insight.hormonalLevels.progesteronePercent)
        assertTrue(insight.bodySignal.contains("thermal shift") || insight.bodySignal.contains("0.3°C"))
    }

    @Test
    fun `late luteal pre-menstrual transition on day 26 produces compassionate nesting tips`() {
        val insight = useCase(
            cycleDay = 26,
            totalCycleDays = 28,
            periodDuration = 5,
            lutealPhaseLength = 14
        )

        assertEquals(CyclePhase.LUTEAL, insight.phase)
        assertEquals("Pre-Menstrual Transition", insight.subPhaseTitle)
        assertTrue(insight.headline.contains("Nesting & Transition"))
        assertTrue(insight.nutritionTip.contains("magnesium") || insight.nutritionTip.contains("chocolate"))
        assertTrue(insight.hormonalLevels.progesteronePercent < 40)
    }

    @Test
    fun `late cycle day 32 of 28 day cycle handles safely without exception`() {
        val insight = useCase(
            cycleDay = 32,
            totalCycleDays = 28,
            periodDuration = 5,
            lutealPhaseLength = 14
        )

        assertEquals(CyclePhase.LUTEAL, insight.phase)
        assertEquals("Pre-Menstrual Transition", insight.subPhaseTitle)
        assertEquals(32, insight.cycleDay)
    }

    @Test
    fun `custom 35-day cycle adjusts ovulation window accordingly`() {
        // In a 35-day cycle with 14-day luteal phase, ovulation is ~day 21. Day 10 should still be follicular.
        val insightDay10 = useCase(
            cycleDay = 10,
            totalCycleDays = 35,
            periodDuration = 5,
            lutealPhaseLength = 14
        )
        assertEquals(CyclePhase.FOLLICULAR, insightDay10.phase)

        val insightDay21 = useCase(
            cycleDay = 21,
            totalCycleDays = 35,
            periodDuration = 5,
            lutealPhaseLength = 14
        )
        assertEquals(CyclePhase.OVULATORY, insightDay21.phase)
    }
}

