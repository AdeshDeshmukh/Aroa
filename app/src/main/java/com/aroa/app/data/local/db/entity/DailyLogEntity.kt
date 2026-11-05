package com.aroa.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "daily_log",
    indices = [Index(value = ["date"], unique = true)]
)
data class DailyLogEntity(
    @PrimaryKey val id: String,
    val date: LocalDate,
    val notes: String? = null,
    // Canonical storage is always in Celsius (°C).
    // Presentation layer dynamically converts to/from Fahrenheit based on UserPreferences.temperatureUnit.
    @ColumnInfo(name = "basal_body_temp") val basalBodyTemperature: Float? = null,
    val weight: Float? = null,
    @ColumnInfo(name = "sleep_hours") val sleepHours: Float? = null,
    @ColumnInfo(name = "sleep_quality") val sleepQuality: String? = null,
    @ColumnInfo(name = "water_ml") val waterIntakeMl: Int? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

