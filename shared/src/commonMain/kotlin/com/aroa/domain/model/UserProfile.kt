package com.aroa.domain.model

import com.aroa.domain.model.enums.GoalType
import com.aroa.util.currentTimeMillis

data class UserProfile(
    val id: String,
    val birthYear: Int? = null,
    val onboardingGoal: GoalType = GoalType.TRACK_CYCLE,
    val averageCycleLength: Int = 28,
    val averagePeriodDuration: Int = 5,
    val createdAt: Long = currentTimeMillis(),
    val updatedAt: Long = currentTimeMillis()
)


