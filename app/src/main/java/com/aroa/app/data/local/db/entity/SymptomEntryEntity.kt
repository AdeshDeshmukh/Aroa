package com.aroa.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "symptom_entry",
    foreignKeys = [
        ForeignKey(
            entity = DailyLogEntity::class,
            parentColumns = ["id"],
            childColumns = ["daily_log_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SymptomOptionEntity::class,
            parentColumns = ["id"],
            childColumns = ["symptom_option_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["daily_log_id"]),
        Index(value = ["daily_log_id", "symptom_option_id"], unique = true)
    ]
)
data class SymptomEntryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "daily_log_id") val dailyLogId: String,
    @ColumnInfo(name = "symptom_option_id") val symptomOptionId: String,
    val intensity: Int? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

