package com.aroa.app.data.local.db.converter

import androidx.room.TypeConverter
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.model.enums.GoalType
import java.time.LocalDate
import java.time.LocalTime

class AroaTypeConverters {

    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it) }

    @TypeConverter
    fun fromLocalTime(value: LocalTime?): String? = value?.toString()

    @TypeConverter
    fun toLocalTime(value: String?): LocalTime? = value?.let { LocalTime.parse(it) }

    @TypeConverter
    fun fromFlowIntensity(value: FlowIntensity?): String? = value?.name

    @TypeConverter
    fun toFlowIntensity(value: String?): FlowIntensity? = value?.let { FlowIntensity.valueOf(it) }

    @TypeConverter
    fun fromCyclePhase(value: CyclePhase?): String? = value?.name

    @TypeConverter
    fun toCyclePhase(value: String?): CyclePhase? = value?.let { CyclePhase.valueOf(it) }

    @TypeConverter
    fun fromGoalType(value: GoalType?): String? = value?.name

    @TypeConverter
    fun toGoalType(value: String?): GoalType? = value?.let { GoalType.valueOf(it) }

    @TypeConverter
    fun fromReminderType(value: com.aroa.app.domain.model.enums.ReminderType?): String? = value?.name

    @TypeConverter
    fun toReminderType(value: String?): com.aroa.app.domain.model.enums.ReminderType? =
        value?.let { runCatching { com.aroa.app.domain.model.enums.ReminderType.valueOf(it) }.getOrNull() }
}
