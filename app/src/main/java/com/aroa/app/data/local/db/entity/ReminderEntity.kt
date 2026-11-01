package com.aroa.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.aroa.app.domain.model.enums.ReminderType
import java.time.LocalTime

@Entity(tableName = "reminder")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val type: ReminderType,
    @ColumnInfo(name = "is_enabled") val isEnabled: Boolean = false,
    @ColumnInfo(name = "time_of_day") val timeOfDay: LocalTime,
    @ColumnInfo(name = "days_before") val daysBefore: Int? = null,
    @ColumnInfo(name = "custom_title") val customTitle: String? = null,
    @ColumnInfo(name = "is_discreet") val isDiscreet: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

