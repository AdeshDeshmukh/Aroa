package com.aroa.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.aroa.app.domain.model.enums.GoalType

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "birth_year")
    val birthYear: Int? = null,

    @ColumnInfo(name = "onboarding_goal")
    val onboardingGoal: GoalType = GoalType.TRACK_CYCLE,

    @ColumnInfo(name = "average_cycle_length")
    val averageCycleLength: Int = 28,

    @ColumnInfo(name = "average_period_duration")
    val averagePeriodDuration: Int = 5,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

