package com.aroa.app.domain.usecase.pregnancy

import com.aroa.app.data.local.datastore.UserPreferences
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.calculator.PregnancyCalculator
import com.aroa.app.domain.model.PostpartumStatus
import com.aroa.app.domain.model.PregnancyStatus
import com.aroa.app.domain.model.enums.TrackingMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeParseException

data class PregnancyModeState(
    val trackingMode: TrackingMode = TrackingMode.MENSTRUAL,
    val pregnancyStatus: PregnancyStatus? = null,
    val postpartumStatus: PostpartumStatus? = null
)

class GetPregnancyStatusUseCase(
    private val userPreferencesDataStore: UserPreferencesDataStore
) {

    operator fun invoke(today: LocalDate = LocalDate.now()): Flow<PregnancyModeState> =
        userPreferencesDataStore.userPreferences.map { calculateTrackingStatus(it, today) }
}

internal fun calculateTrackingStatus(prefs: UserPreferences, today: LocalDate): PregnancyModeState =
    if (!prefs.protectedFieldsAvailable) PregnancyModeState(trackingMode = prefs.trackingMode) else when (prefs.trackingMode) {
        TrackingMode.PREGNANCY -> {
            val status = prefs.pregnancyLmpDate.asDate()?.takeIf { it <= today }?.let { start ->
                val dueDate = prefs.pregnancyDueDate.asDate()?.takeIf { it > start }
                PregnancyCalculator.calculatePregnancyStatus(start, dueDate, today)
            }
            PregnancyModeState(trackingMode = prefs.trackingMode, pregnancyStatus = status)
        }
        TrackingMode.POSTPARTUM -> {
            val status = prefs.postpartumDeliveryDate.asDate()?.takeIf { it <= today }?.let { date ->
                PregnancyCalculator.calculatePostpartumStatus(date, today)
            }
            PregnancyModeState(trackingMode = prefs.trackingMode, postpartumStatus = status)
        }
        TrackingMode.MENSTRUAL -> PregnancyModeState()
    }

private fun String.asDate(): LocalDate? = try {
    if (isBlank()) null else LocalDate.parse(this)
} catch (_: DateTimeParseException) {
    null
}
