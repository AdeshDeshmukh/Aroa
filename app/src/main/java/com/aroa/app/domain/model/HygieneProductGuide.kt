package com.aroa.app.domain.model

data class HygieneProductGuide(
    val id: String,
    val name: String,
    val emoji: String,
    val bestForFlow: String,
    val changeIntervalHours: String,
    val ecoScoreStars: Int,
    val howItWorks: String,
    val beginnerTip: String,
    val whatToAvoid: String
)

