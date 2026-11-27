package com.aroa.app.widget

import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.TrackingMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class AroaWidgetDataHelperTest {

    private val fixedToday = LocalDate.of(2026, 11, 4)

    @Test
    fun `regular cycle menstrual phase formats correctly with logged flow`() {
        val data = AroaWidgetDataHelper.computeWidgetData(
            trackingMode = TrackingMode.MENSTRUAL,
            cycleDayNumber = 2,
            currentPhase = CyclePhase.MENSTRUAL,
            countdownDays = 26,
            daysLate = null,
            isCurrentlyBleeding = true,
            isDiscreet = false,
            today = fixedToday
        )

        assertEquals("Day 2", data.dayHeadline)
        assertEquals("Period", data.phaseBadge)
        assertEquals("Period in 26 days", data.countdownText)
        assertEquals("Flow Logged", data.actionText)
        assertTrue(data.isPeriodLoggedToday)
        assertFalse(data.isDiscreet)
    }

    @Test
    fun `regular cycle follicular phase formats countdown days and action button`() {
        val data = AroaWidgetDataHelper.computeWidgetData(
            trackingMode = TrackingMode.MENSTRUAL,
            cycleDayNumber = 10,
            currentPhase = CyclePhase.FOLLICULAR,
            countdownDays = 18,
            daysLate = null,
            isCurrentlyBleeding = false,
            isDiscreet = false,
            today = fixedToday
        )

        assertEquals("Day 10", data.dayHeadline)
        assertEquals("Follicular", data.phaseBadge)
        assertEquals("Period in 18 days", data.countdownText)
        assertEquals("+ Log Flow", data.actionText)
        assertFalse(data.isPeriodLoggedToday)
    }

    @Test
    fun `period expected today and tomorrow format cleanly`() {
        val todayData = AroaWidgetDataHelper.computeWidgetData(
            countdownDays = 0,
            today = fixedToday
        )
        assertEquals("Period expected today", todayData.countdownText)

        val tomorrowData = AroaWidgetDataHelper.computeWidgetData(
            countdownDays = 1,
            today = fixedToday
        )
        assertEquals("Period expected tomorrow", tomorrowData.countdownText)
    }

    @Test
    fun `late period formats single and multiple days late`() {
        val singleDayLate = AroaWidgetDataHelper.computeWidgetData(
            daysLate = 1,
            today = fixedToday
        )
        assertEquals("1 day late", singleDayLate.countdownText)

        val multiDaysLate = AroaWidgetDataHelper.computeWidgetData(
            daysLate = 4,
            today = fixedToday
        )
        assertEquals("4 days late", multiDaysLate.countdownText)
    }

    @Test
    fun `discreet mode gives identical neutral output across all tracking modes`() {
        for (mode in TrackingMode.entries) {
            val data = AroaWidgetDataHelper.computeWidgetData(
                trackingMode = mode,
                pregnancyLmpDate = fixedToday.minusWeeks(14),
                postpartumDeliveryDate = fixedToday.minusWeeks(2),
                cycleDayNumber = 14,
                currentPhase = CyclePhase.OVULATORY,
                countdownDays = 14,
                daysLate = 2,
                isCurrentlyBleeding = true,
                isDiscreet = true,
                today = fixedToday
            )

            assertEquals("Aroa", data.dayHeadline)
            assertEquals("Private", data.phaseBadge)
            assertEquals("Your details are hidden", data.countdownText)
            assertEquals("Open Aroa", data.actionText)
            assertTrue(data.isDiscreet)
            assertFalse(data.isPeriodLoggedToday)
        }
    }

    @Test
    fun `pregnancy mode formats gestational age and botanical milestone`() {
        val lmp = fixedToday.minusWeeks(14).minusDays(3)
        val data = AroaWidgetDataHelper.computeWidgetData(
            trackingMode = TrackingMode.PREGNANCY,
            pregnancyLmpDate = lmp,
            today = fixedToday
        )

        assertEquals("Week 14 + 3d", data.dayHeadline)
        assertEquals("Second Trimester", data.phaseBadge)
        assertTrue(data.countdownText.contains("Lemon"))
        assertEquals("Open Sanctuary", data.actionText)
    }

    @Test
    fun `postpartum mode formats recovery weeks and lochia guidance`() {
        val delivery = fixedToday.minusWeeks(2).minusDays(2)
        val data = AroaWidgetDataHelper.computeWidgetData(
            trackingMode = TrackingMode.POSTPARTUM,
            postpartumDeliveryDate = delivery,
            today = fixedToday
        )

        assertEquals("Week 2 PP", data.dayHeadline)
        assertTrue(data.phaseBadge.isNotBlank())
        assertTrue(data.countdownText.isNotBlank())
        assertEquals("Open Sanctuary", data.actionText)
    }
}
