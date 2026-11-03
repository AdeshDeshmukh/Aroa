package com.aroa.app.domain.usecase.pregnancy

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.calculator.PregnancyCalculator
import com.aroa.app.domain.model.PostpartumStatus
import com.aroa.app.domain.model.PregnancyStatus
import com.aroa.app.domain.model.enums.TrackingMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

data class PregnancyModeState(
    val trackingMode: TrackingMode = TrackingMode.MENSTRUAL,
    val pregnancyStatus: PregnancyStatus? = null,
    val postpartumStatus: PostpartumStatus? = null
)

class GetPregnancyStatusUseCase(
    private val userPreferencesDataStore: UserPreferencesDataStore
) {

    operator fun invoke(today: LocalDate = LocalDate.now()): Flow<PregnancyModeState> {
        return userPreferencesDataStore.userPreferences.map { prefs ->
            when (prefs.trackingMode) {
                TrackingMode.PREGNANCY -> {
                    val lmp = try {
                        if (prefs.pregnancyLmpDate.isNotBlank()) {
                            LocalDate.parse(prefs.pregnancyLmpDate)
                        } else {
                            today.minusWeeks(4) // Sensible fallback
                        }
                    } catch (e: Exception) {
                        today.minusWeeks(4)
                    }

                    val edd = try {
                        if (prefs.pregnancyDueDate.isNotBlank()) {
                            LocalDate.parse(prefs.pregnancyDueDate)
                        } else null
                    } catch (e: Exception) {
                        null
                    }

                    val status = PregnancyCalculator.calculatePregnancyStatus(
                        lmpDate = lmp,
                        customDueDate = edd,
                        today = today
                    )

                    PregnancyModeState(
                        trackingMode = TrackingMode.PREGNANCY,
                        pregnancyStatus = status
                    )
                }
                TrackingMode.POSTPARTUM -> {
                    val deliveryDate = try {
                        if (prefs.postpartumDeliveryDate.isNotBlank()) {
                            LocalDate.parse(prefs.postpartumDeliveryDate)
                        } else {
                            today.minusWeeks(1)
                        }
                    } catch (e: Exception) {
                        today.minusWeeks(1)
                    }

                    val status = PregnancyCalculator.calculatePostpartumStatus(
                        deliveryDate = deliveryDate,
                        today = today
                    )

                    PregnancyModeState(
                        trackingMode = TrackingMode.POSTPARTUM,
                        postpartumStatus = status
                    )
                }
                TrackingMode.MENSTRUAL -> {
                    PregnancyModeState(trackingMode = TrackingMode.MENSTRUAL)
                }
            }
        }
    }
}

