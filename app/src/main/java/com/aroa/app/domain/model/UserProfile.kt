package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.GoalType

data class UserProfile(
    val id: String,
    val birthYear: Int? = null,
    val onboardingGoal: GoalType = GoalType.TRACK_CYCLE,
    val averageCycleLength: Int = 28,
    val averagePeriodDuration: Int = 5,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

