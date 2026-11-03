package com.aroa.app.domain.model

import java.time.LocalDate

enum class Trimester(val number: Int, val label: String, val weeksRange: String) {
    FIRST(1, "First Trimester", "Weeks 1 – 13"),
    SECOND(2, "Second Trimester", "Weeks 14 – 27"),
    THIRD(3, "Third Trimester", "Weeks 28 – 40+"),
    POSTPARTUM(4, "Fourth Trimester", "Postpartum Healing")
}

data class FetalSizeMilestone(
    val week: Int,
    val fruitOrBotanicalName: String,
    val approximateLength: String,
    val approximateWeight: String,
    val developmentalHighlight: String
)

data class PrenatalMilestone(
    val title: String,
    val targetWeeks: String,
    val description: String,
    val isCompleted: Boolean = false,
    val isCurrent: Boolean = false
)

data class PregnancyStatus(
    val lmpDate: LocalDate,
    val estimatedDueDate: LocalDate,
    val gestationalAgeWeeks: Int,
    val gestationalAgeDays: Int,
    val totalGestationalDays: Int,
    val daysUntilDueDate: Int,
    val progressFraction: Float,
    val trimester: Trimester,
    val fetalSize: FetalSizeMilestone,
    val upcomingMilestones: List<PrenatalMilestone>,
    val dailyNourishmentTip: String,
    val isPostTerm: Boolean = false
)

data class KickCounterRecord(
    val date: LocalDate,
    val targetKicks: Int = 10,
    val currentKicks: Int = 0,
    val durationMinutes: Int = 0,
    val isCompleted: Boolean = false
)

