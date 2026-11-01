package com.aroa.app.data.mapper

import com.aroa.app.data.local.db.entity.UserProfileEntity
import com.aroa.app.domain.model.UserProfile

fun UserProfileEntity.toDomain(): UserProfile = UserProfile(
    id = id,
    birthYear = birthYear,
    onboardingGoal = onboardingGoal,
    averageCycleLength = averageCycleLength,
    averagePeriodDuration = averagePeriodDuration,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun UserProfile.toEntity(): UserProfileEntity = UserProfileEntity(
    id = id,
    birthYear = birthYear,
    onboardingGoal = onboardingGoal,
    averageCycleLength = averageCycleLength,
    averagePeriodDuration = averagePeriodDuration,
    createdAt = createdAt,
    updatedAt = updatedAt
)
