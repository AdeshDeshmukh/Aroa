package com.aroa.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.aroa.app.data.local.db.converter.AroaTypeConverters
import com.aroa.app.data.local.db.entity.CycleEntity

@Database(
    entities = [
        CycleEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(AroaTypeConverters::class)
abstract class AroaDatabase : RoomDatabase() {
    // DAOs will be added as we progress through milestones
}
