package com.aroa.app.domain.usecase.settings

import com.aroa.app.data.local.db.entity.CycleEntity
import com.aroa.app.data.local.db.entity.DailyLogEntity
import com.aroa.app.data.local.db.entity.PeriodDayEntity
import com.aroa.app.data.local.db.entity.ReminderEntity
import com.aroa.app.data.local.db.entity.SymptomEntryEntity
import com.aroa.app.data.local.db.entity.UserProfileEntity
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.model.enums.GoalType
import com.aroa.app.domain.model.enums.ReminderType
import java.time.LocalDate
import java.time.LocalTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ExportEncryptedBackupUseCaseTest {
    @Test
    fun `current snapshot preserves every field of the exported rows`() {
        val start = LocalDate.of(2026, 1, 1)
        val snapshot = BackupSnapshot(
            version = 2,
            profile = UserProfileEntity("profile", 1995, GoalType.TRY_TO_CONCEIVE, 31, 6, 100, 200),
            cycles = listOf(
                CycleEntity("cycle", start, start.plusDays(30), 31, start.plusDays(5), 6, true, "Synthetic", 101, 201)
            ),
            periodDays = listOf(PeriodDayEntity("period", "cycle", start, FlowIntensity.LIGHT, 102, 202)),
            dailyLogs = listOf(
                DailyLogEntity("daily", start, "Notes with brackets [ ]", 36.4f, 55f, 7f, "GOOD", 900, 103, 203)
            ),
            symptoms = listOf(SymptomEntryEntity("entry", "daily", "synthetic_option", 2, 104)),
            reminders = listOf(
                ReminderEntity("reminder", ReminderType.LOG_SYMPTOMS, true, LocalTime.of(8, 45), null, "Private", false, 105, 205)
            )
        )

        assertEquals(snapshot, parseBackupSnapshot(serializeBackupSnapshot(snapshot)))
    }

    @Test
    fun `empty snapshot preserves absent optional values`() {
        val snapshot = BackupSnapshot(2, null, emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        assertEquals(snapshot, parseBackupSnapshot(serializeBackupSnapshot(snapshot)))
    }
}
