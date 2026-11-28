package com.aroa.app.data.repository

import androidx.room.withTransaction
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.data.local.db.entity.DailyLogEntity
import com.aroa.app.data.local.db.entity.SymptomEntryEntity
import com.aroa.app.domain.model.DailyLog
import com.aroa.app.domain.model.DailyLogChange
import com.aroa.app.domain.model.enums.SleepQuality
import com.aroa.app.domain.repository.DailyLogRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)

class DailyLogRepositoryImpl(
    private val database: AroaDatabase
) : DailyLogRepository {
    private val dailyLogDao = database.dailyLogDao()
    private val symptomEntryDao = database.symptomEntryDao()

    override fun getDailyLog(date: LocalDate): Flow<DailyLog?> {
        return dailyLogDao.observeDailyLogForDate(date).flatMapLatest { entity ->
            if (entity == null) {
                flowOf(null)
            } else {
                symptomEntryDao.getEntriesForDailyLog(entity.id).map { entries ->
                    entity.asDailyLog(entries)
                }
            }
        }
    }

    override suspend fun getDailyLogOnce(date: LocalDate): DailyLog? {
        val entity = dailyLogDao.getDailyLogForDate(date) ?: return null
        val entries = symptomEntryDao.getEntriesForDailyLogOnce(entity.id)
        return entity.asDailyLog(entries)
    }

    override fun getDailyLogsInRange(from: LocalDate, to: LocalDate): Flow<List<DailyLog>> {
        return dailyLogDao.getDailyLogsInRange(from, to).map { rows ->
            rows.map { it.log.asDailyLog(it.entries) }
        }
    }

    private fun DailyLogEntity.asDailyLog(entries: List<SymptomEntryEntity>) = DailyLog(
        id = id,
        date = date,
        notes = notes,
        basalBodyTemperature = basalBodyTemperature,
        weight = weight,
        sleepHours = sleepHours,
        sleepQuality = sleepQuality?.let { runCatching { SleepQuality.valueOf(it) }.getOrNull() },
        waterIntakeMl = waterIntakeMl,
        selectedSymptomOptionIds = entries.map { it.symptomOptionId }.toSet()
    )

    override suspend fun toggleSymptom(date: LocalDate, symptomOptionId: String) {
        database.withTransaction {
            val log = getOrCreateDailyLogEntity(date)
            val existingEntry = symptomEntryDao.getEntry(log.id, symptomOptionId)
            if (existingEntry != null) {
                symptomEntryDao.deleteByOptionAndLog(log.id, symptomOptionId)
            } else {
                symptomEntryDao.insert(
                    SymptomEntryEntity(
                        id = UUID.randomUUID().toString(),
                        dailyLogId = log.id,
                        symptomOptionId = symptomOptionId
                    )
                )
            }
            dailyLogDao.update(log.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    override suspend fun saveDailyLogDetails(date: LocalDate, changes: List<DailyLogChange>) {
        if (changes.isEmpty()) return
        database.withTransaction {
            val current = getOrCreateDailyLogEntity(date)
            val updated = changes.fold(current) { log, change ->
                when (change) {
                    is DailyLogChange.Notes -> log.copy(notes = change.value)
                    is DailyLogChange.Temperature -> log.copy(basalBodyTemperature = change.celsius)
                    is DailyLogChange.Water -> log.copy(
                        waterIntakeMl = ((log.waterIntakeMl ?: 0) + change.deltaMl).coerceAtLeast(0)
                    )
                    is DailyLogChange.SleepDuration -> log.copy(sleepHours = change.hours)
                    is DailyLogChange.SleepRating -> log.copy(sleepQuality = change.quality?.name)
                }
            }
            if (current != updated) dailyLogDao.update(updated.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    private suspend fun getOrCreateDailyLogEntity(date: LocalDate): DailyLogEntity {
        val existing = dailyLogDao.getDailyLogForDate(date)
        if (existing != null) return existing

        return DailyLogEntity(id = UUID.randomUUID().toString(), date = date).also { dailyLogDao.insertNew(it) }
    }
}
