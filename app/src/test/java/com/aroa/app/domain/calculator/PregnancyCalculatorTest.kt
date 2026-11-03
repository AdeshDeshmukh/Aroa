package com.aroa.app.domain.calculator

import com.aroa.app.domain.model.Trimester
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class PregnancyCalculatorTest {

    @Test
    fun `calculateDueDate applies 280 days Naegeles rule`() {
        val lmp = LocalDate.of(2026, 1, 1)
        val expectedEdd = LocalDate.of(2026, 10, 8) // 1st Jan + 280 days
        val edd = PregnancyCalculator.calculateDueDate(lmp)
        assertEquals(expectedEdd, edd)
    }

    @Test
    fun `calculateDueDateFromConception applies 266 days`() {
        val conception = LocalDate.of(2026, 1, 15)
        val expectedEdd = LocalDate.of(2026, 10, 8) // 15th Jan + 266 days
        val edd = PregnancyCalculator.calculateDueDateFromConception(conception)
        assertEquals(expectedEdd, edd)
    }

    @Test
    fun `calculatePregnancyStatus computes first trimester week 8 accurately`() {
        val lmp = LocalDate.of(2026, 1, 1)
        val today = lmp.plusWeeks(8).plusDays(3) // 8 weeks, 3 days

        val status = PregnancyCalculator.calculatePregnancyStatus(
            lmpDate = lmp,
            today = today
        )

        assertEquals(8, status.gestationalAgeWeeks)
        assertEquals(3, status.gestationalAgeDays)
        assertEquals(59, status.totalGestationalDays)
        assertEquals(Trimester.FIRST, status.trimester)
        assertEquals("Raspberry", status.fetalSize.fruitOrBotanicalName)
        assertFalse(status.isPostTerm)
        assertTrue(status.progressFraction in 0.20f..0.22f)
        assertNotNull(status.dailyNourishmentTip)
    }

    @Test
    fun `calculatePregnancyStatus computes second trimester week 20 halfway milestone`() {
        val lmp = LocalDate.of(2026, 1, 1)
        val today = lmp.plusWeeks(20)

        val status = PregnancyCalculator.calculatePregnancyStatus(
            lmpDate = lmp,
            today = today
        )

        assertEquals(20, status.gestationalAgeWeeks)
        assertEquals(0, status.gestationalAgeDays)
        assertEquals(Trimester.SECOND, status.trimester)
        assertEquals("Banana", status.fetalSize.fruitOrBotanicalName)
        assertEquals(140, status.daysUntilDueDate)
        assertEquals(0.5f, status.progressFraction, 0.01f)
    }

    @Test
    fun `calculatePregnancyStatus computes third trimester week 32`() {
        val lmp = LocalDate.of(2026, 1, 1)
        val today = lmp.plusWeeks(32)

        val status = PregnancyCalculator.calculatePregnancyStatus(
            lmpDate = lmp,
            today = today
        )

        assertEquals(32, status.gestationalAgeWeeks)
        assertEquals(Trimester.THIRD, status.trimester)
        assertEquals("Jicama", status.fetalSize.fruitOrBotanicalName)
        assertFalse(status.isPostTerm)
    }

    @Test
    fun `calculatePregnancyStatus detects post term after 40 weeks`() {
        val lmp = LocalDate.of(2026, 1, 1)
        val today = lmp.plusWeeks(41) // Past 40 weeks

        val status = PregnancyCalculator.calculatePregnancyStatus(
            lmpDate = lmp,
            today = today
        )

        assertEquals(41, status.gestationalAgeWeeks)
        assertEquals(Trimester.THIRD, status.trimester)
        assertTrue(status.isPostTerm)
        assertTrue(status.daysUntilDueDate < 0)
    }

    @Test
    fun `calculatePostpartumStatus provides staged healing guidance`() {
        val deliveryDate = LocalDate.of(2026, 10, 1)

        // Week 1
        val week1 = PregnancyCalculator.calculatePostpartumStatus(deliveryDate, deliveryDate.plusDays(5))
        assertEquals(0, week1.postpartumWeeks)
        assertEquals(5, week1.postpartumDays)
        assertTrue(week1.recoveryStageTitle.contains("Acute Healing"))

        // Week 4
        val week4 = PregnancyCalculator.calculatePostpartumStatus(deliveryDate, deliveryDate.plusWeeks(4))
        assertEquals(4, week4.postpartumWeeks)
        assertTrue(week4.recoveryStageTitle.contains("Subacute Restoration"))

        // Week 8
        val week8 = PregnancyCalculator.calculatePostpartumStatus(deliveryDate, deliveryDate.plusWeeks(8))
        assertEquals(8, week8.postpartumWeeks)
        assertTrue(week8.recoveryStageTitle.contains("Fourth Trimester"))
    }
}

