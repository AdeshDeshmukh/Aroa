package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.SleepQuality

sealed interface DailyLogChange {
    data class Notes(val value: String?) : DailyLogChange
    data class Temperature(val celsius: Float?) : DailyLogChange
    data class Water(val deltaMl: Int) : DailyLogChange
    data class SleepDuration(val hours: Float?) : DailyLogChange
    data class SleepRating(val quality: SleepQuality?) : DailyLogChange
}
