package com.aroa.app.domain.model

data class SeedCyclingProtocol(
    val phaseTitle: String,
    val cycleDaysRange: String,
    val seeds: String,
    val emoji: String,
    val dailyDose: String,
    val keyNutrients: String,
    val hormonalTarget: String,
    val culinaryTip: String
)
