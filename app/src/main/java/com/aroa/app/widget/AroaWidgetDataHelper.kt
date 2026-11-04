package com.aroa.app.widget

import com.aroa.app.domain.calculator.PregnancyCalculator
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.TrackingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object AroaWidgetDataHelper {

    private val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")

    fun computeWidgetData(
        trackingMode: TrackingMode = TrackingMode.MENSTRUAL,
        pregnancyLmpDate: LocalDate? = null,
        pregnancyDueDate: LocalDate? = null,
        postpartumDeliveryDate: LocalDate? = null,
        cycleDayNumber: Int = 1,
        currentPhase: CyclePhase = CyclePhase.FOLLICULAR,
        countdownDays: Int = 0,
        daysLate: Int? = null,
        isCurrentlyBleeding: Boolean = false,
        isDiscreet: Boolean = false,
        today: LocalDate = LocalDate.now()
    ): AroaWidgetData {
        val dateText = today.format(dateFormatter)

        return when {
            trackingMode == TrackingMode.PREGNANCY && pregnancyLmpDate != null -> {
                val status = PregnancyCalculator.calculatePregnancyStatus(
                    lmpDate = pregnancyLmpDate,
                    customDueDate = pregnancyDueDate,
                    today = today
                )
                AroaWidgetData(
                    dayHeadline = "Week ${status.gestationalAgeWeeks} + ${status.gestationalAgeDays}d",
                    phaseBadge = status.trimester.label,
                    countdownText = "Baby is size of a ${status.fetalSize.fruitOrBotanicalName} (${status.daysUntilDueDate} days to EDD)",
                    dateText = dateText,
                    actionText = "Open Sanctuary",
                    isPeriodLoggedToday = false,
                    isDiscreet = isDiscreet
                )
            }

            trackingMode == TrackingMode.POSTPARTUM && postpartumDeliveryDate != null -> {
                val status = PregnancyCalculator.calculatePostpartumStatus(
                    deliveryDate = postpartumDeliveryDate,
                    today = today
                )
                AroaWidgetData(
                    dayHeadline = "Week ${status.postpartumWeeks} PP",
                    phaseBadge = status.recoveryStageTitle,
                    countdownText = status.lochiaPhaseGuidance,
                    dateText = dateText,
                    actionText = "Open Sanctuary",
                    isPeriodLoggedToday = false,
                    isDiscreet = isDiscreet
                )
            }

            isDiscreet -> {
                AroaWidgetData(
                    dayHeadline = "Day $cycleDayNumber",
                    phaseBadge = "Active",
                    countdownText = if (daysLate != null && daysLate > 0) "Expected window passed" else "Cycle underway",
                    dateText = dateText,
                    actionText = if (isCurrentlyBleeding) "Flow Logged" else "+ Log Flow",
                    isPeriodLoggedToday = isCurrentlyBleeding,
                    isDiscreet = true
                )
            }

            else -> {
                val phaseBadge = when (currentPhase) {
                    CyclePhase.MENSTRUAL -> "Period"
                    CyclePhase.FOLLICULAR -> "Follicular"
                    CyclePhase.OVULATORY -> "Ovulation"
                    CyclePhase.LUTEAL -> "Luteal"
                    CyclePhase.UNKNOWN -> "Cycle"
                }

                val countdownText = when {
                    daysLate != null && daysLate > 0 -> "$daysLate day${if (daysLate == 1) "" else "s"} late"
                    countdownDays == 0 -> "Period expected today"
                    countdownDays == 1 -> "Period expected tomorrow"
                    else -> "Period in $countdownDays days"
                }

                AroaWidgetData(
                    dayHeadline = "Day $cycleDayNumber",
                    phaseBadge = phaseBadge,
                    countdownText = countdownText,
                    dateText = dateText,
                    actionText = if (isCurrentlyBleeding) "Flow Logged" else "+ Log Flow",
                    isPeriodLoggedToday = isCurrentlyBleeding,
                    isDiscreet = false
                )
            }
        }
    }
}
