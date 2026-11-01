package com.aroa.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "cycle",
    indices = [
        Index(value = ["start_date"], unique = true),
        Index(value = ["end_date"])
    ]
)
data class CycleEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "start_date")
    val startDate: LocalDate,

    @ColumnInfo(name = "end_date")
    val endDate: LocalDate? = null,

    @ColumnInfo(name = "cycle_length")
    val cycleLength: Int? = null,

    @ColumnInfo(name = "period_end_date")
    val periodEndDate: LocalDate? = null,

    @ColumnInfo(name = "period_duration")
    val periodDuration: Int? = null,

    @ColumnInfo(name = "is_excluded")
    val isExcludedFromCalculations: Boolean = false,

    @ColumnInfo(name = "notes")
    val notes: String? = null,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)
