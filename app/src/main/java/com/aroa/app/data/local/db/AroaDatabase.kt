package com.aroa.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.withTransaction
import com.aroa.app.data.local.db.converter.AroaTypeConverters
import com.aroa.app.data.local.db.dao.CycleDao
import com.aroa.app.data.local.db.dao.DailyLogDao
import com.aroa.app.data.local.db.dao.PeriodDayDao
import com.aroa.app.data.local.db.dao.ReminderDao
import com.aroa.app.data.local.db.dao.SymptomDao
import com.aroa.app.data.local.db.dao.SymptomEntryDao
import com.aroa.app.data.local.db.dao.UserProfileDao
import com.aroa.app.data.local.db.entity.CycleEntity
import com.aroa.app.data.local.db.entity.DailyLogEntity
import com.aroa.app.data.local.db.entity.PeriodDayEntity
import com.aroa.app.data.local.db.entity.ReminderEntity
import com.aroa.app.data.local.db.entity.SymptomCategoryEntity
import com.aroa.app.data.local.db.entity.SymptomEntryEntity
import com.aroa.app.data.local.db.entity.SymptomOptionEntity
import com.aroa.app.data.local.db.entity.UserProfileEntity

@Database(
    entities = [
        UserProfileEntity::class,
        CycleEntity::class,
        PeriodDayEntity::class,
        SymptomCategoryEntity::class,
        SymptomOptionEntity::class,
        DailyLogEntity::class,
        SymptomEntryEntity::class,
        ReminderEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(AroaTypeConverters::class)
abstract class AroaDatabase : RoomDatabase() {

    abstract fun userProfileDao(): UserProfileDao
    abstract fun cycleDao(): CycleDao
    abstract fun periodDayDao(): PeriodDayDao
    abstract fun symptomDao(): SymptomDao
    abstract fun dailyLogDao(): DailyLogDao
    abstract fun symptomEntryDao(): SymptomEntryDao
    abstract fun reminderDao(): ReminderDao

    internal suspend fun seedDefaults() = withTransaction {
        symptomDao().insertCategories(DEFAULT_CATEGORIES)
        symptomDao().insertOptions(DEFAULT_OPTIONS)
        val savedTypes = reminderDao().getAllRemindersOnce().mapTo(mutableSetOf(), ReminderEntity::type)
        for (reminder in DEFAULT_REMINDERS) {
            if (reminder.type !in savedTypes) reminderDao().insertNew(reminder)
        }
    }

    companion object {
        const val DATABASE_NAME = "aroa_encrypted.db"

        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE daily_log ADD COLUMN sleep_quality TEXT")
            }
        }

        val DEFAULT_REMINDERS = listOf(
            ReminderEntity(
                id = "rem_period_approaching",
                type = com.aroa.app.domain.model.enums.ReminderType.PERIOD_APPROACHING,
                isEnabled = true,
                timeOfDay = java.time.LocalTime.of(9, 0),
                daysBefore = 2,
                isDiscreet = true
            ),
            ReminderEntity(
                id = "rem_period_late",
                type = com.aroa.app.domain.model.enums.ReminderType.PERIOD_LATE,
                isEnabled = true,
                timeOfDay = java.time.LocalTime.of(10, 0),
                daysBefore = 1,
                isDiscreet = true
            ),
            ReminderEntity(
                id = "rem_log_symptoms",
                type = com.aroa.app.domain.model.enums.ReminderType.LOG_SYMPTOMS,
                isEnabled = false,
                timeOfDay = java.time.LocalTime.of(21, 0),
                isDiscreet = true
            ),
            ReminderEntity(
                id = "rem_pill_reminder",
                type = com.aroa.app.domain.model.enums.ReminderType.PILL_REMINDER,
                isEnabled = false,
                timeOfDay = java.time.LocalTime.of(20, 0),
                isDiscreet = true
            ),
            ReminderEntity(
                id = "rem_phase_transition",
                type = com.aroa.app.domain.model.enums.ReminderType.PHASE_TRANSITION,
                isEnabled = true,
                timeOfDay = java.time.LocalTime.of(8, 30),
                isDiscreet = true
            ),
            ReminderEntity(
                id = "rem_sleep_sanctuary",
                type = com.aroa.app.domain.model.enums.ReminderType.SLEEP_PHASE_REMINDER,
                isEnabled = false,
                timeOfDay = java.time.LocalTime.of(21, 30),
                isDiscreet = true
            ),
            ReminderEntity(
                id = "rem_nutrition_plate",
                type = com.aroa.app.domain.model.enums.ReminderType.NUTRITION_PHASE_REMINDER,
                isEnabled = false,
                timeOfDay = java.time.LocalTime.of(12, 0),
                isDiscreet = true
            ),
            ReminderEntity(
                id = "rem_hygiene_care",
                type = com.aroa.app.domain.model.enums.ReminderType.HYGIENE_PHASE_REMINDER,
                isEnabled = false,
                timeOfDay = java.time.LocalTime.of(14, 0),
                isDiscreet = true
            )
        )
        val DEFAULT_CATEGORIES = listOf(
            SymptomCategoryEntity("cat_pain", "Pain", "🤕", "#FF5252", true, 1),
            SymptomCategoryEntity("cat_mood", "Mood", "😊", "#7C4DFF", true, 2),
            SymptomCategoryEntity("cat_discharge", "Discharge", "💧", "#00BCD4", true, 3),
            SymptomCategoryEntity("cat_energy", "Energy", "⚡", "#FFC107", true, 4),
            SymptomCategoryEntity("cat_digestion", "Digestion", "🌿", "#66BB6A", true, 5),
            SymptomCategoryEntity("cat_skin", "Skin", "✨", "#EC407A", true, 6),
            SymptomCategoryEntity("cat_sleep", "Sleep & Vitals", "😴", "#5C6BC0", true, 7),
            SymptomCategoryEntity("cat_sex", "Intimacy", "💗", "#EF5350", true, 8)
        )

        val DEFAULT_OPTIONS = listOf(
            // Pain
            SymptomOptionEntity("opt_cramps", "cat_pain", "Cramps", true, 1),
            SymptomOptionEntity("opt_headache", "cat_pain", "Headache", true, 2),
            SymptomOptionEntity("opt_backache", "cat_pain", "Backache", true, 3),
            SymptomOptionEntity("opt_breast_tender", "cat_pain", "Breast tenderness", true, 4),
            SymptomOptionEntity("opt_joint_pain", "cat_pain", "Joint pain", true, 5),
            // Mood
            SymptomOptionEntity("opt_calm", "cat_mood", "Calm", true, 1),
            SymptomOptionEntity("opt_happy", "cat_mood", "Happy", true, 2),
            SymptomOptionEntity("opt_energetic", "cat_mood", "Energetic", true, 3),
            SymptomOptionEntity("opt_mood_swings", "cat_mood", "Mood swings", true, 4),
            SymptomOptionEntity("opt_irritable", "cat_mood", "Irritable", true, 5),
            SymptomOptionEntity("opt_sad", "cat_mood", "Sad", true, 6),
            SymptomOptionEntity("opt_anxious", "cat_mood", "Anxious", true, 7),
            // Discharge
            SymptomOptionEntity("opt_dis_none", "cat_discharge", "None", true, 1),
            SymptomOptionEntity("opt_dis_spotting", "cat_discharge", "Spotting", true, 2),
            SymptomOptionEntity("opt_dis_sticky", "cat_discharge", "Sticky", true, 3),
            SymptomOptionEntity("opt_dis_creamy", "cat_discharge", "Creamy", true, 4),
            SymptomOptionEntity("opt_dis_eggwhite", "cat_discharge", "Egg-white (fertile)", true, 5),
            SymptomOptionEntity("opt_dis_watery", "cat_discharge", "Watery", true, 6),
            // Energy
            SymptomOptionEntity("opt_high_energy", "cat_energy", "High", true, 1),
            SymptomOptionEntity("opt_normal_energy", "cat_energy", "Normal", true, 2),
            SymptomOptionEntity("opt_low_energy", "cat_energy", "Low", true, 3),
            SymptomOptionEntity("opt_exhausted", "cat_energy", "Exhausted", true, 4)
        )
    }
}
