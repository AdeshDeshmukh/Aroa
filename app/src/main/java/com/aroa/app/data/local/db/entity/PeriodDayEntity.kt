package com.aroa.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.aroa.app.domain.model.enums.FlowIntensity
import java.time.LocalDate

@Entity(
    tableName = "period_day",
    foreignKeys = [
        ForeignKey(
            entity = CycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycle_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["cycle_id"]),
        Index(value = ["cycle_id", "date"], unique = true),
        Index(value = ["date"])
    ]
)
data class PeriodDayEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "cycle_id")
    val cycleId: String,

    @ColumnInfo(name = "date")
    val date: LocalDate,

    @ColumnInfo(name = "flow_intensity")
    val flowIntensity: FlowIntensity,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

