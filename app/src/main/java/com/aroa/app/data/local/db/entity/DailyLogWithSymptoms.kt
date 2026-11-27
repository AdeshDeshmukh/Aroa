package com.aroa.app.data.local.db.entity

import androidx.room.Embedded
import androidx.room.Relation

data class DailyLogWithSymptoms(
    @Embedded val log: DailyLogEntity,
    @Relation(parentColumn = "id", entityColumn = "daily_log_id")
    val entries: List<SymptomEntryEntity>
)
