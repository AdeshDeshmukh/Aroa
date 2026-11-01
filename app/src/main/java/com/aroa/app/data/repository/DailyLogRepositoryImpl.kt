package com.aroa.app.data.repository

import com.aroa.app.data.local.db.dao.DailyLogDao
import com.aroa.app.data.local.db.dao.SymptomEntryDao
import com.aroa.app.data.local.db.entity.DailyLogEntity
import com.aroa.app.data.local.db.entity.SymptomEntryEntity
import com.aroa.app.domain.model.DailyLog
import com.aroa.app.domain.repository.DailyLogRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class DailyLogRepositoryImpl @Inject constructor(
    private val dailyLogDao: DailyLogDao,
    private val symptomEntryDao: SymptomEntryDao
) : DailyLogRepository {

    override fun getDailyLog(date: LocalDate): Flow<DailyLog?> {
        return dailyLogDao.observeDailyLogForDate(date).flatMapLatest { entity ->
            if (entity == null) {
                flowOf(null)
            } else {
                symptomEntryDao.getEntriesForDailyLog(entity.id).map { entries ->
                    DailyLog(
                        id = entity.id,
                        date = entity.date,
                        notes = entity.notes,
                        basalBodyTemperature = entity.basalBodyTemperature,
                        weight = entity.weight,
                        sleepHours = entity.sleepHours,
                        waterIntakeMl = entity.waterIntakeMl,
                        selectedSymptomOptionIds = entries.map { it.symptomOptionId }.toSet()
                    )
                }
            }
        }
    }

    override suspend fun getDailyLogOnce(date: LocalDate): DailyLog? {
        val entity = dailyLogDao.getDailyLogForDate(date) ?: return null
        val entries = symptomEntryDao.getEntriesForDailyLogOnce(entity.id)
        return DailyLog(
            id = entity.id,
            date = entity.date,
            notes = entity.notes,
            basalBodyTemperature = entity.basalBodyTemperature,
            weight = entity.weight,
            sleepHours = entity.sleepHours,
            waterIntakeMl = entity.waterIntakeMl,
            selectedSymptomOptionIds = entries.map { it.symptomOptionId }.toSet()
        )
    }

    override fun getDailyLogsInRange(from: LocalDate, to: LocalDate): Flow<List<DailyLog>> {
        return dailyLogDao.getDailyLogsInRange(from, to).map { list ->
            list.map { entity ->
                DailyLog(
                    id = entity.id,
                    date = entity.date,
                    notes = entity.notes,
                    basalBodyTemperature = entity.basalBodyTemperature,
                    weight = entity.weight,
                    sleepHours = entity.sleepHours,
                    waterIntakeMl = entity.waterIntakeMl
                )
            }
        }
    }

    override suspend fun toggleSymptom(date: LocalDate, symptomOptionId: String) {
        val log = getOrCreateDailyLogEntity(date)
        val existingEntry = symptomEntryDao.getEntry(log.id, symptomOptionId)
        if (existingEntry != null) {
            symptomEntryDao.deleteByOptionAndLog(log.id, symptomOptionId)
        } else {
            val entry = SymptomEntryEntity(
                id = UUID.randomUUID().toString(),
                dailyLogId = log.id,
                symptomOptionId = symptomOptionId
            )
            symptomEntryDao.insert(entry)
        }
        dailyLogDao.update(log.copy(updatedAt = System.currentTimeMillis()))
    }

    override suspend fun saveDailyLogDetails(
        date: LocalDate,
        notes: String?,
        basalBodyTemperature: Float?,
        weight: Float?,
        sleepHours: Float?,
        waterIntakeMl: Int?
    ) {
        val log = getOrCreateDailyLogEntity(date)
        val updated = log.copy(
            notes = notes,
            basalBodyTemperature = basalBodyTemperature,
            weight = weight,
            sleepHours = sleepHours,
            waterIntakeMl = waterIntakeMl,
            updatedAt = System.currentTimeMillis()
        )
        dailyLogDao.update(updated)
    }

    private suspend fun getOrCreateDailyLogEntity(date: LocalDate): DailyLogEntity {
        val existing = dailyLogDao.getDailyLogForDate(date)
        if (existing != null) return existing

        val newLog = DailyLogEntity(
            id = UUID.randomUUID().toString(),
            date = date
        )
        dailyLogDao.insert(newLog)
        return newLog
    }
}

