package com.aroa.app.domain.notification

import com.aroa.app.domain.model.enums.ReminderType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NotificationPayloadPrivacyTest {

    @Test
    fun `discreet mode never leaks health terms in title or body for any reminder type`() {
        ReminderType.values().forEach { type ->
            val payload = NotificationPayloadBuilder.buildPayload(
                type = type,
                isDiscreet = true,
                daysBefore = 2
            )

            assertEquals("Aroa", payload.title)
            assertEquals("You have a reminder", payload.body)
            assertTrue(
                NotificationPayloadBuilder.isPayloadSafeFromHealthLeakage(payload),
                "Privacy violation: Discreet mode leaked health data for reminder type $type"
            )
        }
    }

    @Test
    fun `non-discreet period approaching reminder produces expected respectful copy`() {
        val payload = NotificationPayloadBuilder.buildPayload(
            type = ReminderType.PERIOD_APPROACHING,
            isDiscreet = false,
            daysBefore = 3
        )

        assertEquals("Period Reminder", payload.title)
        assertEquals("Your period is expected in 3 days", payload.body)
    }

    @Test
    fun `non-discreet daily symptoms check-in produces expected copy`() {
        val payload = NotificationPayloadBuilder.buildPayload(
            type = ReminderType.LOG_SYMPTOMS,
            isDiscreet = false
        )

        assertEquals("Daily Check-in", payload.title)
        assertTrue(payload.body.contains("symptoms"))
    }

    @Test
    fun `payload correctly routes to appropriate notification channel`() {
        val periodPayload = NotificationPayloadBuilder.buildPayload(ReminderType.PERIOD_APPROACHING, false)
        val pillPayload = NotificationPayloadBuilder.buildPayload(ReminderType.PILL_REMINDER, false)
        val symptomPayload = NotificationPayloadBuilder.buildPayload(ReminderType.LOG_SYMPTOMS, false)

        assertEquals(NotificationPayloadBuilder.CHANNEL_PERIOD, periodPayload.channelId)
        assertEquals(NotificationPayloadBuilder.CHANNEL_PILL, pillPayload.channelId)
        assertEquals(NotificationPayloadBuilder.CHANNEL_SYMPTOMS, symptomPayload.channelId)
    }
}

