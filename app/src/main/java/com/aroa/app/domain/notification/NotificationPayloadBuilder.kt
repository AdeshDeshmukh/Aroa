package com.aroa.app.domain.notification

import com.aroa.app.domain.model.enums.ReminderType

data class NotificationPayload(
    val title: String,
    val body: String,
    val channelId: String
)

object NotificationPayloadBuilder {

    const val CHANNEL_PERIOD = "aroa_period_reminders"
    const val CHANNEL_SYMPTOMS = "aroa_symptom_reminders"
    const val CHANNEL_PILL = "aroa_pill_reminders"
    const val CHANNEL_WELLNESS = "aroa_wellness_reminders"

    const val DISCREET_TITLE = "Aroa"
    const val DISCREET_BODY = "You have a reminder"

    private val FORBIDDEN_WORDS_IN_DISCREET_MODE = listOf(
        "period", "bleed", "bleeding", "cycle", "menstrual", "menstruation",
        "ovulation", "fertile", "fertility", "pregnancy", "pregnant", "cramps"
    )

    fun buildPayload(
        type: ReminderType,
        isDiscreet: Boolean,
        daysBefore: Int? = null,
        customTitle: String? = null
    ): NotificationPayload {
        val channel = when (type) {
            ReminderType.PERIOD_APPROACHING,
            ReminderType.PERIOD_LATE,
            ReminderType.FERTILE_WINDOW -> CHANNEL_PERIOD
            ReminderType.PILL_REMINDER -> CHANNEL_PILL
            ReminderType.PHASE_TRANSITION,
            ReminderType.SLEEP_PHASE_REMINDER,
            ReminderType.NUTRITION_PHASE_REMINDER,
            ReminderType.HYGIENE_PHASE_REMINDER -> CHANNEL_WELLNESS
            else -> CHANNEL_SYMPTOMS
        }

        if (isDiscreet) {
            return NotificationPayload(
                title = customTitle?.takeIf { it.isNotBlank() } ?: DISCREET_TITLE,
                body = DISCREET_BODY,
                channelId = channel
            )
        }

        // Standard non-discreet payloads
        return when (type) {
            ReminderType.PERIOD_APPROACHING -> {
                val days = daysBefore ?: 2
                NotificationPayload(
                    title = "Period Reminder",
                    body = if (days == 1) "Your period is expected tomorrow" else "Your period is expected in $days days",
                    channelId = channel
                )
            }
            ReminderType.PERIOD_LATE -> {
                NotificationPayload(
                    title = "Period Update",
                    body = "Your period is later than expected. Open Aroa to log an update.",
                    channelId = channel
                )
            }
            ReminderType.FERTILE_WINDOW -> {
                NotificationPayload(
                    title = "Cycle Update",
                    body = "Your estimated fertile window begins soon.",
                    channelId = channel
                )
            }
            ReminderType.LOG_SYMPTOMS -> {
                NotificationPayload(
                    title = "Daily Check-in",
                    body = "Take a moment to log your feelings and symptoms today.",
                    channelId = channel
                )
            }
            ReminderType.PILL_REMINDER -> {
                NotificationPayload(
                    title = "Pill Reminder",
                    body = "Time to take your scheduled dose.",
                    channelId = channel
                )
            }
            ReminderType.PHASE_TRANSITION -> {
                NotificationPayload(
                    title = "Cycle Phase Update",
                    body = "You have entered a new cycle phase. Open Aroa to view your hormonal insights.",
                    channelId = channel
                )
            }
            ReminderType.SLEEP_PHASE_REMINDER -> {
                NotificationPayload(
                    title = "Sleep Sanctuary",
                    body = "Wind-down reminder: check your phase-adapted sleep protocols for tonight.",
                    channelId = channel
                )
            }
            ReminderType.NUTRITION_PHASE_REMINDER -> {
                NotificationPayload(
                    title = "Nourishment Plate",
                    body = "Hormonal nutrition: check recommended micro-nutrients for your current phase.",
                    channelId = channel
                )
            }
            ReminderType.HYGIENE_PHASE_REMINDER -> {
                NotificationPayload(
                    title = "Sanctuary Care",
                    body = "Hygiene reminder: check phase-specific care tips and product guidelines.",
                    channelId = channel
                )
            }
            ReminderType.CUSTOM -> {
                NotificationPayload(
                    title = customTitle ?: "Reminder",
                    body = "You have a scheduled reminder.",
                    channelId = channel
                )
            }
        }
    }

    /**
     * Security audit assertion: Returns true if the payload is safe and contains zero leaked health terms.
     */
    fun isPayloadSafeFromHealthLeakage(payload: NotificationPayload): Boolean {
        val combined = "${payload.title} ${payload.body}".lowercase()
        return FORBIDDEN_WORDS_IN_DISCREET_MODE.none { forbidden -> combined.contains(forbidden) }
    }
}

